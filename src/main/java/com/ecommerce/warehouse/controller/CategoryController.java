package com.ecommerce.warehouse.controller;

import com.ecommerce.warehouse.dto.ApiResponse;
import com.ecommerce.warehouse.dto.CategoryRequestDTO;
import com.ecommerce.warehouse.entity.Category;
import com.ecommerce.warehouse.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@Tag(name = "Categories", description = "Quản lý danh mục sản phẩm")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "Lấy danh sách tất cả danh mục")
    public ResponseEntity<ApiResponse<List<Category>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách danh mục thành công", categoryService.getAllCategories()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết một danh mục theo ID")
    public ResponseEntity<ApiResponse<Category>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy chi tiết danh mục thành công", categoryService.getCategoryById(id)));
    }

    @PostMapping
    @Operation(summary = "Tạo mới danh mục sản phẩm")
    public ResponseEntity<ApiResponse<Category>> create(@Valid @RequestBody CategoryRequestDTO request) {
        Category created = categoryService.createCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Tạo danh mục thành công", created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật danh mục sản phẩm")
    public ResponseEntity<ApiResponse<Category>> update(@PathVariable Long id,
                                                      @Valid @RequestBody CategoryRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật danh mục thành công", categoryService.updateCategory(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa danh mục sản phẩm")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ResponseEntity.ok(ApiResponse.ok("Xóa danh mục thành công", null));
    }
}
