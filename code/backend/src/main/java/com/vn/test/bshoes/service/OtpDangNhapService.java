package com.vn.test.bshoes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Đăng nhập bằng số điện thoại + mã OTP qua SMS (UC-AD-70), như Shopee / Tiki.
 * <ul>
 *   <li>OTP 6 số, hết hạn 5 phút, sai quá 5 lần thì mã bị hủy, gửi lại sau 60 giây.</li>
 *   <li>Lưu OTP đã hash (SHA-256 kèm SĐT), dùng xong hủy ngay.</li>
 *   <li>SMS mô phỏng ({@code bshoes.dang-nhap.gia-lap}, mặc định bật — đồ án): không gửi tin thật, trả mã
 *       về giao diện để hiện "tin nhắn mô phỏng". Gửi thật: thay {@link #guiSms} bằng gọi nhà cung cấp SMS.</li>
 * </ul>
 */
@Service
public class OtpDangNhapService {

    static final Duration HIEU_LUC = Duration.ofMinutes(5);
    static final Duration CHO_GUI_LAI = Duration.ofSeconds(60);
    static final int SAI_TOI_DA = 5;
    static final Pattern SDT = Pattern.compile("^(0[35789]\\d{8}|02\\d{9})$");

    private static final Logger log = LoggerFactory.getLogger(OtpDangNhapService.class);

    record Ma(String hash, Instant hetHan, Instant guiLuc, int soLanSai) {
    }

    private final Map<String, Ma> kho = new ConcurrentHashMap<>();
    private final Clock clock;
    private final boolean giaLap;
    private final SecureRandom random = new SecureRandom();

    public OtpDangNhapService(Clock clock, @Value("${bshoes.dang-nhap.gia-lap:true}") boolean giaLap) {
        this.clock = clock;
        this.giaLap = giaLap;
    }

    public boolean giaLap() {
        return giaLap;
    }

    /** Gửi mã; trả { ok, hetHanGiay, choGuiLaiGiay, maMoPhong? }. */
    public Map<String, Object> gui(String soDienThoai) {
        String sdt = chuan(soDienThoai);
        Instant now = Instant.now(clock);
        Ma cu = kho.get(sdt);
        if (cu != null && cu.guiLuc().plus(CHO_GUI_LAI).isAfter(now)) {
            long con = Duration.between(now, cu.guiLuc().plus(CHO_GUI_LAI)).toSeconds() + 1;
            throw new IllegalStateException("Vui lòng chờ " + con + " giây để gửi lại mã.");
        }
        String otp = String.format("%06d", random.nextInt(1_000_000));
        kho.put(sdt, new Ma(bam(sdt, otp), now.plus(HIEU_LUC), now, 0));
        guiSms(sdt, "Ma xac nhan dang nhap BShoes cua ban la " + otp + ". Ma co hieu luc 5 phut. Khong chia se ma nay.");
        Map<String, Object> kq = new LinkedHashMap<>();
        kq.put("ok", true);
        kq.put("hetHanGiay", HIEU_LUC.toSeconds());
        kq.put("choGuiLaiGiay", CHO_GUI_LAI.toSeconds());
        if (giaLap) kq.put("maMoPhong", otp);
        return kq;
    }

    /** Kiểm tra mã; đúng thì trả SĐT đã chuẩn hóa (mã bị hủy), sai thì ném lỗi kèm số lần còn lại. */
    public String xacNhan(String soDienThoai, String otp) {
        String sdt = chuan(soDienThoai);
        Ma m = kho.get(sdt);
        Instant now = Instant.now(clock);
        if (m == null || m.hetHan().isBefore(now)) {
            kho.remove(sdt);
            throw new IllegalStateException("Mã xác nhận đã hết hạn hoặc chưa được gửi. Vui lòng gửi lại mã.");
        }
        String nhap = otp == null ? "" : otp.trim();
        if (!MessageDigest.isEqual(m.hash().getBytes(StandardCharsets.UTF_8), bam(sdt, nhap).getBytes(StandardCharsets.UTF_8))) {
            int sai = m.soLanSai() + 1;
            if (sai >= SAI_TOI_DA) {
                kho.remove(sdt);
                throw new IllegalStateException("Nhập sai quá " + SAI_TOI_DA + " lần. Vui lòng gửi lại mã mới.");
            }
            kho.put(sdt, new Ma(m.hash(), m.hetHan(), m.guiLuc(), sai));
            throw new IllegalArgumentException("Mã xác nhận không đúng. Còn " + (SAI_TOI_DA - sai) + " lần thử.");
        }
        kho.remove(sdt);
        return sdt;
    }

    /** Gửi SMS. Mô phỏng: chỉ ghi log. Nối nhà cung cấp SMS thật (eSMS, SpeedSMS…) thì thay ở đây. */
    protected void guiSms(String sdt, String noiDung) {
        if (giaLap) {
            log.info("[SMS mô phỏng] gửi tới {}: {}", sdt, noiDung.replaceAll("\\d{6}", "******"));
            return;
        }
        throw new IllegalStateException("Chưa cấu hình dịch vụ gửi SMS.");
    }

    static String chuan(String s) {
        String sdt = s == null ? "" : s.replaceAll("[\\s.\\-()]", "");
        if (sdt.startsWith("+84")) sdt = "0" + sdt.substring(3);
        if (!SDT.matcher(sdt).matches()) throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
        return sdt;
    }

    private static String bam(String sdt, String otp) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest((sdt + ":" + otp).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
