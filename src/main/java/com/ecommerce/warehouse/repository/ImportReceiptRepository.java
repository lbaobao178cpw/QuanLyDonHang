package com.ecommerce.warehouse.repository;

import com.ecommerce.warehouse.config.JdbcConnectionHelper;
import com.ecommerce.warehouse.dto.ImportBatchTraceDTO;
import com.ecommerce.warehouse.dto.ImportDetailResponseDTO;
import com.ecommerce.warehouse.dto.ImportResponseDTO;
import com.ecommerce.warehouse.entity.ImportDetail;
import com.ecommerce.warehouse.entity.ImportReceipt;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ImportReceiptRepository {

    private final JdbcConnectionHelper connectionHelper;

    public boolean existsByReceiptCode(Connection conn, String receiptCode) throws SQLException {
        String sql = "SELECT 1 FROM import_receipts WHERE receipt_code = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, receiptCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Insert hóa đơn nhập kho trong JDBC Transaction và trả về ID tự sinh (RETURN_GENERATED_KEYS).
     */
    public Long insertReceipt(Connection conn, ImportReceipt receipt) throws SQLException {
        String sql = """
                INSERT INTO import_receipts (receipt_code, supplier_id, total_amount, note, created_by)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, receipt.getReceiptCode());
            ps.setLong(2, receipt.getSupplierId());
            ps.setBigDecimal(3, receipt.getTotalAmount());
            ps.setString(4, receipt.getNote());
            ps.setString(5, receipt.getCreatedBy() != null && !receipt.getCreatedBy().isBlank()
                    ? receipt.getCreatedBy()
                    : "SYSTEM");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Không lấy được ID của hóa đơn nhập vừa tạo");
            }
        }
    }

    /**
     * Insert từng dòng chi tiết lô hàng nhập trong JDBC Transaction.
     */
    public void insertDetail(Connection conn, ImportDetail detail) throws SQLException {
        String sql = """
                INSERT INTO import_details (import_receipt_id, product_id, quantity, import_price, batch_number, expiry_date, subtotal)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, detail.getImportReceiptId());
            ps.setLong(2, detail.getProductId());
            ps.setInt(3, detail.getQuantity());
            ps.setBigDecimal(4, detail.getImportPrice());
            ps.setString(5, detail.getBatchNumber());
            if (detail.getExpiryDate() != null) {
                ps.setDate(6, Date.valueOf(detail.getExpiryDate()));
            } else {
                ps.setNull(6, Types.DATE);
            }
            ps.setBigDecimal(7, detail.getSubtotal());
            ps.executeUpdate();
        }
    }

    public List<ImportResponseDTO> findReceipts(Long supplierId, LocalDate fromDate, LocalDate toDate) {
        StringBuilder sql = new StringBuilder("""
                SELECT ir.id, ir.receipt_code, ir.supplier_id, s.name AS supplier_name,
                       s.tax_code AS supplier_tax_code, s.origin_country,
                       ir.import_date, ir.total_amount, ir.note, ir.created_by, ir.created_at
                FROM import_receipts ir
                INNER JOIN suppliers s ON ir.supplier_id = s.id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (supplierId != null) {
            sql.append(" AND ir.supplier_id = ? ");
            params.add(supplierId);
        }
        if (fromDate != null) {
            sql.append(" AND ir.import_date >= ? ");
            params.add(Timestamp.valueOf(fromDate.atStartOfDay()));
        }
        if (toDate != null) {
            sql.append(" AND ir.import_date <= ? ");
            params.add(Timestamp.valueOf(toDate.atTime(23, 59, 59)));
        }
        sql.append(" ORDER BY ir.import_date DESC, ir.id DESC ");

        List<ImportResponseDTO> receipts = new ArrayList<>();
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ImportResponseDTO dto = mapReceiptRow(rs);
                    dto.setDetails(findDetailsByReceiptId(conn, dto.getId()));
                    receipts.add(dto);
                }
            }
            return receipts;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn danh sách hóa đơn nhập kho", e);
        }
    }

    public Optional<ImportResponseDTO> findReceiptById(Long id) {
        String sql = """
                SELECT ir.id, ir.receipt_code, ir.supplier_id, s.name AS supplier_name,
                       s.tax_code AS supplier_tax_code, s.origin_country,
                       ir.import_date, ir.total_amount, ir.note, ir.created_by, ir.created_at
                FROM import_receipts ir
                INNER JOIN suppliers s ON ir.supplier_id = s.id
                WHERE ir.id = ?
                """;
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ImportResponseDTO dto = mapReceiptRow(rs);
                    dto.setDetails(findDetailsByReceiptId(conn, dto.getId()));
                    return Optional.of(dto);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn chi tiết hóa đơn nhập id=" + id, e);
        }
    }

    public List<ImportBatchTraceDTO> findOriginBatchesByProductId(Long productId) {
        String sql = """
                SELECT ir.id AS import_receipt_id, ir.receipt_code, ir.import_date,
                       id.batch_number, id.expiry_date, id.quantity, id.import_price,
                       s.id AS supplier_id, s.name AS supplier_name, s.tax_code AS supplier_tax_code,
                       s.origin_country, s.phone AS supplier_phone
                FROM import_details id
                INNER JOIN import_receipts ir ON id.import_receipt_id = ir.id
                INNER JOIN suppliers s ON ir.supplier_id = s.id
                WHERE id.product_id = ?
                ORDER BY ir.import_date DESC, id.id DESC
                """;
        List<ImportBatchTraceDTO> list = new ArrayList<>();
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp importTs = rs.getTimestamp("import_date");
                    Date expiry = rs.getDate("expiry_date");
                    list.add(ImportBatchTraceDTO.builder()
                            .importReceiptId(rs.getLong("import_receipt_id"))
                            .receiptCode(rs.getString("receipt_code"))
                            .importDate(importTs != null ? importTs.toLocalDateTime() : null)
                            .batchNumber(rs.getString("batch_number"))
                            .expiryDate(expiry != null ? expiry.toLocalDate() : null)
                            .quantity(rs.getInt("quantity"))
                            .importPrice(rs.getBigDecimal("import_price"))
                            .supplierId(rs.getLong("supplier_id"))
                            .supplierName(rs.getString("supplier_name"))
                            .supplierTaxCode(rs.getString("supplier_tax_code"))
                            .originCountry(rs.getString("origin_country"))
                            .supplierPhone(rs.getString("supplier_phone"))
                            .build());
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy xuất nguồn gốc lô hàng cho productId=" + productId, e);
        }
    }

    private List<ImportDetailResponseDTO> findDetailsByReceiptId(Connection conn, Long receiptId) throws SQLException {
        String sql = """
                SELECT id.id, id.product_id, p.sku AS product_sku, p.name AS product_name, p.unit,
                       id.quantity, id.import_price, id.batch_number, id.expiry_date, id.subtotal
                FROM import_details id
                INNER JOIN products p ON id.product_id = p.id
                WHERE id.import_receipt_id = ?
                ORDER BY id.id ASC
                """;
        List<ImportDetailResponseDTO> details = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, receiptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date expiry = rs.getDate("expiry_date");
                    details.add(ImportDetailResponseDTO.builder()
                            .id(rs.getLong("id"))
                            .productId(rs.getLong("product_id"))
                            .productSku(rs.getString("product_sku"))
                            .productName(rs.getString("product_name"))
                            .unit(rs.getString("unit"))
                            .quantity(rs.getInt("quantity"))
                            .importPrice(rs.getBigDecimal("import_price"))
                            .batchNumber(rs.getString("batch_number"))
                            .expiryDate(expiry != null ? expiry.toLocalDate() : null)
                            .subtotal(rs.getBigDecimal("subtotal"))
                            .build());
                }
            }
        }
        return details;
    }

    private ImportResponseDTO mapReceiptRow(ResultSet rs) throws SQLException {
        Timestamp importTs = rs.getTimestamp("import_date");
        Timestamp createdTs = rs.getTimestamp("created_at");
        return ImportResponseDTO.builder()
                .id(rs.getLong("id"))
                .receiptCode(rs.getString("receipt_code"))
                .supplierId(rs.getLong("supplier_id"))
                .supplierName(rs.getString("supplier_name"))
                .supplierTaxCode(rs.getString("supplier_tax_code"))
                .originCountry(rs.getString("origin_country"))
                .importDate(importTs != null ? importTs.toLocalDateTime() : null)
                .totalAmount(rs.getBigDecimal("total_amount"))
                .note(rs.getString("note"))
                .createdBy(rs.getString("created_by"))
                .createdAt(createdTs != null ? createdTs.toLocalDateTime() : null)
                .build();
    }
}
