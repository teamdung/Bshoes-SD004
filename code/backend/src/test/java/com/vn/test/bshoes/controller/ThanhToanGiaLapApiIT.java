package com.vn.test.bshoes.controller;

import com.jayway.jsonpath.JsonPath;
import com.vn.test.bshoes.security.ApiAuthFilter;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UC-AD-69 qua HTTP thật trên SQL Server: đặt đơn chuyển khoản → QR mô phỏng → "quét" là đơn được
 * thanh toán. Chạy: {@code ./mvnw test -Dtest=ThanhToanGiaLapApiIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ThanhToanGiaLapApiIT {

    @Autowired WebApplicationContext context;
    @Autowired ApiAuthFilter apiAuthFilter;
    @Autowired JdbcTemplate jdbc;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(apiAuthFilter).build();
    }

    /** Đặt đơn chuyển khoản, trả [mã đơn, đường dẫn QR mô phỏng]. */
    private String[] datDon() throws Exception {
        int spct = jdbc.queryForObject("SELECT id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE sku = 'DUNK-PANDA-40'", Integer.class);
        String body = """
                {"tenNguoiNhan":"Khách QR","soDienThoai":"0912345678","diaChi":"1 Tây Sơn, Kim Liên, Hà Nội",
                 "hinhThucThanhToan":"BANK","items":[{"idSanPhamChiTiet":%d,"soLuong":1}]}""".formatted(spct);
        String res = mvc.perform(post("/api/gio-hang/checkout").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new String[]{JsonPath.read(res, "$.ma"), JsonPath.read(res, "$.qrGiaLap")};
    }

    @Test
    @DisplayName("Quét QR: trang xem số tiền → xác nhận → đơn thanh toán thành công; quét lại không ghi hai lần")
    void quetLaThanhToan() throws Exception {
        String[] d = datDon();
        assertThat(d[1]).startsWith("/thanh-toan-gia-lap/").contains("?k=");
        String api = "/api/gio-hang" + d[1];
        mvc.perform(get(api)).andExpect(status().isOk())
                .andExpect(jsonPath("$.maHoaDon").value(d[0]))
                .andExpect(jsonPath("$.trangThai").value("cho"));
        mvc.perform(post(api)).andExpect(status().isOk()).andExpect(jsonPath("$.trangThai").value("da-tra"));
        mvc.perform(post(api)).andExpect(status().isOk()).andExpect(jsonPath("$.trangThai").value("da-tra"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM thanh_toan_hoa_don t JOIN hoa_don h ON h.id_hoa_don = t.id_hoa_don "
                + "WHERE h.ma_hoa_don = ? AND t.trang_thai = 1", Integer.class, d[0])).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT tien_con_thieu FROM hoa_don WHERE ma_hoa_don = ?", java.math.BigDecimal.class, d[0])).isZero();
        // đã trả rồi thì đơn không còn QR
        String don = mvc.perform(get("/api/gio-hang/don-hang").param("soDienThoai", "0912345678").param("ma", d[0]))
                .andReturn().getResponse().getContentAsString();
        assertThat((Object) JsonPath.read(don, "$[0].qrGiaLap")).isNull();
    }

    @Test
    @DisplayName("Sai mã bảo vệ → 400; đơn đã tự hủy → báo không thanh toán được")
    void saiMaVaDonHuy() throws Exception {
        String[] d = datDon();
        String api = "/api/gio-hang" + d[1];
        mvc.perform(post(api.replaceAll("k=.*", "k=doan-bua"))).andExpect(status().isBadRequest());
        jdbc.update("UPDATE hoa_don SET trang_thai = 4 WHERE ma_hoa_don = ?", d[0]);
        jdbc.update("UPDATE t SET trang_thai = 2 FROM thanh_toan_hoa_don t JOIN hoa_don h ON h.id_hoa_don = t.id_hoa_don WHERE h.ma_hoa_don = ?", d[0]);
        em.clear();     // như job tự hủy chạy ở giao dịch khác
        mvc.perform(get(api)).andExpect(jsonPath("$.trangThai").value("da-huy"));
        mvc.perform(post(api)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("đã hủy")));
    }
}
