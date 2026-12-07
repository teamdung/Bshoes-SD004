package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.HoaDon;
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
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** UC-MH-02: khách tra đơn phải có SĐT + mã đơn; xác nhận đã nhận phải đúng chủ đơn. */
class TraCuuDonHangTest {

    private HoaDonRepository hoaDonRepo;
    private HoaDonServiceImpl service;

    @BeforeEach
    void setUp() {
        hoaDonRepo = mock(HoaDonRepository.class);
        HoaDonChiTietRepository chiTietRepo = mock(HoaDonChiTietRepository.class);
        when(chiTietRepo.findByHoaDon(anyInt())).thenReturn(List.of());
        service = new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, mock(SanPhamChiTietRepository.class),
                mock(NhanVienRepository.class), mock(KhachHangRepository.class), mock(PhieuGiamGiaRepository.class),
                mock(LichSuHoaDonRepository.class), mock(ThanhToanHoaDonRepository.class),
                mock(PhuongThucThanhToanRepository.class), mock(GiaBanService.class));
        when(hoaDonRepo.save(any(HoaDon.class))).thenAnswer(i -> i.getArgument(0));
    }

    private HoaDon don(int id, String sdt, int trangThai) {
        HoaDon h = new HoaDon();
        h.setId(id);
        h.setMaHoaDon("HD" + id);
        h.setSoDienThoai(sdt);
        h.setTrangThai(trangThai);
        h.setLoaiHoaDon(ONLINE);
        h.setTienConThieu(BigDecimal.ZERO);
        when(hoaDonRepo.findById(id)).thenReturn(Optional.of(h));
        return h;
    }

    @Test
    @DisplayName("Chỉ có SĐT, không có mã đơn: không trả đơn nào, không chạm DB")
    void chiSdtKhongTraGi() {
        assertThat(service.traCuu("0912345678", List.of())).isEmpty();
        assertThat(service.traCuu("0912345678", List.of("  "))).isEmpty();
        assertThat(service.traCuu("0912345678", null)).isEmpty();
        verify(hoaDonRepo, never()).traCuu(anyString(), any());
    }

    @Test
    @DisplayName("Mã đơn được chuẩn hóa (trim, chữ hoa, bỏ trùng) trước khi tra")
    void chuanHoaMa() {
        when(hoaDonRepo.traCuu(eq("0912345678"), any())).thenReturn(List.of());

        service.traCuu(" 0912345678 ", List.of(" hd7", "HD7", "hd9 "));

        verify(hoaDonRepo).traCuu("0912345678", List.of("HD7", "HD9"));
    }

    @Test
    @DisplayName("Đúng chủ đơn, đơn đang giao: xác nhận đã nhận → Hoàn thành")
    void dungChuDon() {
        HoaDon h = don(10, "0912345678", DANG_GIAO);

        service.khachNhanHang(10, "0912345678");

        assertThat(h.getTrangThai()).isEqualTo(HOAN_THANH);
    }

    @Test
    @DisplayName("#188: đơn Đã giao — khách bấm đã nhận hàng → Hoàn thành")
    void daGiaoKhachNhan() {
        HoaDon h = don(13, "0912345678", DA_GIAO);

        service.khachNhanHang(13, "0912345678");

        assertThat(h.getTrangThai()).isEqualTo(HOAN_THANH);
    }

    @Test
    @DisplayName("Sai SĐT không xác nhận được đơn người khác")
    void saiChuDon() {
        HoaDon h = don(11, "0912345678", DANG_GIAO);

        assertThatThrownBy(() -> service.khachNhanHang(11, "0999999999")).isInstanceOf(IllegalArgumentException.class);
        assertThat(h.getTrangThai()).isEqualTo(DANG_GIAO);
    }

    @Test
    @DisplayName("Đơn chưa giao thì khách chưa xác nhận đã nhận được")
    void chuaGiao() {
        don(12, "0912345678", DA_XAC_NHAN);

        assertThatThrownBy(() -> service.khachNhanHang(12, "0912345678")).isInstanceOf(IllegalStateException.class);
    }
}
