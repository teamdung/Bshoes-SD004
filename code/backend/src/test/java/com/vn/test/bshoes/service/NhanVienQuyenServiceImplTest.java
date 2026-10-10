package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhanVienQuyenDto;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.entity.VaiTro;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.security.HardcodedPermissions;
import com.vn.test.bshoes.service.impl.NhanVienQuyenServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UC-AD-17: quyền cố định theo ma_vai_tro, không đọc nhan_vien_quyen. */
class NhanVienQuyenServiceImplTest {

    private NhanVienRepository nhanVienRepo;
    private NhanVienQuyenServiceImpl service;

    @BeforeEach
    void setUp() {
        nhanVienRepo = mock(NhanVienRepository.class);
        service = new NhanVienQuyenServiceImpl(nhanVienRepo);
    }

    private NhanVien nv(int id, String maVaiTro) {
        NhanVien n = new NhanVien();
        n.setId(id);
        n.setMaNhanVien("NV00" + id);
        n.setTenNhanVien("Nhan vien " + id);
        n.setTrangThaiXoa(false);
        if (maVaiTro != null) {
            VaiTro vt = new VaiTro();
            vt.setId(id);
            vt.setMaVaiTro(maVaiTro);
            vt.setTenVaiTro(maVaiTro);
            n.setIdVaiTro(vt);
        }
        when(nhanVienRepo.findWithVaiTro(id)).thenReturn(n);
        return n;
    }

    @Test
    @DisplayName("ADMIN -> *")
    void adminLuonToanQuyen() {
        nv(1, "ADMIN");
        assertThat(service.quyenCsv(1)).isEqualTo("*");
    }

    @Test
    @DisplayName("MANAGER: mọi màn trừ Hệ thống")
    void managerMoiManTruHeThong() {
        nv(2, "MANAGER");
        List<String> q = List.of(service.quyenCsv(2).split(","));
        assertThat(q).contains("dashboard", "san-pham", "nhan-vien", "phieu-giam-gia", "bao-hanh")
                .doesNotContain("he-thong");
    }

    @Test
    @DisplayName("STAFF: bán hàng, khách hàng, bảo hành, trả hàng — không vào doanh thu / nhân viên")
    void staffQuyenBanHang() {
        nv(3, "STAFF");
        List<String> q = List.of(service.quyenCsv(3).split(","));
        assertThat(q).contains("hoa-don", "khach-hang", "bao-hanh", "tra-hang")
                .doesNotContain("dashboard", "nhan-vien", "he-thong");
    }

    @Test
    @DisplayName("Không có vai trò -> không có quyền")
    void khongVaiTro() {
        nv(4, null);
        assertThat(service.quyenCsv(4)).isEmpty();
    }

    @Test
    @DisplayName("Nhân viên không tồn tại -> IllegalArgumentException")
    void khongTonTai() {
        assertThatThrownBy(() -> service.quyenCsv(99)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("bangQuyen: ADMIN đánh dấu toàn quyền, vai trò khác trả đúng danh sách cố định")
    void bangQuyen() {
        List<NhanVien> ds = List.of(nv(1, "ADMIN"), nv(3, "STAFF"));   // nv() tự stub, không lồng trong when()
        when(nhanVienRepo.findActive()).thenReturn(ds);
        List<NhanVienQuyenDto> rows = service.bangQuyen();
        assertThat(rows.get(0).isToanQuyen()).isTrue();
        assertThat(rows.get(1).isToanQuyen()).isFalse();
        assertThat(rows.get(1).getQuyen()).isEqualTo(HardcodedPermissions.getPermissionsList("STAFF"));
    }
}
