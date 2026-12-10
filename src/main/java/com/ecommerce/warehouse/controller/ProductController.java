package com.ecommerce.warehouse.controller;

import com.ecommerce.warehouse.dto.ApiResponse;
import com.ecommerce.warehouse.dto.ProductOriginHistoryDTO;
import com.ecommerce.warehouse.dto.ProductRequestDTO;
import com.ecommerce.warehouse.dto.ProductResponseDTO;
import com.ecommerce.warehouse.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Quản lý sản phẩm, tồn kho & truy xuất nguồn gốc")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Tìm kiếm sản phẩm theo tên, mã SKU, danh mục và lọc sản phẩm sắp hết hàng")
    public ResponseEntity<ApiResponse<List<ProductResponseDTO>>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sku,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false, defaultValue = "false") Boolean lowStockOnly,
            @RequestParam(required = false) Integer threshold) {
        List<ProductResponseDTO> result = productService.searchProducts(keyword, sku, categoryId, lowStockOnly, threshold);
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách sản phẩm thành công", result));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết sản phẩm theo ID")
    public ResponseEntity<ApiResponse<ProductResponseDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy chi tiết sản phẩm thành công",
                productService.getProductById(id)));
    }

    @GetMapping("/sku/{sku}")
    @Operation(summary = "Xem chi tiết sản phẩm theo mã SKU")
    public ResponseEntity<ApiResponse<ProductResponseDTO>> getBySku(@PathVariable String sku) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy chi tiết sản phẩm thành công",
                productService.getProductBySku(sku)));
    }

    @GetMapping("/{id}/origin")
    @Operation(summary = "Truy xuất nguồn gốc các lô hàng đã nhập theo productId")
    public ResponseEntity<ApiResponse<ProductOriginHistoryDTO>> getOriginById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Truy xuất nguồn gốc sản phẩm thành công",
                productService.getOriginHistoryByProductId(id)));
    }

    @GetMapping("/sku/{sku}/origin")
    @Operation(summary = "Truy xuất nguồn gốc các lô hàng đã nhập theo mã SKU")
    public ResponseEntity<ApiResponse<ProductOriginHistoryDTO>> getOriginBySku(@PathVariable String sku) {
        return ResponseEntity.ok(ApiResponse.ok("Truy xuất nguồn gốc sản phẩm thành công",
                productService.getOriginHistoryBySku(sku)));
    }

    @PostMapping
    @Operation(summary = "Thêm mới sản phẩm (kiểm tra trùng SKU)")
    public ResponseEntity<ApiResponse<ProductResponseDTO>> create(@Valid @RequestBody ProductRequestDTO request) {
        ProductResponseDTO created = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Tạo sản phẩm thành công", created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin sản phẩm")
    public ResponseEntity<ApiResponse<ProductResponseDTO>> update(@PathVariable Long id,
                                                                @Valid @RequestBody ProductRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật sản phẩm thành công",
                productService.updateProduct(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa sản phẩm")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.ok("Xóa sản phẩm thành công", null));
    }
}
