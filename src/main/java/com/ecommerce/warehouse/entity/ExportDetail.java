package com.ecommerce.warehouse.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportDetail {
    private Long id;
    private Long exportReceiptId;
    private Long productId;
    private Integer quantity;
    private BigDecimal exportPrice;
    private String batchNumber;
    private BigDecimal subtotal;
}
