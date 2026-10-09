package com.vn.test.bshoes.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Trạng thái biến thể theo CSDL mới: 0 Ngừng bán, 1 Đang bán, 2 Hết hàng, 3 Đặt trước. */
class SanPhamChiTietTrangThaiTest {

    private static SanPhamChiTiet bienThe(String gia, int ton, Integer trangThai) {
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setDonGia(gia == null ? null : new BigDecimal(gia));
        v.setSoLuongTon(ton);
        v.setTrangThai(trangThai);
        return v;
    }

    @Test
    void taoMoiCoGiaCoHangThiDangBan() {
        SanPhamChiTiet v = bienThe("500000", 5, null);
        v.moBanKhiDuDieuKien();
        assertEquals(TrangThaiBienThe.DANG_BAN, v.getTrangThai());
    }

    @Test
    void taoMoiCoGiaTonKhongThiHetHang() {
        SanPhamChiTiet v = bienThe("500000", 0, TrangThaiBienThe.DANG_BAN);
        v.moBanKhiDuDieuKien();
        assertEquals(TrangThaiBienThe.HET_HANG, v.getTrangThai());
    }

    @Test
    void taoMoiChonDatTruocThiGiuDatTruoc() {
        SanPhamChiTiet v = bienThe("500000", 0, TrangThaiBienThe.DAT_TRUOC);
        v.moBanKhiDuDieuKien();
        assertEquals(TrangThaiBienThe.DAT_TRUOC, v.getTrangThai());
    }

    @Test
    void khongCoGiaThiNgungBan() {
        SanPhamChiTiet v = bienThe(null, 5, TrangThaiBienThe.DANG_BAN);
        v.moBanKhiDuDieuKien();
        assertEquals(TrangThaiBienThe.NGUNG_BAN, v.getTrangThai());

        SanPhamChiTiet u = bienThe("0", 5, TrangThaiBienThe.DAT_TRUOC);
        u.dongBanKhiMatGia();
        assertEquals(TrangThaiBienThe.NGUNG_BAN, u.getTrangThai());
    }

    @Test
    void capNhatHetHangKhongTuNgungBan() {
        SanPhamChiTiet v = bienThe("500000", 0, TrangThaiBienThe.DANG_BAN);
        v.dongBanKhiMatGia();
        assertEquals(TrangThaiBienThe.DANG_BAN, v.getTrangThai());
    }
}
