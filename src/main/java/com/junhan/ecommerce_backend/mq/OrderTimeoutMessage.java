package com.junhan.ecommerce_backend.mq;

public class OrderTimeoutMessage {
    private Long orderId;

    public OrderTimeoutMessage() {
    }

    public OrderTimeoutMessage(Long orderId) {
        this.orderId = orderId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }
}