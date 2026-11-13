package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.security.SecurityContextUtil;
import com.vn.test.bshoes.security.SessionRegistry;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #159 UC-AD-13: thêm nhân viên trên SQL Server thật — tài khoản tự sinh dungnd01 / dungnd02, mật khẩu
 * tự sinh đăng nhập được, email bắt buộc, nhân viên cũ không đổi. Mỗi test rollback.
 * Chạy: ./mvnw test -Dtest=TaiKhoanNhanVienDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class TaiKhoanNhanVienDbIT {

    @Autowired NhanVienService nhanVien;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    @BeforeEach
    void admin() {
        SecurityContextUtil.set(new SessionRegistry.Session(1, "NV001", "Admin", "x", com.vn.test.bshoes.security.HardcodedPermissions.ALL, Instant.now()));
    }

    @AfterEach
    void xoa() {
        SecurityContextUtil.clear();
    }

    private NhanVienDto moi(String ten, String sdt, String cccd) {
        NhanVienDto d = new NhanVienDto();
        d.setTen(ten);
        d.setEmail(sdt + "@bshoes.vn");
        d.setSdt(sdt);
        d.setCccd(cccd);
        d.setGioiTinh("Nam");
        d.setIdVaiTro(jdbc.queryForObject("SELECT TOP 1 id_vai_tro FROM vai_tro ORDER BY id_vai_tro DESC", Integer.class));
        return d;
    }

    @Test
    @DisplayName("Nguyễn Đình Dũng → dungnd01, người thứ hai cùng tên → dungnd02; mật khẩu tự sinh khớp hash trong CSDL")
    void sinhTaiKhoan() {
        String cu = jdbc.queryForObject("SELECT STRING_AGG(tai_khoan + ':' + mat_khau, ',') FROM nhan_vien", String.class);

        NhanVienDto a = nhanVien.create(moi("Nguyễn Đình Dũng", "0911590001", "011590000001"));
        NhanVienDto b = nhanVien.create(moi("Nguyễn Đình Dũng", "0911590002", "011590000002"));
        em.flush();

        assertThat(a.getTaiKhoan()).isEqualTo("dungnd01");
        assertThat(b.getTaiKhoan()).isEqualTo("dungnd02");
        assertThat(a.getMatKhauTuSinh()).hasSize(10).isNotEqualTo(b.getMatKhauTuSinh());
        String hash = jdbc.queryForObject("SELECT mat_khau FROM nhan_vien WHERE tai_khoan = 'dungnd01'", String.class);
        assertThat(PasswordHasher.matches(a.getMatKhauTuSinh(), hash)).isTrue();
        // nhân viên cũ giữ nguyên tài khoản / mật khẩu
        assertThat(jdbc.queryForObject("SELECT STRING_AGG(tai_khoan + ':' + mat_khau, ',') FROM nhan_vien WHERE tai_khoan NOT LIKE 'dungnd0%'", String.class))
                .isEqualTo(cu);
    }

    @Test
    @DisplayName("email bắt buộc khi thêm; sửa nhân viên cũ không bắt email, tài khoản giữ nguyên")
    void emailBatBuoc() {
        NhanVienDto d = moi("Trần Thị Ngọc", "0911590003", "011590000003");
        d.setEmail("");
        assertThatThrownBy(() -> nhanVien.create(d)).hasMessage("Nhập email nhân viên");

        NhanVienDto cu = nhanVien.findAll().stream().filter(n -> !"ADMIN".equalsIgnoreCase(n.getVaiTro())).findFirst().orElseThrow();
        String tk = cu.getTaiKhoan();
        cu.setTen(cu.getTen());
        NhanVienDto sau = nhanVien.update(cu);
        assertThat(sau.getTaiKhoan()).isEqualTo(tk);
    }
}
