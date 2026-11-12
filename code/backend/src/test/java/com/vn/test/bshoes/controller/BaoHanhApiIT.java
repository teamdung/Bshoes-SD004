package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UC-AD-24 — màn Bảo hành trên phieu_tra_hang (loai_phieu = 1), qua HTTP + ApiAuthFilter.
 *   ./mvnw test -Dtest=BaoHanhApiIT -Dbshoes.it=true
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_UCDT_Test};encrypt=true;trustServerCertificate=true",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class BaoHanhApiIT {

    @Autowired WebApplicationContext context;
    @Autowired ApiAuthFilter apiAuthFilter;
    @Autowired SessionRegistry sessions;
    @Autowired JdbcTemplate jdbc;
    String hd4;

    MockMvc mvc;
    String token;

    @BeforeEach
    void setUp() {
        // Mã hóa đơn sinh theo ngày giờ tạo (MaHoaDon) — hóa đơn mẫu "HD004" là id 4
        hd4 = jdbc.queryForObject("SELECT ma_hoa_don FROM hoa_don WHERE id_hoa_don = 4", String.class);
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(apiAuthFilter).build();
        token = sessions.create(5, "NV005", "Hà", "BH", "bao-hanh");
    }

    @Test
    @DisplayName("danh sách chỉ gồm phiếu Bảo hành (BH001 có, PT001 không); thiếu quyền → 401/403")
    void danhSach() throws Exception {
        mvc.perform(get("/api/bao-hanh")).andExpect(status().isUnauthorized());
        String khongQuyen = sessions.create(3, "NV003", "Mai", "NV", "hoa-don");
        mvc.perform(get("/api/bao-hanh").header("X-Auth-Token", khongQuyen)).andExpect(status().isForbidden());
        mvc.perform(get("/api/bao-hanh").header("X-Auth-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].ma", hasItem("BH001")))
                .andExpect(jsonPath("$[*].ma", not(hasItem("PT001"))))
                .andExpect(jsonPath("$[*].loaiPhieu", everyItem(is(1))));
    }

    @Test
    @DisplayName("tiếp nhận tại quầy: luôn tạo phiếu Bảo hành, người tạo là mã NV trong phiên")
    void tiepNhan() throws Exception {
        mvc.perform(get("/api/bao-hanh/hoa-don").param("ma", hd4).param("sdt", "0911000004").header("X-Auth-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duocYeuCau").value(true));
        // client gửi loaiPhieu = 0 nhưng màn Bảo hành phải ép thành 1
        String body = """
                {"maHoaDon":"%s","soDienThoai":"0911000004","loaiPhieu":0,
                 "dong":[{"idHoaDonChiTiet":7,"soLuong":1,"lyDo":"Bong keo"}]}""".formatted(hd4);
        String ma = com.jayway.jsonpath.JsonPath.read(
                mvc.perform(post("/api/bao-hanh").header("X-Auth-Token", token)
                                .contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.loaiPhieuText").value("Bảo hành"))
                        .andReturn().getResponse().getContentAsString(), "$.ma");
        assertThat(ma).startsWith("BH");
        assertThat(jdbc.queryForObject("SELECT nguoi_tao FROM phieu_tra_hang WHERE ma_phieu_tra = ?", String.class, ma))
                .isEqualTo("NV005");
    }
}
