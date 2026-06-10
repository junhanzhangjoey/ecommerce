package com.junhan.ecommerce_backend.entity;

import com.junhan.ecommerce_backend.util.SnowflakeIdGenerator;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.GenericGenerator;

import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
@Data
public class Order {

    @Id
    @GeneratedValue(generator = "snowflake")
    @GenericGenerator(name = "snowflake", strategy = "com.junhan.ecommerce_backend.util.SnowflakeIdGenerator")
    private Long id;

    @Column(nullable = false)
    private Long buyerId;

    @Column(nullable = false)
    private Double totalPrice;

    @Column(nullable = false)
    private String status; // PENDING / PAID / CANCELLED / COMPLETED

    private LocalDateTime createdAt = LocalDateTime.now();
}