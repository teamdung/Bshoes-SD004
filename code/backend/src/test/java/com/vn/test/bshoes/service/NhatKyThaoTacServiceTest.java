package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhatKyThaoTacDto;
import com.vn.test.bshoes.entity.NhatKyThaoTac;
import com.vn.test.bshoes.repository.NhatKyThaoTacRepository;
import com.vn.test.bshoes.security.SecurityContextUtil;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.impl.NhatKyThaoTacServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * UC-AD-66: Kiểm thử dịch vụ nhật ký thao tác nhân viên.
 * Tiêu chí: Không ghi mật khẩu hay token vào nhật ký.
 */
class NhatKyThaoTacServiceTest {

    private NhatKyThaoTacRepository repo;
    private NhatKyThaoTacServiceImpl service;

    @BeforeEach
    void setUp() {
        repo = mock(NhatKyThaoTacRepository.class);
        service = new NhatKyThaoTacServiceImpl(repo);
    }

    @AfterEach
    void tearDown() {
        SecurityContextUtil.clear();
    }

    @Test
    @DisplayName("Ghi nhật ký thao tác hợp lệ và lưu vào CSDL")
    void ghiLog_thanhCong() {
        service.ghiLog("Admin (NV01)", "SUA_GIA", "SAN_PHAM_CHI_TIET", "SPCT01",
                "1000000 đ", "1200000 đ", "Tăng giá bán biến thể");

        ArgumentCaptor<NhatKyThaoTac> captor = ArgumentCaptor.forClass(NhatKyThaoTac.class);
        verify(repo).save(captor.capture());

        NhatKyThaoTac saved = captor.getValue();
        assertThat(saved.getNguoiThaoTac()).isEqualTo("Admin (NV01)");
        assertThat(saved.getHanhDong()).isEqualTo("SUA_GIA");
        assertThat(saved.getDoiTuong()).isEqualTo("SAN_PHAM_CHI_TIET");
        assertThat(saved.getDoiTuongId()).isEqualTo("SPCT01");
        assertThat(saved.getGiaTriCu()).isEqualTo("1000000 đ");
        assertThat(saved.getGiaTriMoi()).isEqualTo("1200000 đ");
        assertThat(saved.getMoTa()).isEqualTo("Tăng giá bán biến thể");
    }

    @Test
    @DisplayName("Tự động lấy tên người thao tác từ phiên đăng nhập nếu không truyền vào")
    void ghiLog_layActorTuSecurityContext() {
        SessionRegistry.Session session = new SessionRegistry.Session(
                5, "NV05", "Trần Thị B", "Nhân viên bán hàng", "hoa-don", Instant.now()
        );
        SecurityContextUtil.set(session);

        service.ghiLog(null, "HUY_DON", "HOA_DON", "HD00010",
                "Chờ xác nhận", "Đã hủy", "Hủy hóa đơn theo yêu cầu khách");

        ArgumentCaptor<NhatKyThaoTac> captor = ArgumentCaptor.forClass(NhatKyThaoTac.class);
        verify(repo).save(captor.capture());

        assertThat(captor.getValue().getNguoiThaoTac()).isEqualTo("Trần Thị B (NV05)");
    }

    @Test
    @DisplayName("Tuyệt đối KHÔNG ghi mật khẩu hoặc token vào nhật ký (tiêu chí hoàn thành UC-AD-66)")
    void ghiLog_khongGhiMatKhauHayToken() {
        String bcryptHash = "$2a$10$abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ123";
        String tokenStr = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.token123";

        service.ghiLog("Admin", "DOI_QUYEN", "NHAN_VIEN", "NV02",
                "mat_khau cũ: " + bcryptHash, "mat_khau mới: password=secret123, token: " + tokenStr,
                "Cập nhật thông tin nhân viên với token " + tokenStr);

        ArgumentCaptor<NhatKyThaoTac> captor = ArgumentCaptor.forClass(NhatKyThaoTac.class);
        verify(repo).save(captor.capture());

        NhatKyThaoTac saved = captor.getValue();
        // Không được chứa hash bcrypt
        assertThat(saved.getGiaTriCu()).doesNotContain(bcryptHash);
        assertThat(saved.getGiaTriCu()).contains("[BẢO MẬT]");

        // Không được chứa password hay token plaintext
        assertThat(saved.getGiaTriMoi()).doesNotContain("secret123");
        assertThat(saved.getGiaTriMoi()).doesNotContain("eyJhbGci");
        assertThat(saved.getGiaTriMoi()).contains("[BẢO MẬT]");

        assertThat(saved.getMoTa()).doesNotContain("eyJhbGci");
        assertThat(saved.getMoTa()).contains("[BẢO MẬT]");
    }

    @Test
    @DisplayName("Tìm kiếm và lọc nhật ký thao tác")
    void timKiem_traVeKetQuaVaHienThiTiengViet() {
        NhatKyThaoTac entity = new NhatKyThaoTac();
        entity.setId(1);
        entity.setNguoiThaoTac("Admin");
        entity.setHanhDong("NHAP_KHO");
        entity.setDoiTuong("PHIEU_NHAP_KHO");
        entity.setDoiTuongId("PN00001");
        entity.setGiaTriMoi("100 đôi");
        entity.setThoiGian(Instant.now());

        when(repo.timKiem(eq("NHAP_KHO"), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entity)));

        Page<NhatKyThaoTacDto> page = service.timKiem("NHAP_KHO", null, null, 0, 10);
        assertThat(page.getTotalElements()).isEqualTo(1);

        NhatKyThaoTacDto dto = page.getContent().get(0);
        assertThat(dto.getHanhDong()).isEqualTo("NHAP_KHO");
        assertThat(dto.getHanhDongHienThi()).isEqualTo("Nhập kho");
    }

    @Test
    @DisplayName("Danh sách loại hành động có nhãn tiếng Việt rõ ràng")
    void danhSachHanhDong_coNhanTiengViet() {
        List<Map<String, String>> ds = service.danhSachHanhDong();
        assertThat(ds).isNotEmpty();
        assertThat(ds).anyMatch(m -> "SUA_GIA".equals(m.get("ma")) && "Sửa giá".equals(m.get("ten")));
        assertThat(ds).anyMatch(m -> "NHAP_KHO".equals(m.get("ma")) && "Nhập kho".equals(m.get("ten")));
        assertThat(ds).anyMatch(m -> "HUY_DON".equals(m.get("ma")) && "Hủy đơn".equals(m.get("ten")));
        assertThat(ds).anyMatch(m -> "DOI_QUYEN".equals(m.get("ma")) && "Đổi quyền".equals(m.get("ten")));
    }
}
