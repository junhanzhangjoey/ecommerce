package com.junhan.ecommerce_backend.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.junhan.ecommerce_backend.dto.CreateOrderRequest;
import com.junhan.ecommerce_backend.entity.Order;
import com.junhan.ecommerce_backend.service.OrderService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public Order createOrder(@RequestBody CreateOrderRequest request) {
        StpUtil.checkLogin();
        StpUtil.checkRole("BUYER");

        Long buyerId = StpUtil.getLoginIdAsLong();
        return orderService.createOrder(buyerId, request);
    }
}