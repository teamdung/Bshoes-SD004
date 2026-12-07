package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.entity.VaiTro;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.VaiTroRepository;
import com.vn.test.bshoes.security.SecurityContextUtil;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.impl.NhanVienServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test đơn vị cho NhanVienServiceImpl — chạy được khi chưa có SQL Server (mock repository).
 * Bao phủ: vai trò resolve theo id (không phải theo tên), mật khẩu được hash BCrypt khi
 * tạo mới / chỉ ghi đè khi có giá trị mới lúc sửa (UC-AD-18).
 */
class NhanVienServiceImplTest {

    private NhanVienRepository nhanVienRepo;
    private VaiTroRepository vaiTroRepo;
    private NhanVienServiceImpl service;
    private SessionRegistry sessions;

    @BeforeEach
    void setUp() {
        nhanVienRepo = mock(NhanVienRepository.class);
        vaiTroRepo = mock(VaiTroRepository.class);
        service = new NhanVienServiceImpl(nhanVienRepo, vaiTroRepo);
        sessions = mock(SessionRegistry.class);
        service.setSessions(sessions);
        when(vaiTroRepo.findById(3)).thenReturn(Optional.of(vaiTro(3, "STAFF")));

        // repo.save trả lại đúng entity truyền vào, gán id giả lập nếu chưa có (giống IDENTITY)
        when(nhanVienRepo.save(any(NhanVien.class))).thenAnswer(inv -> {
            NhanVien n = inv.getArgument(0);
            if (n.getId() == null) n.setId(1);
            return n;
        });
    }

    @AfterEach
    void tearDown() {
        SecurityContextUtil.clear();
    }

    /** Giả lập người đang gọi API (ApiAuthFilter đặt vào SecurityContextUtil). */
    private void dangNhapLa(int idNhanVien, String quyen) {
        SecurityContextUtil.set(new SessionRegistry.Session(idNhanVien, "NV" + idNhanVien, "Ai đó", "x", quyen, Instant.now()));
    }

    private NhanVien nhanVien(int id, VaiTro vt) {
        NhanVien n = new NhanVien();
        n.setId(id);
        n.setTrangThai(true);
        n.setTrangThaiXoa(false);
        n.setIdVaiTro(vt);
        when(nhanVienRepo.findById(id)).thenReturn(Optional.of(n));
        return n;
    }

    private VaiTro vaiTro(int id, String ten) {
        VaiTro vt = new VaiTro();
        vt.setId(id);
        vt.setTenVaiTro(ten);
        vt.setMaVaiTro(ten);
        return vt;
    }

    private NhanVienDto dto() {
        NhanVienDto d = new NhanVienDto();
        d.setTen("Nguyễn Văn A");
        d.setTaiKhoan("nva");
        d.setEmail("a@bshoes.vn");
        d.setSdt("0900000000");
        d.setCccd("012345678900");
        d.setChucVu("Bán hàng");
        d.setGioiTinh("Nam");
        d.setTrangThai(true);
        d.setIdVaiTro(3);
        return d;
    }

    // ---------- create ----------

    @Test
    @DisplayName("create: resolve vai trò theo id (không phải theo tên) và lưu mật khẩu tự sinh dạng BCrypt")
    void createResolveVaiTroByIdVaHashMatKhau() {
        VaiTro vt2 = vaiTro(2, "NHÂN VIÊN");
        when(vaiTroRepo.findById(2)).thenReturn(Optional.of(vt2));

        NhanVienDto d = dto();
        d.setIdVaiTro(2);
        d.setMatKhau("matkhau123");     // #159: client gửi lên cũng bị bỏ qua

        String sinh = service.create(d).getMatKhauTuSinh();

        ArgumentCaptor<NhanVien> cap = ArgumentCaptor.forClass(NhanVien.class);
        verify(nhanVienRepo, atLeastOnce()).save(cap.capture());
        NhanVien saved = cap.getAllValues().get(0);

        verify(vaiTroRepo).findById(2);
        assertThat(saved.getIdVaiTro()).isEqualTo(vt2);
        assertThat(saved.getMatKhau()).startsWith("$2").isNotEqualTo(sinh);
        assertThat(PasswordHasher.matches(sinh, saved.getMatKhau())).isTrue();
        assertThat(PasswordHasher.matches("matkhau123", saved.getMatKhau())).isFalse();
    }

