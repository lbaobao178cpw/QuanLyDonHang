package com.ecommerce.warehouse;

import com.ecommerce.warehouse.config.JdbcConnectionHelper;
import com.ecommerce.warehouse.dto.CategoryRequestDTO;
import com.ecommerce.warehouse.dto.ImportItemDTO;
import com.ecommerce.warehouse.dto.ImportRequestDTO;
import com.ecommerce.warehouse.dto.ImportResponseDTO;
import com.ecommerce.warehouse.dto.ProductOriginHistoryDTO;
import com.ecommerce.warehouse.dto.ProductRequestDTO;
import com.ecommerce.warehouse.dto.ProductResponseDTO;
import com.ecommerce.warehouse.dto.SupplierRequestDTO;
import com.ecommerce.warehouse.entity.Category;
import com.ecommerce.warehouse.entity.Supplier;
import com.ecommerce.warehouse.exception.DuplicateResourceException;
import com.ecommerce.warehouse.exception.ResourceNotFoundException;
import com.ecommerce.warehouse.service.CategoryService;
import com.ecommerce.warehouse.service.ImportService;
import com.ecommerce.warehouse.service.ProductService;
import com.ecommerce.warehouse.service.SupplierService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ImportTransactionIntegrationTest {

    @Autowired
    private JdbcConnectionHelper connectionHelper;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private SupplierService supplierService;

    @Autowired
    private ProductService productService;

    @Autowired
    private ImportService importService;

    @Test
    void contextAndDatabaseConnectionShouldWork() throws Exception {
        try (Connection conn = connectionHelper.getConnection()) {
            assertThat(conn.isValid(2)).isTrue();
        }
    }

    @Test
    void crudAndSearchLowStockShouldWork() {
        String suffix = String.valueOf(System.currentTimeMillis());

        Category cat = categoryService.createCategory(CategoryRequestDTO.builder()
                .name("Test Category " + suffix)
                .description("Danh mục kiểm thử")
                .build());
        Supplier sup = supplierService.createSupplier(SupplierRequestDTO.builder()
                .name("Test Supplier " + suffix)
                .taxCode("MST-" + suffix)
                .originCountry("Thụy Sĩ")
                .phone("0909998888")
                .build());

        ProductResponseDTO p1 = productService.createProduct(ProductRequestDTO.builder()
                .sku("TEST-SKU-" + suffix)
                .name("Sản phẩm Test " + suffix)
                .categoryId(cat.getId())
                .primarySupplierId(sup.getId())
                .price(new BigDecimal("500000.00"))
                .stockQuantity(2)
                .minStockThreshold(10)
                .build());

        assertThat(p1.isLowStock()).isTrue();
        assertThat(p1.getOriginCountry()).isEqualTo("Thụy Sĩ");

        assertThatThrownBy(() -> productService.createProduct(ProductRequestDTO.builder()
                .sku("TEST-SKU-" + suffix)
                .name("Trùng SKU")
                .categoryId(cat.getId())
                .price(new BigDecimal("100000.00"))
                .build()))
                .isInstanceOf(DuplicateResourceException.class);

        List<ProductResponseDTO> lowStock = productService.searchProducts(null, null, null, true, null);
        assertThat(lowStock).anyMatch(p -> p.getId().equals(p1.getId()));

        // Dọn dữ liệu test
        productService.deleteProduct(p1.getId());
        supplierService.deleteSupplier(sup.getId());
        categoryService.deleteCategory(cat.getId());
    }

    @Test
    void createImportReceiptShouldCommitAndIncrementStockThenRollbackOnThirdInvalidProduct() throws Exception {
        // Lấy 2 sản phẩm mẫu có sẵn (ID 1 và ID 2)
        int stock1Before = productService.getProductById(1L).getStockQuantity();
        int stock2Before = productService.getProductById(2L).getStockQuantity();
        int receiptsBefore = countRows("import_receipts");
        int detailsBefore = countRows("import_details");

        // KỊCH BẢN 1: Nhập 3 sản phẩm nhưng sản phẩm thứ 3 truyền sai productId -> BẮT BUỘC ROLLBACK TOÀN BỘ
        ImportRequestDTO invalidRequest = ImportRequestDTO.builder()
                .supplierId(1L)
                .note("Test rollback khi sản phẩm thứ 3 không tồn tại")
                .createdBy("JUnit-RollbackTest")
                .items(List.of(
                        ImportItemDTO.builder()
                                .productId(1L)
                                .quantity(5)
                                .importPrice(new BigDecimal("850000.00"))
                                .batchNumber("LOT-ROLLBACK-1")
                                .build(),
                        ImportItemDTO.builder()
                                .productId(2L)
                                .quantity(3)
                                .importPrice(new BigDecimal("1700000.00"))
                                .batchNumber("LOT-ROLLBACK-2")
                                .build(),
                        ImportItemDTO.builder()
                                .productId(999999L)
                                .quantity(4)
                                .importPrice(new BigDecimal("100000.00"))
                                .batchNumber("LOT-ROLLBACK-3")
                                .build()
                ))
                .build();

        assertThatThrownBy(() -> importService.createImportReceipt(invalidRequest))
                .isInstanceOf(ResourceNotFoundException.class);

        // Xác nhận không lưu phiếu nhập và 2 sản phẩm đầu KHÔNG bị cộng sai tồn kho
        assertThat(countRows("import_receipts")).isEqualTo(receiptsBefore);
        assertThat(countRows("import_details")).isEqualTo(detailsBefore);
        assertThat(productService.getProductById(1L).getStockQuantity()).isEqualTo(stock1Before);
        assertThat(productService.getProductById(2L).getStockQuantity()).isEqualTo(stock2Before);

        // KỊCH BẢN 2: Nhập kho hợp lệ -> COMMIT thành công, tồn kho tăng chính xác và truy xuất được nguồn gốc
        String testCode = "PN-TEST-" + System.currentTimeMillis();
        ImportRequestDTO validRequest = ImportRequestDTO.builder()
                .supplierId(1L)
                .receiptCode(testCode)
                .note("Test commit nhập kho hợp lệ")
                .createdBy("JUnit-CommitTest")
                .items(List.of(
                        ImportItemDTO.builder()
                                .productId(1L)
                                .quantity(2)
                                .importPrice(new BigDecimal("880000.00"))
                                .batchNumber("LOT-COMMIT-A")
                                .expiryDate(LocalDate.of(2028, 12, 31))
                                .build(),
                        ImportItemDTO.builder()
                                .productId(2L)
                                .quantity(1)
                                .importPrice(new BigDecimal("1720000.00"))
                                .batchNumber("LOT-COMMIT-B")
                                .build()
                ))
                .build();

        ImportResponseDTO created = importService.createImportReceipt(validRequest);
        assertThat(created.getReceiptCode()).isEqualTo(testCode);
        assertThat(created.getTotalAmount()).isEqualByComparingTo("3480000.00");
        assertThat(created.getDetails()).hasSize(2);
        assertThat(productService.getProductById(1L).getStockQuantity()).isEqualTo(stock1Before + 2);
        assertThat(productService.getProductById(2L).getStockQuantity()).isEqualTo(stock2Before + 1);

        ProductOriginHistoryDTO origin = productService.getOriginHistoryByProductId(1L);
        assertThat(origin.getBatches())
                .anyMatch(b -> "LOT-COMMIT-A".equals(b.getBatchNumber()) && "Nhật Bản".equals(b.getOriginCountry()));

        // Khôi phục lại dữ liệu mẫu ban đầu sau test
        cleanupTestImport(created.getId(), stock1Before, stock2Before);
    }

    private int countRows(String table) throws Exception {
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private void cleanupTestImport(Long receiptId, int stock1Before, int stock2Before) throws Exception {
        try (Connection conn = connectionHelper.beginTransaction()) {
            try (PreparedStatement ps1 = conn.prepareStatement("DELETE FROM import_details WHERE import_receipt_id = ?")) {
                ps1.setLong(1, receiptId);
                ps1.executeUpdate();
            }
            try (PreparedStatement ps2 = conn.prepareStatement("DELETE FROM import_receipts WHERE id = ?")) {
                ps2.setLong(1, receiptId);
                ps2.executeUpdate();
            }
            try (PreparedStatement ps3 = conn.prepareStatement("UPDATE products SET stock_quantity = ? WHERE id = 1")) {
                ps3.setInt(1, stock1Before);
                ps3.executeUpdate();
            }
            try (PreparedStatement ps4 = conn.prepareStatement("UPDATE products SET stock_quantity = ? WHERE id = 2")) {
                ps4.setInt(1, stock2Before);
                ps4.executeUpdate();
            }
            connectionHelper.commit(conn);
        }
    }
}
