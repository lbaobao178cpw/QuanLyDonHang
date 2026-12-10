-- ============================================================================
-- ĐỀ TÀI 02: HỆ THỐNG REST API QUẢN LÝ ĐƠN HÀNG & KHO HÀNG E-COMMERCE
-- (Mở rộng Quản lý nguồn gốc, Hóa đơn nhập & Xuất kho đa lý do)
-- Học phần: Chuyên đề Java (073129)
-- File: database_init.sql (DDL + DML)
-- Tương thích: MySQL 8.0+ / MariaDB 10.4+
-- ============================================================================

DROP DATABASE IF EXISTS quan_ly_don_hang_kho;
CREATE DATABASE quan_ly_don_hang_kho
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE quan_ly_don_hang_kho;

-- ============================================================================
-- PHẦN 1: DDL - KHỞI TẠO 9 BẢNG & RÀNG BUỘC TOÀN VẸN
-- ============================================================================

-- 1. Bảng Danh mục sản phẩm (categories)
CREATE TABLE categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_categories_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bảng Nhà cung cấp & Nguồn gốc (suppliers)
CREATE TABLE suppliers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    tax_code VARCHAR(50) NOT NULL,
    origin_country VARCHAR(100) NOT NULL,
    contact_person VARCHAR(100) NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(120) NULL,
    address VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_suppliers_tax_code UNIQUE (tax_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Bảng Sản phẩm (products)
CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(50) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    category_id BIGINT NOT NULL,
    primary_supplier_id BIGINT NULL,
    unit VARCHAR(30) NOT NULL DEFAULT 'Cái',
    price DECIMAL(15, 2) NOT NULL,
    stock_quantity INT NOT NULL DEFAULT 0,
    min_stock_threshold INT NOT NULL DEFAULT 10,
    origin_country VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_products_sku UNIQUE (sku),
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT chk_products_stock CHECK (stock_quantity >= 0),
    CONSTRAINT chk_products_threshold CHECK (min_stock_threshold >= 0),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id)
        REFERENCES categories (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_products_supplier FOREIGN KEY (primary_supplier_id)
        REFERENCES suppliers (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Bảng Hóa đơn nhập kho (import_receipts)
CREATE TABLE import_receipts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    receipt_code VARCHAR(50) NOT NULL,
    supplier_id BIGINT NOT NULL,
    import_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    note TEXT NULL,
    created_by VARCHAR(100) NULL DEFAULT 'SYSTEM',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_import_receipts_code UNIQUE (receipt_code),
    CONSTRAINT chk_import_receipts_total CHECK (total_amount >= 0),
    CONSTRAINT fk_import_receipts_supplier FOREIGN KEY (supplier_id)
        REFERENCES suppliers (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Bảng Chi tiết hóa đơn nhập kho (import_details)
CREATE TABLE import_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    import_receipt_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    import_price DECIMAL(15, 2) NOT NULL,
    batch_number VARCHAR(60) NOT NULL,
    expiry_date DATE NULL,
    subtotal DECIMAL(15, 2) NOT NULL,
    CONSTRAINT chk_import_details_quantity CHECK (quantity > 0),
    CONSTRAINT chk_import_details_price CHECK (import_price >= 0),
    CONSTRAINT chk_import_details_subtotal CHECK (subtotal >= 0),
    CONSTRAINT fk_import_details_receipt FOREIGN KEY (import_receipt_id)
        REFERENCES import_receipts (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_import_details_product FOREIGN KEY (product_id)
        REFERENCES products (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Bảng Đơn hàng E-Commerce (orders)
CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_code VARCHAR(50) NOT NULL,
    customer_name VARCHAR(150) NOT NULL,
    customer_phone VARCHAR(20) NOT NULL,
    customer_email VARCHAR(120) NULL,
    shipping_address VARCHAR(255) NOT NULL,
    status ENUM('PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    total_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    note TEXT NULL,
    order_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_orders_code UNIQUE (order_code),
    CONSTRAINT chk_orders_total CHECK (total_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Bảng Chi tiết đơn hàng (order_items)
CREATE TABLE order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(15, 2) NOT NULL,
    subtotal DECIMAL(15, 2) NOT NULL,
    CONSTRAINT chk_order_items_quantity CHECK (quantity > 0),
    CONSTRAINT chk_order_items_price CHECK (unit_price >= 0),
    CONSTRAINT chk_order_items_subtotal CHECK (subtotal >= 0),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id)
        REFERENCES orders (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id)
        REFERENCES products (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Bảng Phiếu xuất kho đa lý do (export_receipts)
-- Quan hệ 1 - 0..1 với orders thông qua cột order_id UNIQUE (NULL nếu xuất kho không theo đơn hàng)
CREATE TABLE export_receipts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    export_code VARCHAR(50) NOT NULL,
    reason ENUM('ORDER_SALE', 'DAMAGED', 'EXPIRED', 'RETURN_TO_SUPPLIER', 'INTERNAL_USE', 'OTHER') NOT NULL,
    order_id BIGINT NULL,
    export_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    note TEXT NULL,
    created_by VARCHAR(100) NULL DEFAULT 'SYSTEM',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_export_receipts_code UNIQUE (export_code),
    CONSTRAINT uq_export_receipts_order_id UNIQUE (order_id),
    CONSTRAINT chk_export_receipts_total CHECK (total_amount >= 0),
    CONSTRAINT fk_export_receipts_order FOREIGN KEY (order_id)
        REFERENCES orders (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Bảng Chi tiết phiếu xuất kho (export_details)
CREATE TABLE export_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    export_receipt_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    export_price DECIMAL(15, 2) NOT NULL,
    batch_number VARCHAR(60) NULL,
    subtotal DECIMAL(15, 2) NOT NULL,
    CONSTRAINT chk_export_details_quantity CHECK (quantity > 0),
    CONSTRAINT chk_export_details_price CHECK (export_price >= 0),
    CONSTRAINT chk_export_details_subtotal CHECK (subtotal >= 0),
    CONSTRAINT fk_export_details_receipt FOREIGN KEY (export_receipt_id)
        REFERENCES export_receipts (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_export_details_product FOREIGN KEY (product_id)
        REFERENCES products (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Indexes hỗ trợ tìm kiếm và truy xuất nguồn gốc nhanh
CREATE INDEX idx_products_name ON products (name);
CREATE INDEX idx_products_category ON products (category_id);
CREATE INDEX idx_import_receipts_date ON import_receipts (import_date);
CREATE INDEX idx_import_details_batch ON import_details (batch_number);
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_export_receipts_reason ON export_receipts (reason);

-- ============================================================================
-- PHẦN 2: DML - DỮ LIỆU MẪU (4 DANH MỤC, 3 NHÀ CUNG CẤP, 10 SẢN PHẨM, 2 PHIẾU NHẬP)
-- ============================================================================

-- 1. 4 Danh mục sản phẩm
INSERT INTO categories (id, name, description) VALUES
(1, 'Thiết bị điện tử & Phụ kiện', 'Tai nghe, chuột, bàn phím, sạc dự phòng và phụ kiện công nghệ'),
(2, 'Gia dụng thông minh', 'Thiết bị gia dụng tiện ích cho gia đình và văn phòng'),
(3, 'Thực phẩm chức năng & Đồ uống', 'Sản phẩm chăm sóc sức khỏe, trà và thực phẩm đóng gói có hạn sử dụng'),
(4, 'Mỹ phẩm & Chăm sóc cá nhân', 'Sản phẩm dưỡng da, chống nắng và chăm sóc cá nhân nhập khẩu');

-- 2. 3 Nhà cung cấp từ 3 quốc gia xuất xứ khác nhau
INSERT INTO suppliers (id, name, tax_code, origin_country, contact_person, phone, email, address) VALUES
(1, 'Công ty TNHH Tokyo Tech Distribution', '0108912345', 'Nhật Bản', 'Nguyễn Minh Tuấn', '0901234567', 'tuan.nguyen@tokyotech.jp', 'Khu công nghiệp Thăng Long, Đông Anh, Hà Nội'),
(2, 'Berlin Home & Care GmbH Vietnam', '0314567890', 'Đức', 'Trần Thu Hà', '0912345678', 'ha.tran@berlinhome.de', 'Quận 7, TP. Hồ Chí Minh'),
(3, 'Seoul Beauty & Health Co., Ltd', '0409876543', 'Hàn Quốc', 'Lê Hoàng Nam', '0987654321', 'nam.le@seoulbh.kr', 'Quận Hải Châu, TP. Đà Nẵng');

-- 3. 10 Sản phẩm (stock_quantity khớp với tổng lượng nhập ở 2 phiếu nhập mẫu bên dưới,
-- trong đó có sản phẩm cố tình để tồn kho thấp dưới ngưỡng min_stock_threshold để test lọc sắp hết hàng)
INSERT INTO products (id, sku, name, description, category_id, primary_supplier_id, unit, price, stock_quantity, min_stock_threshold, origin_country) VALUES
(1, 'ELEC-SONY-001', 'Tai nghe Bluetooth Sony WH-CH520', 'Tai nghe không dây chống ồn thụ động, pin 50 giờ', 1, 1, 'Cái', 1290000.00, 30, 10, 'Nhật Bản'),
(2, 'ELEC-LOGI-002', 'Chuột không dây Logitech MX Master 3S', 'Chuột công thái học độ phân giải 8000 DPI', 1, 1, 'Cái', 2490000.00, 15, 5, 'Nhật Bản'),
(3, 'ELEC-ANK-003', 'Pin sạc dự phòng Anker PowerCore 20000mAh', 'Sạc nhanh PD 22.5W hai cổng USB-C', 1, 1, 'Cái', 950000.00, 4, 10, 'Nhật Bản'),
(4, 'HOME-BOSCH-004', 'Máy xay sinh tố cầm tay Bosch MSM66110', 'Công suất 600W, lưỡi dao thép không gỉ Đức', 2, 2, 'Bộ', 1650000.00, 20, 8, 'Đức'),
(5, 'HOME-BRAUN-005', 'Bàn ủi hơi nước Braun TexStyle 3', 'Mặt đế Eloxal chống trầy xước, 2400W', 2, 2, 'Cái', 1390000.00, 3, 5, 'Đức'),
(6, 'HOME-PHIL-006', 'Nồi chiên không dầu Philips HD9252', 'Dung tích 4.1L công nghệ Rapid Air', 2, 2, 'Cái', 2790000.00, 12, 5, 'Đức'),
(7, 'FOOD-DHC-007', 'Viên uống Vitamin C DHC 60 ngày', 'Bổ sung Vitamin C và B2 tăng đề kháng', 3, 1, 'Gói', 185000.00, 50, 15, 'Nhật Bản'),
(8, 'FOOD-KGC-008', 'Nước hồng sâm Cheong Kwan Jang hộp 30 gói', 'Chiết xuất hồng sâm 6 năm tuổi Hàn Quốc', 3, 3, 'Hộp', 1450000.00, 25, 10, 'Hàn Quốc'),
(9, 'COSM-LANE-009', 'Mặt nạ ngủ dưỡng ẩm Laneige Water Sleeping Mask', 'Dung tích 70ml cấp ẩm sâu ban đêm', 4, 3, 'Hũ', 620000.00, 40, 12, 'Hàn Quốc'),
(10, 'COSM-INNI-010', 'Kem chống nắng Innisfree Tone Up No Sebum SPF50+', 'Kiềm dầu nâng tông tự nhiên 50ml', 4, 3, 'Tuýp', 320000.00, 6, 10, 'Hàn Quốc');

-- 4. 2 Phiếu nhập kho mẫu (import_receipts) và chi tiết lô hàng (import_details)
INSERT INTO import_receipts (id, receipt_code, supplier_id, import_date, total_amount, note, created_by) VALUES
(1, 'PN-20261201-001', 1, '2026-12-01 09:30:00', 59550000.00, 'Nhập lô thiết bị điện tử và thực phẩm chức năng tháng 12 từ Tokyo Tech', 'admin'),
(2, 'PN-20261205-002', 3, '2026-12-05 14:15:00', 46110000.00, 'Nhập lô mỹ phẩm và hồng sâm Hàn Quốc tháng 12 từ Seoul Beauty', 'admin');

-- Chi tiết phiếu nhập 1 (Nhà cung cấp 1 - Nhật Bản)
INSERT INTO import_details (import_receipt_id, product_id, quantity, import_price, batch_number, expiry_date, subtotal) VALUES
(1, 1, 30, 900000.00, 'LOT-JP-261201-A', NULL, 27000000.00),
(1, 2, 15, 1750000.00, 'LOT-JP-261201-B', NULL, 26250000.00),
(1, 3, 4, 650000.00, 'LOT-JP-261201-C', NULL, 2600000.00),
(1, 7, 50, 74000.00, 'LOT-DHC-261201', '2028-11-30', 3700000.00);

-- Chi tiết phiếu nhập 2 (Nhà cung cấp 3 - Hàn Quốc)
INSERT INTO import_details (import_receipt_id, product_id, quantity, import_price, batch_number, expiry_date, subtotal) VALUES
(2, 8, 25, 1100000.00, 'LOT-KR-261205-A', '2028-06-30', 27500000.00),
(2, 9, 40, 430000.00, 'LOT-KR-261205-B', '2028-03-15', 17200000.00),
(2, 10, 6, 235000.00, 'LOT-KR-261205-C', '2027-12-31', 1410000.00);