    @Test
    @DisplayName("create: ma_nhan_vien NOT NULL -> không bao giờ INSERT với mã rỗng, sau đó đổi thành NV<id>")
    void createLuonCoMaNhanVien() {
        NhanVienDto d = dto();
        d.setMatKhau("abc123");
        java.util.List<String> maLucSave = new java.util.ArrayList<>();
        when(nhanVienRepo.save(any(NhanVien.class))).thenAnswer(inv -> {
            NhanVien n = inv.getArgument(0);
            maLucSave.add(n.getMaNhanVien());
            if (n.getId() == null) n.setId(7);
            return n;
        });

        NhanVienDto result = service.create(d);

        assertThat(maLucSave).allSatisfy(ma -> assertThat(ma).isNotBlank().hasSizeLessThanOrEqualTo(20));
        assertThat(result.getMa()).isEqualTo("NV7");
    }

    @Test
    @DisplayName("#159 create: thiếu email -> báo lỗi, không lưu")
    void createThieuEmail() {
        NhanVienDto d = dto();
        d.setEmail(" ");

        assertThatThrownBy(() -> service.create(d)).isInstanceOf(IllegalArgumentException.class).hasMessage("Nhập email nhân viên");
        verify(nhanVienRepo, never()).save(any());
    }

    @Test
    @DisplayName("create: idVaiTro không tồn tại hoặc bỏ trống -> báo lỗi 400 (id_vai_tro NOT NULL), không lưu")
    void createVaiTroKhongTonTai() {
        when(vaiTroRepo.findById(99)).thenReturn(Optional.empty());

        NhanVienDto d = dto();
        d.setIdVaiTro(99);
        d.setMatKhau("abc123");
        assertThatThrownBy(() -> service.create(d)).hasMessage("Vai trò không tồn tại");

        d.setIdVaiTro(null);
        assertThatThrownBy(() -> service.create(d)).hasMessage("Chọn vai trò cho nhân viên");
        verify(nhanVienRepo, never()).save(any());
    }

    @Test
    @DisplayName("create: dữ liệu sai (tên rỗng, email, SĐT, CCCD, giới tính) -> báo lỗi, không lưu")
    void createDuLieuSai() {
        String[][] truongHop = {
                {"ten", "  ", "Nhập tên nhân viên"},
                {"ten", "Nguyễn 123", "Tên chỉ gồm chữ cái"},
                {"email", "khong-phai-email", "Email không hợp lệ"},
                {"sdt", "", "Số điện thoại là bắt buộc"},
                {"sdt", "12345", "Số điện thoại không hợp lệ"},
                {"cccd", "abc", "CCCD phải là 9–12 chữ số"},
                {"gioiTinh", "Khác", "Giới tính chỉ nhận"},
        };
        for (String[] t : truongHop) {
            NhanVienDto d = dto();
            d.setMatKhau("abc123");
            switch (t[0]) {
                case "ten" -> d.setTen(t[1]);
                case "email" -> d.setEmail(t[1]);
                case "sdt" -> d.setSdt(t[1]);
                case "cccd" -> d.setCccd(t[1]);
                default -> d.setGioiTinh(t[1]);
            }
            assertThatThrownBy(() -> service.create(d)).as(t[0] + "=" + t[1])
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining(t[2]);
        }
        verify(nhanVienRepo, never()).save(any());
    }

