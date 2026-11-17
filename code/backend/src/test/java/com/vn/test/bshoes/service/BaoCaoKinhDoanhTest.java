package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.BanCham;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.Ky;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.TiLeHuy;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.TraLyDo;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.TraSanPham;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongHuy;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongLyDo;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongTien;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongTon;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongTra;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** UC-AD-65: báo cáo doanh thu theo kênh, tỉ lệ hủy / trả, hàng bán chậm, giá trị tồn. */
class BaoCaoKinhDoanhTest {

    private static BigDecimal v(long n) {
        return BigDecimal.valueOf(n);
    }

    @Test
    @DisplayName("Tổng hai kênh = doanh thu Hoàn thành trừ tiền hoàn; mỗi kênh trừ hoàn của chính nó")
    void tongHaiKenh() {
        List<Ky> ky = BaoCaoKinhDoanhService.gopKy(
                List.of(new DongTien("2026-10-01", false, v(1_000_000), 2),
                        new DongTien("2026-10-01", true, v(500_000), 1),
                        new DongTien("2026-10-03", true, v(300_000), 1)),
                List.of(new DongTien("2026-10-01", true, v(200_000), 1)));
        assertThat(ky).extracting(Ky::ky).containsExactly("2026-10-01", "2026-10-03");
        Ky k1 = ky.get(0);
        assertThat(k1.taiQuay()).isEqualByComparingTo("1000000");
        assertThat(k1.online()).isEqualByComparingTo("300000");
        assertThat(k1.doanhThu()).isEqualByComparingTo("1500000");
        assertThat(k1.hoanTra()).isEqualByComparingTo("200000");
        assertThat(k1.thuan()).isEqualByComparingTo(k1.taiQuay().add(k1.online()));
        assertThat(k1.soDonTaiQuay()).isEqualTo(2);

        Ky t = BaoCaoKinhDoanhService.tong(ky);
        assertThat(t.taiQuay().add(t.online())).isEqualByComparingTo(t.doanhThu().subtract(t.hoanTra()));
        assertThat(t.doanhThu()).isEqualByComparingTo("1800000");
        assertThat(t.thuan()).isEqualByComparingTo("1600000");
        assertThat(t.soDonOnline()).isEqualTo(2);
    }

    @Test
    @DisplayName("Kỳ chỉ có tiền hoàn (đơn mua kỳ khác bị lọc) vẫn hiện, không ra NPE")
    void kyChiCoHoan() {
        List<Ky> ky = BaoCaoKinhDoanhService.gopKy(List.of(), List.of(new DongTien("2026-09", false, v(50_000), 1)));
        assertThat(ky).singleElement().satisfies(k -> {
            assertThat(k.taiQuay()).isEqualByComparingTo("-50000");
            assertThat(k.soDonTaiQuay()).isZero();
        });
    }

    @Test
    @DisplayName("Tỉ lệ hủy từng kênh và tất cả; kênh không có đơn → 0%")
    void tiLeHuy() {
        List<TiLeHuy> h = BaoCaoKinhDoanhService.tiLeHuy(List.of(new DongHuy(true, 8, 1)));
        assertThat(h).extracting(TiLeHuy::kenh).containsExactly("Tại quầy", "Online", "Tất cả");
        assertThat(h.get(0).tiLe()).isZero();
        assertThat(h.get(1).tiLe()).isEqualTo(12.5);
        assertThat(h.get(2)).isEqualTo(new TiLeHuy("Tất cả", 8, 1, 12.5));
    }

