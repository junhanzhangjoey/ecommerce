package com.junhan.ecommerce_backend.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class InventoryService {

    private static final long RESERVATION_TTL_SECONDS = 30 * 60;

    private final StringRedisTemplate stringRedisTemplate;

    private final DefaultRedisScript<Long> reserveScript;
    private final DefaultRedisScript<Long> releaseScript;
    private final DefaultRedisScript<Long> commitScript;
    private final DefaultRedisScript<Long> rollbackCommitScript;
    private final DefaultRedisScript<Long> updateScript;

    public InventoryService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.reserveScript = buildScript("lua/reserve_stock.lua");
        this.releaseScript = buildScript("lua/release_stock.lua");
        this.commitScript = buildScript("lua/commit_stock.lua");
        this.rollbackCommitScript = buildScript("lua/rollback_commit_stock.lua");
        this.updateScript = buildScript("lua/update_inventory.lua");
    }

    private DefaultRedisScript<Long> buildScript(String path) {
        try {
            ClassPathResource resource = new ClassPathResource(path);
            String scriptText = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);

            DefaultRedisScript<Long> script = new DefaultRedisScript<>();
            script.setResultType(Long.class);
            script.setScriptText(scriptText);
            return script;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load lua script: " + path, e);
        }
    }

    private String inventoryKey(Long productId) {
        return "inventory:sku:" + productId;
    }

    private String reservationKey(Long orderId, Long productId) {
        return "reserve:order:" + orderId + ":sku:" + productId;
    }

    public void reserveStock(Long orderId, Long productId, Integer quantity) {
        Long result = stringRedisTemplate.execute(
                reserveScript,
                List.of(inventoryKey(productId), reservationKey(orderId, productId)),
                quantity.toString(),
                String.valueOf(RESERVATION_TTL_SECONDS)
        );

        if (result == null) {
            throw new RuntimeException("Reserve stock failed");
        }
        if (result == -3L) {
            throw new RuntimeException("Stock already reserved for this order");
        }
        if (result == -2L) {
            throw new RuntimeException("Inventory key not found in Redis");
        }
        if (result == -1L) {
            throw new RuntimeException("Insufficient stock");
        }
    }

    public void releaseStock(Long orderId, Long productId, Integer quantity) {
        Long result = stringRedisTemplate.execute(
                releaseScript,
                List.of(inventoryKey(productId), reservationKey(orderId, productId)),
                quantity.toString()
        );

        if (result == null) {
            throw new RuntimeException("Release stock failed");
        }
        // result == 1: normal release; result == 2: TTL-expired fallback release — both OK
    }

    public void updateInventoryStock(Long productId, Integer newTotalStock) {
        Long result = stringRedisTemplate.execute(
                updateScript,
                List.of(inventoryKey(productId)),
                newTotalStock.toString()
        );

        if (result == null) {
            throw new RuntimeException("Update inventory stock failed");
        }
    }

    public void commitStock(Long orderId, Long productId) {
        Long result = stringRedisTemplate.execute(
                commitScript,
                List.of(inventoryKey(productId), reservationKey(orderId, productId))
        );

        if (result == null) {
            throw new RuntimeException("Commit stock failed");
        }
        if (result == -2L) {
            throw new RuntimeException("Reservation key not found");
        }
    }

    public void rollbackCommitStock(Long orderId, Long productId, Integer quantity) {
        Long result = stringRedisTemplate.execute(
                rollbackCommitScript,
                List.of(inventoryKey(productId), reservationKey(orderId, productId)),
                quantity.toString(),
                String.valueOf(RESERVATION_TTL_SECONDS)
        );

        if (result == null) {
            throw new RuntimeException("Rollback commit stock failed");
        }
    }
}