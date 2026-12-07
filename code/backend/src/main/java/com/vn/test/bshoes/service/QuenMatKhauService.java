package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.security.SessionRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Quên mật khẩu bằng mã OTP qua email (UC-AD-46).
 *
 * - Gửi OTP 6 số qua email, hết hạn sau 5 phút, tối đa 5 lần nhập sai.
 * - Lưu OTP đã hash (SHA-256 kèm salt email/loại tài khoản).
 * - Email không tồn tại vẫn trả cùng một thông báo (không lộ thông tin tài khoản).
 * - Đặt mật khẩu mới qua PasswordHasher (BCrypt) và hủy mọi phiên đăng nhập cũ qua SessionRegistry.
 * - OTP dùng rồi hoặc hết hạn lập tức bị hủy, không thể tái sử dụng.
 */
@Service
public class QuenMatKhauService {

    public static final String LOAI_KHACH = "KHACH";
    public static final String LOAI_NHAN_VIEN = "NHAN_VIEN";
    public static final int SO_LAN_THU_TOI_DA = 5;
    public static final Duration OTP_TTL = Duration.ofMinutes(5);
    public static final int MAT_KHAU_TOI_THIEU = 6;

    private static final Logger log = LoggerFactory.getLogger(QuenMatKhauService.class);
    private static final String THONG_BAO_CHUNG = "Nếu email tồn tại trong hệ thống, mã xác nhận đã được gửi đến email của bạn.";

    public record OtpEntry(String hashedOtp, Instant expireAt, AtomicInteger soLanSai) {}

    private final Map<String, OtpEntry> otpStorage = new ConcurrentHashMap<>();
    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final EmailService emailService;
    private final SessionRegistry sessions;
    private final SecureRandom random = new SecureRandom();

    public QuenMatKhauService(KhachHangRepository khachHangRepository,
                              NhanVienRepository nhanVienRepository,
                              EmailService emailService,
                              SessionRegistry sessions) {
        this.khachHangRepository = khachHangRepository;
        this.nhanVienRepository = nhanVienRepository;
        this.emailService = emailService;
        this.sessions = sessions;
    }

    public Map<String, Object> guiOtp(String email, String loai) {
        purgeExpired();
        if (!StringUtils.hasText(email)) {
            return Map.of("ok", true, "message", THONG_BAO_CHUNG);
        }
        String cleanEmail = email.trim().toLowerCase();
        String cleanLoai = normalizeLoai(loai);
        String key = storageKey(cleanLoai, cleanEmail);

        // Tìm người dùng mà không để lộ nếu không có
        String tenNguoiNhan = null;
        if (LOAI_NHAN_VIEN.equals(cleanLoai)) {
            NhanVien nv = nhanVienRepository.findActiveByEmail(cleanEmail);
            if (nv != null && !Boolean.FALSE.equals(nv.getTrangThai())) {
                tenNguoiNhan = StringUtils.hasText(nv.getTenNhanVien()) ? nv.getTenNhanVien() : "bạn";
            }
        } else {
            KhachHang kh = khachHangRepository.findActiveByEmail(cleanEmail);
            if (kh != null) {
                tenNguoiNhan = StringUtils.hasText(kh.getTenKhachHang()) ? kh.getTenKhachHang() : "Quý khách";
            }
        }

        // Không tồn tại tài khoản: vẫn trả thành công giả lập
        if (tenNguoiNhan == null) {
            log.info("Yêu cầu OTP cho email không tồn tại hoặc bị khóa: {} ({})", EmailService.che(cleanEmail), cleanLoai);
            return Map.of("ok", true, "message", THONG_BAO_CHUNG);
        }

        // Sinh OTP 6 số
        String rawOtp = String.format("%06d", random.nextInt(1_000_000));
        String hashedOtp = hashOtp(cleanLoai, cleanEmail, rawOtp);
        otpStorage.put(key, new OtpEntry(hashedOtp, Instant.now().plus(OTP_TTL), new AtomicInteger(0)));

        String tieuDe = "[BShoes] Mã xác nhận đặt lại mật khẩu";
        String noiDung = "Xin chào " + tenNguoiNhan + ",\n\n"
                + "Bạn vừa yêu cầu đặt lại mật khẩu cho tài khoản BShoes ("
                + (LOAI_NHAN_VIEN.equals(cleanLoai) ? "Nhân viên" : "Khách hàng") + ").\n\n"
                + "Mã xác nhận (OTP) của bạn là: " + rawOtp + "\n\n"
                + "Mã có hiệu lực trong vòng 5 phút (tối đa " + SO_LAN_THU_TOI_DA + " lần thử).\n"
                + "Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua thư.\n\n"
                + "Trân trọng,\nĐội ngũ BShoes";

        emailService.gui(cleanEmail, tieuDe, noiDung);
        log.info("Đã tạo OTP đặt lại mật khẩu cho {} ({})", EmailService.che(cleanEmail), cleanLoai);

        return Map.of("ok", true, "message", THONG_BAO_CHUNG);
    }

