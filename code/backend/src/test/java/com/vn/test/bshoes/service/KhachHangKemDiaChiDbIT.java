package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.DiaChiDto;
import com.vn.test.bshoes.dto.KhachHangDto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #184 trên SQL Server thật: thêm khách kèm địa chỉ (người nhận + SĐT) trong một giao dịch, tối đa 5 địa chỉ,
 * ngày sinh / ảnh, email bắt buộc ở màn này, công tắc trạng thái.
 * Chạy: ./mvnw test -Dtest=KhachHangKemDiaChiDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class KhachHangKemDiaChiDbIT {

    @Autowired KhachHangKemDiaChiService kemDiaChi;
    @Autowired KhachHangService khachHang;
    @Autowired DiaChiService diaChi;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @Autowired PlatformTransactionManager tm;

    private KhachHangDto kh(String sdt) {
        KhachHangDto d = new KhachHangDto();
        d.setTen("Duy Quyết");
        d.setSdt(sdt);
        d.setEmail(sdt + "@bshoes.vn");
        d.setGioiTinh("Nam");
        d.setNgaySinh("2001-04-08");
        d.setAnh("/uploads/kh.png");
        return d;
    }

    private DiaChiDto dc(String duong) {
        Integer[] m = {1, 4};   // danh mục 2025: Thành phố Hà Nội / Phường Ba Đình
        DiaChiDto d = new DiaChiDto();
        d.setTenNguoiNhan("Nguyễn Văn A");
        d.setSdtNguoiNhan("0912345678");
        d.setMaTinh(m[0]);
        d.setMaPhuong(m[1]);
        d.setDiaChiThem(duong);
        return d;
    }

    @Test
    @DisplayName("thêm khách + 2 địa chỉ một lần: ngày sinh, ảnh, người nhận, SĐT người nhận lưu đúng; địa chỉ đầu là mặc định")
    void taoKemDiaChi() {
        KhachHangDto k = kemDiaChi.tao(kh("0911840001"), List.of(dc("12 Cầu Giấy"), dc("5 Láng Hạ")), "NV001");
        em.flush();
        KhachHangDto doc = khachHang.findById(k.getId());
        assertThat(doc.getNgaySinh()).isEqualTo("2001-04-08");
        assertThat(doc.getAnh()).isEqualTo("/uploads/kh.png");
        List<DiaChiDto> ds = diaChi.findByKhachHang(k.getId());
        assertThat(ds).hasSize(2).allMatch(d -> "Nguyễn Văn A".equals(d.getTenNguoiNhan()) && "0912345678".equals(d.getSdtNguoiNhan()));
        assertThat(ds.stream().filter(d -> Boolean.TRUE.equals(d.getDiaChiMacDinh()))).hasSize(1);
    }

    @Test
    @DisplayName("tối đa 5 địa chỉ: thêm cái thứ 6 bị chặn; gửi 6 địa chỉ khi tạo cũng bị chặn")
    void toiDa5() {
        List<DiaChiDto> nam = new ArrayList<>();
        for (int i = 1; i <= 5; i++) nam.add(dc(i + " Phố Huế"));
        KhachHangDto k = kemDiaChi.tao(kh("0911840002"), nam, "NV001");
        DiaChiDto thu6 = dc("6 Phố Huế");
        thu6.setIdKhachHang(k.getId());
        assertThatThrownBy(() -> diaChi.create(thu6, "NV001")).hasMessageContaining("tối đa 5 địa chỉ");
        assertThatThrownBy(() -> diaChi.createOfKhach(k.getId(), dc("7 Phố Huế"))).hasMessageContaining("tối đa 5 địa chỉ");
        List<DiaChiDto> sau = new ArrayList<>(nam);
        sau.add(dc("x"));
        assertThatThrownBy(() -> kemDiaChi.tao(kh("0911840003"), sau, "NV001")).hasMessageContaining("tối đa 5");
    }

    @Test
    @DisplayName("email bắt buộc ở màn thêm; SĐT người nhận sai → lỗi")
    void kiemTra() {
        KhachHangDto k = kh("0911840004");
        k.setEmail(" ");
        assertThatThrownBy(() -> kemDiaChi.tao(k, List.of(), "NV001")).hasMessageContaining("email");
        DiaChiDto d = dc("1 Ngõ 2");
        d.setSdtNguoiNhan("123");
        assertThatThrownBy(() -> kemDiaChi.tao(kh("0911840005"), List.of(d), "NV001")).hasMessageContaining("SĐT người nhận");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("rollback thật: địa chỉ lỗi → không tạo khách")
    void rollback() {
        DiaChiDto loi = dc("1 Ngõ 2");
        loi.setMaPhuong(-1);
        assertThatThrownBy(() -> new TransactionTemplate(tm).executeWithoutResult(t ->
                kemDiaChi.tao(kh("0911840006"), List.of(dc("ok"), loi), "NV001")));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM khach_hang WHERE so_dien_thoai = '0911840006'", Integer.class)).isZero();
    }

    @Test
    @DisplayName("công tắc Không hoạt động / Hoạt động")
    void congTac() {
        KhachHangDto k = kemDiaChi.tao(kh("0911840007"), List.of(), "NV001");
        assertThat(khachHang.doiTrangThai(k.getId(), false, "NV001").getTrangThai()).isFalse();
        assertThat(khachHang.doiTrangThai(k.getId(), true, "NV001").getTrangThai()).isTrue();
    }
}
