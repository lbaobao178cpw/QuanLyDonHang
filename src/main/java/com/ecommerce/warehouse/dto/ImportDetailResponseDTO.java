package com.ecommerce.warehouse.dto;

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
public class ImportDetailResponseDTO {
    private Long id;
    private Long productId;
    private String productSku;
    private String productName;
    private String unit;
    private Integer quantity;
    private BigDecimal importPrice;
    private String batchNumber;
    private LocalDate expiryDate;
    private BigDecimal subtotal;
}
