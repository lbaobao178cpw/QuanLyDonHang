package com.ecommerce.warehouse.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {
    private Long id;
    private String sku;
    private String name;
    private String description;
    private Long categoryId;
    private Long primarySupplierId;
    private String unit;
    private BigDecimal price;
    private Integer stockQuantity;
    private Integer minStockThreshold;
    private String originCountry;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
