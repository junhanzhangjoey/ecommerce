package com.junhan.ecommerce_backend.mq;

public class OrderCreatedEvent {

    private Long orderId;

    private Long buyerId;

    private Double totalPrice;

    public OrderCreatedEvent() {
    }

    public OrderCreatedEvent(Long orderId, Long buyerId, Double totalPrice) {
        this.orderId = orderId;
        this.buyerId = buyerId;
        this.totalPrice = totalPrice;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getBuyerId() {
        return buyerId;
    }

    public void setBuyerId(Long buyerId) {
        this.buyerId = buyerId;
    }

    public Double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(Double totalPrice) {
        this.totalPrice = totalPrice;
    }
}