package com.junhan.ecommerce_backend.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.junhan.ecommerce_backend.service.OrderService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = "order-timeout",
        consumerGroup = "order-timeout-consumer-group"
)
public class OrderTimeoutConsumer implements RocketMQListener<String> {

    private final ObjectMapper objectMapper;
    private final OrderService orderService;

    public OrderTimeoutConsumer(ObjectMapper objectMapper, OrderService orderService) {
        this.objectMapper = objectMapper;
        this.orderService = orderService;
    }

    @Override
    public void onMessage(String message) {
        try {
            OrderTimeoutMessage timeoutMessage = objectMapper.readValue(message, OrderTimeoutMessage.class);
            orderService.autoCancelOrder(timeoutMessage.getOrderId());
        } catch (Exception e) {
            throw new RuntimeException("Failed to consume order timeout message", e);
        }
    }
}