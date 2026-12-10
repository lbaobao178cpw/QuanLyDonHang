package com.ecommerce.warehouse.controller;

import com.ecommerce.warehouse.dto.ApiResponse;
import com.ecommerce.warehouse.dto.SupplierRequestDTO;
import com.ecommerce.warehouse.entity.Supplier;
import com.ecommerce.warehouse.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
@Tag(name = "Suppliers", description = "Quản lý nhà cung cấp & nguồn gốc xuất xứ")
public class SupplierController {

    private final SupplierService supplierService;

    @GetMapping
    @Operation(summary = "Lấy danh sách nhà cung cấp (hỗ trợ lọc theo quốc gia xuất xứ)")
    public ResponseEntity<ApiResponse<List<Supplier>>> getAll(
            @RequestParam(required = false) String originCountry) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách nhà cung cấp thành công",
                supplierService.getAllSuppliers(originCountry)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết nhà cung cấp theo ID")
    public ResponseEntity<ApiResponse<Supplier>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy chi tiết nhà cung cấp thành công",
                supplierService.getSupplierById(id)));
    }

    @PostMapping
    @Operation(summary = "Thêm mới nhà cung cấp")
    public ResponseEntity<ApiResponse<Supplier>> create(@Valid @RequestBody SupplierRequestDTO request) {
        Supplier created = supplierService.createSupplier(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Tạo nhà cung cấp thành công", created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin nhà cung cấp")
    public ResponseEntity<ApiResponse<Supplier>> update(@PathVariable Long id,
                                                      @Valid @RequestBody SupplierRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật nhà cung cấp thành công",
                supplierService.updateSupplier(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa nhà cung cấp")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        supplierService.deleteSupplier(id);
        return ResponseEntity.ok(ApiResponse.ok("Xóa nhà cung cấp thành công", null));
    }
}
