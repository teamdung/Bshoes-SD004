package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.service.impl.KhachHangServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** UC-TK-01 (đăng ký), UC-TK-02 (đăng nhập), UC-TK-03 (hồ sơ, đổi mật khẩu), UC-AD-14 (CRUD). */
class KhachHangServiceImplTest {

    private KhachHangRepository repo;
    private KhachHangServiceImpl service;
    private final List<KhachHang> saved = new ArrayList<>();

    @BeforeEach
    void setUp() {
        repo = mock(KhachHangRepository.class);
        service = new KhachHangServiceImpl(repo);
        saved.clear();
        when(repo.save(any(KhachHang.class))).thenAnswer(inv -> {
            KhachHang k = inv.getArgument(0);
            saved.add(k);
            if (k.getId() == null) k.setId(11);
            return k;
        });
    }

    private KhachHangDto dk(String ten, String email, String sdt) {
        KhachHangDto d = new KhachHangDto();
        d.setTen(ten);
        d.setEmail(email);
        d.setSdt(sdt);
        return d;
    }

    private KhachHang khach(int id, String email, String sdt, String matKhau) {
        KhachHang k = new KhachHang();
        k.setId(id);
        k.setMaKhachHang("KH" + id);
        k.setTenKhachHang("Khách " + id);
        k.setEmail(email);
        k.setSoDienThoai(sdt);
        k.setMatKhau(matKhau == null ? null : PasswordHasher.hash(matKhau));
        k.setTrangThai(true);
        k.setTrangThaiXoa(false);
        when(repo.findById(id)).thenReturn(Optional.of(k));
        return k;
    }

    // ---------- UC-TK-01 đăng ký ----------

    @Test
    @DisplayName("Đăng ký: mật khẩu lưu dạng BCrypt, mã KH<id>, ngày tạo được đặt")
    void dangKyHashMatKhau() {
        KhachHangDto kq = service.register(dk(" An ", "an@gmail.com", "0912345678"), "matkhau1");

        KhachHang k = saved.get(saved.size() - 1);
        assertThat(k.getMatKhau()).startsWith("$2").isNotEqualTo("matkhau1");
        assertThat(PasswordHasher.matches("matkhau1", k.getMatKhau())).isTrue();
        assertThat(k.getTenKhachHang()).isEqualTo("An");
        assertThat(k.getNgayTaoMa()).isNotNull();
        assertThat(saved).allSatisfy(s -> assertThat(s.getMaKhachHang()).isNotBlank().hasSizeLessThanOrEqualTo(20));
        assertThat(kq.getMa()).isEqualTo("KH11");
    }

