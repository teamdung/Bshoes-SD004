package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.FlashSaleDto;
import com.vn.test.bshoes.entity.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-AD-55: gom chương trình cho khối Flash Sale, % giảm, số suất còn lại. */
class FlashSaleServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-29T05:00:00Z");

    private static ChuongTrinhGiamGia ct(int id, String ten, Instant batDau, Instant ketThuc) {
        ChuongTrinhGiamGia c = new ChuongTrinhGiamGia();
        c.setId(id);
        c.setMaChuongTrinh("CT" + id);
        c.setTenChuongTrinh(ten);
        c.setThoiGianBatDau(batDau);
        c.setThoiGianKetThuc(ketThuc);
        return c;
    }

    private static ChuongTrinhGiamGiaSpct dong(ChuongTrinhGiamGia c, int idSpct, String goc, String sau, Integer gioiHan, int daBan) {
        SanPham sp = new SanPham();
        sp.setId(100 + idSpct);
        sp.setTenSanPham("Giày " + idSpct);
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setId(idSpct);
        v.setIdSanPham(sp);
        v.setSoLuongTon(9);
        v.setImageUrl("/images/" + idSpct + ".png");
        ChuongTrinhGiamGiaSpct l = new ChuongTrinhGiamGiaSpct();
        l.setIdChuongTrinh(c);
        l.setIdSanPhamChiTiet(v);
        l.setGiaGoc(new BigDecimal(goc));
        l.setGiaSauGiam(new BigDecimal(sau));
        l.setGioiHanSoLuong(gioiHan);
        l.setSoLuongDaBan(daBan);
        return l;
    }

    private static FlashSaleDto tongHop(List<ChuongTrinhGiamGiaSpct> ds) throws Exception {
        Method m = FlashSaleService.class.getDeclaredMethod("tongHop", List.class, Instant.class);
        m.setAccessible(true);
        return (FlashSaleDto) m.invoke(null, ds, NOW);
    }

    private static int phanTram(String goc, String sau) throws Exception {
        Method m = FlashSaleService.class.getDeclaredMethod("phanTram", BigDecimal.class, BigDecimal.class);
        m.setAccessible(true);
        return (int) m.invoke(null, goc == null ? null : new BigDecimal(goc), sau == null ? null : new BigDecimal(sau));
    }

    @Test
    @DisplayName("Đang chạy xếp trước (kết thúc sớm trước), sắp chạy xếp sau; gom đúng hàng theo chương trình")
    void thuTu() throws Exception {
        ChuongTrinhGiamGia lau = ct(1, "Cả năm", NOW.minus(Duration.ofDays(30)), NOW.plus(Duration.ofDays(60)));
        ChuongTrinhGiamGia gap = ct(2, "Cuối tuần", NOW.minus(Duration.ofHours(1)), NOW.plus(Duration.ofHours(5)));
        ChuongTrinhGiamGia sap = ct(3, "Sắp tới", NOW.plus(Duration.ofDays(2)), NOW.plus(Duration.ofDays(3)));
        FlashSaleDto r = tongHop(List.of(
                dong(lau, 1, "1000000", "900000", 20, 0),
                dong(sap, 2, "1000000", "500000", null, 0),
                dong(gap, 3, "2000000", "1500000", 10, 4),
                dong(lau, 4, "1000000", "800000", null, 0)));
        assertThat(r.getGioServer()).isEqualTo(NOW);
        assertThat(r.getChuongTrinh()).extracting(FlashSaleDto.ChuongTrinh::getTen).containsExactly("Cuối tuần", "Cả năm", "Sắp tới");
        assertThat(r.getChuongTrinh()).extracting(FlashSaleDto.ChuongTrinh::isDangChay).containsExactly(true, true, false);
        assertThat(r.getChuongTrinh().get(1).getHang()).extracting(FlashSaleDto.Hang::getIdSanPhamChiTiet).containsExactly(1, 4);
        assertThat(r.getChuongTrinh().get(1).getPhanTramToiDa()).isEqualTo(20);
        assertThat(r.getChuongTrinh().get(2).getPhanTramToiDa()).isEqualTo(50);
    }

    @Test
    @DisplayName("Suất: còn lại = giới hạn − đã bán (không âm); không giới hạn thì null; hết suất xuống cuối")
    void suat() throws Exception {
        ChuongTrinhGiamGia c = ct(1, "A", NOW.minusSeconds(60), NOW.plusSeconds(3600));
        FlashSaleDto r = tongHop(List.of(
                dong(c, 1, "100", "90", 5, 5),
                dong(c, 2, "100", "90", 5, 7),
                dong(c, 3, "100", "90", null, 3),
                dong(c, 4, "100", "90", 10, 4)));
        List<FlashSaleDto.Hang> h = r.getChuongTrinh().get(0).getHang();
        assertThat(h).extracting(FlashSaleDto.Hang::getIdSanPhamChiTiet).containsExactly(3, 4, 1, 2);
        assertThat(h).extracting(FlashSaleDto.Hang::getConLai).containsExactly(null, 6, 0, 0);
        assertThat(h.get(0).getDaBan()).isEqualTo(3);
        assertThat(h.get(0).getIdSanPham()).isEqualTo(103);
        assertThat(h.get(0).getImageUrl()).isEqualTo("/images/3.png");
    }

    @Test
    @DisplayName("Mỗi chương trình tối đa 20 hàng; danh sách rỗng thì không có chương trình")
    void gioiHan() throws Exception {
        ChuongTrinhGiamGia c = ct(1, "A", NOW.minusSeconds(60), NOW.plusSeconds(3600));
        List<ChuongTrinhGiamGiaSpct> ds = new ArrayList<>();
        for (int i = 1; i <= 25; i++) ds.add(dong(c, i, "100", "90", null, 0));
        assertThat(tongHop(ds).getChuongTrinh().get(0).getHang()).hasSize(20);
        assertThat(tongHop(List.of()).getChuongTrinh()).isEmpty();
    }

    @Test
    @DisplayName("% giảm làm tròn, tối thiểu 1; không giảm hoặc dữ liệu sai là 0")
    void phanTramGiam() throws Exception {
        assertThat(phanTram("2890000", "2601000")).isEqualTo(10);
        assertThat(phanTram("2790000", "2371500")).isEqualTo(15);
        assertThat(phanTram("1000", "999")).isEqualTo(1);
        assertThat(phanTram("1000", "1000")).isZero();
        assertThat(phanTram("1000", "1200")).isZero();
        assertThat(phanTram("0", "0")).isZero();
        assertThat(phanTram(null, "10")).isZero();
    }
}
