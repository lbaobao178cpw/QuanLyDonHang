package com.ecommerce.warehouse.repository;

import com.ecommerce.warehouse.config.JdbcConnectionHelper;
import com.ecommerce.warehouse.entity.Supplier;
import com.ecommerce.warehouse.exception.BusinessValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class SupplierRepository {

    private final JdbcConnectionHelper connectionHelper;

    public List<Supplier> findAll(String originCountry) {
        boolean hasFilter = originCountry != null && !originCountry.isBlank();
        String sql = hasFilter
                ? "SELECT id, name, tax_code, origin_country, contact_person, phone, email, address, created_at, updated_at FROM suppliers WHERE LOWER(origin_country) LIKE LOWER(?) ORDER BY id ASC"
                : "SELECT id, name, tax_code, origin_country, contact_person, phone, email, address, created_at, updated_at FROM suppliers ORDER BY id ASC";
        List<Supplier> list = new ArrayList<>();
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasFilter) {
                ps.setString(1, "%" + originCountry.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn danh sách nhà cung cấp", e);
        }
    }

    public Optional<Supplier> findById(Long id) {
        String sql = "SELECT id, name, tax_code, origin_country, contact_person, phone, email, address, created_at, updated_at FROM suppliers WHERE id = ?";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn nhà cung cấp theo id=" + id, e);
        }
    }

    public Optional<Supplier> findById(Connection conn, Long id) throws SQLException {
        String sql = "SELECT id, name, tax_code, origin_country, contact_person, phone, email, address, created_at, updated_at FROM suppliers WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    public boolean existsByTaxCode(String taxCode, Long excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM suppliers WHERE tax_code = ? LIMIT 1"
                : "SELECT 1 FROM suppliers WHERE tax_code = ? AND id <> ? LIMIT 1";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, taxCode);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi kiểm tra trùng mã số thuế", e);
        }
    }

    public Supplier insert(Supplier supplier) {
        String sql = "INSERT INTO suppliers (name, tax_code, origin_country, contact_person, phone, email, address) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, supplier.getName());
            ps.setString(2, supplier.getTaxCode());
            ps.setString(3, supplier.getOriginCountry());
            ps.setString(4, supplier.getContactPerson());
            ps.setString(5, supplier.getPhone());
            ps.setString(6, supplier.getEmail());
            ps.setString(7, supplier.getAddress());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("Không lấy được ID nhà cung cấp vừa tạo");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi thêm mới nhà cung cấp", e);
        }
    }

    public Supplier update(Long id, Supplier supplier) {
        String sql = "UPDATE suppliers SET name = ?, tax_code = ?, origin_country = ?, contact_person = ?, phone = ?, email = ?, address = ? WHERE id = ?";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, supplier.getName());
            ps.setString(2, supplier.getTaxCode());
            ps.setString(3, supplier.getOriginCountry());
            ps.setString(4, supplier.getContactPerson());
            ps.setString(5, supplier.getPhone());
            ps.setString(6, supplier.getEmail());
            ps.setString(7, supplier.getAddress());
            ps.setLong(8, id);
            ps.executeUpdate();
            return findById(id).orElseThrow();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật nhà cung cấp id=" + id, e);
        }
    }

    public int deleteById(Long id) {
        String sql = "DELETE FROM suppliers WHERE id = ?";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new BusinessValidationException("Không thể xóa nhà cung cấp đang có sản phẩm hoặc phiếu nhập kho tham chiếu (ON DELETE RESTRICT)");
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi xóa nhà cung cấp id=" + id, e);
        }
    }

    private Supplier mapRow(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        return Supplier.builder()
                .id(rs.getLong("id"))
                .name(rs.getString("name"))
                .taxCode(rs.getString("tax_code"))
                .originCountry(rs.getString("origin_country"))
                .contactPerson(rs.getString("contact_person"))
                .phone(rs.getString("phone"))
                .email(rs.getString("email"))
                .address(rs.getString("address"))
                .createdAt(created != null ? created.toLocalDateTime() : null)
                .updatedAt(updated != null ? updated.toLocalDateTime() : null)
                .build();
    }
}
