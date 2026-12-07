package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.KhachHangDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UC-AD-62 trên SQL Server thật: mỗi email Google đúng một tài khoản khách, trùng email thì liên kết,
 * tài khoản tạo bằng Google đặt được mật khẩu sau. Chạy:
 * {@code ./mvnw test -Dtest=DangNhapGoogleDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class DangNhapGoogleDbIT {

    @Autowired KhachHangService khach;
    @Autowired JdbcTemplate jdbc;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;

    private int dem(String email) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM khach_hang WHERE email = ?", Integer.class, email);
    }

    @Test
    @DisplayName("Lần đầu tạo khách mới (không mật khẩu); đăng nhập lại cùng tài khoản Google không tạo thêm")
    void taoMotLan() {
        KhachHangDto a = khach.dangNhapGoogle("sub-001", "moi.google@gmail.com", "Lê Thị Mai");
        KhachHangDto b = khach.dangNhapGoogle("sub-001", "moi.google@gmail.com", "Lê Thị Mai");
        assertThat(b.getId()).isEqualTo(a.getId());
        assertThat(a.getTen()).isEqualTo("Lê Thị Mai");
        assertThat(a.getMa()).startsWith("KH");
        assertThat(dem("moi.google@gmail.com")).isEqualTo(1);
        assertThat(khach.baoMat(a.getId())).containsEntry("coMatKhau", false).containsEntry("lienKetGoogle", true);
        // tên Google lạ (số, ký hiệu) thì dùng tên mặc định để vẫn tạo được tài khoản
        assertThat(khach.dangNhapGoogle("sub-002", "x2@gmail.com", "Mai 2000 ✨").getTen()).isEqualTo("Khách hàng");
    }

    @Test
    @DisplayName("Trùng email tài khoản có sẵn → liên kết vào đó, không tạo mới; vẫn đăng nhập mật khẩu cũ được")
    void lienKet() {
        KhachHangDto dk = new KhachHangDto();
        dk.setTen("Phạm Văn Bình");
        dk.setEmail("binh.cu@gmail.com");
        KhachHangDto cu = khach.register(dk, "Abc12345");
        KhachHangDto g = khach.dangNhapGoogle("sub-binh", "BINH.CU@gmail.com", "Bình Google");
        assertThat(g.getId()).isEqualTo(cu.getId());
        assertThat(g.getTen()).isEqualTo("Phạm Văn Bình");
        assertThat(dem("binh.cu@gmail.com")).isEqualTo(1);
        assertThat(khach.login("binh.cu@gmail.com", "Abc12345")).isNotNull();
        assertThat(khach.baoMat(cu.getId())).containsEntry("coMatKhau", true).containsEntry("lienKetGoogle", true);
        // email đó đã gắn Google khác → không cho tài khoản Google thứ hai chiếm
        assertThatThrownBy(() -> khach.dangNhapGoogle("sub-ke-gian", "binh.cu@gmail.com", "X")).hasMessageContaining("tài khoản Google khác");
    }

    @Test
    @DisplayName("Tài khoản tạo bằng Google đặt mật khẩu sau (không cần mật khẩu cũ), rồi đăng nhập bằng email + mật khẩu; lần sau đổi phải đúng mật khẩu cũ")
    void datMatKhauSau() {
        KhachHangDto a = khach.dangNhapGoogle("sub-003", "dat.mk@gmail.com", "Trần Hà");
        assertThat(khach.login("dat.mk@gmail.com", "")).isNull();
        khach.doiMatKhau(a.getId(), null, "MatKhau123");
        assertThat(khach.login("dat.mk@gmail.com", "MatKhau123")).isNotNull();
        assertThat(khach.baoMat(a.getId())).containsEntry("coMatKhau", true);
        assertThatThrownBy(() -> khach.doiMatKhau(a.getId(), "sai", "MoiMoi123")).hasMessageContaining("không đúng");
    }

    @Test
    @DisplayName("Tài khoản bị khóa không đăng nhập Google được")
    void biKhoa() {
        KhachHangDto a = khach.dangNhapGoogle("sub-004", "khoa.g@gmail.com", "Võ Lan");
        jdbc.update("UPDATE khach_hang SET trang_thai = 0 WHERE id_khach_hang = ?", a.getId());
        em.clear();     // như một request mới
        assertThatThrownBy(() -> khach.dangNhapGoogle("sub-004", "khoa.g@gmail.com", "Võ Lan")).hasMessageContaining("bị khóa");
    }

    @Test
    @DisplayName("UC-AD-70: OTP — SĐT có sẵn (kể cả hồ sơ mua tại quầy) đăng nhập vào đó; SĐT mới tạo một tài khoản, lần sau dùng lại")
    void otp() {
        KhachHangDto cu = khach.dangNhapOtp("0911000001");
        assertThat(cu.getId()).isEqualTo(jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WHERE so_dien_thoai = '0911000001'", Integer.class));
        KhachHangDto moi = khach.dangNhapOtp("0987000111");
        assertThat(moi.getTen()).isEqualTo("Khách hàng");
        assertThat(khach.dangNhapOtp("0987000111").getId()).isEqualTo(moi.getId());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM khach_hang WHERE so_dien_thoai = '0987000111'", Integer.class)).isEqualTo(1);
        assertThat(khach.baoMat(moi.getId())).containsEntry("coMatKhau", false).containsEntry("coSdt", true);
        khach.doiMatKhau(moi.getId(), null, "MatKhau123");
        assertThat(khach.login("0987000111", "MatKhau123")).isNotNull();
    }

    @Test
    @DisplayName("UC-AD-70: Zalo — mỗi zalo id một tài khoản; tài khoản Zalo (không email / SĐT) vẫn sửa hồ sơ, đặt mật khẩu được")
    void zalo() {
        KhachHangDto a = khach.dangNhapZalo("zalo-777", "Trần Bình");
        assertThat(khach.dangNhapZalo("zalo-777", "Tên khác").getId()).isEqualTo(a.getId());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM khach_hang WHERE zalo_id = 'zalo-777'", Integer.class)).isEqualTo(1);
        assertThat(khach.baoMat(a.getId())).containsEntry("lienKetZalo", true).containsEntry("coMatKhau", false);
        KhachHangDto sua = new KhachHangDto();
        sua.setTen("Trần Văn Bình");
        assertThat(khach.updateProfile(a.getId(), sua).getTen()).isEqualTo("Trần Văn Bình");
    }
}
