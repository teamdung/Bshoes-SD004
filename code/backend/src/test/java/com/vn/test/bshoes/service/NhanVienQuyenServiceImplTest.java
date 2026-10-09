package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhanVienQuyenDto;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.entity.VaiTro;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.service.impl.NhanVienQuyenServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NhanVienQuyenServiceImplTest {

    private NhanVienRepository nhanVienRepo;
    private NhanVienQuyenServiceImpl service;

    @BeforeEach
    void setUp() {
        nhanVienRepo = mock(NhanVienRepository.class);
        service = new NhanVienQuyenServiceImpl(nhanVienRepo);
    }

    private NhanVien nv(int id, String maVaiTro) {
        VaiTro vt = new VaiTro();
        vt.setId(maVaiTro == null ? null : 1);
        vt.setMaVaiTro(maVaiTro);
        vt.setTenVaiTro(maVaiTro);
        NhanVien n = new NhanVien();
        n.setId(id);
        n.setMaNhanVien("NV00" + id);
        n.setTenNhanVien("Nhan vien " + id);
        n.setTrangThaiXoa(false);
        n.setIdVaiTro(maVaiTro == null ? null : vt);
        return n;
    }

    @Test
    @DisplayName("ADMIN tra ve *")
    void adminLuonToanQuyen() {
        when(nhanVienRepo.findById(1)).thenReturn(Optional.of(nv(1, "ADMIN")));
        assertThat(service.quyenCsv(1)).isEqualTo("*");
    }

    @Test
    @DisplayName("MANAGER tra ve danh sach")
    void managerThuongQuyen() {
        when(nhanVienRepo.findById(2)).thenReturn(Optional.of(nv(2, "MANAGER")));
        assertThat(service.quyenCsv(2)).contains("san-pham,hoa-don,nhan-vien,khach-hang,voucher,tra-hang,thu-chi,ca-lam,cai-dat,dashboard");
    }

    @Test
    @DisplayName("STAFF tra ve danh sach")
    void staffThuongQuyen() {
        when(nhanVienRepo.findById(3)).thenReturn(Optional.of(nv(3, "STAFF")));
        assertThat(service.quyenCsv(3)).contains("ban-hang,hoa-don,tra-hang");
    }
}