    @Test
    @DisplayName("Trả hàng theo sản phẩm (tỉ lệ cao lên đầu) và theo lý do (lý do rỗng gộp lại)")
    void traHang() {
        List<TraSanPham> sp = BaoCaoKinhDoanhService.traTheoSanPham(List.of(
                new DongTra("Nike", 10, 1), new DongTra("Vans", 3, 1), new DongTra("Puma", 5, 0)));
        assertThat(sp).extracting(TraSanPham::tenSanPham).containsExactly("Vans", "Nike", "Puma");
        assertThat(sp.get(0).tiLe()).isEqualTo(33.3);

        List<TraLyDo> ld = BaoCaoKinhDoanhService.traTheoLyDo(List.of(
                new DongLyDo("Sai size", 2, 2), new DongLyDo(null, 1, 1), new DongLyDo("  ", 2, 1),
                new DongLyDo("Lỗi keo", 1, 1)));
        assertThat(ld).extracting(TraLyDo::lyDo).containsExactly(BaoCaoKinhDoanhService.KHONG_LY_DO, "Sai size", "Lỗi keo");
        assertThat(ld.get(0).soLuong()).isEqualTo(3);
        assertThat(ld.get(0).soPhieu()).isEqualTo(2);
    }

    @Test
    @DisplayName("Bán chậm: bỏ hết hàng, bán ít trước, lâu chưa bán trước; chưa bán bao giờ tính từ ngày tạo")
    void banCham() {
        LocalDate hom = LocalDate.of(2026, 10, 29);
        List<DongTon> rows = List.of(
                new DongTon(1, "A", "Nike", "Đen", "40", 5, v(1_000_000), v(600_000), 3, LocalDate.of(2026, 10, 20), LocalDate.of(2026, 1, 1)),
                new DongTon(2, "B", "Vans", "Trắng", "41", 4, v(800_000), null, 0, LocalDate.of(2026, 9, 29), LocalDate.of(2026, 1, 1)),
                new DongTon(3, "C", "Puma", "Đỏ", "42", 2, v(900_000), v(500_000), 0, null, LocalDate.of(2026, 6, 1)),
                new DongTon(4, "D", "Adidas", "Xanh", "43", 0, v(2_000_000), v(1_000_000), 0, null, LocalDate.of(2025, 1, 1)));
        List<BanCham> bc = BaoCaoKinhDoanhService.banCham(rows, hom, 2);
        assertThat(bc).extracting(BanCham::sku).containsExactly("C", "B");
        assertThat(bc.get(0).soNgayChuaBan()).isEqualTo(150);
        assertThat(bc.get(1).soNgayChuaBan()).isEqualTo(30);
        assertThat(bc.get(1).giaTriTon()).isEqualByComparingTo("3200000");

        BaoCaoKinhDoanhDto.TonKho t = BaoCaoKinhDoanhService.tonKho(rows);
        assertThat(t.soLuong()).isEqualTo(11);
        assertThat(t.giaTriGiaBan()).isEqualByComparingTo("10000000");   // 5tr + 3,2tr + 1,8tr
        assertThat(t.giaTriGiaNhap()).isEqualByComparingTo("4000000");   // 3tr + 1tr, B thiếu giá nhập
        assertThat(t.soThieuGiaNhap()).isEqualTo(1);
    }

    @Test
    @DisplayName("Khoảng ngày nửa mở [tu, den+1) theo giờ VN (mốc UTC); nhóm tháng; từ > đến bị chặn")
    void khoangNgay() {
        BaoCaoKinhDoanhReader r = mock(BaoCaoKinhDoanhReader.class);
        when(r.doanhThu(any(), any(), anyBoolean())).thenReturn(List.of());
        BaoCaoKinhDoanhService s = new BaoCaoKinhDoanhService(r);
        BaoCaoKinhDoanhDto d = s.baoCao(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 29), "thang", LocalDate.of(2026, 10, 29));
        assertThat(d.nhom()).isEqualTo("thang");
        // #181: nửa đêm giờ VN, CSDL lưu UTC → lùi 7 giờ
        verify(r).doanhThu(eq(Timestamp.valueOf("2026-09-30 17:00:00")), eq(Timestamp.valueOf("2026-10-29 17:00:00")), eq(true));
        assertThat(d.tong().thuan()).isEqualByComparingTo("0");
        assertThatThrownBy(() -> s.baoCao(LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 1), "ngay", LocalDate.now()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
