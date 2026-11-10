package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UC-AD-91: báo giá hãng vận chuyển mô phỏng — tuyến, khối lượng, bảo hiểm, vùng xa, giao nhanh nội thành. */
class VanChuyenServiceTest {

    private static final LocalDate HOM_NAY = LocalDate.of(2026, 11, 10);
    private static final BigDecimal NHO = new BigDecimal("500000");   // dưới ngưỡng bảo hiểm

    private static VanChuyenService.BaoGia hang(List<VanChuyenService.BaoGia> ds, String ma) {
        return ds.stream().filter(b -> b.ma().equals(ma)).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("Tuyến theo mã tỉnh 2025, kho Hà Nội: nội tỉnh / nội miền (Bắc) / liên miền (Trung, Nam)")
    void tuyen() {
        assertThat(VanChuyenService.tuyen(1)).isEqualTo(VanChuyenService.Tuyen.NOI_TINH);
        assertThat(VanChuyenService.tuyen(31)).isEqualTo(VanChuyenService.Tuyen.NOI_MIEN);     // Hải Phòng
        assertThat(VanChuyenService.tuyen(48)).isEqualTo(VanChuyenService.Tuyen.LIEN_MIEN);    // Đà Nẵng
        assertThat(VanChuyenService.tuyen(79)).isEqualTo(VanChuyenService.Tuyen.LIEN_MIEN);    // TP.HCM
    }

    @Test
    @DisplayName("Nội thành Hà Nội 1 đôi: GHTK 22.000, GHN 25.000, Grab / Ahamove phục vụ; rẻ nhất đứng đầu")
    void noiThanh() {
        List<VanChuyenService.BaoGia> ds = VanChuyenService.tinh(1, 4, "Phường Ba Đình", NHO, 1, HOM_NAY);
        assertThat(hang(ds, "GHTK").phi()).isEqualByComparingTo("22000");
        assertThat(hang(ds, "GHN").phi()).isEqualByComparingTo("25000");
        assertThat(hang(ds, "GRAB").phucVu()).isTrue();
        assertThat(hang(ds, "AHAMOVE").phucVu()).isTrue();
        assertThat(hang(ds, "GRAB").ngayGiaoDuKien()).isEqualTo(HOM_NAY);
        assertThat(ds).allMatch(VanChuyenService.BaoGia::phucVu);
        assertThat(ds.stream().map(VanChuyenService.BaoGia::phi).toList()).isSorted();
    }

    @Test
    @DisplayName("Liên miền (TP.HCM): Grab / Ahamove không phục vụ kèm lý do, đứng cuối; GHN giao nhanh hơn GHTK")
    void lienMien() {
        List<VanChuyenService.BaoGia> ds = VanChuyenService.tinh(79, 26740, "Phường Sài Gòn", NHO, 1, HOM_NAY);
        assertThat(hang(ds, "GHTK").phi()).isEqualByComparingTo("35000");
        assertThat(hang(ds, "GHN").phi()).isEqualByComparingTo("38000");
        assertThat(hang(ds, "GRAB").phucVu()).isFalse();
        assertThat(hang(ds, "GRAB").lyDo()).contains("nội thành Hà Nội");
        assertThat(ds.subList(2, 4)).noneMatch(VanChuyenService.BaoGia::phucVu);
        assertThat(hang(ds, "GHN").ngayGiaoDuKien()).isBefore(hang(ds, "GHTK").ngayGiaoDuKien());
    }

    @Test
    @DisplayName("Xã của Hà Nội: giao nhanh không phục vụ; khối lượng 3 đôi cộng phí; đơn ≥ 1 triệu cộng 0,5% bảo hiểm")
    void xaKhoiLuongBaoHiem() {
        List<VanChuyenService.BaoGia> xa = VanChuyenService.tinh(1, 10015, "Xã Ba Vì", NHO, 1, HOM_NAY);
        assertThat(hang(xa, "AHAMOVE").phucVu()).isFalse();
        assertThat(hang(xa, "AHAMOVE").lyDo()).contains("không giao tới xã");
        // 3 đôi = 3 kg → vượt 2 kg = 4 nấc 0,5 kg × 2.500 (GHTK nội tỉnh)
        assertThat(hang(VanChuyenService.tinh(1, 4, "Phường Ba Đình", NHO, 3, HOM_NAY), "GHTK").phi()).isEqualByComparingTo("32000");
        // 2.000.000 → bảo hiểm 10.000
        assertThat(hang(VanChuyenService.tinh(1, 4, "Phường Ba Đình", new BigDecimal("2000000"), 1, HOM_NAY), "GHTK").phi())
                .isEqualByComparingTo("32000");
    }

    @Test
    @DisplayName("Vùng xa (Cao Bằng): +5.000 và thêm 1 ngày giao")
    void vungXa() {
        VanChuyenService.BaoGia b = hang(VanChuyenService.tinh(4, 1, "Phường Thục Phán", NHO, 1, HOM_NAY), "GHTK");
        assertThat(b.phi()).isEqualByComparingTo("35000");          // nội miền 30.000 + vùng xa 5.000
        assertThat(b.ngayGiaoDuKien()).isEqualTo(HOM_NAY.plusDays(3));
    }

    @Test
    @DisplayName("Dùng danh mục hành chính thật: thiếu tỉnh / phường hoặc chọn hãng không phục vụ → lỗi")
    void kiemTraDauVao() {
        VanChuyenService vc = new VanChuyenService(new DonViHanhChinhService(),
                Clock.fixed(Instant.parse("2026-11-10T03:00:00Z"), ZoneOffset.UTC));
        assertThatThrownBy(() -> vc.baoGia(null, 4, NHO, 1)).hasMessageContaining("tỉnh");
        assertThatThrownBy(() -> vc.baoGia(1, null, NHO, 1)).hasMessageContaining("phường");
        assertThat(vc.chon("ghtk", 1, 4, NHO, 1).ma()).isEqualTo("GHTK");
        assertThatThrownBy(() -> vc.chon("GRAB", 79, 26740, NHO, 1)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("không giao được");
        assertThatThrownBy(() -> vc.chon("VIETTEL", 1, 4, NHO, 1)).hasMessageContaining("không hợp lệ");
    }
}
