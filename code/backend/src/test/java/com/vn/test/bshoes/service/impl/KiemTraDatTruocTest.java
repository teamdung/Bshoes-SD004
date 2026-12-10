package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.entity.TrangThaiBienThe;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** #275: validate hàng Đặt trước khi thêm / sửa biến thể. */
class KiemTraDatTruocTest {

    static final LocalDate HOM_NAY = LocalDate.of(2026, 12, 10);

    static SanPhamChiTiet bt(Integer trangThai, String raMat, String coHang) {
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setTrangThai(trangThai);
        v.setNgayDuKienRaMat(raMat == null ? null : LocalDate.parse(raMat).atStartOfDay());
        v.setNgayDuKienCoHang(coHang == null ? null : LocalDate.parse(coHang).atStartOfDay());
        return v;
    }

    static void kiem(SanPhamChiTiet v, Integer ttCu, String raMatCu) {
        SanPhamChiTietServiceImpl.kiemTraDatTruoc(v, ttCu, raMatCu == null ? null : LocalDate.parse(raMatCu).atStartOfDay(), HOM_NAY);
    }

    @Test
    @DisplayName("Chuyển sang Đặt trước: bắt buộc ngày ra mắt, phải sau hôm nay (hôm nay / quá khứ bị chặn)")
    void chuyenSangDatTruoc() {
        int dt = TrangThaiBienThe.DAT_TRUOC, ban = TrangThaiBienThe.DANG_BAN;
        assertThatThrownBy(() -> kiem(bt(dt, null, null), ban, null)).hasMessageContaining("phải có ngày dự kiến ra mắt");
        assertThatThrownBy(() -> kiem(bt(dt, "2026-12-10", null), ban, null)).hasMessageContaining("phải sau hôm nay (10/12/2026)");
        assertThatThrownBy(() -> kiem(bt(dt, "2026-12-01", null), null, null)).hasMessageContaining("phải sau hôm nay");
        assertThatCode(() -> kiem(bt(dt, "2026-12-11", null), ban, null)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Đặt trước đổi ngày ra mắt về hôm nay / quá khứ → chặn; không đổi ngày (sửa giá / tồn) → không kiểm")
    void doiNgay() {
        int dt = TrangThaiBienThe.DAT_TRUOC;
        assertThatThrownBy(() -> kiem(bt(dt, "2026-12-09", null), dt, "2026-12-20")).hasMessageContaining("phải sau hôm nay");
        assertThatCode(() -> kiem(bt(dt, "2026-11-25", null), dt, "2026-11-25")).doesNotThrowAnyException();
        assertThatCode(() -> kiem(bt(dt, "2027-01-05", null), dt, "2026-11-25")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Ngày có hàng trước ngày ra mắt → chặn (mọi trạng thái); hàng thường không cần ngày ra mắt")
    void ngayCoHang() {
        assertThatThrownBy(() -> kiem(bt(TrangThaiBienThe.DAT_TRUOC, "2026-12-20", "2026-12-15"), null, null)).hasMessageContaining("có hàng không được trước");
        assertThatThrownBy(() -> kiem(bt(TrangThaiBienThe.DANG_BAN, "2026-12-20", "2026-12-15"), null, null)).hasMessageContaining("có hàng không được trước");
        assertThatCode(() -> kiem(bt(TrangThaiBienThe.DANG_BAN, null, null), null, null)).doesNotThrowAnyException();
        assertThatCode(() -> kiem(bt(TrangThaiBienThe.DANG_BAN, "2026-11-01", null), null, null)).doesNotThrowAnyException();
    }
}
