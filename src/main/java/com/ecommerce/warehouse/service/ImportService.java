package com.ecommerce.warehouse.service;

import com.ecommerce.warehouse.config.JdbcConnectionHelper;
import com.ecommerce.warehouse.dto.ImportItemDTO;
import com.ecommerce.warehouse.dto.ImportRequestDTO;
import com.ecommerce.warehouse.dto.ImportResponseDTO;
import com.ecommerce.warehouse.entity.ImportDetail;
import com.ecommerce.warehouse.entity.ImportReceipt;
import com.ecommerce.warehouse.exception.BusinessValidationException;
import com.ecommerce.warehouse.exception.DuplicateResourceException;
import com.ecommerce.warehouse.exception.ResourceNotFoundException;
import com.ecommerce.warehouse.repository.ImportReceiptRepository;
import com.ecommerce.warehouse.repository.ProductRepository;
import com.ecommerce.warehouse.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImportService {

    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final JdbcConnectionHelper connectionHelper;
    private final ImportReceiptRepository importReceiptRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;

    /**
     * Tạo hóa đơn nhập kho áp dụng JDBC Transaction thủ công (setAutoCommit(false), commit(), rollback()).
     */
    public ImportResponseDTO createImportReceipt(ImportRequestDTO request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessValidationException("Danh sách mặt hàng nhập không được để trống");
        }

        Connection conn = null;
        Long receiptId;
        try {
            // 1. Mở kết nối và tắt autoCommit để bắt đầu JDBC Transaction
            conn = connectionHelper.beginTransaction();

            // 2. Kiểm tra nhà cung cấp tồn tại
            supplierRepository.findById(conn, request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhà cung cấp với id = " + request.getSupplierId()));

            // Kiểm tra hoặc sinh mã phiếu nhập duy nhất
            String receiptCode = resolveReceiptCode(conn, request.getReceiptCode());

            // Tính tổng tiền và chuẩn bị danh sách chi tiết
            BigDecimal totalAmount = BigDecimal.ZERO;
            List<ImportDetail> detailsToInsert = new ArrayList<>();
            for (ImportItemDTO item : request.getItems()) {
                if (item.getQuantity() == null || item.getQuantity() <= 0) {
                    throw new BusinessValidationException("Số lượng nhập phải lớn hơn 0");
                }
                if (item.getImportPrice() == null || item.getImportPrice().compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessValidationException("Đơn giá nhập phải >= 0");
                }
                BigDecimal subtotal = item.getImportPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                totalAmount = totalAmount.add(subtotal);

                detailsToInsert.add(ImportDetail.builder()
                        .productId(item.getProductId())
                        .quantity(item.getQuantity())
                        .importPrice(item.getImportPrice())
                        .batchNumber(item.getBatchNumber().trim())
                        .expiryDate(item.getExpiryDate())
                        .subtotal(subtotal)
                        .build());
            }

            // 3. Insert bảng import_receipts -> lấy import_receipt_id
            ImportReceipt receipt = ImportReceipt.builder()
                    .receiptCode(receiptCode)
                    .supplierId(request.getSupplierId())
                    .totalAmount(totalAmount)
                    .note(request.getNote())
                    .createdBy(request.getCreatedBy())
                    .build();
            receiptId = importReceiptRepository.insertReceipt(conn, receipt);

            // 4. Duyệt từng mặt hàng: Insert import_details và cộng tồn kho products
            for (ImportDetail detail : detailsToInsert) {
                if (!productRepository.existsById(conn, detail.getProductId())) {
                    throw new ResourceNotFoundException("Không tìm thấy sản phẩm với id = " + detail.getProductId() + " — hủy bỏ toàn bộ phiếu nhập");
                }
                detail.setImportReceiptId(receiptId);
                importReceiptRepository.insertDetail(conn, detail);

                int updatedRows = productRepository.addStock(conn, detail.getProductId(), detail.getQuantity());
                if (updatedRows != 1) {
                    throw new BusinessValidationException("Không thể cập nhật tồn kho cho sản phẩm id = " + detail.getProductId());
                }
            }

            // 5. Commit transaction khi mọi bước đều thành công
            connectionHelper.commit(conn);
            log.info("Đã tạo hóa đơn nhập {} (id={}) thành công với {} dòng chi tiết.", receiptCode, receiptId, detailsToInsert.size());

            return getImportReceiptById(receiptId);
        } catch (RuntimeException ex) {
            connectionHelper.rollbackQuietly(conn);
            throw ex;
        } catch (SQLException ex) {
            connectionHelper.rollbackQuietly(conn);
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi tạo hóa đơn nhập kho: " + ex.getMessage(), ex);
        } finally {
            connectionHelper.closeQuietly(conn);
        }
    }

    public List<ImportResponseDTO> getImportReceipts(Long supplierId, LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BusinessValidationException("fromDate không được lớn hơn toDate");
        }
        return importReceiptRepository.findReceipts(supplierId, fromDate, toDate);
    }

    public ImportResponseDTO getImportReceiptById(Long id) {
        return importReceiptRepository.findReceiptById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn nhập với id = " + id));
    }

    private String resolveReceiptCode(Connection conn, String requestedCode) throws SQLException {
        if (requestedCode != null && !requestedCode.isBlank()) {
            String code = requestedCode.trim();
            if (importReceiptRepository.existsByReceiptCode(conn, code)) {
                throw new DuplicateResourceException("Mã phiếu nhập '" + code + "' đã tồn tại");
            }
            return code;
        }
        String datePart = LocalDateTime.now().format(CODE_DATE_FMT);
        String randomSuffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "PN-" + datePart + "-" + randomSuffix;
    }
}
