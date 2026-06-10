package com.junhan.ecommerce_backend.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.messaging.support.NativeMessageHeaderAccessor;
import org.springframework.messaging.support.ErrorMessage;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.MessageHeaders;

@Component
public class OrderEventProducer {

    private static final String ORDER_EVENTS_TOPIC = "order-events";
    private static final String ORDER_TIMEOUT_TOPIC = "order-timeout";
    private static final int ORDER_TIMEOUT_DELAY_LEVEL = 16;

    private final RocketMQTemplate rocketMQTemplate;
    private final ObjectMapper objectMapper;

    public OrderEventProducer(RocketMQTemplate rocketMQTemplate, ObjectMapper objectMapper) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.objectMapper = objectMapper;
    }

    public void sendOrderCreated(OrderEventMessage message) {
        sendAfterCommit(ORDER_EVENTS_TOPIC, message, null);
    }

    public void sendOrderPaid(OrderEventMessage message) {
        sendAfterCommit(ORDER_EVENTS_TOPIC, message, null);
    }

    public void sendOrderCancelled(OrderEventMessage message) {
        sendAfterCommit(ORDER_EVENTS_TOPIC, message, null);
    }

    public void sendOrderTimeoutCancel(OrderTimeoutMessage message) {
        sendAfterCommit(ORDER_TIMEOUT_TOPIC, message, ORDER_TIMEOUT_DELAY_LEVEL);
    }

    private void sendAfterCommit(String destination, Object payload, Integer delayLevel) {
        Runnable sendAction = () -> {
            try {
                String json = objectMapper.writeValueAsString(payload);
                Message<String> message = MessageBuilder.withPayload(json).build();

                if (delayLevel == null) {
                    rocketMQTemplate.syncSend(destination, message);
                } else {
                    rocketMQTemplate.syncSend(destination, message, 3000, delayLevel);
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to send rocketmq message", e);
            }
        };

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendAction.run();
                }
            });
        } else {
            sendAction.run();
        }
    }
}