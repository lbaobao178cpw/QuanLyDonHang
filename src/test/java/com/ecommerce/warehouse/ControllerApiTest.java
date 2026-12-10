package com.ecommerce.warehouse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ControllerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldListCategoriesSuppliersAndLowStockProducts() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(4)));

        mockMvc.perform(get("/api/suppliers").param("originCountry", "Nhật"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].originCountry").value("Nhật Bản"));

        mockMvc.perform(get("/api/products").param("lowStockOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(3))));
    }

    @Test
    void shouldTraceProductOriginByIdAndSku() throws Exception {
        mockMvc.perform(get("/api/products/1/origin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sku").value("ELEC-SONY-001"))
                .andExpect(jsonPath("$.data.batches", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.batches[0].originCountry").value("Nhật Bản"));

        mockMvc.perform(get("/api/products/sku/FOOD-KGC-008/origin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batches[0].originCountry").value("Hàn Quốc"));
    }

    @Test
    void shouldReturn404AndRollbackOnInvalidImportHttpRequest() throws Exception {
        String invalidImportJson = """
                {
                  "supplierId": 1,
                  "note": "HTTP rollback test",
                  "items": [
                    { "productId": 1, "quantity": 5, "importPrice": 900000, "batchNumber": "LOT-HTTP-1" },
                    { "productId": 2, "quantity": 5, "importPrice": 1700000, "batchNumber": "LOT-HTTP-2" },
                    { "productId": 999999, "quantity": 5, "importPrice": 100000, "batchNumber": "LOT-HTTP-ERR" }
                  ]
                }
                """;

        mockMvc.perform(post("/api/imports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidImportJson))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));

        // Kiểm tra tồn kho sản phẩm 1 không đổi (vẫn là 30)
        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockQuantity").value(30));
    }

    @Test
    void shouldReturnSwaggerDocs() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/imports']").exists())
                .andExpect(jsonPath("$.paths['/api/products/{id}/origin']").exists());
    }
}
