package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.SanPhamDto;
import com.vn.test.bshoes.entity.*;
import com.vn.test.bshoes.repository.*;
import com.vn.test.bshoes.service.impl.SanPhamServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** CSDL mới: san_pham có 7 khóa ngoại NOT NULL, ma_san_pham NOT NULL, thoi_han_bao_hanh >= 0. */
@ExtendWith(MockitoExtension.class)
class SanPhamBatBuocTest {

    @Mock SanPhamRepository repo;
    @Mock SanPhamChiTietRepository spctRepo;
    @Mock ThuongHieuRepository thuongHieuRepo;
    @Mock ChatLieuRepository chatLieuRepo;
    @Mock LoaiSanPhamRepository loaiRepo;
    @Mock KieuDangRepository kieuDangRepo;
    @Mock KieuCoGiayRepository coGiayRepo;
    @Mock KieuDayGiayRepository dayGiayRepo;
    @Mock XuatSuRepository xuatSuRepo;
    @Mock SanPhamAnhRepository anhRepo;
    @Mock MauSacRepository mauSacRepo;

    @InjectMocks SanPhamServiceImpl service;

    private SanPhamDto dto;

    @BeforeEach
    void setUp() {
        dto = new SanPhamDto();
        dto.setTen("Giày test");
        dto.setLoaiSP("Thể thao");
        dto.setThuongHieu("Nike");
        dto.setChatLieu("Da");
        dto.setKieuDang("Thấp cổ");
        dto.setCoGiay("Cổ thấp");
        dto.setDayGiay("Dây tròn");
        dto.setXuatXu("Việt Nam");
    }

    private void moPhongThuocTinh() {
        when(loaiRepo.findByTen("Thể thao")).thenReturn(new LoaiSanPham());
        when(thuongHieuRepo.findByTenThuongHieu("Nike")).thenReturn(new ThuongHieu());
        when(chatLieuRepo.findByTenChatLieu("Da")).thenReturn(new ChatLieu());
        when(kieuDangRepo.findByTen("Thấp cổ")).thenReturn(new KieuDang());
        when(coGiayRepo.findFirstByTenCoGiay("Cổ thấp")).thenReturn(new KieuCoGiay());
        when(dayGiayRepo.findByTen("Dây tròn")).thenReturn(new KieuDayGiay());
        when(xuatSuRepo.findFirstByTenXuatSu("Việt Nam")).thenReturn(new XuatSu());
    }

    @Test
    void taoMoiDuThuocTinhThiCoMaVaBaoHanhMacDinh() {
        moPhongThuocTinh();
        when(repo.save(any(SanPham.class))).thenAnswer(inv -> {
            SanPham s = inv.getArgument(0);
            assertNotNull(s.getMaSanPham(), "ma_san_pham NOT NULL ngay từ lần lưu đầu");
            assertTrue(s.getMaSanPham().length() <= 20);
            if (s.getId() == null) s.setId(7);
            return s;
        });
        when(spctRepo.findActiveByProduct(7)).thenReturn(List.of());

        SanPhamDto kq = service.create(dto);

        assertEquals("SP7", kq.getMa());
        assertEquals(12, kq.getThoiHanBaoHanh());
        assertEquals("Cổ thấp", dto.getCoGiay());
    }

    @Test
    void thieuThuocTinhThiBaoLoiTruocKhiLuu() {
        dto.setCoGiay(null);
        dto.setXuatXu(null);
        when(loaiRepo.findByTen("Thể thao")).thenReturn(new LoaiSanPham());
        when(thuongHieuRepo.findByTenThuongHieu("Nike")).thenReturn(new ThuongHieu());
        when(chatLieuRepo.findByTenChatLieu("Da")).thenReturn(new ChatLieu());
        when(kieuDangRepo.findByTen("Thấp cổ")).thenReturn(new KieuDang());
        when(dayGiayRepo.findByTen("Dây tròn")).thenReturn(new KieuDayGiay());

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.create(dto));
        assertTrue(e.getMessage().contains("kiểu cổ giày"));
        assertTrue(e.getMessage().contains("xuất xứ"));
        verify(repo, never()).save(any());
    }

    @Test
    void tenThuocTinhKhongTonTaiThiBaoLoi() {
        when(loaiRepo.findByTen("Thể thao")).thenReturn(null);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.create(dto));
        assertTrue(e.getMessage().contains("Loại sản phẩm"));
    }

    @Test
    void baoHanhAmThiBaoLoi() {
        dto.setThoiHanBaoHanh(-1);
        assertThrows(IllegalArgumentException.class, () -> service.create(dto));
        verify(repo, never()).save(any());
    }
}
