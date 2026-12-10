package com.ecommerce.warehouse.service;

import com.ecommerce.warehouse.dto.ImportBatchTraceDTO;
import com.ecommerce.warehouse.dto.ProductOriginHistoryDTO;
import com.ecommerce.warehouse.dto.ProductRequestDTO;
import com.ecommerce.warehouse.dto.ProductResponseDTO;
import com.ecommerce.warehouse.entity.Product;
import com.ecommerce.warehouse.entity.Supplier;
import com.ecommerce.warehouse.exception.DuplicateResourceException;
import com.ecommerce.warehouse.exception.ResourceNotFoundException;
import com.ecommerce.warehouse.repository.CategoryRepository;
import com.ecommerce.warehouse.repository.ImportReceiptRepository;
import com.ecommerce.warehouse.repository.ProductRepository;
import com.ecommerce.warehouse.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ImportReceiptRepository importReceiptRepository;

    public List<ProductResponseDTO> searchProducts(String keyword, String sku, Long categoryId, Boolean lowStockOnly, Integer threshold) {
        return productRepository.search(keyword, sku, categoryId, lowStockOnly, threshold);
    }

    public ProductResponseDTO getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm với id = " + id));
    }

    public ProductResponseDTO getProductBySku(String sku) {
        return productRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm với SKU = " + sku));
    }

    public ProductResponseDTO createProduct(ProductRequestDTO request) {
        String sku = request.getSku().trim();
        if (productRepository.existsBySku(sku, null)) {
            throw new DuplicateResourceException("Mã SKU '" + sku + "' đã tồn tại");
        }
        categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục id = " + request.getCategoryId()));

        String originCountry = resolveOriginCountry(request.getPrimarySupplierId(), request.getOriginCountry());

        Product product = Product.builder()
                .sku(sku)
                .name(request.getName().trim())
                .description(request.getDescription())
                .categoryId(request.getCategoryId())
                .primarySupplierId(request.getPrimarySupplierId())
                .unit(request.getUnit() != null && !request.getUnit().isBlank() ? request.getUnit().trim() : "Cái")
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity() != null ? request.getStockQuantity() : 0)
                .minStockThreshold(request.getMinStockThreshold() != null ? request.getMinStockThreshold() : 10)
                .originCountry(originCountry)
                .build();
        return productRepository.insert(product);
    }

    public ProductResponseDTO updateProduct(Long id, ProductRequestDTO request) {
        getProductById(id);
        String sku = request.getSku().trim();
        if (productRepository.existsBySku(sku, id)) {
            throw new DuplicateResourceException("Mã SKU '" + sku + "' đã được sử dụng bởi sản phẩm khác");
        }
        categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục id = " + request.getCategoryId()));

        String originCountry = resolveOriginCountry(request.getPrimarySupplierId(), request.getOriginCountry());

        Product product = Product.builder()
                .sku(sku)
                .name(request.getName().trim())
                .description(request.getDescription())
                .categoryId(request.getCategoryId())
                .primarySupplierId(request.getPrimarySupplierId())
                .unit(request.getUnit() != null && !request.getUnit().isBlank() ? request.getUnit().trim() : "Cái")
                .price(request.getPrice())
                .minStockThreshold(request.getMinStockThreshold() != null ? request.getMinStockThreshold() : 10)
                .originCountry(originCountry)
                .build();
        return productRepository.update(id, product);
    }

    public void deleteProduct(Long id) {
        getProductById(id);
        productRepository.deleteById(id);
    }

    /**
     * Truy xuất nguồn gốc sản phẩm theo productId: trả về thông tin sản phẩm và toàn bộ lịch sử các lô hàng đã nhập.
     */
    public ProductOriginHistoryDTO getOriginHistoryByProductId(Long productId) {
        ProductResponseDTO product = getProductById(productId);
        return buildOriginHistory(product);
    }

    /**
     * Truy xuất nguồn gốc sản phẩm theo mã SKU.
     */
    public ProductOriginHistoryDTO getOriginHistoryBySku(String sku) {
        ProductResponseDTO product = getProductBySku(sku);
        return buildOriginHistory(product);
    }

    private ProductOriginHistoryDTO buildOriginHistory(ProductResponseDTO product) {
        List<ImportBatchTraceDTO> batches = importReceiptRepository.findOriginBatchesByProductId(product.getId());
        int totalImported = batches.stream()
                .mapToInt(ImportBatchTraceDTO::getQuantity)
                .sum();

        return ProductOriginHistoryDTO.builder()
                .productId(product.getId())
                .sku(product.getSku())
                .productName(product.getName())
                .categoryName(product.getCategoryName())
                .currentStock(product.getStockQuantity())
                .defaultOriginCountry(product.getOriginCountry())
                .totalBatches(batches.size())
                .totalImportedQuantity(totalImported)
                .batches(batches)
                .build();
    }

    private String resolveOriginCountry(Long primarySupplierId, String requestedOrigin) {
        if (primarySupplierId != null) {
            Supplier supplier = supplierRepository.findById(primarySupplierId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhà cung cấp id = " + primarySupplierId));
            if (requestedOrigin == null || requestedOrigin.isBlank()) {
                return supplier.getOriginCountry();
            }
        }
        return requestedOrigin != null && !requestedOrigin.isBlank() ? requestedOrigin.trim() : null;
    }
}
