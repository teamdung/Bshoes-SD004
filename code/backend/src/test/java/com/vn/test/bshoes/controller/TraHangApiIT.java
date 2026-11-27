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
import org.springframework.mock.web.MockMultipartFile;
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

    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    String hd4;

    @BeforeEach
    void setUp() {
        // Mã hóa đơn sinh theo ngày giờ tạo (MaHoaDon) — hóa đơn mẫu "HD004" là id 4
        hd4 = jdbc.queryForObject("SELECT ma_hoa_don FROM hoa_don WHERE id_hoa_don = 4", String.class);
        // UC-AD-52: hạn trả hàng 30 ngày từ ngày hoàn thành — dời ngày hoàn thành seed HD004 về gần đây
        jdbc.update("UPDATE lich_su_hoa_don SET thoi_gian_thay_doi = DATEADD(DAY, -3, GETDATE()) "
                + "WHERE trang_thai_moi = 3 AND id_hoa_don = 4");
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(apiAuthFilter).build();
        tokenTraHang = sessions.create(4, "NV004", "Trường", "NV", "tra-hang");
        tokenKhongQuyen = sessions.create(3, "NV003", "Mai", "NV", "hoa-don");
    }

    private String taoPhieu() throws Exception {
        String body = """
                {"maHoaDon":"%s","soDienThoai":"0911000004",
                 "dong":[{"idHoaDonChiTiet":7,"soLuong":1,"lyDo":"Lỗi sản phẩm"}],
                 "anh":["/api/uploads/th-123e4567-e89b-12d3-a456-426614174000.jpg"]}""".formatted(hd4);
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
                .andExpect(jsonPath("$.idNvKiemTra").value(4))
                .andExpect(jsonPath("$.trongHan").value(true));
        mvc.perform(put("/api/tra-hang/" + id + "/kiem-tra").header("X-Auth-Token", tokenTraHang)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"datDieuKien\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(get("/api/tra-hang").param("trangThai", "1").header("X-Auth-Token", tokenTraHang))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(Integer.parseInt(id)));
    }

    @Test
    @DisplayName("UC-AD-52: trả hàng thiếu ảnh → 400; tải bằng chứng cần đúng mã HĐ + SĐT, chỉ nhận ảnh / video thật")
    void bangChung() throws Exception {
        String thieuAnh = """
                {"maHoaDon":"%s","soDienThoai":"0911000004",
                 "dong":[{"idHoaDonChiTiet":7,"soLuong":1,"lyDo":"Sai size"}]}""".formatted(hd4);
        mvc.perform(post("/api/tra-hang/khach/phieu").contentType(MediaType.APPLICATION_JSON).content(thieuAnh))
                .andExpect(status().isBadRequest());
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F'};
        mvc.perform(multipart("/api/tra-hang/khach/bang-chung").file(new MockMultipartFile("file", "a.jpg", "image/jpeg", jpg))
                        .param("maHoaDon", hd4).param("sdt", "0999999999"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/tra-hang/khach/bang-chung").file(new MockMultipartFile("file", "a.png", "image/png", "<svg/>".getBytes()))
                        .param("maHoaDon", hd4).param("sdt", "0911000004"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/tra-hang/khach/bang-chung").file(new MockMultipartFile("file", "a.jpg", "image/jpeg", jpg))
                        .param("maHoaDon", hd4).param("sdt", "0911000004"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loai").value("anh"))
                .andExpect(jsonPath("$.url").value(org.hamcrest.Matchers.matchesPattern("/api/uploads/th-[0-9a-f-]{36}\\.jpg")));
    }
}
