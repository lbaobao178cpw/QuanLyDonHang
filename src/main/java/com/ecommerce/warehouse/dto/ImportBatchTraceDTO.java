package com.ecommerce.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportBatchTraceDTO {
    private Long importReceiptId;
    private String receiptCode;
    private LocalDateTime importDate;
    private String batchNumber;
    private LocalDate expiryDate;
    private Integer quantity;
    private BigDecimal importPrice;
    private Long supplierId;
    private String supplierName;
    private String supplierTaxCode;
    private String originCountry;
    private String supplierPhone;
}
