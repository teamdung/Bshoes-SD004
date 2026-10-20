package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.DatTruocDto;
import com.vn.test.bshoes.dto.DatTruocRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.entity.DatTruoc;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.entity.TrangThaiBienThe;
import com.vn.test.bshoes.entity.TrangThaiDatTruoc;
import com.vn.test.bshoes.repository.DatTruocRepository;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import com.vn.test.bshoes.service.impl.DatTruocServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** UC-AD-12: dat_truoc theo CSDL mới (trang_thai INT, id_khach_hang bắt buộc). */
@ExtendWith(MockitoExtension.class)
class DatTruocServiceImplTest {

    @Mock DatTruocRepository repo;
    @Mock SanPhamChiTietRepository spctRepo;
    @Mock KhachHangRepository khachHangRepo;
    @Mock HoaDonRepository hoaDonRepo;
    @Mock HoaDonService hoaDonService;

    @InjectMocks DatTruocServiceImpl service;

    private static SanPhamChiTiet hetHang() {
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setId(5);
        v.setSoLuongTon(0);
        v.setDonGia(new BigDecimal("900000"));
        return v;
    }

    private static DatTruocRequest req() {
        DatTruocRequest r = new DatTruocRequest();
        r.setIdSanPhamChiTiet(5);
        r.setTenKhachHang("An");
        r.setSoDienThoai("0912345678");
        return r;
    }

    private static DatTruoc phieu(int trangThai) {
        DatTruoc d = new DatTruoc();
        d.setId(1);
        d.setTrangThai(trangThai);
        return d;
    }

    @Test
    void dangKyTaoKhachMoiKhiChuaCoSdt() {
        when(spctRepo.findById(5)).thenReturn(Optional.of(hetHang()));
        when(khachHangRepo.findFirstBySoDienThoaiOrderByIdAsc("0912345678")).thenReturn(null);
        when(khachHangRepo.save(any(KhachHang.class))).thenAnswer(inv -> {
            KhachHang k = inv.getArgument(0);
            assertNotNull(k.getMaKhachHang(), "ma_khach_hang NOT NULL ngay lần lưu đầu");
            assertNotNull(k.getNgayTaoMa());
            if (k.getId() == null) k.setId(42);
            return k;
        });
        when(repo.save(any(DatTruoc.class))).thenAnswer(inv -> inv.getArgument(0));

        DatTruocDto kq = service.dangKy(req());

        assertEquals(42, kq.getIdKhachHang());
        assertEquals(TrangThaiDatTruoc.DANG_CHO, kq.getTrangThai());
        assertEquals("Chờ hàng về", kq.getTenTrangThai());
        ArgumentCaptor<KhachHang> k = ArgumentCaptor.forClass(KhachHang.class);
        verify(khachHangRepo, times(2)).save(k.capture());
        assertEquals("KH42", k.getValue().getMaKhachHang());
    }

