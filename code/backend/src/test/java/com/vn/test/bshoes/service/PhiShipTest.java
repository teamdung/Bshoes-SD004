package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.entity.BangPhiShip;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.PhieuGiamGia;
import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.repository.BangPhiShipRepository;
import com.vn.test.bshoes.repository.HoaDonChiTietRepository;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.LichSuHoaDonRepository;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.PhieuGiamGiaRepository;
import com.vn.test.bshoes.repository.PhuongThucThanhToanRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import com.vn.test.bshoes.service.PhiShipService.BaoGia;
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UC-AD-39: phí vận chuyển theo vùng, miễn phí theo ngưỡng, ngày giao dự kiến, tổng tiền có phí ship. */
class PhiShipTest {

    private static final LocalDate HOM_NAY = LocalDate.of(2026, 10, 29);

    private static List<BangPhiShip> bang() {
        BigDecimal nguong = new BigDecimal("3000000");
        return List.of(
                new BangPhiShip("NOI_THANH", "Nội thành Hà Nội", 1, "Hà Nội", "Ba Đình, Hoàn Kiếm, Cầu Giấy, Hà Đông",
                        new BigDecimal("20000"), nguong, 1),
                new BangPhiShip("NGOAI_THANH", "Ngoại thành Hà Nội", 2, "Hà Nội", null, new BigDecimal("30000"), nguong, 2),
                new BangPhiShip("TINH_KHAC", "Tỉnh / thành khác", 3, null, null, new BigDecimal("40000"), nguong, 4));
    }

    private static String vung(String diaChi) {
        BangPhiShip v = PhiShipService.chonVung(diaChi, bang());
        return v == null ? null : v.getMaVung();
    }

    @Test
    @DisplayName("Vùng theo địa chỉ: không phân biệt dấu / hoa thường, khớp nguyên từ, thiếu tỉnh thì là tỉnh khác")
    void chonVung() {
        assertThat(vung("12 Trần Thái Tông, Cầu Giấy, Hà Nội")).isEqualTo("NOI_THANH");
        assertThat(vung("5 phố Huế, phuong hoan kiem, HA NOI")).isEqualTo("NOI_THANH");
        assertThat(vung("Thôn 3, xã Sóc Sơn, Hà Nội")).isEqualTo("NGOAI_THANH");
        // "Ba Đình" của tỉnh khác không phải nội thành Hà Nội
        assertThat(vung("Phường Ba Đình, Thanh Hóa")).isEqualTo("TINH_KHAC");
        // khớp nguyên từ: "Đông Anh" không bị nhận là "Hà Đông"
        assertThat(vung("Xã Đông Anh, Hà Nội")).isEqualTo("NGOAI_THANH");
        assertThat(vung("12 Lê Lợi, Quận 1, TP Hồ Chí Minh")).isEqualTo("TINH_KHAC");
        assertThat(vung("12 Trần Thái Tông")).isEqualTo("TINH_KHAC");
        assertThat(vung(null)).isEqualTo("TINH_KHAC");
        assertThat(PhiShipService.chonVung("Hà Nội", List.of())).isNull();
    }

