package com.ecommerce.warehouse.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportDetail {
    private Long id;
    private Long importReceiptId;
    private Long productId;
    private Integer quantity;
    private BigDecimal importPrice;
    private String batchNumber;
    private LocalDate expiryDate;
    private BigDecimal subtotal;
}