    @Test
    void dangKyDungLaiKhachTheoSdt() {
        KhachHang co = new KhachHang();
        co.setId(7);
        when(spctRepo.findById(5)).thenReturn(Optional.of(hetHang()));
        when(khachHangRepo.findFirstBySoDienThoaiOrderByIdAsc("0912345678")).thenReturn(co);
        when(repo.save(any(DatTruoc.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(7, service.dangKy(req()).getIdKhachHang());
        verify(khachHangRepo, never()).save(any());
    }

    @Test
    void khongChoTuDatTrangThaiDaChuyenDon() {
        assertThrows(IllegalArgumentException.class,
                () -> service.capNhatTrangThai(1, TrangThaiDatTruoc.DA_CHUYEN_DON));
        assertThrows(IllegalArgumentException.class, () -> service.capNhatTrangThai(1, 9));
        verify(repo, never()).save(any());
    }

    @Test
    void phieuDaChuyenDonKhongDoiTrangThai() {
        when(repo.findById(1)).thenReturn(Optional.of(phieu(TrangThaiDatTruoc.DA_CHUYEN_DON)));
        assertThrows(IllegalStateException.class, () -> service.capNhatTrangThai(1, TrangThaiDatTruoc.HUY));
    }

    @Test
    void xoaPhieuLaChuyenSangHuy() {
        DatTruoc d = phieu(TrangThaiDatTruoc.DANG_CHO);
        when(repo.findById(1)).thenReturn(Optional.of(d));
        service.softDelete(1);
        assertEquals(TrangThaiDatTruoc.HUY, d.getTrangThai());
        verify(repo).save(d);
    }

    @Test
    void phieuHuyKhongChuyenDonDuoc() {
        when(repo.findById(1)).thenReturn(Optional.of(phieu(TrangThaiDatTruoc.HUY)));
        assertThrows(IllegalStateException.class, () -> service.chuyenDon(1, null));
        verifyNoInteractions(hoaDonService);
    }

    @Test
    void taoDonOnlineVaGhiTienCoc() {
        SanPhamChiTiet v = hetHang();
        v.setSoLuongTon(3);
        DatTruoc d = phieu(TrangThaiDatTruoc.DA_THONG_BAO);
        d.setIdSanPhamChiTiet(v);
        d.setSoLuong(2);
        d.setTenKhachHang("An");
        d.setSoDienThoai("0912345678");
        d.setTienCoc(new BigDecimal("270000"));
        d.setTrangThaiCoc(DatCocRules.DA_NHAN);
        when(repo.findById(1)).thenReturn(Optional.of(d));
        HoaDonDto inv = new HoaDonDto();
        inv.setId(99);
        inv.setMa("HD099");
        when(hoaDonService.datHangOnline(any(CheckoutRequest.class))).thenReturn(inv);
        when(hoaDonService.ghiTienCoc(eq(99), any(), any())).thenReturn(inv);
        when(repo.save(d)).thenReturn(d);

        DatTruocDto kq = service.chuyenDon(1, null);

        ArgumentCaptor<CheckoutRequest> don = ArgumentCaptor.forClass(CheckoutRequest.class);
        verify(hoaDonService).datHangOnline(don.capture());
        AddItemRequest item = don.getValue().getItems().get(0);
        assertEquals(2, item.getSoLuong());
        assertEquals(5, item.getIdSanPhamChiTiet());
        assertEquals("Nhận tại cửa hàng", don.getValue().getDiaChi());
        verify(hoaDonService).ghiTienCoc(eq(99), eq(new BigDecimal("270000")), any());
        assertEquals(TrangThaiDatTruoc.DA_CHUYEN_DON, kq.getTrangThai());
        assertEquals("HD099", kq.getMaHoaDon());
    }

    @Test
    void chuaNhanCocThiKhongTaoDon() {
        SanPhamChiTiet v = hetHang();
        v.setSoLuongTon(3);
        DatTruoc d = phieu(TrangThaiDatTruoc.DA_THONG_BAO);
        d.setIdSanPhamChiTiet(v);
        d.setTienCoc(new BigDecimal("135000"));
        d.setTrangThaiCoc(DatCocRules.CHUA_NHAN);
        when(repo.findById(1)).thenReturn(Optional.of(d));

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> service.chuyenDon(1, null));
        assertTrue(e.getMessage().contains("cọc"));
        verifyNoInteractions(hoaDonService);
    }

    @Test
    void dangKyLayCocToiThieuKhiKhongNhap() {
        KhachHang co = new KhachHang();
        co.setId(7);
        when(spctRepo.findById(5)).thenReturn(Optional.of(hetHang()));
        when(khachHangRepo.findFirstBySoDienThoaiOrderByIdAsc("0912345678")).thenReturn(co);
        when(repo.save(any(DatTruoc.class))).thenAnswer(inv -> inv.getArgument(0));

        DatTruocDto kq = service.dangKy(req());

        // 15% của 900.000 = 135.000
        assertEquals(0, new BigDecimal("135000").compareTo(kq.getTienCoc()));
        assertEquals(DatCocRules.CHUA_NHAN, kq.getTrangThaiCoc());
        assertEquals("Chưa nhận cọc", kq.getTenTrangThaiCoc());
    }

    @Test
    void cocDuoi15PhanTramBiTuChoi() {
        when(spctRepo.findById(5)).thenReturn(Optional.of(hetHang()));
        DatTruocRequest r = req();
        r.setTienCoc(new BigDecimal("100000"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.dangKy(r));
        assertTrue(e.getMessage().contains("135000"));
        verify(repo, never()).save(any());
    }

    @Test
    void huyPhieuDaNhanCocThiDanhDauHoanCoc() {
        DatTruoc d = phieu(TrangThaiDatTruoc.DANG_CHO);
        d.setTrangThaiCoc(DatCocRules.DA_NHAN);
        when(repo.findById(1)).thenReturn(Optional.of(d));

        service.softDelete(1);

        assertEquals(TrangThaiDatTruoc.HUY, d.getTrangThai());
        assertEquals(DatCocRules.DA_HOAN, d.getTrangThaiCoc());
    }

    @Test
    void xacNhanCoc() {
        DatTruoc d = phieu(TrangThaiDatTruoc.DANG_CHO);
        d.setTrangThaiCoc(DatCocRules.CHUA_NHAN);
        when(repo.findById(1)).thenReturn(Optional.of(d));
        when(repo.save(d)).thenReturn(d);

        assertEquals(DatCocRules.DA_NHAN, service.xacNhanCoc(1).getTrangThaiCoc());
        assertThrows(IllegalStateException.class, () -> service.xacNhanCoc(1));
    }

    @Test
    void cocToiThieuLamTronLen1000() {
        assertEquals(0, new BigDecimal("449000").compareTo(DatCocRules.toiThieu(new BigDecimal("2990000"))));
        assertEquals(0, new BigDecimal("135000").compareTo(DatCocRules.toiThieu(new BigDecimal("900000"))));
        assertEquals(0, BigDecimal.ZERO.compareTo(DatCocRules.toiThieu(BigDecimal.ZERO)));
    }

    @Test
    void bienTheDatTruocConHangVanDuocDatTruoc() {
        SanPhamChiTiet v = hetHang();
        v.setSoLuongTon(4);
        v.setTrangThai(TrangThaiBienThe.DAT_TRUOC);
        v.setNgayDuKienCoHang(LocalDateTime.of(2026, 12, 1, 0, 0));
        KhachHang co = new KhachHang();
        co.setId(7);
        when(spctRepo.findById(5)).thenReturn(Optional.of(v));
        when(khachHangRepo.findFirstBySoDienThoaiOrderByIdAsc("0912345678")).thenReturn(co);
        when(repo.save(any(DatTruoc.class))).thenAnswer(inv -> inv.getArgument(0));

        DatTruocDto kq = service.dangKy(req());
        assertTrue(kq.getNgayDuKien().startsWith("2026-12-01"), "mặc định lấy ngày dự kiến có hàng của biến thể");
    }

    @Test
    void conHangDangBanThiKhongDatTruoc() {
        SanPhamChiTiet v = hetHang();
        v.setSoLuongTon(4);
        v.setTrangThai(TrangThaiBienThe.DANG_BAN);
        when(spctRepo.findById(5)).thenReturn(Optional.of(v));
        assertThrows(IllegalStateException.class, () -> service.dangKy(req()));
    }

    @Test
    void ngungBanThiKhongDatTruoc() {
        SanPhamChiTiet v = hetHang();
        v.setTrangThai(TrangThaiBienThe.NGUNG_BAN);
        when(spctRepo.findById(5)).thenReturn(Optional.of(v));
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> service.dangKy(req()));
        assertTrue(e.getMessage().contains("ngừng bán"));
        verify(repo, never()).save(any());
    }
}
