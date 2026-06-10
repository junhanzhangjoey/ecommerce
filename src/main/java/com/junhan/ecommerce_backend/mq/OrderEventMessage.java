package com.junhan.ecommerce_backend.mq;

public class OrderEventMessage {
    private String eventType;
    private Long orderId;
    private Long buyerId;
    private Double totalPrice;
    private long occurredAt;

    public OrderEventMessage() {
    }

    public OrderEventMessage(String eventType, Long orderId, Long buyerId, Double totalPrice) {
        this.eventType = eventType;
        this.orderId = orderId;
        this.buyerId = buyerId;
        this.totalPrice = totalPrice;
        this.occurredAt = System.currentTimeMillis();
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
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

    public long getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(long occurredAt) {
        this.occurredAt = occurredAt;
    }
}