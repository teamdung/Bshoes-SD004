package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.MocThoiGianDto;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.LichSuHoaDon;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.entity.PhieuTraHang;
import com.vn.test.bshoes.entity.PhuongThucThanhToan;
import com.vn.test.bshoes.entity.ThanhToanHoaDon;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.LichSuHoaDonRepository;
import com.vn.test.bshoes.repository.PhieuTraHangRepository;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/** UC-AD-50: dòng thời gian trạng thái đơn cho khách. */
class DongThoiGianServiceTest {

    private static final Instant T0 = Instant.parse("2026-10-20T03:00:00Z");

    private static HoaDon don(boolean online) {
        HoaDon h = new HoaDon();
        h.setId(9);
        h.setMaHoaDon("HD9");
        h.setLoaiHoaDon(online);
        h.setNgayTao(T0);
        h.setSoDienThoai("0912345678");
        return h;
    }

    private static LichSuHoaDon ls(int cu, int moi, long phut, String nguoiTao) {
        LichSuHoaDon l = new LichSuHoaDon();
        l.setTrangThaiCu(cu);
        l.setTrangThaiMoi(moi);
        l.setThoiGianThayDoi(T0.plusSeconds(phut * 60));
        l.setNguoiTao(nguoiTao);
        NhanVien nv = new NhanVien();
        nv.setTenNhanVien(nguoiTao);
        l.setIdNhanVien(nv);
        l.setGhiChu("ghi chú nội bộ: khách khó tính");
        return l;
    }

    private static ThanhToanHoaDon tt(String ma, int trangThai, long so, long phut, String ghiChu) {
        ThanhToanHoaDon t = new ThanhToanHoaDon();
        t.setIdPhuongThucThanhToan(new PhuongThucThanhToan(null, ma, ma, true, false));
        t.setTrangThai(trangThai);
        t.setSoTien(BigDecimal.valueOf(so));
        t.setThoiGianThanhToan(T0.plusSeconds(phut * 60));
        t.setGhiChu(ghiChu);
        return t;
    }

    @Test
    @DisplayName("Đơn online COD: Đặt hàng → Đã xác nhận → Đang giao → Đã giao + thu COD, đúng thứ tự và giờ")
    void donOnlineDayDu() {
        List<MocThoiGianDto> m = DongThoiGianService.dung(don(true),
                List.of(ls(0, 1, 10, "Nguyễn Văn Admin"), ls(1, 2, 60, "Nguyễn Văn Admin"), ls(2, 3, 300, "Khách hàng")),
                List.of(tt("CASH", ThanhToanHoaDon.THANH_CONG, 1_590_000, 300, "Thu COD")),
                List.of(), ZoneOffset.UTC);

        assertThat(m).extracting(MocThoiGianDto::tieuDe)
                .containsExactly("Đặt hàng", "Đã xác nhận", "Đang giao", "Đã giao", "Đã thu tiền khi giao (COD)");
        assertThat(m.get(0).thoiGian()).isEqualTo("2026-10-20T03:00:00Z");
        assertThat(m.get(3).thoiGian()).isEqualTo("2026-10-20T08:00:00Z");
        assertThat(m.get(4).moTa()).isEqualTo("1.590.000 ₫");
    }

    @Test
    @DisplayName("Giao xong và thu COD trong cùng một giây: 'Đã giao' đứng trước mốc thu tiền")
    void cungGiayTrangThaiTruoc() {
        LichSuHoaDon giao = ls(2, 3, 300, "Khách hàng");
        giao.setThoiGianThayDoi(T0.plusSeconds(300 * 60).plusMillis(400));
        ThanhToanHoaDon cod = tt("CASH", ThanhToanHoaDon.THANH_CONG, 1_590_000, 300, null);
        cod.setThoiGianThanhToan(T0.plusSeconds(300 * 60).plusMillis(100));
        List<MocThoiGianDto> m = DongThoiGianService.dung(don(true), List.of(giao), List.of(cod), List.of(), ZoneOffset.UTC);
        assertThat(m).extracting(MocThoiGianDto::tieuDe).containsExactly("Đặt hàng", "Đã giao", "Đã thu tiền khi giao (COD)");
    }

    @Test
    @DisplayName("Không lộ tên nhân viên hay ghi chú nội bộ")
    void khongLoThongTinNoiBo() {
        List<MocThoiGianDto> m = DongThoiGianService.dung(don(true), List.of(ls(0, 1, 10, "Nguyễn Văn Admin")), List.of(), List.of(), ZoneOffset.UTC);
        assertThat(m.toString()).doesNotContain("Admin").doesNotContain("khó tính").doesNotContain("nội bộ");
    }