    @Test
    @DisplayName("Đăng ký: trùng email tài khoản đã có mật khẩu -> lỗi, không lưu")
    void dangKyTrungEmail() {
        KhachHang co = khach(1, "an@gmail.com", null, "matkhaucu1");
        when(repo.findActiveByEmail("an@gmail.com")).thenReturn(co);

        assertThatThrownBy(() -> service.register(dk("An", "an@gmail.com", "0912345678"), "matkhau1"))
                .hasMessage("Email đã được sử dụng");
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Đăng ký: trùng SĐT khách mua tại quầy chưa có mật khẩu -> #271 hướng dẫn kích hoạt bằng SMS, không lưu")
    void dangKyTrungSdt() {
        KhachHang muaTaiQuay = khach(2, null, "0912345678", null);
        when(repo.findActiveBySoDienThoai("0912345678")).thenReturn(muaTaiQuay);

        assertThatThrownBy(() -> service.register(dk("An", null, "0912345678"), "matkhau1"))
                .isInstanceOf(com.vn.test.bshoes.controller.ChuaKichHoatException.class)
                .satisfies(e -> assertThat(((com.vn.test.bshoes.controller.ChuaKichHoatException) e).cach()).isEqualTo("sms"));
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Đăng ký: thiếu cả email lẫn SĐT, mật khẩu ngắn, SĐT sai -> lỗi")
    void dangKyDuLieuSai() {
        assertThatThrownBy(() -> service.register(dk("An", " ", ""), "matkhau1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.register(dk("An", "an@gmail.com", null), "123"))
                .hasMessageContaining("ít nhất 6");
        assertThatThrownBy(() -> service.register(dk("An", null, "12345"), "matkhau1"))
                .hasMessageContaining("Số điện thoại không hợp lệ");
        assertThatThrownBy(() -> service.register(dk(" ", "an@gmail.com", null), "matkhau1"))
                .hasMessage("Nhập tên khách hàng");
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Đăng ký: dữ liệu vượt cột hoặc sai luật -> lỗi 400 dễ hiểu, không chạm CSDL (trước đây 500)")
    void dangKyKiemTraTungTruong() {
        assertThatThrownBy(() -> service.register(dk("A".repeat(101), null, "0912345678"), "matkhau1"))
                .hasMessageContaining("tối đa 100");
        assertThatThrownBy(() -> service.register(dk("Nguyễn 123", null, "0912345678"), "matkhau1"))
                .hasMessageContaining("chỉ gồm chữ cái");
        assertThatThrownBy(() -> service.register(dk("An", "a".repeat(95) + "@x.com", null), "matkhau1"))
                .hasMessageContaining("tối đa 100");
        assertThatThrownBy(() -> service.register(dk("An", "a..b@gmail.com", null), "matkhau1"))
                .hasMessage("Email không hợp lệ");
        assertThatThrownBy(() -> service.register(dk("An", null, "0000000000"), "matkhau1"))
                .hasMessageContaining("Số điện thoại không hợp lệ");
        assertThatThrownBy(() -> service.register(dk("An", null, "0912345678"), "      "))
                .hasMessageContaining("dấu cách");
        assertThatThrownBy(() -> service.register(dk("An", null, "0912345678"), "x".repeat(73)))
                .hasMessageContaining("quá dài");
        KhachHangDto gt = dk("An", null, "0912345678");
        gt.setGioiTinh("Khác-rất-dài-quá");
        assertThatThrownBy(() -> service.register(gt, "matkhau1")).hasMessageContaining("Nam hoặc Nữ");
        verify(repo, never()).save(any());

        service.register(dk("Nguyễn Thị Ánh", "ten.ho+shop@mail.com.vn", "02438123456"), "mậtkhẩu1");
        assertThat(saved).isNotEmpty();
    }

    @Test
    @DisplayName("Đăng ký: email rỗng lưu NULL (unique index lọc NULL)")
    void dangKyEmailRongLaNull() {
        service.register(dk("An", "", "0912345678"), "matkhau1");
        assertThat(saved.get(0).getEmail()).isNull();
    }

    // ---------- UC-TK-02 đăng nhập ----------

    @Test
    @DisplayName("Đăng nhập bằng email hoặc SĐT với mật khẩu đúng")
    void dangNhapDung() {
        KhachHang k = khach(3, "b@gmail.com", "0911111111", "matkhau1");
        when(repo.findActiveByEmail("b@gmail.com")).thenReturn(k);
        when(repo.findActiveBySoDienThoai("0911111111")).thenReturn(k);

        assertThat(service.login("b@gmail.com", "matkhau1")).isNotNull();
        assertThat(service.login(" 0911111111 ", "matkhau1").getId()).isEqualTo(3);
    }

    @Test
    @DisplayName("Đăng nhập: sai mật khẩu / khách chưa đăng ký / bị khóa -> null")
    void dangNhapSai() {
        KhachHang k = khach(3, "b@gmail.com", null, "matkhau1");
        when(repo.findActiveByEmail("b@gmail.com")).thenReturn(k);
        assertThat(service.login("b@gmail.com", "sai")).isNull();

        KhachHang quay = khach(4, null, "0922222222", null);
        when(repo.findActiveBySoDienThoai("0922222222")).thenReturn(quay);
        assertThat(service.login("0922222222", "")).isNull();

        k.setTrangThai(false);
        assertThat(service.login("b@gmail.com", "matkhau1")).isNull();

        assertThat(service.login(null, "x")).isNull();
    }

    @Test
    @DisplayName("UC-AD-84: đăng nhập bằng tên đăng nhập khi không khớp SĐT; có '@' thì không tra tên đăng nhập")
    void dangNhapTenDangNhap() {
        KhachHang k = khach(11, "nhathuy@gmail.com", "0911000011", "123456");
        when(repo.findActiveByTenDangNhap("nhathuy")).thenReturn(k);

        assertThat(service.login(" nhathuy ", "123456").getId()).isEqualTo(11);
        assertThat(service.login("nhathuy", "sai")).isNull();
        assertThat(service.login("ai@gmail.com", "123456")).isNull();
        org.mockito.Mockito.verify(repo, org.mockito.Mockito.never()).findActiveByTenDangNhap("ai@gmail.com");
    }

    // ---------- UC-TK-03 hồ sơ ----------

    @Test
    @DisplayName("Sửa hồ sơ: chỉ đổi tên/giới tính/email/SĐT, không đụng mật khẩu, trạng thái")
    void suaHoSo() {
        KhachHang k = khach(5, "c@gmail.com", "0933333333", "matkhau1");
        String hashCu = k.getMatKhau();
        KhachHangDto d = dk("Tên mới", "moi@gmail.com", "0933333333");
        d.setGioiTinh("Nữ");
        d.setTrangThai(false);   // client cố gửi — phải bị bỏ qua

        service.updateProfile(5, d);

        assertThat(k.getTenKhachHang()).isEqualTo("Tên mới");
        assertThat(k.getEmail()).isEqualTo("moi@gmail.com");
        assertThat(k.getGioiTinh()).isEqualTo("Nữ");
        assertThat(k.getMatKhau()).isEqualTo(hashCu);
        assertThat(k.getTrangThai()).isTrue();
        assertThat(k.getNgayCapNhat()).isNotNull();
    }

    @Test
    @DisplayName("Sửa hồ sơ: không xóa được cả email lẫn SĐT; không lấy email của người khác")
    void suaHoSoSai() {
        khach(5, "c@gmail.com", "0933333333", "matkhau1");
        assertThatThrownBy(() -> service.updateProfile(5, dk("A", "", null)))
                .hasMessageContaining("đăng nhập");

        KhachHang khac = khach(6, "khac@gmail.com", null, null);
        when(repo.findActiveByEmail("khac@gmail.com")).thenReturn(khac);
        assertThatThrownBy(() -> service.updateProfile(5, dk("A", "khac@gmail.com", "0933333333")))
                .hasMessage("Email đã được sử dụng");
    }

    @Test
    @DisplayName("Sửa hồ sơ: giữ nguyên email của chính mình không bị coi là trùng")
    void suaHoSoGiuEmailCu() {
        KhachHang k = khach(5, "c@gmail.com", "0933333333", "matkhau1");
        when(repo.findActiveByEmail("c@gmail.com")).thenReturn(k);
        service.updateProfile(5, dk("A", "c@gmail.com", "0933333333"));
        verify(repo, atLeastOnce()).save(k);
    }

    @Test
    @DisplayName("Đổi mật khẩu: phải đúng mật khẩu cũ")
    void doiMatKhau() {
        KhachHang k = khach(7, "d@gmail.com", null, "matkhau1");

        assertThatThrownBy(() -> service.doiMatKhau(7, "sai", "matkhaumoi"))
                .hasMessage("Mật khẩu hiện tại không đúng");
        assertThatThrownBy(() -> service.doiMatKhau(7, "matkhau1", "123"))
                .hasMessageContaining("ít nhất 6");

        service.doiMatKhau(7, "matkhau1", "matkhaumoi");
        assertThat(PasswordHasher.matches("matkhaumoi", k.getMatKhau())).isTrue();
        assertThat(PasswordHasher.matches("matkhau1", k.getMatKhau())).isFalse();
    }

    // ---------- UC-AD-14 nhân viên tạo / sửa ----------

    @Test
    @DisplayName("Nhân viên tạo khách: ghi nguoi_tao_ma, ngay_tao_ma; không bao giờ INSERT mã rỗng")
    void nhanVienTaoKhach() {
        service.create(dk("Khách quầy", null, "0944444444"), "NV2");

        ArgumentCaptor<KhachHang> cap = ArgumentCaptor.forClass(KhachHang.class);
        verify(repo, atLeastOnce()).save(cap.capture());
        KhachHang k = cap.getValue();
        assertThat(k.getNguoiTaoMa()).isEqualTo("NV2");
        assertThat(k.getNgayTaoMa()).isNotNull();
        assertThat(k.getMaKhachHang()).isEqualTo("KH11");
        assertThat(k.getMatKhau()).isNull();
        assertThat(saved).allSatisfy(s -> assertThat(s.getMaKhachHang()).isNotBlank());
    }

    @Test
    @DisplayName("Nhân viên sửa khách: ghi nguoi_cap_nhat, chặn trùng SĐT")
    void nhanVienSuaKhach() {
        KhachHang k = khach(8, null, "0955555555", null);
        KhachHangDto d = dk("Tên", null, "0955555555");
        d.setId(8);
        service.update(d, "NV1");
        assertThat(k.getNguoiCapNhat()).isEqualTo("NV1");

        KhachHang khac = khach(9, null, "0966666666", null);
        when(repo.findActiveBySoDienThoai("0966666666")).thenReturn(khac);
        KhachHangDto d2 = dk("Tên", null, "0966666666");
        d2.setId(8);
        assertThatThrownBy(() -> service.update(d2, "NV1")).hasMessage("Số điện thoại đã được sử dụng");
    }
}
