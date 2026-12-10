package com.ecommerce.warehouse.repository;

import com.ecommerce.warehouse.config.JdbcConnectionHelper;
import com.ecommerce.warehouse.dto.ProductResponseDTO;
import com.ecommerce.warehouse.entity.Product;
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
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ProductRepository {

    private final JdbcConnectionHelper connectionHelper;

    private static final String BASE_SELECT = """
            SELECT p.id, p.sku, p.name, p.description, p.category_id, c.name AS category_name,
                   p.primary_supplier_id, s.name AS primary_supplier_name, p.unit, p.price,
                   p.stock_quantity, p.min_stock_threshold, p.origin_country, p.created_at, p.updated_at
            FROM products p
            INNER JOIN categories c ON p.category_id = c.id
            LEFT JOIN suppliers s ON p.primary_supplier_id = s.id
            """;

    public List<ProductResponseDTO> search(String keyword, String sku, Long categoryId, Boolean lowStockOnly, Integer threshold) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(p.name) LIKE LOWER(?) OR LOWER(p.sku) LIKE LOWER(?)) ");
            String pattern = "%" + keyword.trim() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        if (sku != null && !sku.isBlank()) {
            sql.append(" AND LOWER(p.sku) = LOWER(?) ");
            params.add(sku.trim());
        }
        if (categoryId != null) {
            sql.append(" AND p.category_id = ? ");
            params.add(categoryId);
        }
        if (Boolean.TRUE.equals(lowStockOnly)) {
            if (threshold != null) {
                sql.append(" AND p.stock_quantity < ? ");
                params.add(threshold);
            } else {
                sql.append(" AND p.stock_quantity < p.min_stock_threshold ");
            }
        }
        sql.append(" ORDER BY p.id ASC ");

        List<ProductResponseDTO> list = new ArrayList<>();
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResponseRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tìm kiếm danh sách sản phẩm", e);
        }
    }

    public Optional<ProductResponseDTO> findById(Long id) {
        String sql = BASE_SELECT + " WHERE p.id = ?";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResponseRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn sản phẩm id=" + id, e);
        }
    }

    public Optional<ProductResponseDTO> findBySku(String sku) {
        String sql = BASE_SELECT + " WHERE LOWER(p.sku) = LOWER(?)";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sku.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResponseRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn sản phẩm sku=" + sku, e);
        }
    }

    public boolean existsBySku(String sku, Long excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM products WHERE LOWER(sku) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM products WHERE LOWER(sku) = LOWER(?) AND id <> ? LIMIT 1";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sku.trim());
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi kiểm tra trùng SKU", e);
        }
    }

    public boolean existsById(Connection conn, Long id) throws SQLException {
        String sql = "SELECT 1 FROM products WHERE id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public ProductResponseDTO insert(Product product) {
        String sql = """
                INSERT INTO products (sku, name, description, category_id, primary_supplier_id,
                                      unit, price, stock_quantity, min_stock_threshold, origin_country)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, product.getSku());
            ps.setString(2, product.getName());
            ps.setString(3, product.getDescription());
            ps.setLong(4, product.getCategoryId());
            if (product.getPrimarySupplierId() != null) {
                ps.setLong(5, product.getPrimarySupplierId());
            } else {
                ps.setNull(5, Types.BIGINT);
            }
            ps.setString(6, product.getUnit());
            ps.setBigDecimal(7, product.getPrice());
            ps.setInt(8, product.getStockQuantity());
            ps.setInt(9, product.getMinStockThreshold());
            ps.setString(10, product.getOriginCountry());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("Không lấy được ID sản phẩm vừa tạo");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi thêm mới sản phẩm", e);
        }
    }

    public ProductResponseDTO update(Long id, Product product) {
        String sql = """
                UPDATE products
                SET sku = ?, name = ?, description = ?, category_id = ?, primary_supplier_id = ?,
                    unit = ?, price = ?, min_stock_threshold = ?, origin_country = ?
                WHERE id = ?
                """;
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, product.getSku());
            ps.setString(2, product.getName());
            ps.setString(3, product.getDescription());
            ps.setLong(4, product.getCategoryId());
            if (product.getPrimarySupplierId() != null) {
                ps.setLong(5, product.getPrimarySupplierId());
            } else {
                ps.setNull(5, Types.BIGINT);
            }
            ps.setString(6, product.getUnit());
            ps.setBigDecimal(7, product.getPrice());
            ps.setInt(8, product.getMinStockThreshold());
            ps.setString(9, product.getOriginCountry());
            ps.setLong(10, id);
            ps.executeUpdate();
            return findById(id).orElseThrow();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật sản phẩm id=" + id, e);
        }
    }

    /**
     * Cộng tồn kho trong cùng JDBC Connection (dùng cho transaction nhập kho).
     * Trả về số dòng được cập nhật (0 nếu productId không tồn tại).
     */
    public int addStock(Connection conn, Long productId, int quantity) throws SQLException {
        String sql = "UPDATE products SET stock_quantity = stock_quantity + ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setLong(2, productId);
            return ps.executeUpdate();
        }
    }

    public int deleteById(Long id) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new BusinessValidationException("Không thể xóa sản phẩm đã có lịch sử nhập/xuất hoặc đơn hàng tham chiếu (ON DELETE RESTRICT)");
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi xóa sản phẩm id=" + id, e);
        }
    }

    private ProductResponseDTO mapResponseRow(ResultSet rs) throws SQLException {
        int stock = rs.getInt("stock_quantity");
        int threshold = rs.getInt("min_stock_threshold");
        long supId = rs.getLong("primary_supplier_id");
        Long primarySupplierId = rs.wasNull() ? null : supId;
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");

        return ProductResponseDTO.builder()
                .id(rs.getLong("id"))
                .sku(rs.getString("sku"))
                .name(rs.getString("name"))
                .description(rs.getString("description"))
                .categoryId(rs.getLong("category_id"))
                .categoryName(rs.getString("category_name"))
                .primarySupplierId(primarySupplierId)
                .primarySupplierName(rs.getString("primary_supplier_name"))
                .unit(rs.getString("unit"))
                .price(rs.getBigDecimal("price"))
                .stockQuantity(stock)
                .minStockThreshold(threshold)
                .lowStock(stock < threshold)
                .originCountry(rs.getString("origin_country"))
                .createdAt(created != null ? created.toLocalDateTime() : null)
                .updatedAt(updated != null ? updated.toLocalDateTime() : null)
                .build();
    }
}
