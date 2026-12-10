# Đặc Tả Cơ Sở Dữ Liệu & Sơ Đồ ERD (Tuần 1)
**Đề tài 02:** Hệ Thống REST API Quản Lý Đơn Hàng & Kho Hàng E-Commerce *(Mở rộng Quản lý nguồn gốc, Hóa đơn nhập & Xuất kho đa lý do)*  
**Học phần:** Chuyên đề Java (`073129`)  
**Hệ quản trị CSDL:** MySQL 8.0+ / MariaDB 10.4+ (`quan_ly_don_hang_kho`, `utf8mb4_unicode_ci`)

---

## 1. Quy Ước Thiết Kế & Chuẩn Hóa (3NF)
- **Đặt tên:** Toàn bộ tên bảng và tên cột sử dụng `snake_case`, tên bảng số nhiều (`categories`, `suppliers`, `products`, ...).
- **Kiểu dữ liệu chuẩn:**
  - Khóa chính / Khóa ngoại: `BIGINT AUTO_INCREMENT`.
  - Tiền tệ / đơn giá / tổng tiền: `DECIMAL(15, 2)`.
  - Trạng thái đơn hàng & lý do xuất kho: `ENUM`.
  - Dấu thời gian: `TIMESTAMP` (`CURRENT_TIMESTAMP`).
- **Tính chuẩn hóa (3NF):**
  - **1NF:** Mọi thuộc tính đều mang giá trị nguyên tử, có khóa chính rõ ràng.
  - **2NF:** Mọi thuộc tính không khóa đều phụ thuộc hoàn toàn vào toàn bộ khóa chính (bảng trung gian chi tiết sử dụng khóa chính đại diện `id` kết hợp cặp khóa ngoại).
  - **3NF:** Không có phụ thuộc bắc cầu giữa các thuộc tính không khóa (thông tin nhà cung cấp như `origin_country`, `tax_code`, `phone` được tách riêng sang bảng `suppliers`; thông tin sản phẩm không lưu trùng lặp trong `import_details`, `order_items`, `export_details`).

---

## 2. Sơ Đồ Quan Hệ Thực Thể (ERD)

> File ảnh sơ đồ ERD độ phân giải cao: [erd_diagram.png](./erd_diagram.png)

```mermaid
erDiagram
    categories ||--o{ products : "1-N (phan loai)"
    suppliers ||--o{ products : "1-N (nguon goc chinh)"
    suppliers ||--o{ import_receipts : "1-N (cung cap)"
    import_receipts ||--|{ import_details : "1-N (chua chi tiet nhap)"
    products ||--o{ import_details : "1-N (duoc nhap theo lo)"
    orders ||--|{ order_items : "1-N (gom san pham)"
    products ||--o{ order_items : "1-N (duoc dat mua)"
    orders ||--o| export_receipts : "1-0..1 (xuat kho theo don)"
    export_receipts ||--|{ export_details : "1-N (chua chi tiet xuat)"
    products ||--o{ export_details : "1-N (duoc xuat kho)"
```

---

## 3. Đặc Tả Chi Tiết 9 Bảng

### 3.1. `categories` — Danh mục sản phẩm
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh danh mục |
| `name` | `VARCHAR(100)` | `NOT NULL, UNIQUE` | Tên danh mục |
| `description` | `TEXT` | `NULL` | Mô tả danh mục |
| `created_at` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Thời điểm tạo |
| `updated_at` | `TIMESTAMP` | `NOT NULL, ON UPDATE CURRENT_TIMESTAMP` | Thời điểm cập nhật |

### 3.2. `suppliers` — Nhà cung cấp & Nguồn gốc xuất xứ
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh nhà cung cấp |
| `name` | `VARCHAR(150)` | `NOT NULL` | Tên nhà cung cấp |
| `tax_code` | `VARCHAR(50)` | `NOT NULL, UNIQUE` | Mã số thuế |
| `origin_country` | `VARCHAR(100)` | `NOT NULL` | Quốc gia xuất xứ hàng hóa |
| `contact_person` | `VARCHAR(100)` | `NULL` | Người liên hệ |
| `phone` | `VARCHAR(20)` | `NOT NULL` | Số điện thoại |
| `email` | `VARCHAR(120)` | `NULL` | Email liên hệ |
| `address` | `VARCHAR(255)` | `NULL` | Địa chỉ |
| `created_at` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Thời điểm tạo |
| `updated_at` | `TIMESTAMP` | `NOT NULL, ON UPDATE CURRENT_TIMESTAMP` | Thời điểm cập nhật |

