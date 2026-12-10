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
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportItemDTO {
    @NotNull(message = "productId không được để trống")
    private Long productId;

    @NotNull(message = "Số lượng nhập không được để trống")
    @Min(value = 1, message = "Số lượng nhập phải lớn hơn 0")
    private Integer quantity;

    @NotNull(message = "Đơn giá nhập không được để trống")
    @DecimalMin(value = "0.0", inclusive = true, message = "Đơn giá nhập phải >= 0")
    private BigDecimal importPrice;

    @NotBlank(message = "Số lô sản xuất (batchNumber) không được để trống")
    @Size(max = 60, message = "Số lô tối đa 60 ký tự")
    private String batchNumber;

    private LocalDate expiryDate;
}
