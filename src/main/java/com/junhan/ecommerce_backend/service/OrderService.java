package com.junhan.ecommerce_backend.service;

import com.junhan.ecommerce_backend.dto.CreateOrderRequest;
import com.junhan.ecommerce_backend.entity.Order;
import com.junhan.ecommerce_backend.entity.OrderItem;
import com.junhan.ecommerce_backend.entity.Product;
import com.junhan.ecommerce_backend.mq.OrderCreatedEvent;
import com.junhan.ecommerce_backend.mq.OrderEventProducer;
import com.junhan.ecommerce_backend.repository.OrderItemRepository;
import com.junhan.ecommerce_backend.repository.OrderRepository;
import com.junhan.ecommerce_backend.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final OrderEventProducer orderEventProducer;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            OrderEventProducer orderEventProducer
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.orderEventProducer = orderEventProducer;
    }
    @Transactional
    public Order createOrder(Long buyerId, CreateOrderRequest request) {

        double totalPrice = 0.0;

        Order order = new Order();

        order.setBuyerId(buyerId);
        order.setStatus("PENDING");
        order.setTotalPrice(0.0);
        order = orderRepository.save(order);

        for (CreateOrderRequest.OrderItemRequest itemRequest : request.getItems()) {

            Product product = productRepository.findById(itemRequest.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            if (product.getStock() < itemRequest.getQuantity()) {
                throw new RuntimeException("Insufficient stock");
            }

            product.setStock(product.getStock() - itemRequest.getQuantity());

            productRepository.save(product);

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

        orderEventProducer.sendOrderCreated(
                new OrderCreatedEvent(order.getId(), order.getBuyerId(), order.getTotalPrice())
        );

        return orderRepository.save(order);
    }
}