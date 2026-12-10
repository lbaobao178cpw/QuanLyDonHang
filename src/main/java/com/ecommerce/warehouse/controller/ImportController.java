package com.ecommerce.warehouse.controller;

import com.ecommerce.warehouse.dto.ApiResponse;
import com.ecommerce.warehouse.dto.ImportRequestDTO;
import com.ecommerce.warehouse.dto.ImportResponseDTO;
import com.ecommerce.warehouse.service.ImportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/imports")
@RequiredArgsConstructor
@Tag(name = "Imports", description = "Quản lý hóa đơn nhập kho (JDBC Transaction)")
public class ImportController {

    private final ImportService importService;

    @PostMapping
    @Operation(summary = "Tạo hóa đơn nhập kho mới (cộng tồn kho an toàn bằng JDBC Transaction)")
    public ResponseEntity<ApiResponse<ImportResponseDTO>> createImportReceipt(
            @Valid @RequestBody ImportRequestDTO request) {
        ImportResponseDTO created = importService.createImportReceipt(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Tạo hóa đơn nhập kho thành công", created));
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách hóa đơn nhập kho (lọc theo nhà cung cấp hoặc khoảng ngày)")
    public ResponseEntity<ApiResponse<List<ImportResponseDTO>>> getAll(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách hóa đơn nhập kho thành công",
                importService.getImportReceipts(supplierId, fromDate, toDate)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết một hóa đơn nhập kho theo ID")
    public ResponseEntity<ApiResponse<ImportResponseDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy chi tiết hóa đơn nhập kho thành công",
                importService.getImportReceiptById(id)));
    }
}
