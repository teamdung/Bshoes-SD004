package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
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
        assertEquals("Đang chờ", kq.getTenTrangThai());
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
    void chuyenDonTaoHoaDonVaThemHang() {
        SanPhamChiTiet v = hetHang();
        v.setSoLuongTon(3);
        DatTruoc d = phieu(TrangThaiDatTruoc.DA_THONG_BAO);
        d.setIdSanPhamChiTiet(v);
        d.setSoLuong(2);
        when(repo.findById(1)).thenReturn(Optional.of(d));
        HoaDonDto inv = new HoaDonDto();
        inv.setId(99);
        inv.setMa("HD099");
        when(hoaDonService.createEmpty(null)).thenReturn(inv);
        when(hoaDonRepo.findById(99)).thenReturn(Optional.empty());
        when(repo.save(d)).thenReturn(d);

        DatTruocDto kq = service.chuyenDon(1, null);

        ArgumentCaptor<AddItemRequest> item = ArgumentCaptor.forClass(AddItemRequest.class);
        verify(hoaDonService).addItem(eq(99), item.capture());
        assertEquals(2, item.getValue().getSoLuong());
        assertEquals(5, item.getValue().getIdSanPhamChiTiet());
        assertEquals(TrangThaiDatTruoc.DA_CHUYEN_DON, kq.getTrangThai());
        assertEquals("HD099", kq.getMaHoaDon());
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
