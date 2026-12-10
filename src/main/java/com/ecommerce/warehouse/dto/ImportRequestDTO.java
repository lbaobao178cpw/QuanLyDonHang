package com.ecommerce.warehouse.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportRequestDTO {
    @NotNull(message = "supplierId không được để trống")
    private Long supplierId;

    @Size(max = 50, message = "Mã phiếu nhập tối đa 50 ký tự")
    private String receiptCode;

    private String note;

    @Size(max = 100, message = "Người lập phiếu tối đa 100 ký tự")
    private String createdBy;

    @NotEmpty(message = "Danh sách hàng nhập không được rỗng")
    @Valid
    private List<ImportItemDTO> items;
}