    @Test
    @DisplayName("update / delete id không tồn tại hoặc đã xóa -> IllegalArgumentException (400), không phải 500")
    void idKhongTonTai() {
        when(nhanVienRepo.findById(999)).thenReturn(Optional.empty());
        NhanVienDto d = dto();
        d.setId(999);
        assertThatThrownBy(() -> service.update(d)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("không tồn tại");
        assertThatThrownBy(() -> service.delete(999)).isInstanceOf(IllegalArgumentException.class);

        nhanVien(8, vaiTro(3, "STAFF")).setTrangThaiXoa(true);
        assertThatThrownBy(() -> service.delete(8)).hasMessageContaining("đã bị xóa");
    }

    @Test
    @DisplayName("MANAGER không tạo được ADMIN, không nâng ai lên ADMIN, không sửa / xóa tài khoản ADMIN")
    void managerKhongDungDuocAdmin() {
        VaiTro admin = vaiTro(1, "ADMIN");
        when(vaiTroRepo.findById(1)).thenReturn(Optional.of(admin));
        dangNhapLa(2, "dashboard,nhan-vien");

        NhanVienDto taoAdmin = dto();
        taoAdmin.setIdVaiTro(1);
        taoAdmin.setMatKhau("abc123");
        assertThatThrownBy(() -> service.create(taoAdmin)).hasMessageContaining("Chỉ quản trị viên");

        nhanVien(2, vaiTro(2, "MANAGER"));               // tự nâng mình
        NhanVienDto tuNang = dto();
        tuNang.setId(2);
        tuNang.setIdVaiTro(1);
        assertThatThrownBy(() -> service.update(tuNang)).hasMessageContaining("Chỉ quản trị viên");

        nhanVien(1, admin);                               // sửa / xóa ADMIN
        NhanVienDto suaAdmin = dto();
        suaAdmin.setId(1);
        suaAdmin.setIdVaiTro(1);
        assertThatThrownBy(() -> service.update(suaAdmin)).hasMessageContaining("Chỉ quản trị viên");
        assertThatThrownBy(() -> service.delete(1)).hasMessageContaining("Chỉ quản trị viên");
        verify(nhanVienRepo, never()).save(any());

        // ADMIN thì làm được
        dangNhapLa(1, "*");
        service.create(taoAdmin);
    }

    @Test
    @DisplayName("Khóa / xóa / đổi vai trò / đổi mật khẩu -> hủy phiên đang mở; sửa thông tin thường thì không")
    void huyPhienKhiKhoa() {
        dangNhapLa(1, "*");
        nhanVien(5, vaiTro(3, "STAFF"));

        NhanVienDto sua = dto();
        sua.setId(5);
        service.update(sua);                              // chỉ đổi tên / SĐT
        verify(sessions, never()).revokeAllForNhanVien(5);

        sua.setTrangThai(false);                          // khóa
        service.update(sua);
        verify(sessions).revokeAllForNhanVien(5);

        when(vaiTroRepo.findById(2)).thenReturn(Optional.of(vaiTro(2, "MANAGER")));
        nhanVien(6, vaiTro(3, "STAFF"));
        NhanVienDto doiVaiTro = dto();
        doiVaiTro.setId(6);
        doiVaiTro.setIdVaiTro(2);
        service.update(doiVaiTro);
        verify(sessions).revokeAllForNhanVien(6);

        nhanVien(7, vaiTro(3, "STAFF"));
        service.delete(7);
        verify(sessions).revokeAllForNhanVien(7);
    }

    @Test
    @DisplayName("Không tự khóa / tự xóa tài khoản đang đăng nhập")
    void khongTuKhoa() {
        nhanVien(4, vaiTro(3, "STAFF"));
        dangNhapLa(4, "*");
        NhanVienDto d = dto();
        d.setId(4);
        d.setTrangThai(false);
        assertThatThrownBy(() -> service.update(d)).hasMessageContaining("Không thể tự khóa");
        assertThatThrownBy(() -> service.delete(4)).hasMessageContaining("Không thể tự xóa");
        assertThat(mockingDetails(sessions).getInvocations()).isEmpty();
    }

    @Test
    @DisplayName("#159 create: tài khoản tự sinh từ họ tên, bỏ qua tài khoản client gửi; trùng gốc -> số kế tiếp")
    void createTaiKhoanTuSinh() {
        when(nhanVienRepo.findTaiKhoanTheoGoc("dungnd")).thenReturn(List.of("dungnd01", "dung"));

        NhanVienDto d = dto();
        d.setTen("Nguyễn Đình Dũng");
        d.setTaiKhoan("tu-dat");

        NhanVienDto kq = service.create(d);
        assertThat(kq.getTaiKhoan()).isEqualTo("dungnd02");
        assertThat(kq.getMatKhauTuSinh()).hasSize(10);
    }

    // ---------- update ----------

    @Test
    @DisplayName("update: tài khoản rỗng / có dấu, mật khẩu ngắn / quá dài -> báo lỗi")
    void updateDuLieuSai() {
        NhanVien existing = new NhanVien();
        existing.setId(5);
        existing.setIdVaiTro(vaiTro(3, "STAFF"));
        when(nhanVienRepo.findById(5)).thenReturn(Optional.of(existing));
        String[][] truongHop = {
                {"taiKhoan", "", "Nhập tài khoản"},
                {"taiKhoan", "hiếu", "Tài khoản 3–50 ký tự"},
                {"matKhau", "1", "ít nhất 6 ký tự"},
                {"matKhau", "a".repeat(73), "Mật khẩu quá dài"},
        };
        for (String[] t : truongHop) {
            NhanVienDto d = dto();
            d.setId(5);
            if (t[0].equals("taiKhoan")) d.setTaiKhoan(t[1]); else d.setMatKhau(t[1]);
            assertThatThrownBy(() -> service.update(d)).as(t[0] + "=" + t[1])
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining(t[2]);
        }
    }

    @Test
    @DisplayName("update: mật khẩu để trống -> giữ nguyên mật khẩu cũ")
    void updateMatKhauRongGiuNguyen() {
        NhanVien existing = new NhanVien();
        existing.setId(5);
        existing.setMatKhau("$2a$10$hashcu");
        existing.setIdVaiTro(vaiTro(1, "ADMIN"));
        when(nhanVienRepo.findById(5)).thenReturn(Optional.of(existing));
        when(vaiTroRepo.findById(1)).thenReturn(Optional.of(vaiTro(1, "ADMIN")));

        NhanVienDto d = dto();
        d.setId(5);
        d.setIdVaiTro(1);
        d.setMatKhau("");

        service.update(d);

        assertThat(existing.getMatKhau()).isEqualTo("$2a$10$hashcu");
    }

    @Test
    @DisplayName("update: mật khẩu không để trống -> ghi đè bằng hash của mật khẩu mới")
    void updateMatKhauMoiGhiDe() {
        NhanVien existing = new NhanVien();
        existing.setId(5);
        existing.setMatKhau("$2a$10$hashcu");
        existing.setIdVaiTro(vaiTro(1, "ADMIN"));
        when(nhanVienRepo.findById(5)).thenReturn(Optional.of(existing));
        when(vaiTroRepo.findById(1)).thenReturn(Optional.of(vaiTro(1, "ADMIN")));

        NhanVienDto d = dto();
        d.setId(5);
        d.setIdVaiTro(1);
        d.setMatKhau("mat-khau-moi");

        service.update(d);

        assertThat(PasswordHasher.matches("mat-khau-moi", existing.getMatKhau())).isTrue();
    }

    @Test
    @DisplayName("toDto: không bao giờ trả mật khẩu về client")
    void toDtoKhongTraMatKhau() {
        VaiTro vt2 = vaiTro(2, "NHÂN VIÊN");
        when(vaiTroRepo.findById(2)).thenReturn(Optional.of(vt2));

        NhanVienDto d = dto();
        d.setIdVaiTro(2);
        d.setMatKhau("matkhau123");

        NhanVienDto result = service.create(d);

        assertThat(result.getMatKhau()).isNull();
        assertThat(result.getMatKhauTuSinh()).isNotBlank();     // #159: chỉ phản hồi tạo mới mới có
        assertThat(result.getIdVaiTro()).isEqualTo(2);
        assertThat(result.getVaiTro()).isEqualTo("NHÂN VIÊN");
    }
}
