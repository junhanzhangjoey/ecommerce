package com.junhan.ecommerce_backend.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = "order-events",
        consumerGroup = "order-events-consumer-group"
)
public class OrderEventConsumer implements RocketMQListener<String> {

    private static final String PRODUCT_CACHE_KEY = "products:all";

    private final ObjectMapper objectMapper;
    private final StringRedisTemplate stringRedisTemplate;

    public OrderEventConsumer(ObjectMapper objectMapper, StringRedisTemplate stringRedisTemplate) {
        this.objectMapper = objectMapper;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public void onMessage(String message) {
        try {
            OrderEventMessage event = objectMapper.readValue(message, OrderEventMessage.class);

            // 缓存刷新
            stringRedisTemplate.delete(PRODUCT_CACHE_KEY);

            // 统计：按事件类型累计订单数量
            stringRedisTemplate.opsForValue().increment("stats:order:" + event.getEventType().toLowerCase());

            // 日志
            System.out.println("[OrderEventConsumer] eventType=" + event.getEventType()
                    + ", orderId=" + event.getOrderId()
                    + ", buyerId=" + event.getBuyerId()
                    + ", totalPrice=" + event.getTotalPrice());
        } catch (Exception e) {
            throw new RuntimeException("Failed to consume order event", e);
        }
    }
}