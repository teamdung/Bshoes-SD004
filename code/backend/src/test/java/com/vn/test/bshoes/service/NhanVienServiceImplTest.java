package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.entity.VaiTro;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.VaiTroRepository;
import com.vn.test.bshoes.service.impl.NhanVienServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test Ä‘Æ¡n vá»‹ cho NhanVienServiceImpl â€” cháº¡y Ä‘Æ°á»£c khi chÆ°a cÃ³ SQL Server (mock repository).
 * Bao phá»§ 2 root cause vá»«a fix: vai trÃ² pháº£i resolve theo id (khÃ´ng pháº£i theo tÃªn), vÃ 
 * máº­t kháº©u pháº£i Ä‘Æ°á»£c set khi táº¡o má»›i / chá»‰ ghi Ä‘Ã¨ khi cÃ³ giÃ¡ trá»‹ má»›i lÃºc sá»­a.
 */
class NhanVienServiceImplTest {

    private NhanVienRepository nhanVienRepo;
    private VaiTroRepository vaiTroRepo;
    private NhanVienQuyenService quyenService;
    private NhanVienServiceImpl service;

    @BeforeEach
    void setUp() {
        nhanVienRepo = mock(NhanVienRepository.class);
        vaiTroRepo = mock(VaiTroRepository.class);
        quyenService = mock(NhanVienQuyenService.class);
        service = new NhanVienServiceImpl(nhanVienRepo, vaiTroRepo, quyenService);

        // repo.save tráº£ láº¡i Ä‘Ãºng entity truyá»n vÃ o, gÃ¡n id giáº£ láº­p náº¿u chÆ°a cÃ³ (giá»‘ng IDENTITY)
        when(nhanVienRepo.save(any(NhanVien.class))).thenAnswer(inv -> {
            NhanVien n = inv.getArgument(0);
            if (n.getId() == null) n.setId(1);
            return n;
        });
    }

    private VaiTro vaiTro(int id, String ten) {
        VaiTro vt = new VaiTro();
        vt.setId(id);
        vt.setTenVaiTro(ten);
        vt.setMaVaiTro(ten);
        vt.setQuyen("dashboard");
        return vt;
    }

    private NhanVienDto dto() {
        NhanVienDto d = new NhanVienDto();
        d.setTen("Nguyá»…n VÄƒn A");
        d.setTaiKhoan("nva");
        d.setEmail("a@bshoes.vn");
        d.setSdt("0900000000");
        d.setCccd("012345678900");
        d.setChucVu("BÃ¡n hÃ ng");
        d.setGioiTinh("Nam");
        d.setTrangThai(true);
        return d;
    }

    // ---------- create ----------

    @Test
    @DisplayName("create: resolve vai trÃ² theo id (khÃ´ng pháº£i theo tÃªn) vÃ  set máº­t kháº©u")
    void createResolveVaiTroByIdVaSetMatKhau() {
        VaiTro vt2 = vaiTro(2, "NHÃ‚N VIÃŠN");
        when(vaiTroRepo.findById(2)).thenReturn(Optional.of(vt2));

        NhanVienDto d = dto();
        d.setIdVaiTro(2);
        d.setMatKhau("matkhau123");

        service.create(d);

        ArgumentCaptor<NhanVien> cap = ArgumentCaptor.forClass(NhanVien.class);
        verify(nhanVienRepo, org.mockito.Mockito.atLeastOnce()).save(cap.capture());
        NhanVien saved = cap.getAllValues().get(0);

        verify(vaiTroRepo).findById(2);
        assertThat(saved.getIdVaiTro()).isEqualTo(vt2);
        org.junit.jupiter.api.Assertions.assertTrue(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().matches("matkhau123", saved.getMatKhau()));
    }

    @Test
    @DisplayName("create: idVaiTro khÃ´ng tá»“n táº¡i -> vaiTro null, khÃ´ng ná»•")
    void createVaiTroKhongTonTai() {
        when(vaiTroRepo.findById(99)).thenReturn(Optional.empty());

        NhanVienDto d = dto();
        d.setIdVaiTro(99);
        d.setMatKhau("x");

        service.create(d);

        ArgumentCaptor<NhanVien> cap = ArgumentCaptor.forClass(NhanVien.class);
        verify(nhanVienRepo, org.mockito.Mockito.atLeastOnce()).save(cap.capture());
        assertThat(cap.getAllValues().get(0).getIdVaiTro()).isNull();
    }

    // ---------- update ----------

    @Test
    @DisplayName("update: máº­t kháº©u Ä‘á»ƒ trá»‘ng -> giá»¯ nguyÃªn máº­t kháº©u cÅ©")
    void updateMatKhauRongGiuNguyen() {
        NhanVien existing = new NhanVien();
        existing.setId(5);
        existing.setMatKhau("mat-khau-cu");
        existing.setIdVaiTro(vaiTro(1, "ADMIN"));
        when(nhanVienRepo.findById(5)).thenReturn(Optional.of(existing));

        NhanVienDto d = dto();
        d.setId(5);
        d.setIdVaiTro(1);
        d.setMatKhau("");

        service.update(d);

        assertThat(existing.getMatKhau()).isEqualTo("mat-khau-cu");
    }

    @Test
    @DisplayName("update: máº­t kháº©u khÃ´ng Ä‘á»ƒ trá»‘ng -> ghi Ä‘Ã¨ máº­t kháº©u má»›i")
    void updateMatKhauMoiGhiDe() {
        NhanVien existing = new NhanVien();
        existing.setId(5);
        existing.setMatKhau("mat-khau-cu");
        existing.setIdVaiTro(vaiTro(1, "ADMIN"));
        when(nhanVienRepo.findById(5)).thenReturn(Optional.of(existing));
        when(vaiTroRepo.findById(1)).thenReturn(Optional.of(vaiTro(1, "ADMIN")));

        NhanVienDto d = dto();
        d.setId(5);
        d.setIdVaiTro(1);
        d.setMatKhau("mat-khau-moi");

        service.update(d);

        org.junit.jupiter.api.Assertions.assertTrue(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().matches("mat-khau-moi", existing.getMatKhau()));
    }

    @Test
    @DisplayName("toDto: khÃ´ng bao giá» tráº£ máº­t kháº©u vá» client")
    void toDtoKhongTraMatKhau() {
        VaiTro vt2 = vaiTro(2, "NHÃ‚N VIÃŠN");
        when(vaiTroRepo.findById(2)).thenReturn(Optional.of(vt2));

        NhanVienDto d = dto();
        d.setIdVaiTro(2);
        d.setMatKhau("matkhau123");

        NhanVienDto result = service.create(d);

        assertThat(result.getMatKhau()).isNull();
        assertThat(result.getIdVaiTro()).isEqualTo(2);
        assertThat(result.getVaiTro()).isEqualTo("NHÃ‚N VIÃŠN");
    }
}

