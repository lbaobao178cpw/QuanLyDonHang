package com.ecommerce.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductOriginHistoryDTO {
    private Long productId;
    private String sku;
    private String productName;
    private String categoryName;
    private Integer currentStock;
    private String defaultOriginCountry;
    private int totalBatches;
    private int totalImportedQuantity;
    private List<ImportBatchTraceDTO> batches;
}
