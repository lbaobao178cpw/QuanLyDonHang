package com.ecommerce.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportResponseDTO {
    private Long id;
    private String receiptCode;
    private Long supplierId;
    private String supplierName;
    private String supplierTaxCode;
    private String originCountry;
    private LocalDateTime importDate;
    private BigDecimal totalAmount;
    private String note;
    private String createdBy;
    private LocalDateTime createdAt;
    private List<ImportDetailResponseDTO> details;
}
