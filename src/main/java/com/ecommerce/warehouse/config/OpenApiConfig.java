package com.ecommerce.warehouse.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI warehouseOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("E-Commerce Order & Warehouse Management REST API")
                        .description("Đề tài 02 - Hệ thống Quản lý Đơn hàng & Kho hàng E-Commerce (Mở rộng Nguồn gốc, Hóa đơn nhập & Xuất kho đa lý do)")
                        .version("1.0.0")
                        .contact(new Contact().name("Nhóm Chuyên đề Java 073129")));
    }
}
