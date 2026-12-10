package com.vn.test.bshoes.controller;

import com.jayway.jsonpath.JsonPath;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.PasswordHasher;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * #270: phạm vi tài khoản nhân viên. ADMIN mọi tài khoản; MANAGER chỉ tài khoản Nhân viên (danh sách, xem, sửa, tắt,
 * bảng quyền) và chỉ gán chức vụ Nhân viên; mọi nhân viên xem tài khoản của mình, đổi mật khẩu / ảnh.
 * Chạy: ./mvnw test -Dtest=PhamViNhanVienApiIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class PhamViNhanVienApiIT {

    @Autowired WebApplicationContext context;
    @Autowired ApiAuthFilter apiAuthFilter;
    @Autowired SessionRegistry sessions;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager em;

    MockMvc mvc;
    int admin, quanLy, nhanVien, idVtAdmin, idVtQl, idVtNv;
    String tkAdmin, tkQl, tkNv;

    int mot(String sql, Object... a) {
        return jdbc.queryForObject(sql, Integer.class, a);
    }

    int nvTheoVaiTro(String ma) {
        return mot("SELECT TOP 1 n.id_nhan_vien FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro "
                + "WHERE v.ma_vai_tro = ? AND n.trang_thai_xoa = 0 ORDER BY n.id_nhan_vien", ma);
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(apiAuthFilter).build();
        admin = nvTheoVaiTro("ADMIN"); quanLy = nvTheoVaiTro("MANAGER"); nhanVien = nvTheoVaiTro("STAFF");
        idVtAdmin = mot("SELECT id_vai_tro FROM vai_tro WHERE ma_vai_tro = 'ADMIN'");
        idVtQl = mot("SELECT id_vai_tro FROM vai_tro WHERE ma_vai_tro = 'MANAGER'");
        idVtNv = mot("SELECT id_vai_tro FROM vai_tro WHERE ma_vai_tro = 'STAFF'");
        tkAdmin = sessions.create(admin, "AD", "Admin", "Quản trị viên", "*");
        tkQl = sessions.create(quanLy, "QL", "Quản lý", "Quản lý", "nhan-vien");
        tkNv = sessions.create(nhanVien, "NV", "Nhân viên", "Nhân viên", "hoa-don");
    }

    @Test
    @DisplayName("Quản lý: danh sách / bảng quyền vẫn hiện đủ mọi tài khoản (chỉ chặn thao tác)")
    void danhSach() throws Exception {
        for (String tk : List.of(tkQl, tkAdmin)) {
            String ds = mvc.perform(get("/api/nhan-vien").header("X-Auth-Token", tk)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<List<Integer>>read(ds, "$[*].idVaiTro")).contains(idVtAdmin, idVtQl, idVtNv);
        }
        String q = mvc.perform(get("/api/nhan-vien/quyen").header("X-Auth-Token", tkQl)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<Integer>>read(q, "$[*].idVaiTro")).contains(idVtAdmin, idVtQl, idVtNv);
    }

    @Test
    @DisplayName("Quản lý: xem / sửa / tắt tài khoản quản trị viên và quản lý → 403; tài khoản nhân viên → được")
    void xemSua() throws Exception {
        mvc.perform(get("/api/nhan-vien/" + admin).header("X-Auth-Token", tkQl)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Quản lý chỉ xem / sửa được tài khoản của nhân viên."));
        mvc.perform(get("/api/nhan-vien/" + quanLy).header("X-Auth-Token", tkQl)).andExpect(status().isForbidden());
        mvc.perform(get("/api/nhan-vien/" + nhanVien).header("X-Auth-Token", tkQl)).andExpect(status().isOk());
        mvc.perform(put("/api/nhan-vien/" + admin + "/trang-thai").param("dangLam", "false").header("X-Auth-Token", tkQl)).andExpect(status().isForbidden());
        mvc.perform(put("/api/nhan-vien").header("X-Auth-Token", tkQl).contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":" + admin + ",\"idVaiTro\":" + idVtAdmin + "}")).andExpect(status().isForbidden());
        // nâng nhân viên lên quản lý / tạo quản trị viên → 403
        mvc.perform(put("/api/nhan-vien").header("X-Auth-Token", tkQl).contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":" + nhanVien + ",\"idVaiTro\":" + idVtQl + "}")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Quản lý chỉ tạo / gán được chức vụ Nhân viên."));
        mvc.perform(post("/api/nhan-vien").header("X-Auth-Token", tkQl).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ten\":\"Thu Nghiem\",\"idVaiTro\":" + idVtAdmin + "}")).andExpect(status().isForbidden());
        assertThat(mot("SELECT trang_thai FROM nhan_vien WHERE id_nhan_vien = ?", admin)).isEqualTo(1);
        // admin vẫn xem được mọi tài khoản
        mvc.perform(get("/api/nhan-vien/" + quanLy).header("X-Auth-Token", tkAdmin)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("#278: chỉ ADMIN xóa tài khoản nhân viên / quản lý / khách (xóa mềm); không xóa ADMIN")
    void xoaTaiKhoan() throws Exception {
        String tkQlKh = sessions.create(quanLy, "QL", "Quản lý", "Quản lý", "nhan-vien,khach-hang");
        int khach = mot("SELECT TOP 1 id_khach_hang FROM khach_hang WHERE trang_thai_xoa = 0 ORDER BY id_khach_hang");
        // quản lý: không xóa được nhân viên lẫn khách
        mvc.perform(delete("/api/nhan-vien/" + nhanVien).header("X-Auth-Token", tkQlKh)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Chỉ quản trị viên (ADMIN) mới được xóa tài khoản."));
        mvc.perform(delete("/api/khach-hang/" + khach).header("X-Auth-Token", tkQlKh)).andExpect(status().isForbidden());
        // admin: không xóa tài khoản ADMIN
        mvc.perform(delete("/api/nhan-vien/" + admin).header("X-Auth-Token", tkAdmin)).andExpect(status().isForbidden());
        // admin: xóa nhân viên, quản lý, khách
        mvc.perform(delete("/api/nhan-vien/" + nhanVien).header("X-Auth-Token", tkAdmin)).andExpect(status().isOk());
        mvc.perform(delete("/api/nhan-vien/" + quanLy).header("X-Auth-Token", tkAdmin)).andExpect(status().isOk());
        mvc.perform(delete("/api/khach-hang/" + khach).header("X-Auth-Token", tkAdmin)).andExpect(status().isOk());
        em.flush();
        assertThat(mot("SELECT CAST(trang_thai_xoa AS INT) FROM nhan_vien WHERE id_nhan_vien = ?", nhanVien)).isEqualTo(1);
        assertThat(mot("SELECT CAST(trang_thai_xoa AS INT) FROM nhan_vien WHERE id_nhan_vien = ?", quanLy)).isEqualTo(1);
        assertThat(mot("SELECT CAST(trang_thai_xoa AS INT) FROM khach_hang WHERE id_khach_hang = ?", khach)).isEqualTo(1);
        assertThat(mot("SELECT CAST(trang_thai_xoa AS INT) FROM nhan_vien WHERE id_nhan_vien = ?", admin)).isEqualTo(0);
    }

    @Test
    @DisplayName("Tài khoản của tôi: nhân viên (không có quyền màn Tài khoản) xem được của mình, không gọi được /api/nhan-vien")
    void cuaToiXem() throws Exception {
        mvc.perform(get("/api/tai-khoan-cua-toi").header("X-Auth-Token", tkNv)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(nhanVien)).andExpect(jsonPath("$.matKhau").doesNotExist());
        mvc.perform(get("/api/nhan-vien/" + nhanVien).header("X-Auth-Token", tkNv)).andExpect(status().isForbidden());
        mvc.perform(get("/api/tai-khoan-cua-toi")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/tai-khoan-cua-toi").header("X-Auth-Token", tkQl)).andExpect(jsonPath("$.id").value(quanLy));
    }

    @Test
    @DisplayName("Tài khoản của tôi: đổi mật khẩu (sai mật khẩu cũ → 400, đúng → lưu hash mới), đổi / bỏ ảnh")
    void cuaToiDoi() throws Exception {
        jdbc.update("UPDATE nhan_vien SET mat_khau = ? WHERE id_nhan_vien = ?", PasswordHasher.hash("MatKhauCu1"), nhanVien);
        mvc.perform(put("/api/tai-khoan-cua-toi/mat-khau").header("X-Auth-Token", tkNv).contentType(MediaType.APPLICATION_JSON)
                .content("{\"matKhauCu\":\"sai\",\"matKhauMoi\":\"MatKhauMoi1\"}")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Mật khẩu hiện tại không đúng"));
        mvc.perform(put("/api/tai-khoan-cua-toi/mat-khau").header("X-Auth-Token", tkNv).contentType(MediaType.APPLICATION_JSON)
                .content("{\"matKhauCu\":\"MatKhauCu1\",\"matKhauMoi\":\"MatKhauMoi1\"}")).andExpect(status().isOk());
        em.flush();
        String hash = jdbc.queryForObject("SELECT mat_khau FROM nhan_vien WHERE id_nhan_vien = ?", String.class, nhanVien);
        assertThat(PasswordHasher.matches("MatKhauMoi1", hash)).isTrue();
        mvc.perform(put("/api/tai-khoan-cua-toi/anh").header("X-Auth-Token", tkNv).contentType(MediaType.APPLICATION_JSON)
                .content("{\"anh\":\"/api/uploads/x.png\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.anh").value("/api/uploads/x.png"));
        mvc.perform(put("/api/tai-khoan-cua-toi/anh").header("X-Auth-Token", tkNv).contentType(MediaType.APPLICATION_JSON)
                .content("{\"anh\":\"javascript:alert(1)\"}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/tai-khoan-cua-toi/anh").header("X-Auth-Token", tkNv).contentType(MediaType.APPLICATION_JSON)
                .content("{\"anh\":\"\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.anh").doesNotExist());
    }
}
