package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.PhieuGiamGia;
import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.repository.HoaDonChiTietRepository;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.LichSuHoaDonRepository;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.PhieuGiamGiaRepository;
import com.vn.test.bshoes.repository.PhuongThucThanhToanRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** UC-MH-01: đặt hàng online — hóa đơn Online Chờ xác nhận, snapshot dòng hàng, mã giảm giá. */
class DatHangOnlineTest {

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

    private CheckoutRequest req(String ma) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Nguyễn Văn A");
        r.setSoDienThoai("0912345678");
        r.setDiaChi("Hà Nội");
        r.setMaPhieuGiamGia(ma);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(7);
        it.setSoLuong(2);
        r.setItems(List.of(it));
        return r;
    }

    private PhieuGiamGia phieu(String ma, Instant ketThuc, BigDecimal donToiThieu) {
        PhieuGiamGia p = new PhieuGiamGia();
        p.setId(3);
        p.setMaPhieuGiam(ma);
        p.setTenPhieuGiam("Giảm 10%");
        p.setLoaiGiamGia(0);
        p.setGiaTriGiam(new BigDecimal("10"));
        p.setGiamToiDa(new BigDecimal("200000"));
        p.setDonToiThieu(donToiThieu);
        p.setSoLuong(10);
        p.setTrangThai(true);
        p.setTrangThaiXoa(false);
        p.setThoiGianBatDau(Instant.now().minus(1, ChronoUnit.DAYS));
        p.setThoiGianKetThuc(ketThuc);
        when(pggRepo.findByMaPhieuGiam(ma)).thenReturn(Optional.of(p));
        return p;
    }

    @Test
    @DisplayName("Khách vãng lai đặt được: hóa đơn Online, Chờ xác nhận, snapshot dòng hàng, còn thiếu = phải trả (COD)")
    void khachVangLai() {
        HoaDonDto d = service.datHangOnline(req(null));

        assertThat(d.getOnline()).isTrue();
        assertThat(d.getTrangThaiCode()).isEqualTo(CHO_XAC_NHAN);
        assertThat(d.getTongTien()).isEqualByComparingTo("3000000");
        assertThat(d.getTienConThieu()).isEqualByComparingTo("3000000");
        assertThat(dong).singleElement().satisfies(l -> {
            assertThat(l.getSku()).isEqualTo("DUNK-PANDA-42");
            assertThat(l.getTenSanPham()).isEqualTo("Nike Dunk Low Panda");
            assertThat(l.getDonGia()).isEqualByComparingTo("1500000");
        });
    }

    @Test
    @DisplayName("Mã hợp lệ (nhập chữ thường) thì giảm theo VoucherRules và trừ một lượt")
    void maHopLe() {
        phieu("SALE10", Instant.now().plus(1, ChronoUnit.DAYS), new BigDecimal("2000000"));

        HoaDonDto d = service.datHangOnline(req(" sale10 "));

        // 10% của 3.000.000 = 300.000, trần 200.000
        assertThat(d.getTienGiamGia()).isEqualByComparingTo("200000");
        assertThat(d.getTongTien()).isEqualByComparingTo("2800000");
        verify(pggRepo).consumeOne(3);
    }

    @Test
    @DisplayName("Mã hết hạn bị từ chối, không trừ lượt")
    void maHetHan() {
        phieu("SALE10", Instant.now().minus(1, ChronoUnit.HOURS), null);

        assertThatThrownBy(() -> service.datHangOnline(req("SALE10")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("hết hạn");
        verify(pggRepo, never()).consumeOne(any());
    }

    @Test
    @DisplayName("Chưa đủ đơn tối thiểu thì báo rõ thay vì âm thầm giảm 0đ")
    void chuaDuDonToiThieu() {
        phieu("SALE10", Instant.now().plus(1, ChronoUnit.DAYS), new BigDecimal("5000000"));

        assertThatThrownBy(() -> service.datHangOnline(req("SALE10")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("tối thiểu");
    }

    @Test
    @DisplayName("Mã không tồn tại")
    void maKhongTonTai() {
        when(pggRepo.findByMaPhieuGiam(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.kiemTraPhieu("XYZ", new BigDecimal("1000000")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("UC-AD-29: danh sách cho khách có cả mã còn và hết hiệu lực, mã còn hiệu lực đứng trước")
    void phieuChoKhach() {
        PhieuGiamGia het = phieu("OLD5", Instant.now().minus(1, ChronoUnit.HOURS), null);
        PhieuGiamGia con = phieu("SALE10", Instant.now().plus(1, ChronoUnit.DAYS), null);
        when(pggRepo.findActive()).thenReturn(List.of(het, con));

        var ds = service.phieuChoKhach();

        assertThat(ds).extracting(p -> p.getMa()).containsExactly("SALE10", "OLD5");
        assertThat(ds.get(0).getConHieuLuc()).isTrue();
        assertThat(ds.get(0).getLyDo()).isNull();
        assertThat(ds.get(1).getConHieuLuc()).isFalse();
        assertThat(ds.get(1).getLyDo()).contains("hết hạn");
    }
}
