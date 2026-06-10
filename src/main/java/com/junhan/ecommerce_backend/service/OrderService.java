package com.junhan.ecommerce_backend.service;

import com.junhan.ecommerce_backend.dto.CreateOrderRequest;
import com.junhan.ecommerce_backend.entity.Order;
import com.junhan.ecommerce_backend.entity.OrderItem;
import com.junhan.ecommerce_backend.entity.Product;
import com.junhan.ecommerce_backend.mq.OrderEventMessage;
import com.junhan.ecommerce_backend.mq.OrderEventProducer;
import com.junhan.ecommerce_backend.mq.OrderTimeoutMessage;
import com.junhan.ecommerce_backend.feign.ProductClient;
import com.junhan.ecommerce_backend.repository.OrderItemRepository;
import com.junhan.ecommerce_backend.repository.OrderRepository;
import com.junhan.ecommerce_backend.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_PAID = "PAID";
    private static final String STATUS_CANCELLED = "CANCELLED";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final OrderEventProducer orderEventProducer;
    private final ProductClient productClient;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            InventoryService inventoryService,
            OrderEventProducer orderEventProducer,
            ProductClient productClient
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.inventoryService = inventoryService;
        this.orderEventProducer = orderEventProducer;
        this.productClient = productClient;
    }

    @Transactional(rollbackFor = Exception.class)
    public Order createOrder(Long buyerId, CreateOrderRequest request) {
        Order order = new Order();
        order.setBuyerId(buyerId);
        order.setStatus(STATUS_PENDING);
        order.setTotalPrice(0.0);
        order = orderRepository.save(order);

        List<CreateOrderRequest.OrderItemRequest> reservedItems = new ArrayList<>();
        double totalPrice = 0.0;

        try {
            // 1) 先预占所有商品库存，任意一个失败，整单失败
            for (CreateOrderRequest.OrderItemRequest itemRequest : request.getItems()) {
                inventoryService.reserveStock(order.getId(), itemRequest.getProductId(), itemRequest.getQuantity());
                reservedItems.add(itemRequest);
            }

            // 2) 预占成功后，通过 OpenFeign 调用 product-service 获取商品信息，保存订单项
            for (CreateOrderRequest.OrderItemRequest itemRequest : request.getItems()) {
                Product product = productClient.getProductById(itemRequest.getProductId());

                OrderItem orderItem = new OrderItem();
                orderItem.setOrderId(order.getId());
                orderItem.setProductId(product.getId());
                orderItem.setProductNameSnapshot(product.getName());
                orderItem.setPriceSnapshot(product.getPrice());
                orderItem.setQuantity(itemRequest.getQuantity());
                orderItemRepository.save(orderItem);

                totalPrice += product.getPrice() * itemRequest.getQuantity();
            }

            order.setTotalPrice(totalPrice);
            order = orderRepository.save(order);

            // 3) MQ：订单创建事件 + 延迟取消事件
            orderEventProducer.sendOrderCreated(
                    new OrderEventMessage("CREATED", order.getId(), order.getBuyerId(), order.getTotalPrice())
            );
            orderEventProducer.sendOrderTimeoutCancel(new OrderTimeoutMessage(order.getId()));

            return order;
        } catch (Exception e) {
            // 4) 失败回滚 Redis 预占
            for (CreateOrderRequest.OrderItemRequest item : reservedItems) {
                try {
                    inventoryService.releaseStock(order.getId(), item.getProductId(), item.getQuantity());
                } catch (Exception ignore) {
                }
            }
            throw e;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Order payOrder(Long buyerId, Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!order.getBuyerId().equals(buyerId)) {
            throw new RuntimeException("You are not allowed to pay this order");
        }

        if (!STATUS_PENDING.equals(order.getStatus())) {
            throw new RuntimeException("Only pending order can be paid");
        }

        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        List<OrderItem> committedItems = new ArrayList<>();

        try {
            // 1) 确认 Redis 预占（把 reservation key 清掉，reserved--）
            for (OrderItem item : items) {
                inventoryService.commitStock(orderId, item.getProductId());
                committedItems.add(item);
            }

            // 2) 支付确认后扣数据库库存
            for (OrderItem item : items) {
                Product product = productRepository.findByIdForUpdate(item.getProductId())
                        .orElseThrow(() -> new RuntimeException("Product not found"));
                if (product.getStock() < item.getQuantity()) {
                    throw new RuntimeException("Insufficient stock in DB");
                }
                product.setStock(product.getStock() - item.getQuantity());
                productRepository.save(product);
            }

            // 3) 订单状态变 paid
            order.setStatus(STATUS_PAID);
            order = orderRepository.save(order);

            // 3) MQ 异步事件：日志/统计/缓存刷新
            orderEventProducer.sendOrderPaid(
                    new OrderEventMessage("PAID", order.getId(), order.getBuyerId(), order.getTotalPrice())
            );

            return order;
        } catch (Exception e) {
            // 4) 如果 commit 过程中失败，回滚已确认的 Redis reservation
            for (OrderItem item : committedItems) {
                try {
                    inventoryService.rollbackCommitStock(orderId, item.getProductId(), item.getQuantity());
                } catch (Exception ignore) {
                }
            }
            throw e;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Order cancelOrder(Long buyerId, Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!order.getBuyerId().equals(buyerId)) {
            throw new RuntimeException("You are not allowed to cancel this order");
        }

        if (!STATUS_PENDING.equals(order.getStatus())) {
            throw new RuntimeException("Only pending order can be cancelled");
        }

        return doCancel(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public Order autoCancelOrder(Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!STATUS_PENDING.equals(order.getStatus())) {
            // 已支付或已取消，直接忽略
            return order;
        }

        return doCancel(order);
    }

    private Order doCancel(Order order) {
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        List<OrderItem> releasedItems = new ArrayList<>();

        try {
            // 1) 释放 Redis 预占
            for (OrderItem item : items) {
                inventoryService.releaseStock(order.getId(), item.getProductId(), item.getQuantity());
                releasedItems.add(item);
            }

            // 2) 订单状态改 cancelled
            order.setStatus(STATUS_CANCELLED);
            order = orderRepository.save(order);

            // 4) MQ 异步事件
            orderEventProducer.sendOrderCancelled(
                    new OrderEventMessage("CANCELLED", order.getId(), order.getBuyerId(), order.getTotalPrice())
            );

            return order;
        } catch (Exception e) {
            // 如果释放过程中失败，把已经释放的库存重新预占回去
            for (OrderItem item : releasedItems) {
                try {
                    inventoryService.reserveStock(order.getId(), item.getProductId(), item.getQuantity());
                } catch (Exception ignore) {
                }
            }
            throw e;
        }
    }
}