    @Test
    @DisplayName("Phí theo vùng, tạm tính đạt ngưỡng thì 0 ₫; ngày giao = hôm nay + số ngày của vùng")
    void tinhPhi() {
        BangPhiShip noi = bang().get(0), tinh = bang().get(2);
        BaoGia a = PhiShipService.tinh(noi, new BigDecimal("2999999"), HOM_NAY);
        assertThat(a.phiShip()).isEqualByComparingTo("20000");
        assertThat(a.mienPhi()).isFalse();
        assertThat(a.ngayGiaoDuKien()).isEqualTo(LocalDate.of(2026, 10, 30));

        BaoGia b = PhiShipService.tinh(tinh, new BigDecimal("3000000"), HOM_NAY);
        assertThat(b.phiShip()).isEqualByComparingTo("0");
        assertThat(b.phiShipGoc()).isEqualByComparingTo("40000");
        assertThat(b.mienPhi()).isTrue();
        assertThat(b.ngayGiaoDuKien()).isEqualTo(LocalDate.of(2026, 11, 2));

        BangPhiShip khongMien = new BangPhiShip("X", "X", 9, null, null, new BigDecimal("15000"), null, 0);
        assertThat(PhiShipService.tinh(khongMien, new BigDecimal("99000000"), HOM_NAY).phiShip()).isEqualByComparingTo("15000");
        assertThat(PhiShipService.tinh(null, BigDecimal.TEN, HOM_NAY).phiShip()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Sửa bảng giá: chặn phí âm / số ngày ngoài 0..60, ô trống thành NULL")
    void capNhat() {
        BangPhiShipRepository repo = mock(BangPhiShipRepository.class);
        BangPhiShip v = bang().get(1);
        when(repo.findById(2)).thenReturn(Optional.of(v));
        when(repo.save(any(BangPhiShip.class))).thenAnswer(i -> i.getArgument(0));
        PhiShipService s = new PhiShipService(repo, Clock.systemUTC());

        assertThatThrownBy(() -> s.capNhat(2, new PhiShipService.CapNhatVung("Ngoại thành", "Hà Nội", null, new BigDecimal("-1"), null, 2), "NV1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> s.capNhat(2, new PhiShipService.CapNhatVung("Ngoại thành", "Hà Nội", null, BigDecimal.ONE, null, 61), "NV1"))
                .isInstanceOf(IllegalArgumentException.class);

        BangPhiShip kq = s.capNhat(2, new PhiShipService.CapNhatVung(" Ngoại thành ", "Hà Nội", "  ", new BigDecimal("35000"), null, 3), "NV1");
        assertThat(kq.getTenVung()).isEqualTo("Ngoại thành");
        assertThat(kq.getPhuongXa()).isNull();
        assertThat(kq.getMienPhiTu()).isNull();
        assertThat(kq.getPhiShip()).isEqualByComparingTo("35000");
        assertThat(kq.getNguoiCapNhat()).isEqualTo("NV1");
    }

    // ---------------------------------------------------------------- tổng tiền đơn online

    private PhieuGiamGiaRepository pggRepo;
    private HoaDonServiceImpl service;
    private final List<HoaDonChiTiet> dong = new ArrayList<>();

    @BeforeEach
    void setUp() {
        HoaDonRepository hoaDonRepo = mock(HoaDonRepository.class);
        HoaDonChiTietRepository chiTietRepo = mock(HoaDonChiTietRepository.class);
        SanPhamChiTietRepository spctRepo = mock(SanPhamChiTietRepository.class);
        pggRepo = mock(PhieuGiamGiaRepository.class);
        service = new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, spctRepo, mock(NhanVienRepository.class),
                mock(KhachHangRepository.class), pggRepo, mock(LichSuHoaDonRepository.class),
                mock(ThanhToanHoaDonRepository.class), mock(PhuongThucThanhToanRepository.class), mock(GiaBanService.class));
        BangPhiShipRepository bangRepo = mock(BangPhiShipRepository.class);
        when(bangRepo.findAllByOrderByThuTuAscIdAsc()).thenReturn(bang());
        Clock clock = Clock.fixed(HOM_NAY.atTime(9, 0).toInstant(ZoneOffset.ofHours(7)), ZoneOffset.UTC);
        ReflectionTestUtils.setField(service, "phiShipService", new PhiShipService(bangRepo, clock));

        when(hoaDonRepo.save(any(HoaDon.class))).thenAnswer(i -> {
            HoaDon h = i.getArgument(0);
            if (h.getId() == null) h.setId(42);
            return h;
        });
        when(chiTietRepo.save(any(HoaDonChiTiet.class))).thenAnswer(i -> { dong.add(i.getArgument(0)); return i.getArgument(0); });
        when(chiTietRepo.findByHoaDon(anyInt())).thenAnswer(i -> new ArrayList<>(dong));
        SanPham sp = new SanPham();
        sp.setTenSanPham("Nike Dunk Low Panda");
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setSoLuongTon(100);   // #196: lúc đặt kiểm tra đủ tồn (COD không cọc chưa trừ)
        v.setId(7);
        v.setIdSanPham(sp);
        v.setSku("DUNK-PANDA-42");
        v.setDonGia(new BigDecimal("1500000"));
        when(spctRepo.findById(7)).thenReturn(Optional.of(v));
        when(spctRepo.decrementStock(anyInt(), anyInt())).thenReturn(1);
        when(pggRepo.consumeOne(any())).thenReturn(1);
    }

    private CheckoutRequest req(String diaChi, int soLuong, String ma) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Nguyễn Văn A");
        r.setSoDienThoai("0912345678");
        r.setDiaChi(diaChi);
        r.setMaPhieuGiamGia(ma);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(7);
        it.setSoLuong(soLuong);
        r.setItems(List.of(it));
        return r;
    }

    @Test
    @DisplayName("Phải trả = tạm tính − giảm giá + phí ship; còn thiếu (COD) gồm cả phí ship; lưu ngày giao dự kiến")
    void tongTienCoPhiShip() {
        PhieuGiamGia p = new PhieuGiamGia();
        p.setId(3);
        p.setMaPhieuGiam("GIAM100");
        p.setTenPhieuGiam("Giảm 100k");
        p.setLoaiGiamGia(1);
        p.setGiaTriGiam(new BigDecimal("100000"));
        p.setSoLuong(10);
        p.setTrangThai(true);
        p.setTrangThaiXoa(false);
        p.setThoiGianBatDau(Instant.now().minus(1, ChronoUnit.DAYS));
        p.setThoiGianKetThuc(Instant.now().plus(1, ChronoUnit.DAYS));
        when(pggRepo.findByMaPhieuGiam("GIAM100")).thenReturn(Optional.of(p));

        HoaDonDto d = service.datHangOnline(req("Thôn 3, Sóc Sơn, Hà Nội", 1, "GIAM100"));

        assertThat(d.getTongTienBanDau()).isEqualByComparingTo("1500000");
        assertThat(d.getTienGiamGia()).isEqualByComparingTo("100000");
        assertThat(d.getPhiShip()).isEqualByComparingTo("30000");
        assertThat(d.getTongTien()).isEqualByComparingTo("1430000");
        assertThat(d.getTienConThieu()).isEqualByComparingTo("1430000");
        assertThat(d.getNgayGiaoDuKien()).isEqualTo("2026-10-31");
    }

    @Test
    @DisplayName("Đơn đạt ngưỡng miễn phí (tạm tính 3.000.000) → phí ship 0 ₫")
    void mienPhiShip() {
        HoaDonDto d = service.datHangOnline(req("12 Lê Lợi, Quận 1, TP Hồ Chí Minh", 2, null));
        assertThat(d.getPhiShip()).isEqualByComparingTo("0");
        assertThat(d.getTongTien()).isEqualByComparingTo("3000000");
        assertThat(d.getNgayGiaoDuKien()).isEqualTo("2026-11-02");
    }
}
