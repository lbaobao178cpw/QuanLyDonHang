# Hệ Thống REST API Quản Lý Đơn Hàng & Kho Hàng E-Commerce
**Đề tài 02** — *(Mở rộng Quản lý nguồn gốc, Hóa đơn nhập & Xuất kho đa lý do)*  
**Học phần:** Chuyên đề Java (`073129`)

---

## 1. Cấu Trúc Thư Mục Dự Án

```text
QuanLyDonHang/
├── Database/
│   └── database_init.sql             # Script DDL (9 bảng) + DML (dữ liệu mẫu)
├── Documentation/
│   ├── database_specification.md     # Tài liệu đặc tả 9 bảng & chuẩn 3NF
│   └── erd_diagram.png               # Sơ đồ ERD độ phân giải cao
├── src/main/java/com/ecommerce/warehouse/
│   ├── config/                       # JdbcConnectionHelper (DataSource & Transaction), OpenAPI
│   ├── controller/                   # CategoryController, SupplierController, ProductController, ImportController
│   ├── dto/                          # Request/Response DTOs & Bean Validation
│   ├── entity/                       # 9 Entity classes + Enums (OrderStatus, ExportReason)
│   ├── exception/                    # GlobalExceptionHandler & custom exceptions
│   ├── repository/                   # JDBC PreparedStatement & ResultSet repositories
│   └── service/                      # Nghiệp vụ CRUD, Truy xuất nguồn gốc & JDBC Transaction
└── src/test/java/com/ecommerce/warehouse/
    └── ImportTransactionIntegrationTest.java
```

---

## 2. Hướng Dẫn Cài Đặt & Chạy Dự Án

### Bước 1: Khởi tạo Cơ sở dữ liệu MySQL / MariaDB
1. Khởi động MySQL / MariaDB (cổng `3306`).
2. Chạy toàn bộ script [Database/database_init.sql](Database/database_init.sql) trên MySQL Workbench, DBeaver hoặc CLI:
   ```sql
   SOURCE Database/database_init.sql;
   ```

### Bước 2: Cấu hình kết nối
Mặc định `src/main/resources/application.properties` kết nối tới:
- URL: `jdbc:mysql://localhost:3306/quan_ly_don_hang_kho`
- Username: `root` (có thể ghi đè qua biến môi trường `DB_USERNAME`)
- Password: `@123456` (có thể ghi đè qua biến môi trường `DB_PASSWORD`)

### Bước 3: Chạy ứng dụng Spring Boot
```bash
# Windows
.\mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```
- Ứng dụng chạy tại: `http://localhost:8080`
- Swagger UI (OpenAPI): `http://localhost:8080/swagger-ui.html`

### Bước 4: Chạy kiểm thử tích hợp (bao gồm test Rollback Transaction)
```bash
.\mvnw.cmd test
```

---

## 3. Danh Sách API Đã Triển Khai (Tuần 1 & Tuần 2)

| Nhóm | Method | Endpoint | Chức năng |
| :--- | :--- | :--- | :--- |
| **Categories** | `GET` | `/api/categories` | Lấy danh sách danh mục |
| | `GET` | `/api/categories/{id}` | Xem chi tiết danh mục |
| | `POST` | `/api/categories` | Tạo danh mục mới |
| | `PUT` | `/api/categories/{id}` | Cập nhật danh mục |
| | `DELETE` | `/api/categories/{id}` | Xóa danh mục (`ON DELETE RESTRICT`) |
| **Suppliers** | `GET` | `/api/suppliers?originCountry=` | Danh sách nhà cung cấp (lọc theo xuất xứ) |
| | `GET` | `/api/suppliers/{id}` | Xem chi tiết nhà cung cấp |
| | `POST` | `/api/suppliers` | Thêm nhà cung cấp (kiểm tra trùng `taxCode`) |
| | `PUT` | `/api/suppliers/{id}` | Cập nhật nhà cung cấp |
| | `DELETE` | `/api/suppliers/{id}` | Xóa nhà cung cấp (`ON DELETE RESTRICT`) |
| **Products** | `GET` | `/api/products?keyword=&sku=&categoryId=&lowStockOnly=true&threshold=` | Tìm kiếm sản phẩm & lọc sắp hết hàng |
| | `GET` | `/api/products/{id}` | Chi tiết sản phẩm theo ID |
| | `GET` | `/api/products/sku/{sku}` | Chi tiết sản phẩm theo SKU |
| | `GET` | `/api/products/{id}/origin` | **Truy xuất nguồn gốc** các lô nhập theo ID |
| | `GET` | `/api/products/sku/{sku}/origin` | **Truy xuất nguồn gốc** các lô nhập theo SKU |
| | `POST` | `/api/products` | Thêm sản phẩm mới (kiểm tra trùng `sku`) |
| | `PUT` | `/api/products/{id}` | Cập nhật sản phẩm |
| | `DELETE` | `/api/products/{id}` | Xóa sản phẩm |
| **Imports** | `POST` | `/api/imports` | Tạo hóa đơn nhập kho (**JDBC Transaction**) |
| | `GET` | `/api/imports?supplierId=&fromDate=&toDate=` | Lịch sử hóa đơn nhập kho |
| | `GET` | `/api/imports/{id}` | Chi tiết hóa đơn nhập kho |