### 3.3. `products` — Sản phẩm & Tồn kho
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh sản phẩm |
| `sku` | `VARCHAR(50)` | `NOT NULL, UNIQUE` | Mã SKU duy nhất |
| `name` | `VARCHAR(200)` | `NOT NULL` | Tên sản phẩm |
| `description` | `TEXT` | `NULL` | Mô tả chi tiết |
| `category_id` | `BIGINT` | `NOT NULL, FK -> categories(id) ON DELETE RESTRICT` | Thuộc danh mục |
| `primary_supplier_id` | `BIGINT` | `NULL, FK -> suppliers(id) ON DELETE RESTRICT` | Nhà cung cấp chính |
| `unit` | `VARCHAR(30)` | `NOT NULL, DEFAULT 'Cái'` | Đơn vị tính |
| `price` | `DECIMAL(15, 2)` | `NOT NULL, CHECK (price >= 0)` | Giá bán niêm yết |
| `stock_quantity` | `INT` | `NOT NULL, DEFAULT 0, CHECK (stock_quantity >= 0)` | Số lượng tồn kho hiện tại |
| `min_stock_threshold` | `INT` | `NOT NULL, DEFAULT 10, CHECK (min_stock_threshold >= 0)` | Ngưỡng cảnh báo sắp hết hàng |
| `origin_country` | `VARCHAR(100)` | `NULL` | Quốc gia xuất xứ |
| `created_at` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Thời điểm tạo |
| `updated_at` | `TIMESTAMP` | `NOT NULL, ON UPDATE CURRENT_TIMESTAMP` | Thời điểm cập nhật |

### 3.4. `import_receipts` — Hóa đơn nhập kho
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh phiếu nhập |
| `receipt_code` | `VARCHAR(50)` | `NOT NULL, UNIQUE` | Mã phiếu nhập duy nhất (`PN-...`) |
| `supplier_id` | `BIGINT` | `NOT NULL, FK -> suppliers(id) ON DELETE RESTRICT` | Nhà cung cấp giao hàng |
| `import_date` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Ngày giờ nhập kho |
| `total_amount` | `DECIMAL(15, 2)` | `NOT NULL, DEFAULT 0.00, CHECK (total_amount >= 0)` | Tổng giá trị hóa đơn nhập |
| `note` | `TEXT` | `NULL` | Ghi chú nhập kho |
| `created_by` | `VARCHAR(100)` | `NULL, DEFAULT 'SYSTEM'` | Người lập phiếu |
| `created_at` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Thời điểm tạo |

### 3.5. `import_details` — Chi tiết lô hàng nhập kho
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh dòng chi tiết |
| `import_receipt_id` | `BIGINT` | `NOT NULL, FK -> import_receipts(id) ON DELETE RESTRICT` | Thuộc hóa đơn nhập |
| `product_id` | `BIGINT` | `NOT NULL, FK -> products(id) ON DELETE RESTRICT` | Sản phẩm được nhập |
| `quantity` | `INT` | `NOT NULL, CHECK (quantity > 0)` | Số lượng nhập |
| `import_price` | `DECIMAL(15, 2)` | `NOT NULL, CHECK (import_price >= 0)` | Đơn giá nhập |
| `batch_number` | `VARCHAR(60)` | `NOT NULL` | Số lô sản xuất phục vụ truy xuất nguồn gốc |
| `expiry_date` | `DATE` | `NULL` | Hạn sử dụng của lô hàng |
| `subtotal` | `DECIMAL(15, 2)` | `NOT NULL, CHECK (subtotal >= 0)` | Thành tiền dòng (`quantity * import_price`) |

