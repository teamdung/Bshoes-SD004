package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.VaiTroRepository;
import com.vn.test.bshoes.security.HardcodedPermissions;
import com.vn.test.bshoes.security.SecurityContextUtil;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.NhanVienService;
import com.vn.test.bshoes.service.PasswordHasher;
import com.vn.test.bshoes.service.TaiKhoanNhanVien;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class NhanVienServiceImpl implements NhanVienService {

    // Theo độ dài cột nhan_vien: ten NVARCHAR(100), tai_khoan VARCHAR(50), email VARCHAR(100).
    static final int TEN_TOI_DA = 100;
    static final int EMAIL_TOI_DA = 100;
    static final int MAT_KHAU_TOI_THIEU = 6;
    static final int MAT_KHAU_TOI_DA_BYTE = 72;   // giới hạn của BCrypt
    private static final Pattern TAI_KHOAN = Pattern.compile("^[A-Za-z0-9._]{3,50}$");
    private static final Pattern EMAIL = Pattern.compile(
            "^(?!\\.)(?!.*\\.\\.)[A-Za-z0-9._%+-]+(?<!\\.)@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    // Cùng luật với form NhanVienView: SĐT bắt đầu bằng 0, 9–11 chữ số; CCCD 9–12 chữ số.
    private static final Pattern SDT = Pattern.compile("^0\\d{8,10}$");
    private static final Pattern CCCD = Pattern.compile("^\\d{9,12}$");
    private static final Pattern TEN = Pattern.compile("^[\\p{L}\\p{M}][\\p{L}\\p{M} .'-]*$");
    private static final Set<String> GIOI_TINH = Set.of("Nam", "Nữ");

    private final NhanVienRepository repo;
    private final VaiTroRepository vaiTroRepository;

    private com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setNhatKyThaoTacService(com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService) {
        this.nhatKyThaoTacService = nhatKyThaoTacService;
    }

    private com.vn.test.bshoes.service.CaLamService caLam;

    /** #288: nhân viên nghỉ (tắt / xóa) thì hủy lịch làm việc sắp tới chưa vào ca. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCaLam(@org.springframework.context.annotation.Lazy com.vn.test.bshoes.service.CaLamService caLam) {
        this.caLam = caLam;
    }

    private void huyLichSapToi(NhanVien e) {
        if (caLam != null) caLam.huyLichSapToiCuaNhanVien(e.getId(), "Hệ thống (nhân viên nghỉ)");
    }

    private SessionRegistry sessions;

    /** Khóa / xóa / đổi vai trò / đổi mật khẩu thì hủy các phiên đang mở của nhân viên đó. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setSessions(SessionRegistry sessions) {
        this.sessions = sessions;
    }

    private com.vn.test.bshoes.service.EmailService emailService;

    /** #159: gửi tài khoản + mật khẩu tự sinh cho nhân viên mới (chưa cấu hình SMTP thì chỉ ghi log). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEmailService(com.vn.test.bshoes.service.EmailService emailService) {
        this.emailService = emailService;
    }

    public NhanVienServiceImpl(NhanVienRepository repo, VaiTroRepository vaiTroRepository) {
        this.repo = repo;
        this.vaiTroRepository = vaiTroRepository;
    }

    private NhanVienDto toDto(NhanVien e) {
        return new NhanVienDto(
                e.getId(),
                e.getMaNhanVien(),
                e.getTenNhanVien(),
                e.getTaiKhoan(),
                e.getEmail(),
                e.getSoDienThoai(),
                e.getCccd(),
                e.getChucVu(),
                e.getGioiTinh(),
                e.getIdVaiTro() != null ? e.getIdVaiTro().getTenVaiTro() : null,
                e.getTrangThai(),
                e.getIdVaiTro() != null ? e.getIdVaiTro().getId() : null,
                null,
                null,
                e.getNgaySinh() != null ? java.time.LocalDate.ofInstant(e.getNgaySinh(), java.time.ZoneOffset.UTC).toString() : null,
                e.getDiaChi(),
                e.getAnh()
        );
    }

    /** #182: ngày sinh lưu cột DATE — ghi nửa đêm UTC của ngày đó để không lệch ngày khi đổi múi giờ. */
    private static Instant ngaySinh(String s) {
        if (!StringUtils.hasText(s)) return null;
        java.time.LocalDate d;
        try { d = java.time.LocalDate.parse(s.trim().substring(0, Math.min(10, s.trim().length()))); }
        catch (RuntimeException ex) { throw new IllegalArgumentException("Ngày sinh không hợp lệ"); }
        java.time.LocalDate homNay = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        if (d.isAfter(homNay)) throw new IllegalArgumentException("Ngày sinh không được sau hôm nay");
        if (d.isAfter(homNay.minusYears(15))) throw new IllegalArgumentException("Nhân viên phải từ đủ 15 tuổi");
        if (d.getYear() < 1900) throw new IllegalArgumentException("Ngày sinh không hợp lệ");
        return d.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
    }

    /** #182: địa chỉ tối đa 255 ký tự, ảnh là đường dẫn upload hoặc http(s). */
    private static void ganThongTinThem(NhanVienDto dto, NhanVien e) {
        String dc = clean(dto.getDiaChi());
        if (dc != null && dc.length() > 255) throw new IllegalArgumentException("Địa chỉ tối đa 255 ký tự");
        String anh = clean(dto.getAnh());
        if (anh != null && (anh.length() > 500 || !(anh.startsWith("/") || anh.startsWith("http://") || anh.startsWith("https://")))) {
            throw new IllegalArgumentException("Ảnh đại diện không hợp lệ");
        }
        e.setNgaySinh(ngaySinh(dto.getNgaySinh()));
        e.setDiaChi(dc);
        e.setAnh(anh);
    }

    /**
     * Vai trò là nguồn sự thật duy nhất cho chức vụ. Form nhân viên trước đây có thêm
     * một ô text "Chức vụ" tự do bên cạnh dropdown vai trò, nên hai trường cùng nghĩa
     * dễ lệch nhau. Nay chỉ còn dropdown, và chuc_vu được suy ra từ tên vai trò để cột
     * cũ trong DB vẫn nhất quán.
     */
    private void applyVaiTro(NhanVienDto dto, NhanVien e) {
        // id_vai_tro NOT NULL: thiếu hoặc sai thì báo rõ thay vì để SQL lỗi 500.
        if (dto.getIdVaiTro() == null) throw new IllegalArgumentException("Chọn vai trò cho nhân viên");
        e.setIdVaiTro(vaiTroRepository.findById(dto.getIdVaiTro())
                .orElseThrow(() -> new IllegalArgumentException("Vai trò không tồn tại")));
        e.setChucVu(e.getIdVaiTro().getTenVaiTro());
    }

    private static String clean(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }

    /** Cùng các luật với form NhanVienView (frontend chặn trước, backend chặn lại khi gọi API thẳng). */
    private static void kiemTraDuLieu(NhanVienDto dto) {
        String ten = clean(dto.getTen());
        if (ten == null) throw new IllegalArgumentException("Nhập tên nhân viên");
        if (ten.length() > TEN_TOI_DA) throw new IllegalArgumentException("Tên tối đa " + TEN_TOI_DA + " ký tự");
        if (!TEN.matcher(ten).matches()) throw new IllegalArgumentException("Tên chỉ gồm chữ cái và khoảng trắng");
        dto.setTen(ten);

        String tk = clean(dto.getTaiKhoan());
        if (tk == null) throw new IllegalArgumentException("Nhập tài khoản đăng nhập");
        if (!TAI_KHOAN.matcher(tk).matches()) {
            throw new IllegalArgumentException("Tài khoản 3–50 ký tự, chỉ gồm chữ không dấu, số, dấu chấm và gạch dưới");
        }
        dto.setTaiKhoan(tk);

        String email = clean(dto.getEmail());
        if (email != null) {
            if (email.length() > EMAIL_TOI_DA) throw new IllegalArgumentException("Email tối đa " + EMAIL_TOI_DA + " ký tự");
            if (!EMAIL.matcher(email).matches()) throw new IllegalArgumentException("Email không hợp lệ");
        }
        dto.setEmail(email);

        String sdt = clean(dto.getSdt());
        if (sdt == null) throw new IllegalArgumentException("Số điện thoại là bắt buộc");
        if (!SDT.matcher(sdt).matches()) throw new IllegalArgumentException("Số điện thoại không hợp lệ (bắt đầu bằng 0, 9–11 chữ số)");
        dto.setSdt(sdt);

        String cccd = clean(dto.getCccd());
        if (cccd == null) throw new IllegalArgumentException("CCCD là bắt buộc");
        if (!CCCD.matcher(cccd).matches()) throw new IllegalArgumentException("CCCD phải là 9–12 chữ số");
        dto.setCccd(cccd);

        String gt = clean(dto.getGioiTinh());
        if (gt != null && !GIOI_TINH.contains(gt)) throw new IllegalArgumentException("Giới tính chỉ nhận Nam hoặc Nữ");
        dto.setGioiTinh(gt);
    }

    @Override
    @Transactional
    public void doiMatKhau(int id, String matKhauCu, String matKhauMoi) {
        NhanVien e = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Nhân viên không tồn tại."));
        if (matKhauCu == null || !PasswordHasher.matches(matKhauCu, e.getMatKhau())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng");
        }
        if (matKhauMoi == null) throw new IllegalArgumentException("Nhập mật khẩu mới");
        kiemTraMatKhau(matKhauMoi);
        if (PasswordHasher.matches(matKhauMoi, e.getMatKhau())) throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại");
        e.setMatKhau(PasswordHasher.hash(matKhauMoi));
        e.setNgayCapNhat(Instant.now());
        repo.save(e);
    }

    @Override
    @Transactional
    public NhanVienDto doiAnh(int id, String anh) {
        NhanVien e = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Nhân viên không tồn tại."));
        String a = clean(anh);
        if (a != null && (a.length() > 500 || !(a.startsWith("/") || a.startsWith("http://") || a.startsWith("https://")))) {
            throw new IllegalArgumentException("Ảnh đại diện không hợp lệ");
        }
        e.setAnh(a);
        e.setNgayCapNhat(Instant.now());
        repo.save(e);
        return findById(id);
    }

    private static void kiemTraMatKhau(String matKhau) {
        if (matKhau.length() < MAT_KHAU_TOI_THIEU) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất " + MAT_KHAU_TOI_THIEU + " ký tự");
        }
        if (matKhau.isBlank()) throw new IllegalArgumentException("Mật khẩu không được chỉ gồm dấu cách");
        if (matKhau.getBytes(StandardCharsets.UTF_8).length > MAT_KHAU_TOI_DA_BYTE) {
            throw new IllegalArgumentException("Mật khẩu quá dài (tối đa " + MAT_KHAU_TOI_DA_BYTE + " ký tự không dấu)");
        }
    }

    private NhanVien timHoacBaoLoi(Integer id) {
        if (id == null) throw new IllegalArgumentException("Thiếu id nhân viên");
        return repo.findById(id)
                .filter(e -> !Boolean.TRUE.equals(e.getTrangThaiXoa()))
                .orElseThrow(() -> new IllegalArgumentException("Nhân viên không tồn tại hoặc đã bị xóa"));
    }

    private static boolean laAdmin(NhanVien e) {
        return e.getIdVaiTro() != null && HardcodedPermissions.isFullAccess(e.getIdVaiTro().getMaVaiTro());
    }

    /**
     * Chỉ ADMIN mới tạo / sửa / xóa tài khoản ADMIN và cấp vai trò ADMIN. Không chặn thì
     * MANAGER (vào được màn Nhân viên) tự nâng mình lên toàn quyền được.
     * Không có phiên (gọi từ test, tác vụ nền) thì bỏ qua.
     */
    private static void chanNangQuyen(NhanVien e) {
        SessionRegistry.Session actor = SecurityContextUtil.get();
        if (actor == null || HardcodedPermissions.ALL.equals(actor.quyen())) return;
        if (laAdmin(e)) {
            throw new IllegalArgumentException("Chỉ quản trị viên (ADMIN) mới được tạo, sửa hoặc xóa tài khoản quản trị viên");
        }
    }

    /** Không tự khóa / tự xóa tài khoản đang dùng: lỡ tay thì không ai mở lại được. */
    private static void chanTuKhoa(NhanVien e, String viec) {
        SessionRegistry.Session actor = SecurityContextUtil.get();
        if (actor != null && Objects.equals(actor.idNhanVien(), e.getId())) {
            throw new IllegalArgumentException("Không thể tự " + viec + " tài khoản đang đăng nhập");
        }
    }

    private void huyPhien(Integer idNhanVien) {
        if (sessions != null) sessions.revokeAllForNhanVien(idNhanVien);
    }

    // The three reads below are @Transactional(readOnly = true) AND use the
    // fetch-join queries: toDto() dereferences the LAZY idVaiTro proxy, and with
    // spring.jpa.open-in-view=false that blew up outside a session
    // (LazyInitializationException -> 500 on GET /api/nhan-vien).
    @Override
    @Transactional(readOnly = true)
    public List<NhanVienDto> findAll() {
        return repo.findActive().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public NhanVienDto findById(int id) {
        NhanVien e = repo.findWithVaiTro(id);
        return e != null ? toDto(e) : null;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NhanVienDto> search(String ten, String gioiTinh) {
        String gt = StringUtils.hasText(gioiTinh) ? gioiTinh : "all";
        return repo.search(ten, gt).stream().map(this::toDto).toList();
    }

    /**
     * Tài khoản phải là duy nhất: đăng nhập tìm nhân viên theo tai_khoan, nên hai người
     * trùng tài khoản thì một trong hai không bao giờ đăng nhập được. CSDL có
     * UQ_nhan_vien_tai_khoan, nhưng chặn ở đây để trả thông báo dễ hiểu thay vì lỗi SQL.
     *
     * Inspector cho phép "Tạo mới" từ một nhân viên đang chọn, khiến trùng tài khoản
     * trở thành thao tác một-cú-nhấp, nên bỏ trống chỗ này không còn chấp nhận được.
     */
    private void kiemTraTaiKhoanTrung(String taiKhoan, Integer idHienTai) {
        if (!StringUtils.hasText(taiKhoan)) return;
        NhanVien trung = repo.findByTaiKhoan(taiKhoan);
        if (trung != null && !Objects.equals(trung.getId(), idHienTai)) {
            throw new IllegalArgumentException("Tài khoản \"" + taiKhoan + "\" đã tồn tại, chọn tên khác");
        }
    }

    @Override
    @Transactional
    public NhanVienDto create(NhanVienDto dto) {
        // #159: tài khoản + mật khẩu do hệ thống sinh, bỏ qua giá trị client gửi; email bắt buộc.
        String ten = clean(dto.getTen());
        if (ten != null) {
            String goc = TaiKhoanNhanVien.goc(ten);
            dto.setTaiKhoan(TaiKhoanNhanVien.tiepTheo(goc, repo.findTaiKhoanTheoGoc(goc)));
        }
        String matKhau = TaiKhoanNhanVien.matKhau();
        dto.setMatKhau(matKhau);
        kiemTraDuLieu(dto);
        if (dto.getEmail() == null) throw new IllegalArgumentException("Nhập email nhân viên");
        kiemTraTaiKhoanTrung(dto.getTaiKhoan(), null);
        NhanVien e = new NhanVien();
        e.setTenNhanVien(dto.getTen());
        e.setTaiKhoan(dto.getTaiKhoan());
        e.setEmail(dto.getEmail());
        e.setSoDienThoai(dto.getSdt());
        e.setCccd(dto.getCccd());
        e.setGioiTinh(dto.getGioiTinh());
        ganThongTinThem(dto, e);
        e.setMatKhau(PasswordHasher.hash(dto.getMatKhau()));
        e.setTrangThai(dto.getTrangThai() == null ? Boolean.TRUE : dto.getTrangThai());
        e.setTrangThaiXoa(false);
        applyVaiTro(dto, e);
        chanNangQuyen(e);
        // ma_nhan_vien và ngay_tao_ma / ngay_cap_nhat NOT NULL: Hibernate gửi NULL tường minh
        // nên DEFAULT của CSDL không áp dụng. Mã tạm duy nhất, đổi thành NV<id> khi có id.
        Instant now = Instant.now();
        e.setNgayTaoMa(now);
        e.setNgayCapNhat(now);
        e.setMaNhanVien(("T" + UUID.randomUUID().toString().replace("-", "")).substring(0, 20));
        e = repo.save(e);
        e.setMaNhanVien("NV" + e.getId());
        NhanVienDto kq = toDto(repo.save(e));
        kq.setMatKhauTuSinh(matKhau);
        if (emailService != null) {
            emailService.gui(e.getEmail(), "Tài khoản nhân viên BShoes",
                    "Chào " + e.getTenNhanVien() + ",\n\nTài khoản đăng nhập trang quản lý BShoes của bạn:\n"
                            + "  Tài khoản: " + e.getTaiKhoan() + "\n  Mật khẩu: " + matKhau
                            + "\n\nBạn có thể đổi mật khẩu sau khi đăng nhập.\n\nBShoes");
        }
        return kq;
    }

    @Override
    @Transactional
    public NhanVienDto update(NhanVienDto dto) {
        NhanVien e = timHoacBaoLoi(dto.getId());
        kiemTraDuLieu(dto);
        if (StringUtils.hasText(dto.getMatKhau())) kiemTraMatKhau(dto.getMatKhau());
        kiemTraTaiKhoanTrung(dto.getTaiKhoan(), dto.getId());
        chanNangQuyen(e);   // tài khoản đang là ADMIN
        if (Boolean.FALSE.equals(dto.getTrangThai()) && !Boolean.FALSE.equals(e.getTrangThai())) chanTuKhoa(e, "khóa");
        boolean choNghi = Boolean.FALSE.equals(dto.getTrangThai()) && !Boolean.FALSE.equals(e.getTrangThai());
        boolean huyPhien = StringUtils.hasText(dto.getMatKhau())
                || (Boolean.FALSE.equals(dto.getTrangThai()) && !Boolean.FALSE.equals(e.getTrangThai()));
        e.setTenNhanVien(dto.getTen());
        e.setTaiKhoan(dto.getTaiKhoan());
        e.setEmail(dto.getEmail());
        e.setSoDienThoai(dto.getSdt());
        e.setCccd(dto.getCccd());
        e.setGioiTinh(dto.getGioiTinh());
        ganThongTinThem(dto, e);
        // Để trống = giữ nguyên mật khẩu hiện tại.
        if (StringUtils.hasText(dto.getMatKhau())) e.setMatKhau(PasswordHasher.hash(dto.getMatKhau()));
        if (dto.getTrangThai() != null) e.setTrangThai(dto.getTrangThai());
        e.setNgayCapNhat(Instant.now());
        Integer oldVtId = e.getIdVaiTro() != null ? e.getIdVaiTro().getId() : null;
        String oldVtTen = e.getIdVaiTro() != null ? e.getIdVaiTro().getTenVaiTro() : "(chưa có)";
        applyVaiTro(dto, e);
        chanNangQuyen(e);   // vai trò mới là ADMIN
        Integer newVtId = e.getIdVaiTro() != null ? e.getIdVaiTro().getId() : null;
        String newVtTen = e.getIdVaiTro() != null ? e.getIdVaiTro().getTenVaiTro() : "(không có)";
        if (!java.util.Objects.equals(oldVtId, newVtId)) {
            huyPhien = true;   // quyền nằm trong phiên, đổi vai trò thì phải đăng nhập lại
            if (nhatKyThaoTacService != null) {
                nhatKyThaoTacService.ghiLog(null, "DOI_QUYEN", "NHAN_VIEN", e.getMaNhanVien(), oldVtTen, newVtTen, "Đổi vai trò nhân viên " + e.getTenNhanVien() + " (" + e.getMaNhanVien() + ")");
            }
        }
        // Quyền suy ra từ vai trò (HardcodedPermissions), nên đổi vai trò là đổi quyền luôn.
        NhanVienDto kq = toDto(repo.save(e));
        if (huyPhien) huyPhien(e.getId());
        if (choNghi) huyLichSapToi(e);
        return kq;
    }

    @Override
    @Transactional
    public NhanVienDto doiTrangThai(int id, boolean dangLam) {
        NhanVien e = timHoacBaoLoi(id);
        chanNangQuyen(e);
        boolean dangLamCu = !Boolean.FALSE.equals(e.getTrangThai());
        if (dangLamCu == dangLam) return toDto(e);
        if (!dangLam) chanTuKhoa(e, "khóa");
        e.setTrangThai(dangLam);
        e.setNgayCapNhat(Instant.now());
        NhanVienDto kq = toDto(repo.save(e));
        if (!dangLam) { huyPhien(e.getId()); huyLichSapToi(e); }   // đã nghỉ: đăng xuất ngay mọi phiên, hủy lịch sắp tới
        if (nhatKyThaoTacService != null) {
            nhatKyThaoTacService.ghiLog(null, dangLam ? "MO_KHOA_NHAN_VIEN" : "KHOA_NHAN_VIEN", "NHAN_VIEN", e.getMaNhanVien(),
                    dangLamCu ? "Đang làm" : "Đã nghỉ", dangLam ? "Đang làm" : "Đã nghỉ",
                    (dangLam ? "Mở lại" : "Cho nghỉ") + " nhân viên " + e.getTenNhanVien() + " (" + e.getMaNhanVien() + ")");
        }
        return kq;
    }

    @Override
    @Transactional
    public void delete(int id) {
        NhanVien e = timHoacBaoLoi(id);
        chanNangQuyen(e);
        chanTuKhoa(e, "xóa");
        e.setTrangThaiXoa(true);
        repo.save(e);
        huyPhien(e.getId());
        huyLichSapToi(e);
    }
}
