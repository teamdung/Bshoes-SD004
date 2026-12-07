package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.repository.KhachHangRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * #198: xác thực email tài khoản khách bằng mã OTP — điều kiện dùng thanh toán khi nhận hàng (COD).
 * Gửi ngay sau khi đăng ký, hoặc khách đã đăng nhập tự yêu cầu (tài khoản cũ / đổi email).
 * OTP 6 số, hết hạn 10 phút, sai 5 lần thì hủy, gửi lại cách nhau tối thiểu 60 giây. Lưu bản hash, gắn với
 * đúng email lúc gửi — đổi email thì mã cũ hết tác dụng.
 */
@Service
public class XacThucEmailService {

    public static final Duration OTP_TTL = Duration.ofMinutes(10);
    public static final Duration GUI_LAI_SAU = Duration.ofSeconds(60);
    public static final int SO_LAN_THU_TOI_DA = 5;

    private static final Logger log = LoggerFactory.getLogger(XacThucEmailService.class);
    private static final String LOAI = "XAC_THUC_EMAIL";

    record Otp(String email, String hash, Instant hetHan, Instant guiLuc, AtomicInteger sai) {}

    private final Map<Integer, Otp> otp = new ConcurrentHashMap<>();
    private final KhachHangRepository khachHangRepository;
    private final EmailService emailService;
    private final SecureRandom random = new SecureRandom();

    public XacThucEmailService(KhachHangRepository khachHangRepository, EmailService emailService) {
        this.khachHangRepository = khachHangRepository;
        this.emailService = emailService;
    }

    private KhachHang khach(int idKhachHang) {
        KhachHang k = khachHangRepository.findById(idKhachHang).orElse(null);
        if (k == null || Boolean.TRUE.equals(k.getTrangThaiXoa())) throw new IllegalArgumentException("Tài khoản không tồn tại.");
        return k;
    }

    /** Gửi mã tới email hiện tại của khách. Đã xác thực rồi thì không gửi. */
    public Map<String, Object> guiMa(int idKhachHang) {
        KhachHang k = khach(idKhachHang);
        if (k.getEmail() == null || k.getEmail().isBlank()) {
            throw new IllegalArgumentException("Tài khoản chưa có email — vui lòng thêm email ở Thông tin tài khoản rồi xác thực.");
        }
        if (k.daXacThucEmail()) return Map.of("ok", true, "daXacThuc", true, "message", "Email đã được xác thực.");
        String email = k.getEmail().trim().toLowerCase();
        Otp cu = otp.get(idKhachHang);
        Instant bayGio = Instant.now();
        if (cu != null && cu.email().equals(email) && bayGio.isBefore(cu.guiLuc().plus(GUI_LAI_SAU))) {
            long conLai = Duration.between(bayGio, cu.guiLuc().plus(GUI_LAI_SAU)).getSeconds() + 1;
            throw new IllegalStateException("Vui lòng đợi " + conLai + " giây rồi gửi lại mã.");
        }
        String ma = String.format("%06d", random.nextInt(1_000_000));
        otp.put(idKhachHang, new Otp(email, QuenMatKhauService.hashOtp(LOAI, email, ma), bayGio.plus(OTP_TTL), bayGio, new AtomicInteger()));
        String ten = k.getTenKhachHang() == null || k.getTenKhachHang().isBlank() ? "Quý khách" : k.getTenKhachHang();
        emailService.gui(email, "[BShoes] Mã xác thực email",
                "Xin chào " + ten + ",\n\n"
                        + "Mã xác thực email tài khoản BShoes của bạn là: " + ma + "\n\n"
                        + "Mã có hiệu lực trong 10 phút (tối đa " + SO_LAN_THU_TOI_DA + " lần nhập). Xác thực email để dùng "
                        + "hình thức thanh toán khi nhận hàng (COD).\n"
                        + "Nếu bạn không tạo tài khoản BShoes, vui lòng bỏ qua thư này.\n\n"
                        + "Trân trọng,\nĐội ngũ BShoes");
        log.info("Đã gửi mã xác thực email cho khách {} ({})", k.getMaKhachHang(), EmailService.che(email));
        return Map.of("ok", true, "daXacThuc", false, "email", EmailService.che(email),
                "message", "Đã gửi mã xác thực tới " + EmailService.che(email) + ".");
    }

    /** Nhập đúng mã → đánh dấu email hiện tại đã xác thực. */
    @Transactional
    public Map<String, Object> xacThuc(int idKhachHang, String ma) {
        KhachHang k = khach(idKhachHang);
        if (k.daXacThucEmail()) return Map.of("ok", true, "message", "Email đã được xác thực.");
        if (ma == null || ma.isBlank()) throw new IllegalArgumentException("Nhập mã xác thực.");
        Otp o = otp.get(idKhachHang);
        String email = k.getEmail() == null ? null : k.getEmail().trim().toLowerCase();
        if (o == null || email == null || !o.email().equals(email) || Instant.now().isAfter(o.hetHan())) {
            otp.remove(idKhachHang);
            throw new IllegalArgumentException("Mã xác thực không hợp lệ hoặc đã hết hạn — vui lòng gửi mã mới.");
        }
        if (!o.hash().equals(QuenMatKhauService.hashOtp(LOAI, email, ma.trim()))) {
            int sai = o.sai().incrementAndGet();
            if (sai >= SO_LAN_THU_TOI_DA) {
                otp.remove(idKhachHang);
                throw new IllegalArgumentException("Nhập sai quá " + SO_LAN_THU_TOI_DA + " lần — vui lòng gửi mã mới.");
            }
            throw new IllegalArgumentException("Mã xác thực không đúng. Còn " + (SO_LAN_THU_TOI_DA - sai) + " lần thử.");
        }
        otp.remove(idKhachHang);
        k.setEmailDaXacThuc(email);
        khachHangRepository.save(k);
        log.info("Khách {} đã xác thực email {}", k.getMaKhachHang(), EmailService.che(email));
        return Map.of("ok", true, "message", "Đã xác thực email.");
    }
}
