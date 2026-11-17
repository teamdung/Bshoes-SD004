package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.security.HardcodedPermissions;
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
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #182 trên SQL Server thật: ngày sinh / địa chỉ / ảnh đại diện lưu và đọc lại đúng (ngày sinh không lệch ngày);
 * công tắc Đang làm ⇄ Đã nghỉ; không tự khóa chính mình.
 * Chạy: ./mvnw test -Dtest=NhanVienThongTinDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class NhanVienThongTinDbIT {

    @Autowired NhanVienService nhanVien;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    @BeforeEach
    void admin() {
        SecurityContextUtil.set(new SessionRegistry.Session(1, "NV001", "Admin", "x", HardcodedPermissions.ALL, Instant.now()));
    }

    @AfterEach
    void xoa() {
        SecurityContextUtil.clear();
    }

    private NhanVienDto moi() {
        NhanVienDto d = new NhanVienDto();
        d.setTen("Lê Thu Ngân");
        d.setEmail("ngan182@bshoes.vn");
        d.setSdt("0911820001");
        d.setCccd("001182000001");
        d.setGioiTinh("Nữ");
        d.setNgaySinh("1999-03-20");
        d.setDiaChi("1 Tây Sơn, Phường Kim Liên, Thành phố Hà Nội");
        d.setAnh("/uploads/anh-nv.png");
        d.setIdVaiTro(jdbc.queryForObject("SELECT TOP 1 id_vai_tro FROM vai_tro ORDER BY id_vai_tro DESC", Integer.class));
        return d;
    }

    @Test
    @DisplayName("thêm + sửa: ngày sinh (cột DATE không lệch ngày), địa chỉ, ảnh đọc lại đúng")
    void luuThongTin() {
        NhanVienDto kq = nhanVien.create(moi());
        em.flush();
        assertThat(jdbc.queryForObject("SELECT CONVERT(char(10), ngay_sinh, 23) FROM nhan_vien WHERE id_nhan_vien = ?", String.class, kq.getId()))
                .isEqualTo("1999-03-20");
        NhanVienDto doc = nhanVien.findById(kq.getId());
        assertThat(doc.getNgaySinh()).isEqualTo("1999-03-20");
        assertThat(doc.getDiaChi()).isEqualTo("1 Tây Sơn, Phường Kim Liên, Thành phố Hà Nội");
        assertThat(doc.getAnh()).isEqualTo("/uploads/anh-nv.png");

        doc.setNgaySinh("2000-12-31");
        doc.setAnh(null);
        nhanVien.update(doc);
        em.flush();
        NhanVienDto sau = nhanVien.findById(kq.getId());
        assertThat(sau.getNgaySinh()).isEqualTo("2000-12-31");
        assertThat(sau.getAnh()).isNull();
    }

    @Test
    @DisplayName("ngày sinh tương lai / dưới 15 tuổi, ảnh không phải đường dẫn → báo lỗi")
    void kiemTra() {
        NhanVienDto a = moi();
        a.setNgaySinh(LocalDate.now().plusDays(1).toString());
        assertThatThrownBy(() -> nhanVien.create(a)).hasMessageContaining("sau hôm nay");
        NhanVienDto b = moi();
        b.setNgaySinh(LocalDate.now().minusYears(10).toString());
        assertThatThrownBy(() -> nhanVien.create(b)).hasMessageContaining("15 tuổi");
        NhanVienDto c = moi();
        c.setAnh("javascript:alert(1)");
        assertThatThrownBy(() -> nhanVien.create(c)).hasMessageContaining("Ảnh đại diện");
    }

    @Test
    @DisplayName("công tắc Đã nghỉ → trang_thai 0, bật lại → 1; không tự cho mình nghỉ")
    void congTac() {
        NhanVienDto kq = nhanVien.create(moi());
        assertThat(nhanVien.doiTrangThai(kq.getId(), false).getTrangThai()).isFalse();
        em.flush();
        assertThat(jdbc.queryForObject("SELECT CAST(trang_thai AS INT) FROM nhan_vien WHERE id_nhan_vien = ?", Integer.class, kq.getId())).isZero();
        assertThat(nhanVien.doiTrangThai(kq.getId(), true).getTrangThai()).isTrue();
        assertThatThrownBy(() -> nhanVien.doiTrangThai(1, false)).hasMessageContaining("Không thể tự khóa");
    }
}
