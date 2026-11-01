package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-AD-43: đánh giá từng dòng giỏ hàng theo tồn / trạng thái / giá hiện tại. */
class GioHangKiemTraServiceTest {

    private static SanPhamChiTiet bt(int ton, Integer trangThai, String gia) {
        SanPham sp = new SanPham();
        sp.setId(1);
        sp.setMaSanPham("SP001");
        sp.setTenSanPham("Nike Air Force 1 White");
        sp.setTrangThaiXoa(false);
        MauSac m = new MauSac();
        m.setTenMauSac("Trắng");
        KichCo k = new KichCo();
        k.setTenKichCo("40");
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setId(7);
        v.setIdSanPham(sp);
        v.setIdMauSac(m);
        v.setIdKichCo(k);
        v.setSoLuongTon(ton);
        v.setTrangThai(trangThai);
        v.setTrangThaiXoa(false);
        v.setDonGia(new BigDecimal(gia));
        return v;
    }

    private static GioHangKiemTraService.KetQua dg(int sl, SanPhamChiTiet v, GiaBanService.GiaApDung km) {
        return GioHangKiemTraService.danhGia(new GioHangKiemTraService.Dong(7, sl), v, km);
    }

    @Test
    @DisplayName("Còn đủ hàng: mua được, giá hiện tại, kèm tên / màu / size / mã sản phẩm")
    void conHang() {
        GioHangKiemTraService.KetQua r = dg(2, bt(5, 1, "2890000"), null);
        assertThat(r.muaDuoc()).isTrue();
        assertThat(r.lyDo()).isNull();
        assertThat(r.ton()).isEqualTo(5);
        assertThat(r.giaBan()).isEqualByComparingTo("2890000");
        assertThat(r.ten()).isEqualTo("Nike Air Force 1 White");
        assertThat(r.mau()).isEqualTo("Trắng");
        assertThat(r.size()).isEqualTo("40");
        assertThat(r.maSanPham()).isEqualTo("SP001");
    }

    @Test
    @DisplayName("Kịch bản còn 1 sản phẩm, khách khác đã mua hết: Hết hàng, không mua được, gợi ý đặt trước")
    void hetHang() {
        GioHangKiemTraService.KetQua r = dg(1, bt(0, 1, "2890000"), null);
        assertThat(r.muaDuoc()).isFalse();
        assertThat(r.lyDo()).isEqualTo(GioHangKiemTraService.HET_HANG);
        assertThat(r.datTruocDuoc()).isTrue();
        assertThat(dg(1, bt(3, 2, "1"), null).lyDo()).isEqualTo(GioHangKiemTraService.HET_HANG);
    }

    @Test
    @DisplayName("Số lượng vượt tồn: vẫn mua được (giỏ tự giảm), báo VUOT_TON")
    void vuotTon() {
        GioHangKiemTraService.KetQua r = dg(5, bt(2, 1, "1000"), null);
        assertThat(r.muaDuoc()).isTrue();
        assertThat(r.lyDo()).isEqualTo(GioHangKiemTraService.VUOT_TON);
        assertThat(r.ton()).isEqualTo(2);
    }

    @Test
    @DisplayName("Ngừng bán / ẩn / không tồn tại: không mua được; hàng đặt trước: chỉ đặt trước")
    void khongBan() {
        assertThat(dg(1, bt(5, 0, "1"), null).lyDo()).isEqualTo(GioHangKiemTraService.NGUNG_BAN);
        SanPhamChiTiet an = bt(5, 1, "1");
        an.setTrangThaiXoa(true);
        assertThat(dg(1, an, null).muaDuoc()).isFalse();
        SanPhamChiTiet spAn = bt(5, 1, "1");
        spAn.getIdSanPham().setTrangThaiXoa(true);
        assertThat(dg(1, spAn, null).lyDo()).isEqualTo(GioHangKiemTraService.NGUNG_BAN);
        assertThat(dg(1, null, null).lyDo()).isEqualTo(GioHangKiemTraService.NGUNG_BAN);
        GioHangKiemTraService.KetQua dt = dg(1, bt(0, 3, "1"), null);
        assertThat(dt.lyDo()).isEqualTo(GioHangKiemTraService.DAT_TRUOC);
        assertThat(dt.datTruocDuoc()).isTrue();
        assertThat(dt.muaDuoc()).isFalse();
    }

    @Test
    @DisplayName("Giá bán = giá chương trình giảm giá nếu thấp hơn đơn giá")
    void giaKhuyenMai() {
        GiaBanService.GiaApDung km = new GiaBanService.GiaApDung(1, "CT1", "Flash", new BigDecimal("2890000"), new BigDecimal("2601000"));
        GioHangKiemTraService.KetQua r = dg(1, bt(5, 1, "2890000"), km);
        assertThat(r.gia()).isEqualByComparingTo("2890000");
        assertThat(r.giaBan()).isEqualByComparingTo("2601000");
    }
}
