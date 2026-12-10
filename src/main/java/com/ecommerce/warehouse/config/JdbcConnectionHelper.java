package com.ecommerce.warehouse.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Tiện ích quản lý java.sql.Connection từ DataSource (HikariCP)
 * phục vụ các nghiệp vụ sử dụng JDBC Transaction thủ công (setAutoCommit(false), commit, rollback).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JdbcConnectionHelper {

    private final DataSource dataSource;

    /**
     * Lấy một kết nối JDBC thông thường từ pool.
     */
    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * Mở kết nối và bắt đầu JDBC Transaction (autoCommit = false).
     */
    public Connection beginTransaction() throws SQLException {
        Connection connection = dataSource.getConnection();
        connection.setAutoCommit(false);
        return connection;
    }

    /**
     * Commit transaction an toàn.
     */
    public void commit(Connection connection) throws SQLException {
        if (connection != null) {
            connection.commit();
        }
    }

    /**
     * Rollback transaction khi xảy ra lỗi, không ném thêm ngoại lệ che lấp lỗi gốc.
     */
    public void rollbackQuietly(Connection connection) {
        if (connection != null) {
            try {
                if (!connection.getAutoCommit()) {
                    connection.rollback();
                    log.warn("JDBC Transaction đã được rollback thành công.");
                }
            } catch (SQLException ex) {
                log.error("Lỗi khi rollback JDBC connection: {}", ex.getMessage(), ex);
            }
        }
    }

    /**
     * Khôi phục autoCommit = true trước khi trả connection về HikariCP pool và đóng connection.
     */
    public void closeQuietly(Connection connection) {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    if (!connection.getAutoCommit()) {
                        connection.setAutoCommit(true);
                    }
                    connection.close();
                }
            } catch (SQLException ex) {
                log.error("Lỗi khi đóng JDBC connection: {}", ex.getMessage(), ex);
            }
        }
    }
}
