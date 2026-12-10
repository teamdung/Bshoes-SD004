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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * #276: trả cọc đặt trước bằng QR mô phỏng. Đăng ký đặt trước trả kèm đường dẫn QR; quét (POST) → Đã nhận cọc;
 * quét lại không lỗi; sai mã bảo vệ / phiếu đã hủy → báo lỗi.
 * Chạy: ./mvnw test -Dtest=DatCocGiaLapApiIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1",
        "bshoes.thanh-toan.gia-lap=true"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class DatCocGiaLapApiIT {

    @Autowired WebApplicationContext context;
    @Autowired ApiAuthFilter apiAuthFilter;
    @Autowired SessionRegistry sessions;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager em;

    MockMvc mvc;
    String tkKhach;
    int idSpct;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(apiAuthFilter).build();
        int idKhach = jdbc.queryForObject("SELECT TOP 1 id_khach_hang FROM khach_hang WHERE trang_thai = 1 AND so_dien_thoai IS NOT NULL ORDER BY id_khach_hang", Integer.class);
        tkKhach = sessions.createKhach(idKhach, "KH", "Khách");
        idSpct = jdbc.queryForObject("SELECT TOP 1 id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE trang_thai = 3 AND trang_thai_xoa = 0 ORDER BY id_san_pham_chi_tiet", Integer.class);
    }

    /** Khách đăng ký đặt trước → đường dẫn QR trả cọc. */
    String dangKy() throws Exception {
        String res = mvc.perform(post("/api/dat-truoc").header(ApiAuthFilter.TOKEN_HEADER, tkKhach).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idSanPhamChiTiet\":" + idSpct + ",\"tenKhachHang\":\"Khach Thu\",\"soDienThoai\":\"0912000276\",\"soLuong\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThaiCoc").value(0))
                .andExpect(jsonPath("$.qrGiaLap", startsWith("/dat-coc-gia-lap/")))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(res, "$.qrGiaLap");
    }

    @Test
    @DisplayName("Quét QR cọc: chờ → Đã nhận cọc (như nhân viên xác nhận); quét lại không lỗi, không ghi trùng")
    void quetTraCoc() throws Exception {
        String qr = dangKy();
        mvc.perform(get("/api/gio-hang" + qr)).andExpect(status().isOk()).andExpect(jsonPath("$.trangThai").value("cho"))
                .andExpect(jsonPath("$.maHoaDon", startsWith("DT")));
        mvc.perform(post("/api/gio-hang" + qr)).andExpect(status().isOk()).andExpect(jsonPath("$.trangThai").value("da-tra"));
        mvc.perform(post("/api/gio-hang" + qr)).andExpect(status().isOk()).andExpect(jsonPath("$.trangThai").value("da-tra"));
        em.flush();
        int id = Integer.parseInt(qr.replaceAll("^/dat-coc-gia-lap/(\\d+)\\?.*$", "$1"));
        assertThat(jdbc.queryForObject("SELECT trang_thai_coc FROM dat_truoc WHERE id_dat_truoc = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    @DisplayName("Sai mã bảo vệ / mã của QR đơn hàng → không hợp lệ; phiếu đã hủy → không trả cọc được")
    void baoVe() throws Exception {
        String qr = dangKy();
        String id = qr.replaceAll("^/dat-coc-gia-lap/(\\d+)\\?.*$", "$1");
        mvc.perform(post("/api/gio-hang/dat-coc-gia-lap/" + id + "?k=sai")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Mã QR thanh toán cọc không hợp lệ."));
        em.flush();
        jdbc.update("UPDATE dat_truoc SET trang_thai = 3 WHERE id_dat_truoc = ?", Integer.parseInt(id));
        em.clear();
        mvc.perform(get("/api/gio-hang" + qr)).andExpect(jsonPath("$.trangThai").value("da-huy"));
        mvc.perform(post("/api/gio-hang" + qr)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("đã hủy")));
    }
}
