package com.ecommerce.warehouse.repository;

import com.ecommerce.warehouse.config.JdbcConnectionHelper;
import com.ecommerce.warehouse.entity.Category;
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
public class CategoryRepository {

    private final JdbcConnectionHelper connectionHelper;

    public List<Category> findAll() {
        String sql = "SELECT id, name, description, created_at, updated_at FROM categories ORDER BY id ASC";
        List<Category> list = new ArrayList<>();
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn danh sách danh mục", e);
        }
    }

    public Optional<Category> findById(Long id) {
        String sql = "SELECT id, name, description, created_at, updated_at FROM categories WHERE id = ?";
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
            throw new RuntimeException("Lỗi truy vấn danh mục theo id=" + id, e);
        }
    }

    public boolean existsByName(String name, Long excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM categories WHERE LOWER(name) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM categories WHERE LOWER(name) = LOWER(?) AND id <> ? LIMIT 1";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi kiểm tra trùng tên danh mục", e);
        }
    }

    public Category insert(Category category) {
        String sql = "INSERT INTO categories (name, description) VALUES (?, ?)";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, category.getName());
            ps.setString(2, category.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("Không lấy được ID danh mục vừa tạo");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi thêm mới danh mục", e);
        }
    }

    public Category update(Long id, Category category) {
        String sql = "UPDATE categories SET name = ?, description = ? WHERE id = ?";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.getName());
            ps.setString(2, category.getDescription());
            ps.setLong(3, id);
            ps.executeUpdate();
            return findById(id).orElseThrow();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật danh mục id=" + id, e);
        }
    }

    public int deleteById(Long id) {
        String sql = "DELETE FROM categories WHERE id = ?";
        try (Connection conn = connectionHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new BusinessValidationException("Không thể xóa danh mục đang có sản phẩm tham chiếu (ON DELETE RESTRICT)");
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi xóa danh mục id=" + id, e);
        }
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        return Category.builder()
                .id(rs.getLong("id"))
                .name(rs.getString("name"))
                .description(rs.getString("description"))
                .createdAt(created != null ? created.toLocalDateTime() : null)
                .updatedAt(updated != null ? updated.toLocalDateTime() : null)
                .build();
    }
}