    @Test
    @DisplayName("Đơn đặt trước hiện mốc cọc; chuyển khoản / VNPay có mốc riêng")
    void mocCocVaThanhToan() {
        List<MocThoiGianDto> m = DongThoiGianService.dung(don(true), List.of(),
                List.of(tt("BANK", ThanhToanHoaDon.THANH_CONG, 500_000, 1, "Tiền cọc phiếu đặt trước DT3"),
                        tt("VNPAY", ThanhToanHoaDon.THANH_CONG, 1_000_000, 30, null),
                        tt("BANK", ThanhToanHoaDon.CHO_THANH_TOAN, 9, 40, null)),
                List.of(), ZoneOffset.UTC);
        assertThat(m).extracting(MocThoiGianDto::tieuDe).containsExactly("Đặt hàng", "Đã nhận cọc", "Đã thanh toán VNPay");
        assertThat(m.get(1).moTa()).isEqualTo("500.000 ₫");
    }

    @Test
    @DisplayName("Tự hủy quá hạn ghi rõ hệ thống; hủy có hoàn tiền ghi số đã hoàn; trả hàng sau Hoàn thành gọi là Đã trả hàng")
    void huyVaTraHang() {
        List<MocThoiGianDto> tuHuy = DongThoiGianService.dung(don(true), List.of(ls(0, 4, 1440, "Hệ thống")), List.of(), List.of(), ZoneOffset.UTC);
        assertThat(tuHuy.get(1).tieuDe()).isEqualTo("Đã hủy");
        assertThat(tuHuy.get(1).moTa()).contains("hệ thống tự hủy");

        List<MocThoiGianDto> tra = DongThoiGianService.dung(don(false), List.of(ls(0, 3, 0, "NV"), ls(3, 4, 60, "NV")),
                List.of(tt("CASH", ThanhToanHoaDon.HOAN_TIEN, 800_000, 0, null)), List.of(), ZoneOffset.UTC);
        assertThat(tra).extracting(MocThoiGianDto::tieuDe).containsSubsequence("Tạo hóa đơn tại quầy", "Hoàn thành", "Đã trả hàng");
        assertThat(tra.stream().filter(x -> x.tieuDe().equals("Đã trả hàng")).findFirst().orElseThrow().moTa()).contains("đã hoàn 800.000 ₫");
    }

    @Test
    @DisplayName("Mốc đổi trả: gửi yêu cầu, được chấp nhận, đã xử lý hoàn tiền (giờ phiếu quy đổi theo múi giờ)")
    void mocDoiTra() {
        PhieuTraHang p = new PhieuTraHang();
        p.setMaPhieuTra("PT1");
        p.setLoaiPhieu(0);
        p.setNgayYeuCau(LocalDateTime.of(2026, 10, 21, 10, 0));
        p.setNgayDuyet(LocalDateTime.of(2026, 10, 21, 11, 0));
        p.setKetQuaDuyet(true);
        p.setNgayXuLy(LocalDateTime.of(2026, 10, 21, 12, 0));
        p.setTrangThai(4);
        p.setHinhThucXuLy(2);
        p.setSoTienHoan(BigDecimal.valueOf(300_000));
        List<MocThoiGianDto> m = DongThoiGianService.dung(don(true), List.of(), List.of(), List.of(p), ZoneOffset.ofHours(7));
        assertThat(m).extracting(MocThoiGianDto::tieuDe).containsExactly("Đặt hàng", "Gửi yêu cầu trả hàng",
                "Yêu cầu trả hàng được chấp nhận", "Đã xử lý yêu cầu trả hàng — hoàn 300.000 ₫");
        assertThat(m.get(1).thoiGian()).isEqualTo("2026-10-21T03:00:00Z");
    }

    @Test
    @DisplayName("Không phải chủ đơn → không xem được")
    void chuDon() {
        HoaDonRepository hRepo = mock(HoaDonRepository.class);
        HoaDon h = don(true);
        KhachHang kh = new KhachHang();
        kh.setId(5);
        h.setIdKhachHang(kh);
        when(hRepo.findById(9)).thenReturn(Optional.of(h));
        DongThoiGianService s = new DongThoiGianService(hRepo, mock(LichSuHoaDonRepository.class),
                mock(ThanhToanHoaDonRepository.class), mock(PhieuTraHangRepository.class));
        assertThatThrownBy(() -> s.choKhach(9, x -> false)).isInstanceOf(IllegalArgumentException.class);
        assertThat(s.choKhach(9, x -> "0912345678".equals(x.getSoDienThoai()))).isNotEmpty();
    }
}
