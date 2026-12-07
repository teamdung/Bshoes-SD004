package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #186 trên SQL Server thật: phiếu giảm giá cá nhân — gán khách (vào ví + thông báo), chỉ khách đó thấy / dùng,
 * mỗi khách 1 lần, hủy đơn được dùng lại; mã nhập tay / tự sinh; sửa danh sách khách.
 * Chạy: ./mvnw test -Dtest=PhieuCaNhanDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class PhieuCaNhanDbIT {

    @Autowired PhieuGiamGiaService phieu;
    @Autowired HoaDonService hoaDon;
    @Autowired PhieuCaNhanService caNhan;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int k1, k2, k3, k4;

    private void khach() {
        List<Integer> ids = jdbc.queryForList("SELECT TOP 4 id_khach_hang FROM khach_hang WHERE trang_thai_xoa = 0 ORDER BY id_khach_hang", Integer.class);
        k1 = ids.get(0); k2 = ids.get(1); k3 = ids.get(2); k4 = ids.get(3);
    }

    private PhieuGiamGiaDto moi(String ma, Integer loaiPhieu, List<Integer> khach) {
        PhieuGiamGiaDto d = new PhieuGiamGiaDto();
        d.setMa(ma);
        d.setTen("Tặng khách thân thiết");
        d.setLoai(1);
        d.setGiaTri(new BigDecimal("100000"));
        d.setDonToiThieu(new BigDecimal("500000"));
        d.setSoLuong(99);
        d.setBatDau(LocalDate.now().minusDays(1).toString());
        d.setKetThuc(LocalDate.now().plusDays(30).toString());
        d.setLoaiPhieu(loaiPhieu);
        d.setIdKhachHangs(khach);
        d.setMoTa("Mô tả thử");
        return phieu.create(d);
    }

    private HoaDonDto dat(Integer idKhach, String ma) {
        CheckoutRequest r = new CheckoutRequest();
        r.setIdKhachHang(idKhach);
        r.setTenNguoiNhan("Khách Test 186");
        r.setSoDienThoai("0911860001");
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan("BANK");
        r.setMaPhieuGiamGia(ma);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(15);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        return hoaDon.datHangOnline(r);
    }

    private int luot(int id) {
        em.flush();
        return jdbc.queryForObject("SELECT so_luong FROM phieu_giam_gia WHERE id_phieu_giam_gia = ?", Integer.class, id);
    }

    @Test
    @DisplayName("tạo phiếu cá nhân: mã VC-XXXXXX, số lượng = số khách, vào ví + thông báo; chỉ khách đó thấy trong danh sách")
    void taoVaHienThi() {
        khach();
        int tbTruoc = jdbc.queryForObject("SELECT COUNT(*) FROM thong_bao", Integer.class);
        PhieuGiamGiaDto p = moi(null, 1, List.of(k1, k2));
        assertThat(p.getMa()).matches("VC-[A-Z0-9]{6}");
        assertThat(p.getSoLuong()).isEqualTo(2);
        assertThat(p.getIdKhachHangs()).containsExactly(k1, k2);
        assertThat(p.getMoTa()).isEqualTo("Mô tả thử");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM vi_voucher WHERE id_phieu_giam_gia = ?", Integer.class, p.getId())).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM thong_bao", Integer.class)).isEqualTo(tbTruoc + 2);

        assertThat(hoaDon.phieuChoKhach(null)).noneMatch(x -> x.getId().equals(p.getId()));
        assertThat(hoaDon.phieuChoKhach(k3)).noneMatch(x -> x.getId().equals(p.getId()));
        assertThat(hoaDon.phieuChoKhach(k1)).anyMatch(x -> x.getId().equals(p.getId()));
        assertThat(hoaDon.vouchersActive()).noneMatch(x -> x.getId().equals(p.getId()));
        assertThatThrownBy(() -> hoaDon.kiemTraPhieu(p.getMa(), new BigDecimal("3000000"), k3)).hasMessageContaining("không dành cho");
        assertThatThrownBy(() -> hoaDon.kiemTraPhieu(p.getMa(), new BigDecimal("3000000"), null)).hasMessageContaining("phiếu cá nhân");
        assertThat(hoaDon.kiemTraPhieu(p.getMa(), new BigDecimal("3000000"), k1).getId()).isEqualTo(p.getId());
    }

    @Test
    @DisplayName("mỗi khách dùng 1 lần; khách khác / khách vãng lai không dùng được; hủy đơn → dùng lại được")
    void dungMotLan() {
        khach();
        PhieuGiamGiaDto p = moi(null, 1, List.of(k1, k2));
        HoaDonDto d = dat(k1, p.getMa());
        assertThat(d.getTienGiamGia()).isEqualByComparingTo("100000");
        assertThat(luot(p.getId())).isEqualTo(1);
        assertThatThrownBy(() -> dat(k1, p.getMa())).hasMessageContaining("không dành cho tài khoản này hoặc đã được dùng");
        assertThatThrownBy(() -> dat(k3, p.getMa())).hasMessageContaining("không dành cho");
        assertThatThrownBy(() -> dat(null, p.getMa())).hasMessageContaining("phiếu cá nhân");

        hoaDon.huy(d.getId(), 3);
        em.flush();
        assertThat(luot(p.getId())).isEqualTo(2);
        assertThat(dat(k1, p.getMa()).getTienGiamGia()).isEqualByComparingTo("100000");
    }

    @Test
    @DisplayName("sửa danh sách khách: bỏ khách chưa dùng (gỡ khỏi ví), thêm khách mới; số lượng = số khách chưa dùng")
    void suaDanhSach() {
        khach();
        PhieuGiamGiaDto p = moi(null, 1, List.of(k1, k2));
        dat(k1, p.getMa());
        p.setIdKhachHangs(List.of(k1, k4));
        PhieuGiamGiaDto sau = phieu.update(p);
        assertThat(sau.getIdKhachHangs()).containsExactlyInAnyOrder(k1, k4);
        assertThat(sau.getSoLuong()).isEqualTo(1);           // k1 đã dùng, k4 chưa
        assertThat(sau.getSoDaDung()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM vi_voucher WHERE id_phieu_giam_gia = ? AND id_khach_hang = ?", Integer.class, p.getId(), k2)).isZero();
        p.setIdKhachHangs(List.of());
        assertThatThrownBy(() -> phieu.update(p)).hasMessageContaining("ít nhất 1 khách");
    }

    @Test
    @DisplayName("mã nhập tay in hoa, không trùng, đúng dạng; công khai ai cũng thấy; bảng chọn khách có số đơn / tiền")
    void maVaBangKhach() {
        khach();
        PhieuGiamGiaDto p = moi("tet2027", 0, null);
        assertThat(p.getMa()).isEqualTo("TET2027");
        assertThat(p.getLoaiPhieu()).isZero();
        assertThat(hoaDon.phieuChoKhach(null)).anyMatch(x -> x.getId().equals(p.getId()));
        assertThatThrownBy(() -> moi("TET2027", 0, null)).hasMessageContaining("đã tồn tại");
        assertThatThrownBy(() -> moi("a b", 0, null)).hasMessageContaining("3–20 ký tự");
        assertThatThrownBy(() -> moi(null, 1, List.of())).hasMessageContaining("ít nhất 1 khách");
        assertThat(caNhan.khachChoChon(null, null)).isNotEmpty().allMatch(k -> k.soDon() >= 0 && k.soTien() != null);
        assertThat(caNhan.khachChoChon(LocalDate.of(1990, 1, 1), LocalDate.of(1990, 2, 1))).allMatch(k -> k.soDon() == 0);
    }
}
