package com.ecommerce.warehouse.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductRequestDTO {
    @NotBlank(message = "Mã SKU không được để trống")
    @Size(max = 50, message = "Mã SKU tối đa 50 ký tự")
    private String sku;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    @Size(max = 200, message = "Tên sản phẩm tối đa 200 ký tự")
    private String name;

    private String description;

    @NotNull(message = "categoryId không được để trống")
    private Long categoryId;

    private Long primarySupplierId;

    @Size(max = 30, message = "Đơn vị tính tối đa 30 ký tự")
    private String unit;

    @NotNull(message = "Giá bán không được để trống")
    @DecimalMin(value = "0.0", inclusive = true, message = "Giá bán phải >= 0")
    private BigDecimal price;

    @Min(value = 0, message = "Số lượng tồn kho ban đầu phải >= 0")
    private Integer stockQuantity;

    @Min(value = 0, message = "Ngưỡng tồn kho tối thiểu phải >= 0")
    private Integer minStockThreshold;

    @Size(max = 100, message = "Quốc gia xuất xứ tối đa 100 ký tự")
    private String originCountry;
}
