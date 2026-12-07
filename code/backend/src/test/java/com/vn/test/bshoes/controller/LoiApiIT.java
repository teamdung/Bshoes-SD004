package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Lỗi API trả JSON rõ ràng (báo cáo test 07/12/2026):
 *  TC-SYS-06-01 — GET "/{id}" sai id → 404 {error, message} (trước đây 200 rỗng);
 *  TC-TT-01-02 — xóa thuộc tính đang được biến thể dùng → 400 báo rõ đang được dùng (trước đây 500), dữ liệu giữ nguyên.
 * Chạy: ./mvnw test -Dtest=LoiApiIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class LoiApiIT {

    @Autowired WebApplicationContext context;
    @Autowired ApiAuthFilter apiAuthFilter;
    @Autowired SessionRegistry sessions;
    @Autowired JdbcTemplate jdbc;

    MockMvc mvc;
    String token;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(apiAuthFilter).build();
        token = sessions.create(1, "NV001", "Admin", "ADMIN", "san-pham,nhan-vien,khach-hang,hoa-don");
    }

    @Test
    @DisplayName("TC-SYS-06-01: GET sai id → 404 JSON có message, không stacktrace; id đúng vẫn 200")
    void saiId() throws Exception {
        for (String url : List.of("/api/san-pham-ql/999999", "/api/nhan-vien/999999", "/api/khach-hang/999999",
                "/api/mau-sac/999999", "/api/hoa-don/999999")) {
            mvc.perform(get(url).header("X-Auth-Token", token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value(true))
                    .andExpect(jsonPath("$.message").value(containsString("Không tìm thấy")))
                    .andExpect(jsonPath("$.message").value(not(containsString("Exception"))));
        }
        mvc.perform(get("/api/san-pham/999999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString("không tồn tại")));
        int sp = jdbc.queryForObject("SELECT TOP 1 id_san_pham FROM san_pham ORDER BY id_san_pham", Integer.class);
        mvc.perform(get("/api/san-pham-ql/" + sp).header("X-Auth-Token", token)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-TT-01-02: xóa màu đang được biến thể dùng → 400 báo đang được dùng, màu giữ nguyên")
    void xoaThuocTinhDangDung() throws Exception {
        int mau = jdbc.queryForObject("SELECT TOP 1 id_mau_sac FROM san_pham_chi_tiet WHERE id_mau_sac IS NOT NULL", Integer.class);
        mvc.perform(delete("/api/mau-sac/" + mau).header("X-Auth-Token", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("đang được dùng")));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mau_sac WHERE id_mau_sac = ?", Integer.class, mau)).isEqualTo(1);
    }
}