### 3.6. `orders` — Đơn hàng E-Commerce
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh đơn hàng |
| `order_code` | `VARCHAR(50)` | `NOT NULL, UNIQUE` | Mã đơn hàng duy nhất |
| `customer_name` | `VARCHAR(150)` | `NOT NULL` | Tên khách hàng |
| `customer_phone` | `VARCHAR(20)` | `NOT NULL` | Số điện thoại khách hàng |
| `customer_email` | `VARCHAR(120)` | `NULL` | Email khách hàng |
| `shipping_address` | `VARCHAR(255)` | `NOT NULL` | Địa chỉ giao hàng |
| `status` | `ENUM` | `NOT NULL, DEFAULT 'PENDING'` | `PENDING`, `CONFIRMED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED` |
| `total_amount` | `DECIMAL(15, 2)` | `NOT NULL, DEFAULT 0.00, CHECK (total_amount >= 0)` | Tổng tiền đơn hàng |
| `note` | `TEXT` | `NULL` | Ghi chú đơn hàng |
| `order_date` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Ngày đặt hàng |
| `updated_at` | `TIMESTAMP` | `NOT NULL, ON UPDATE CURRENT_TIMESTAMP` | Thời điểm cập nhật |

### 3.7. `order_items` — Chi tiết đơn hàng
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh dòng đơn hàng |
| `order_id` | `BIGINT` | `NOT NULL, FK -> orders(id) ON DELETE RESTRICT` | Thuộc đơn hàng |
| `product_id` | `BIGINT` | `NOT NULL, FK -> products(id) ON DELETE RESTRICT` | Sản phẩm được đặt |
| `quantity` | `INT` | `NOT NULL, CHECK (quantity > 0)` | Số lượng đặt |
| `unit_price` | `DECIMAL(15, 2)` | `NOT NULL, CHECK (unit_price >= 0)` | Đơn giá tại thời điểm đặt |
| `subtotal` | `DECIMAL(15, 2)` | `NOT NULL, CHECK (subtotal >= 0)` | Thành tiền (`quantity * unit_price`) |

### 3.8. `export_receipts` — Phiếu xuất kho đa lý do
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh phiếu xuất |
| `export_code` | `VARCHAR(50)` | `NOT NULL, UNIQUE` | Mã phiếu xuất duy nhất (`PX-...`) |
| `reason` | `ENUM` | `NOT NULL` | `ORDER_SALE`, `DAMAGED`, `EXPIRED`, `RETURN_TO_SUPPLIER`, `INTERNAL_USE`, `OTHER` |
| `order_id` | `BIGINT` | `NULL, UNIQUE, FK -> orders(id) ON DELETE RESTRICT` | Tham chiếu đơn hàng (`1 - 0..1`) |
| `export_date` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Thời điểm xuất kho |
| `total_amount` | `DECIMAL(15, 2)` | `NOT NULL, DEFAULT 0.00, CHECK (total_amount >= 0)` | Tổng giá trị xuất kho |
| `note` | `TEXT` | `NULL` | Ghi chú lý do xuất |
| `created_by` | `VARCHAR(100)` | `NULL, DEFAULT 'SYSTEM'` | Người lập phiếu |
| `created_at` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Thời điểm tạo |

### 3.9. `export_details` — Chi tiết phiếu xuất kho
| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh dòng xuất |
| `export_receipt_id` | `BIGINT` | `NOT NULL, FK -> export_receipts(id) ON DELETE RESTRICT` | Thuộc phiếu xuất |
| `product_id` | `BIGINT` | `NOT NULL, FK -> products(id) ON DELETE RESTRICT` | Sản phẩm xuất kho |
| `quantity` | `INT` | `NOT NULL, CHECK (quantity > 0)` | Số lượng xuất |
| `export_price` | `DECIMAL(15, 2)` | `NOT NULL, CHECK (export_price >= 0)` | Đơn giá xuất |
| `batch_number` | `VARCHAR(60)` | `NULL` | Số lô xuất (nếu truy xuất theo lô) |
| `subtotal` | `DECIMAL(15, 2)` | `NOT NULL, CHECK (subtotal >= 0)` | Thành tiền (`quantity * export_price`) |
