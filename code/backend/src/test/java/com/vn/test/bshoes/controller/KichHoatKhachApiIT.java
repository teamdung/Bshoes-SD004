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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * #271: khách đăng ký / đăng nhập trùng hồ sơ CHƯA CÓ MẬT KHẨU (cửa hàng tạo khi mua tại quầy, hoặc tạo bằng Google)
 * → 409 kèm cách kích hoạt (email / sms / google), không tự gắn mật khẩu, không tính lượt đăng nhập sai.
 * Trùng tài khoản đã có mật khẩu → thông báo cũ.
 * Chạy: ./mvnw test -Dtest=KichHoatKhachApiIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class KichHoatKhachApiIT {

    @Autowired WebApplicationContext context;
    @Autowired ApiAuthFilter apiAuthFilter;
    @Autowired SessionRegistry sessions;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager em;

    MockMvc mvc;
    String admin;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(apiAuthFilter).build();
        int id = jdbc.queryForObject("SELECT TOP 1 id_nhan_vien FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro "
                + "WHERE v.ma_vai_tro = 'ADMIN' ORDER BY id_nhan_vien", Integer.class);
        admin = sessions.create(id, "AD", "Admin", "Quản trị viên", "*");
    }

    /** Cửa hàng thêm khách (không mật khẩu) qua API màn Khách hàng. */
    void cuaHangThem(String email, String sdt) throws Exception {
        String e = email == null ? "null" : "\"" + email + "\"";
        mvc.perform(post("/api/khach-hang").header("X-Auth-Token", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ten\":\"Khach Quay Thu\",\"email\":" + e + ",\"sdt\":\"" + sdt + "\",\"gioiTinh\":\"Nam\"}")).andExpect(status().isOk());
    }

    ResultActions dangKy(String email, String sdt) throws Exception {
        String e = email == null ? "" : "\"email\":\"" + email + "\",";
        String s = sdt == null ? "" : "\"sdt\":\"" + sdt + "\",";
        return mvc.perform(post("/api/auth/khach/register").contentType(MediaType.APPLICATION_JSON)
                .content("{" + e + s + "\"ten\":\"Khach Quay Thu\",\"matKhau\":\"MatKhau123\"}"));
    }

    ResultActions dangNhap(String tk) throws Exception {
        return mvc.perform(post("/api/auth/khach/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"taiKhoan\":\"" + tk + "\",\"matKhau\":\"BatKy123\"}"));
    }

    @Test
    @DisplayName("Hồ sơ cửa hàng có email: đăng ký cùng email + SĐT / chỉ SĐT → 409 kích hoạt qua email; đăng nhập → 409, không khóa")
    void coEmail() throws Exception {
        cuaHangThem("t271a@example.com", "0992710271");
        dangKy("t271a@example.com", "0992710271").andExpect(status().isConflict())
                .andExpect(jsonPath("$.kichHoat").value("email")).andExpect(jsonPath("$.email").value("t271a@example.com"))
                .andExpect(jsonPath("$.message").value(containsString("Kích hoạt tài khoản")));
        // chỉ trùng SĐT: không lộ email của hồ sơ
        dangKy(null, "0992710271").andExpect(status().isConflict())
                .andExpect(jsonPath("$.kichHoat").value("email")).andExpect(jsonPath("$.email").doesNotExist());
        for (int i = 0; i < 6; i++) {
            dangNhap("t271a@example.com").andExpect(status().isConflict()).andExpect(jsonPath("$.kichHoat").value("email"))
                    .andExpect(jsonPath("$.message").value(containsString("chưa có mật khẩu")));
        }
        dangNhap("0992710271").andExpect(status().isConflict()).andExpect(jsonPath("$.email").doesNotExist());
        // không tự gắn mật khẩu
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM khach_hang WHERE so_dien_thoai = '0992710271' AND mat_khau IS NULL", Integer.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("Hồ sơ chỉ có SĐT → kích hoạt bằng SMS; tài khoản Google chưa mật khẩu → google")
    void smsVaGoogle() throws Exception {
        cuaHangThem(null, "0992710272");
        dangKy(null, "0992710272").andExpect(status().isConflict()).andExpect(jsonPath("$.kichHoat").value("sms"))
                .andExpect(jsonPath("$.message").value(containsString("đăng nhập bằng SMS")));
        dangNhap("0992710272").andExpect(status().isConflict()).andExpect(jsonPath("$.kichHoat").value("sms"));
        cuaHangThem("t271g@example.com", "0992710273");
        em.flush();
        jdbc.update("UPDATE khach_hang SET google_sub = 'g-271' WHERE so_dien_thoai = '0992710273'");
        em.clear();
        dangKy("t271g@example.com", null).andExpect(status().isConflict()).andExpect(jsonPath("$.kichHoat").value("google"));
    }

    @Test
    @DisplayName("Trùng tài khoản đã có mật khẩu → giữ thông báo cũ (đã được sử dụng / sai mật khẩu)")
    void daCoMatKhau() throws Exception {
        dangKy("t271m@example.com", "0992710274").andExpect(status().isOk());
        dangKy("t271m@example.com", "0992710275").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Email đã được sử dụng")).andExpect(jsonPath("$.kichHoat").doesNotExist());
        dangNhap("t271m@example.com").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value(containsString("Sai mật khẩu")));
    }
}
