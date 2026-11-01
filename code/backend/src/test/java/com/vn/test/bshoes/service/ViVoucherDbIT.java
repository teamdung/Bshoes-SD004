package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UC-AD-54 trên SQL Server thật: ví voucher, mã freeship, một đơn 1 mã giảm giá + 1 mã freeship.
 * Chạy: {@code ./mvnw test -Dtest=ViVoucherDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ViVoucherDbIT {

    @Autowired ViVoucherService vi;
    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;

    private int phieu(String ma) {
        return jdbc.queryForObject("SELECT id_phieu_giam_gia FROM phieu_giam_gia WHERE ma_phieu_giam = ?", Integer.class, ma);
    }

    private int luot(String ma) {
        return jdbc.queryForObject("SELECT so_luong FROM phieu_giam_gia WHERE ma_phieu_giam = ?", Integer.class, ma);
    }

    private static List<String> ma(List<PhieuGiamGiaDto> ds) {
        return ds.stream().map(PhieuGiamGiaDto::getMa).toList();
    }

    private HoaDonDto datDon(String maGiam, String maShip) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách thử voucher");
        r.setSoDienThoai("0912345678");
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setMaPhieuGiamGia(maGiam);
        r.setMaPhieuFreeship(maShip);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(jdbc.queryForObject("SELECT id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE sku = 'AF1-WHT-40'", Integer.class));
        it.setSoLuong(1);
        r.setItems(List.of(it));
        return hoaDon.datHangOnline(r);
    }

    @Test
    @DisplayName("Lưu mã vào ví (không trùng), bỏ khỏi ví; mã đã hết hạn không lưu được")
    void luuVaBo() {
        vi.luu(1, phieu("SALE100"));
        List<PhieuGiamGiaDto> r = vi.luu(1, phieu("FREESHIP"));
        assertThat(ma(r)).containsExactly("FREESHIP", "SALE100");
        assertThat(r.get(0).getLoai()).isEqualTo(2);
        assertThat(r).allMatch(PhieuGiamGiaDto::getConHieuLuc);
        assertThat(ma(vi.luu(1, phieu("SALE100")))).hasSize(2);
        assertThat(ma(vi.xoa(1, phieu("SALE100")))).containsExactly("FREESHIP");
        assertThatThrownBy(() -> vi.luu(1, phieu("HE2026"))).hasMessageContaining("hết hạn");
        assertThat(vi.lay(2)).isEmpty();
    }

    @Test
    @DisplayName("Mã trong ví hết lượt / hết hạn → conHieuLuc = false kèm lý do, xếp sau mã còn dùng được")
    void hetHan() {
        vi.luu(1, phieu("SALE10"));
        vi.luu(1, phieu("VIP300"));
        jdbc.update("UPDATE phieu_giam_gia SET so_luong = 0 WHERE ma_phieu_giam = 'VIP300'");
        jdbc.update("INSERT INTO vi_voucher (id_khach_hang, id_phieu_giam_gia) VALUES (1, ?)", phieu("HE2026"));
        em.clear();
        List<PhieuGiamGiaDto> r = vi.lay(1);
        assertThat(ma(r).get(0)).isEqualTo("SALE10");
        assertThat(r.get(0).getConHieuLuc()).isTrue();
        assertThat(r.subList(1, 3)).noneMatch(PhieuGiamGiaDto::getConHieuLuc);
        assertThat(r.stream().filter(d -> d.getMa().equals("VIP300")).findFirst().orElseThrow().getLyDo()).contains("hết lượt");
        assertThat(r.stream().filter(d -> d.getMa().equals("HE2026")).findFirst().orElseThrow().getLyDo()).contains("hết hạn");
    }

    @Test
    @DisplayName("Một đơn dùng 1 mã giảm giá + 1 mã freeship: giảm tiền hàng và phí ship, mỗi mã trừ 1 lượt")
    void haiMa() {
        int luotGiam = luot("SALE100"), luotShip = luot("FREESHIP");
        HoaDonDto khongMa = datDon(null, null);
        BigDecimal phiGoc = khongMa.getPhiShip();
        assertThat(phiGoc).isPositive();

        HoaDonDto d = datDon("SALE100", "FREESHIP");
        BigDecimal giamShip = phiGoc.min(new BigDecimal("30000"));
        assertThat(d.getTienGiamGia()).isEqualByComparingTo("100000");
        assertThat(d.getTienGiamPhiShip()).isEqualByComparingTo(giamShip);
        assertThat(d.getPhiShip()).isEqualByComparingTo(phiGoc.subtract(giamShip));
        assertThat(d.getMaPhieuFreeship()).isEqualTo("FREESHIP");
        assertThat(d.getTongTien()).isEqualByComparingTo(d.getTongTienBanDau().subtract(new BigDecimal("100000")).add(d.getPhiShip()));
        assertThat(luot("SALE100")).isEqualTo(luotGiam - 1);
        assertThat(luot("FREESHIP")).isEqualTo(luotShip - 1);
    }

    @Test
    @DisplayName("Mã freeship không dùng ở ô mã giảm giá và ngược lại")
    void sai() {
        assertThatThrownBy(() -> datDon("FREESHIP", null)).hasMessageContaining("miễn phí vận chuyển");
        assertThatThrownBy(() -> datDon(null, "SALE100")).hasMessageContaining("không phải mã miễn phí vận chuyển");
        jdbc.update("UPDATE phieu_giam_gia SET don_toi_thieu = 5000000 WHERE ma_phieu_giam = 'FREESHIP50'");
        em.clear();
        assertThatThrownBy(() -> datDon(null, "FREESHIP50")).hasMessageContaining("Đơn tối thiểu");
    }
}