    @Transactional
    public Map<String, Object> datLaiMatKhau(String email, String loai, String otp, String matKhauMoi) {
        purgeExpired();
        if (!StringUtils.hasText(email)) {
            throw new IllegalArgumentException("Vui lòng nhập email.");
        }
        if (!StringUtils.hasText(otp)) {
            throw new IllegalArgumentException("Vui lòng nhập mã OTP.");
        }
        if (!StringUtils.hasText(matKhauMoi) || matKhauMoi.trim().length() < MAT_KHAU_TOI_THIEU) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất " + MAT_KHAU_TOI_THIEU + " ký tự.");
        }

        String cleanEmail = email.trim().toLowerCase();
        String cleanLoai = normalizeLoai(loai);
        String cleanOtp = otp.trim();
        String key = storageKey(cleanLoai, cleanEmail);

        OtpEntry entry = otpStorage.get(key);
        if (entry == null || Instant.now().isAfter(entry.expireAt())) {
            otpStorage.remove(key);
            throw new IllegalArgumentException("Mã OTP không hợp lệ hoặc đã hết hạn. Vui lòng yêu cầu mã mới.");
        }

        if (entry.soLanSai().get() >= SO_LAN_THU_TOI_DA) {
            otpStorage.remove(key);
            throw new IllegalArgumentException("Mã OTP đã bị khóa do nhập sai quá số lần quy định. Vui lòng yêu cầu mã mới.");
        }

        String expectedHash = hashOtp(cleanLoai, cleanEmail, cleanOtp);
        if (!expectedHash.equals(entry.hashedOtp())) {
            int sai = entry.soLanSai().incrementAndGet();
            if (sai >= SO_LAN_THU_TOI_DA) {
                otpStorage.remove(key);
                throw new IllegalArgumentException("Mã OTP đã bị khóa do nhập sai quá " + SO_LAN_THU_TOI_DA + " lần. Vui lòng yêu cầu mã mới.");
            }
            throw new IllegalArgumentException("Mã OTP không chính xác. Bạn còn " + (SO_LAN_THU_TOI_DA - sai) + " lần thử.");
        }

        // OTP đúng -> LẬP TỨC XÓA khỏi bộ nhớ để không dùng lại được
        otpStorage.remove(key);

        String hashedMatKhau = PasswordHasher.hash(matKhauMoi.trim());

        if (LOAI_NHAN_VIEN.equals(cleanLoai)) {
            NhanVien nv = nhanVienRepository.findActiveByEmail(cleanEmail);
            if (nv == null) {
                throw new IllegalArgumentException("Tài khoản nhân viên không tồn tại.");
            }
            nv.setMatKhau(hashedMatKhau);
            nhanVienRepository.save(nv);
            sessions.revokeAllForNhanVien(nv.getId());
            log.info("Đặt lại mật khẩu thành công cho nhân viên {}", nv.getMaNhanVien());
        } else {
            KhachHang kh = khachHangRepository.findActiveByEmail(cleanEmail);
            if (kh == null) {
                throw new IllegalArgumentException("Tài khoản khách hàng không tồn tại.");
            }
            kh.setMatKhau(hashedMatKhau);
            khachHangRepository.save(kh);
            sessions.revokeAllForKhach(kh.getId());
            log.info("Đặt lại mật khẩu thành công cho khách hàng {}", kh.getMaKhachHang());
        }

        return Map.of("ok", true, "message", "Đặt lại mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới.");
    }

    private static String normalizeLoai(String loai) {
        return LOAI_NHAN_VIEN.equalsIgnoreCase(loai) ? LOAI_NHAN_VIEN : LOAI_KHACH;
    }

    private static String storageKey(String loai, String email) {
        return loai + ":" + email;
    }

    static String hashOtp(String loai, String email, String rawOtp) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String salt = loai + ":" + email + ":BShoes_Otp_Salt_2026:";
            byte[] bytes = md.digest((salt + rawOtp).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Không tìm thấy thuật toán SHA-256", e);
        }
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        otpStorage.entrySet().removeIf(e -> now.isAfter(e.getValue().expireAt()));
    }

    // Dùng cho unit test kiểm tra trạng thái OTP
    OtpEntry getOtpEntryForTesting(String loai, String email) {
        return otpStorage.get(storageKey(normalizeLoai(loai), email.trim().toLowerCase()));
    }
}
