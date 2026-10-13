package com.vn.test.bshoes.controller;

import com.jayway.jsonpath.JsonPath;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Gọi API đổi trả qua HTTP thật (controller + ApiAuthFilter) trên SQL Server, CSDL tạo từ
 * code/sqlBshoes.sql. Phiên nhân viên được tạo thẳng trong SessionRegistry vì đăng nhập
 * trên CSDL mới còn chờ issue phân quyền (UC-AD-17).
 *   ./mvnw test -Dtest=TraHangApiIT -Dbshoes.it=true
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_UCDT_Test};encrypt=true;trustServerCertificate=true",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class TraHangApiIT {

    @Autowired WebApplicationContext context;
    @Autowired ApiAuthFilter apiAuthFilter;
    @Autowired SessionRegistry sessions;

    MockMvc mvc;
    String tokenTraHang;
    String tokenKhongQuyen;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(apiAuthFilter).build();
        tokenTraHang = sessions.create(5, "NV005", "Hà", "NV", "tra-hang");
        tokenKhongQuyen = sessions.create(3, "NV003", "Mai", "NV", "hoa-don");
    }

    private String taoPhieu() throws Exception {
        String body = """
                {"maHoaDon":"HD004","soDienThoai":"0911000004","loaiPhieu":1,
                 "dong":[{"idHoaDonChiTiet":7,"soLuong":1,"lyDo":"Bong keo"}]}""";
        String res = mvc.perform(post("/api/tra-hang/khach/phieu").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value(0))
                .andReturn().getResponse().getContentAsString();
        return String.valueOf((Integer) JsonPath.read(res, "$.id"));
    }

    @Test
    @DisplayName("API quản trị: không token → 401, sai quyền → 403")
    void phanQuyen() throws Exception {
        mvc.perform(get("/api/tra-hang")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/tra-hang").header("X-Auth-Token", tokenKhongQuyen)).andExpect(status().isForbidden());
        mvc.perform(get("/api/tra-hang").header("X-Auth-Token", tokenTraHang)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("UC-DT-04: PUT /kiem-tra ghi NV từ phiên, chuyển Chờ duyệt; kiểm tra lần hai bị 400")
    void kiemTra() throws Exception {
        String id = taoPhieu();
        mvc.perform(put("/api/tra-hang/" + id + "/kiem-tra").header("X-Auth-Token", tokenTraHang)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"datDieuKien\":true,\"ghiChu\":\"Lỗi keo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThaiText").value("Chờ duyệt"))
                .andExpect(jsonPath("$.idNvKiemTra").value(5))
                .andExpect(jsonPath("$.trongHan").value(true));
        mvc.perform(put("/api/tra-hang/" + id + "/kiem-tra").header("X-Auth-Token", tokenTraHang)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"datDieuKien\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(get("/api/tra-hang").param("trangThai", "1").header("X-Auth-Token", tokenTraHang))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(Integer.parseInt(id)));
    }
}
