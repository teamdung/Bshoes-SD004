package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.service.KhachHangService;
import com.vn.test.bshoes.service.PasswordHasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class KhachHangServiceImpl implements KhachHangService {

    static final int MAT_KHAU_TOI_THIEU = 6;
    // BCrypt chỉ nhận tối đa 72 byte; dài hơn thì thư viện ném lỗi tiếng Anh.
    static final int MAT_KHAU_TOI_DA_BYTE = 72;
    // Theo độ dài cột: ten_khach_hang NVARCHAR(100), email VARCHAR(100). Vượt quá thì SQL lỗi -> 500.
    static final int TEN_TOI_DA = 100;
    static final int EMAIL_TOI_DA = 100;
    // Phần trước @ không bắt đầu / kết thúc bằng dấu chấm, không có ".."; đuôi tên miền ít nhất 2 chữ cái.
    private static final Pattern EMAIL = Pattern.compile(
            "^(?!\\.)(?!.*\\.\\.)[A-Za-z0-9._%+-]+(?<!\\.)@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    // Di động 10 số đầu 03/05/07/08/09, hoặc máy bàn 11 số đầu 02.
    private static final Pattern SDT = Pattern.compile("^(0[35789]\\d{8}|02\\d{9})$");
    // Chữ cái (kể cả tiếng Việt có dấu), khoảng trắng và . ' - (vd. "Nguyễn Văn A.", "O'Neil").
    private static final Pattern TEN = Pattern.compile("^[\\p{L}\\p{M}][\\p{L}\\p{M} .'-]*$");
    private static final java.util.Set<String> GIOI_TINH = java.util.Set.of("Nam", "Nữ");

    private final KhachHangRepository repo;

    public KhachHangServiceImpl(KhachHangRepository repo) {
        this.repo = repo;
    }

    private KhachHangDto toDto(KhachHang e) {
        return new KhachHangDto(
                e.getId(),
                e.getMaKhachHang(),
                e.getTenKhachHang(),
                e.getGioiTinh(),
                e.getSoDienThoai(),
                e.getEmail(),
                e.getDiaChi(),
                e.getTrangThai(),
                e.getNguoiTaoMa(),
                e.getNgayTaoMa(),
                e.getNguoiCapNhat(),
                e.getNgayCapNhat(),
                e.getNgaySinh() != null ? e.getNgaySinh().toString() : null,
                e.getAnh(),
                e.daXacThucEmail()
        );
    }

    /** #184: ngày sinh không bắt buộc; có thì không sau hôm nay, từ năm 1900. Ảnh: đường dẫn upload hoặc http(s). */
    private static void ganThongTinThem(KhachHangDto dto, KhachHang e) {
        String ns = clean(dto.getNgaySinh());
        java.time.LocalDate d = null;
        if (ns != null) {
            try { d = java.time.LocalDate.parse(ns.substring(0, Math.min(10, ns.length()))); }
            catch (RuntimeException ex) { throw new IllegalArgumentException("Ngày sinh không hợp lệ"); }
            if (d.isAfter(java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")))) throw new IllegalArgumentException("Ngày sinh không được sau hôm nay");
            if (d.getYear() < 1900) throw new IllegalArgumentException("Ngày sinh không hợp lệ");
        }
        String anh = clean(dto.getAnh());
        if (anh != null && (anh.length() > 500 || !(anh.startsWith("/") || anh.startsWith("http://") || anh.startsWith("https://")))) {
            throw new IllegalArgumentException("Ảnh đại diện không hợp lệ");
        }
        e.setNgaySinh(d);
        e.setAnh(anh);
    }

    /** "" và khoảng trắng -> null, để unique index có lọc NULL không vấp chuỗi rỗng. */
    private static String clean(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }

    private static boolean daXoa(KhachHang e) {
        return Boolean.TRUE.equals(e.getTrangThaiXoa());
    }

    /**
     * Kiểm tra định dạng và chặn trùng email / SĐT với khách khác (chưa xóa).
     * {@code idHienTai} = khách đang sửa, null khi tạo mới.
     */
    private void kiemTraLienHe(String email, String sdt, Integer idHienTai) {
        if (email != null) {
            if (email.length() > EMAIL_TOI_DA) throw new IllegalArgumentException("Email tối đa " + EMAIL_TOI_DA + " ký tự");
            if (!EMAIL.matcher(email).matches()) throw new IllegalArgumentException("Email không hợp lệ");
            KhachHang trung = repo.findActiveByEmail(email);
            if (trung != null && !Objects.equals(trung.getId(), idHienTai)) {
                throw new IllegalArgumentException("Email đã được sử dụng");
            }
        }
        if (sdt != null) {
            if (!SDT.matcher(sdt).matches()) {
                throw new IllegalArgumentException("Số điện thoại không hợp lệ (di động 10 số đầu 03/05/07/08/09, máy bàn 11 số đầu 02)");
            }
            KhachHang trung = repo.findActiveBySoDienThoai(sdt);
            if (trung != null && !Objects.equals(trung.getId(), idHienTai)) {
                throw new IllegalArgumentException("Số điện thoại đã được sử dụng");
            }
        }
    }

    private static void kiemTraMatKhau(String matKhau) {
        if (matKhau == null || matKhau.length() < MAT_KHAU_TOI_THIEU) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất " + MAT_KHAU_TOI_THIEU + " ký tự");
        }
        if (matKhau.isBlank()) throw new IllegalArgumentException("Mật khẩu không được chỉ gồm dấu cách");
        if (matKhau.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAT_KHAU_TOI_DA_BYTE) {
            throw new IllegalArgumentException("Mật khẩu quá dài (tối đa " + MAT_KHAU_TOI_DA_BYTE + " ký tự không dấu)");
        }
    }

    private static String batBuocTen(String ten) {
        String t = clean(ten);
        if (t == null) throw new IllegalArgumentException("Nhập tên khách hàng");
        if (t.length() > TEN_TOI_DA) throw new IllegalArgumentException("Họ tên tối đa " + TEN_TOI_DA + " ký tự");
        if (!TEN.matcher(t).matches()) throw new IllegalArgumentException("Họ tên chỉ gồm chữ cái và khoảng trắng");
        return t;
    }

    /** null / rỗng = không chọn; còn lại chỉ nhận "Nam" hoặc "Nữ" (cột gioi_tinh NVARCHAR(10)). */
    private static String gioiTinh(String s) {
        String g = clean(s);
        if (g != null && !GIOI_TINH.contains(g)) throw new IllegalArgumentException("Giới tính chỉ nhận Nam hoặc Nữ");
        return g;
    }

    /**
     * ma_khach_hang NOT NULL + UNIQUE và ngay_tao_ma NOT NULL: Hibernate gửi NULL tường minh
     * nên DEFAULT GETDATE() của CSDL không có tác dụng. Đặt mã tạm duy nhất, lưu lấy id,
     * rồi đổi thành KH&lt;id&gt; (cùng cách với DatTruocServiceImpl).
     */
    private KhachHang luuMoi(KhachHang e, String nguoiTao) {
        Instant now = Instant.now();
        e.setNgayTaoMa(now);
        e.setNgayCapNhat(now);
        e.setNguoiTaoMa(nguoiTao);
        e.setTrangThaiXoa(false);
        e.setMaKhachHang(("T" + UUID.randomUUID().toString().replace("-", "")).substring(0, 20));
        e = repo.save(e);
        e.setMaKhachHang("KH" + e.getId());
        return repo.save(e);
    }

    private KhachHang require(int id) {
        KhachHang e = repo.findById(id).orElse(null);
        if (e == null || daXoa(e)) throw new IllegalArgumentException("Khách hàng không tồn tại.");
        return e;
    }

    @Override
    public List<KhachHangDto> findAll() {
        return repo.findActive().stream().map(this::toDto).toList();
    }

    @Override
    public KhachHangDto findById(int id) {
        return repo.findById(id).filter(e -> !daXoa(e)).map(this::toDto).orElse(null);
    }

    @Override
    public List<KhachHangDto> search(String keyword) {
        return repo.search(keyword).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public KhachHangDto create(KhachHangDto dto, String nguoiThucHien) {
        String email = clean(dto.getEmail());
        String sdt = clean(dto.getSdt());
        kiemTraLienHe(email, sdt, null);
        KhachHang e = new KhachHang();
        e.setTenKhachHang(batBuocTen(dto.getTen()));
        e.setGioiTinh(gioiTinh(dto.getGioiTinh()));
        e.setSoDienThoai(sdt);
        e.setEmail(email);
        e.setDiaChi(clean(dto.getDiaChi()));
        e.setTrangThai(dto.getTrangThai() == null ? Boolean.TRUE : dto.getTrangThai());
        ganThongTinThem(dto, e);
        return toDto(luuMoi(e, nguoiThucHien));
    }

    @Override
    @Transactional
    public KhachHangDto update(KhachHangDto dto, String nguoiThucHien) {
        KhachHang e = require(dto.getId());
        String email = clean(dto.getEmail());
        String sdt = clean(dto.getSdt());
        kiemTraLienHe(email, sdt, e.getId());
        e.setTenKhachHang(batBuocTen(dto.getTen()));
        e.setGioiTinh(gioiTinh(dto.getGioiTinh()));
        e.setSoDienThoai(sdt);
        e.setEmail(email);
        e.setDiaChi(clean(dto.getDiaChi()));
        if (dto.getTrangThai() != null) e.setTrangThai(dto.getTrangThai());
        ganThongTinThem(dto, e);
        e.setNguoiCapNhat(nguoiThucHien);
        e.setNgayCapNhat(Instant.now());
        return toDto(repo.save(e));
    }

    /** #184: công tắc Hoạt động ⇄ Không hoạt động ở danh sách (không hoạt động = khóa đăng nhập của khách). */
    @Override
    @Transactional
    public KhachHangDto doiTrangThai(int id, boolean hoatDong, String nguoiThucHien) {
        KhachHang e = require(id);
        e.setTrangThai(hoatDong);
        e.setNguoiCapNhat(nguoiThucHien);
        e.setNgayCapNhat(Instant.now());
        return toDto(repo.save(e));
    }

    @Override
    @Transactional
    public void delete(int id) {
        KhachHang e = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Khách hàng không tồn tại."));
        e.setTrangThaiXoa(true);
        e.setNgayCapNhat(Instant.now());
        repo.save(e);
    }

    // ---------------------------------------------------------------- tài khoản khách

    @Override
    @Transactional
    public KhachHangDto register(KhachHangDto dto, String password) {
        String ten = batBuocTen(dto.getTen());
        String email = clean(dto.getEmail());
        String sdt = clean(dto.getSdt());
        if (email == null && sdt == null) {
            throw new IllegalArgumentException("Nhập email hoặc số điện thoại để làm tên đăng nhập");
        }
        kiemTraMatKhau(password);
        // Khách mua tại quầy / đặt trước đã có hồ sơ (chưa có mật khẩu) với SĐT này. Không tự
        // gán mật khẩu vào hồ sơ đó: không xác minh được người đăng ký là chủ SĐT.
        // #271: nhưng báo rõ cách kích hoạt (OTP email / SMS / Google) thay vì chỉ "đã được sử dụng".
        KhachHang theoEmail = email == null ? null : repo.findActiveByEmail(email);
        KhachHang theoSdt = sdt == null ? null : repo.findActiveBySoDienThoai(sdt);
        KhachHang trung = theoEmail != null ? theoEmail : theoSdt;
        boolean motHoSo = theoEmail == null || theoSdt == null || Objects.equals(theoEmail.getId(), theoSdt.getId());
        if (trung != null && motHoSo && cachKichHoat(trung) != null) {
            throw taoLoiChuaKichHoat(trung, theoEmail != null ? email : null, true);
        }
        kiemTraLienHe(email, sdt, null);

        KhachHang e = new KhachHang();
        e.setTenKhachHang(ten);
        e.setGioiTinh(gioiTinh(dto.getGioiTinh()));
        e.setSoDienThoai(sdt);
        e.setEmail(email);
        e.setMatKhau(PasswordHasher.hash(password));
        e.setTrangThai(Boolean.TRUE);
        return toDto(luuMoi(e, "Khách tự đăng ký"));
    }

    @Override
    @Transactional(readOnly = true)
    public KhachHangDto login(String username, String password) {
        String u = clean(username);
        if (u == null || password == null) return null;
        KhachHang e = timTaiKhoan(u);
        if (e == null || Boolean.FALSE.equals(e.getTrangThai())) return null;
        if (!PasswordHasher.matches(password, e.getMatKhau())) return null;
        return toDto(e);
    }

    /** #271: hồ sơ chưa có mật khẩu thì cách kích hoạt: google | email | sms; có mật khẩu rồi → null. */
    static String cachKichHoat(KhachHang e) {
        if (e == null || e.getMatKhau() != null) return null;
        if (e.getGoogleSub() != null) return "google";
        return e.getEmail() != null ? "email" : "sms";
    }

    private static com.vn.test.bshoes.controller.ChuaKichHoatException taoLoiChuaKichHoat(KhachHang e, String emailDaNhap, boolean dangKy) {
        String cach = cachKichHoat(e);
        String dau = dangKy
                ? "Email / số điện thoại này đã có hồ sơ khách hàng tại cửa hàng (tạo khi bạn mua tại quầy) nhưng chưa có mật khẩu. "
                : "Tài khoản này chưa có mật khẩu (cửa hàng tạo khi bạn mua tại quầy). ";
        String msg = switch (cach) {
            case "google" -> "Tài khoản này đăng nhập bằng Google và chưa có mật khẩu. Hãy bấm \"Đăng nhập với Google\", "
                    + "hoặc \"Quên mật khẩu\" để đặt mật khẩu.";
            case "email" -> dau + "Bấm \"Kích hoạt tài khoản\" để nhận mã OTP qua email và đặt mật khẩu — lịch sử mua hàng, "
                    + "điểm thưởng được giữ nguyên.";
            default -> dau + "Hãy đăng nhập bằng SMS (mã OTP gửi về số điện thoại), sau đó đặt mật khẩu ở mục Tài khoản.";
        };
        return new com.vn.test.bshoes.controller.ChuaKichHoatException(msg, cach, "email".equals(cach) || "google".equals(cach) ? emailDaNhap : null);
    }

    @Override
    @Transactional(readOnly = true)
    public com.vn.test.bshoes.controller.ChuaKichHoatException loiChuaKichHoat(String username, boolean dangKy) {
        String u = clean(username);
        KhachHang e = u == null ? null : timTaiKhoan(u);
        if (cachKichHoat(e) == null) return null;
        return taoLoiChuaKichHoat(e, u.contains("@") ? u : null, dangKy);
    }

    /** Có "@" → email; không thì số điện thoại, không khớp số nào thì thử tên đăng nhập (UC-AD-84). */
    private KhachHang timTaiKhoan(String u) {
        KhachHang e = u.contains("@") ? repo.findActiveByEmail(u) : repo.findActiveBySoDienThoai(u);
        if (e == null && !u.contains("@")) e = repo.findActiveByTenDangNhap(u);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public com.vn.test.bshoes.service.TrangThaiTaiKhoan trangThaiTaiKhoan(String username) {
        String u = clean(username);
        KhachHang e = u == null ? null : timTaiKhoan(u);
        if (e == null) return com.vn.test.bshoes.service.TrangThaiTaiKhoan.KHONG_TON_TAI;
        if (Boolean.FALSE.equals(e.getTrangThai())) return com.vn.test.bshoes.service.TrangThaiTaiKhoan.DA_TAT;
        return e.getMatKhau() == null ? com.vn.test.bshoes.service.TrangThaiTaiKhoan.CHUA_CO_MAT_KHAU
                : com.vn.test.bshoes.service.TrangThaiTaiKhoan.HOAT_DONG;
    }

    @Override
    @Transactional
    public KhachHangDto updateProfile(int idKhachHang, KhachHangDto dto) {
        KhachHang e = require(idKhachHang);
        String email = clean(dto.getEmail());
        String sdt = clean(dto.getSdt());
        // Còn ít nhất một tên đăng nhập, không thì khách tự khóa mình ngoài (tài khoản Google / Zalo thì
        // vẫn đăng nhập được qua Google / Zalo).
        if (email == null && sdt == null && e.getGoogleSub() == null && e.getZaloId() == null) {
            throw new IllegalArgumentException("Cần giữ lại email hoặc số điện thoại để đăng nhập");
        }
        kiemTraLienHe(email, sdt, e.getId());
        e.setTenKhachHang(batBuocTen(dto.getTen()));
        e.setGioiTinh(gioiTinh(dto.getGioiTinh()));
        e.setEmail(email);
        e.setSoDienThoai(sdt);
        e.setNguoiCapNhat(e.getMaKhachHang());
        e.setNgayCapNhat(Instant.now());
        return toDto(repo.save(e));
    }

    @Override
    @Transactional
    public void doiMatKhau(int idKhachHang, String matKhauCu, String matKhauMoi) {
        KhachHang e = require(idKhachHang);
        // Tài khoản tạo bằng Google chưa có mật khẩu: khách đã đăng nhập (qua Google) đặt mới luôn.
        if (e.getMatKhau() != null && !PasswordHasher.matches(matKhauCu, e.getMatKhau())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng");
        }
        kiemTraMatKhau(matKhauMoi);
        e.setMatKhau(PasswordHasher.hash(matKhauMoi));
        e.setNguoiCapNhat(e.getMaKhachHang());
        e.setNgayCapNhat(Instant.now());
        repo.save(e);
    }

    // ---------------------------------------------------------------- đăng nhập Google (UC-AD-62)

    @Override
    @Transactional
    public KhachHangDto dangNhapGoogle(String googleSub, String email, String ten) {
        if (clean(googleSub) == null) throw new IllegalArgumentException("Thiếu mã tài khoản Google");
        String mail = clean(email);
        if (mail == null) throw new IllegalArgumentException("Tài khoản Google không có email");
        KhachHang e = repo.findByGoogleSub(googleSub);
        if (e == null) {
            e = repo.findActiveByEmail(mail);
            if (e != null) {
                if (e.getGoogleSub() != null) {   // email này đã gắn với tài khoản Google khác
                    throw new IllegalStateException("Email này đã liên kết với một tài khoản Google khác");
                }
                e.setGoogleSub(googleSub);
                e.setEmailDaXacThuc(mail);   // #198: Google đã xác thực email này
                e.setNguoiCapNhat("Google");
                e.setNgayCapNhat(Instant.now());
                e = repo.save(e);
            } else {
                KhachHang moi = new KhachHang();
                moi.setTenKhachHang(tenTuGoogle(ten, mail));
                moi.setEmail(mail);
                moi.setGoogleSub(googleSub);
                moi.setEmailDaXacThuc(mail);   // #198
                moi.setTrangThai(Boolean.TRUE);
                e = luuMoi(moi, "Đăng nhập Google");
            }
        }
        if (Boolean.TRUE.equals(e.getTrangThaiXoa()) || Boolean.FALSE.equals(e.getTrangThai())) {
            throw new IllegalStateException("Tài khoản đã bị khóa, vui lòng liên hệ cửa hàng");
        }
        // #198: tài khoản Google cũ có email trùng email Google → coi là đã xác thực
        if (!e.daXacThucEmail() && e.getEmail() != null && e.getEmail().trim().equalsIgnoreCase(mail)) {
            e.setEmailDaXacThuc(mail);
            e = repo.save(e);
        }
        return toDto(e);
    }

    // ---------------------------------------------------------------- SĐT + OTP, Zalo (UC-AD-70)

    @Override
    @Transactional
    public KhachHangDto dangNhapOtp(String soDienThoai) {
        String sdt = clean(soDienThoai);
        if (sdt == null || !SDT.matcher(sdt).matches()) throw new IllegalArgumentException("Số điện thoại không hợp lệ");
        KhachHang e = repo.findActiveBySoDienThoai(sdt);
        if (e == null) {
            // Như Shopee / Tiki: SĐT chưa có tài khoản thì xác minh OTP xong là tạo luôn.
            KhachHang moi = new KhachHang();
            moi.setTenKhachHang("Khách hàng");
            moi.setSoDienThoai(sdt);
            moi.setTrangThai(Boolean.TRUE);
            e = luuMoi(moi, "Đăng nhập SĐT");
        }
        if (Boolean.FALSE.equals(e.getTrangThai())) throw new IllegalStateException("Tài khoản đã bị khóa, vui lòng liên hệ cửa hàng");
        return toDto(e);
    }

    @Override
    @Transactional
    public KhachHangDto dangNhapZalo(String zaloId, String ten) {
        if (clean(zaloId) == null) throw new IllegalArgumentException("Thiếu mã tài khoản Zalo");
        KhachHang e = repo.findByZaloId(zaloId);
        if (e == null) {
            KhachHang moi = new KhachHang();
            moi.setTenKhachHang(tenTuGoogle(ten, null));
            moi.setZaloId(zaloId);
            moi.setTrangThai(Boolean.TRUE);
            e = luuMoi(moi, "Đăng nhập Zalo");
        }
        if (Boolean.TRUE.equals(e.getTrangThaiXoa()) || Boolean.FALSE.equals(e.getTrangThai())) {
            throw new IllegalStateException("Tài khoản đã bị khóa, vui lòng liên hệ cửa hàng");
        }
        return toDto(e);
    }

    /** Tên Google có thể chứa số / ký tự lạ hoặc quá dài: không hợp lệ thì dùng "Khách hàng". */
    static String tenTuGoogle(String ten, String email) {
        String t = clean(ten);
        if (t != null && t.length() <= TEN_TOI_DA && TEN.matcher(t).matches()) return t;
        return "Khách hàng";
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> baoMat(int idKhachHang) {
        KhachHang e = require(idKhachHang);
        return java.util.Map.of("coMatKhau", e.getMatKhau() != null, "lienKetGoogle", e.getGoogleSub() != null,
                "lienKetZalo", e.getZaloId() != null, "coSdt", e.getSoDienThoai() != null, "coEmail", e.getEmail() != null);
    }
}
