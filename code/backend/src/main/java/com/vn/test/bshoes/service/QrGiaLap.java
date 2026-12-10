package com.vn.test.bshoes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * QR thanh toán mô phỏng (UC-AD-69) — đồ án tốt nghiệp, không phải cửa hàng thật: QR chuyển khoản hiện
 * cho khách mở trang /thanh-toan-gia-lap/&lt;id&gt;?k=&lt;mã bảo vệ&gt; trên điện thoại, trang đó ghi nhận
 * đơn đã thanh toán.
 *
 * <ul>
 *   <li>{@code bshoes.thanh-toan.gia-lap} (mặc định true) — tắt thì quay về VietQR + nhân viên xác nhận.</li>
 *   <li>Mã bảo vệ = HMAC-SHA256(id dòng thanh toán) — không đoán được để "trả hộ" đơn khác.</li>
 *   <li>Điện thoại không mở được localhost, nên QR dùng IP mạng LAN của máy chạy app
 *       ({@code bshoes.thanh-toan.gia-lap-host} để ghi đè).</li>
 * </ul>
 */
@Component
public class QrGiaLap {

    private static final Logger log = LoggerFactory.getLogger(QrGiaLap.class);

    private final boolean bat;
    private final String hostCauHinh;
    private final byte[] khoa;

    public QrGiaLap(@Value("${bshoes.thanh-toan.gia-lap:true}") boolean bat,
                    @Value("${bshoes.thanh-toan.gia-lap-host:}") String hostCauHinh,
                    @Value("${bshoes.thanh-toan.gia-lap-khoa:}") String khoaCauHinh) {
        this.bat = bat;
        this.hostCauHinh = hostCauHinh == null ? "" : hostCauHinh.trim();
        if (khoaCauHinh != null && !khoaCauHinh.isBlank()) {
            this.khoa = khoaCauHinh.getBytes(StandardCharsets.UTF_8);
        } else {
            this.khoa = new byte[32];
            new SecureRandom().nextBytes(this.khoa);
        }
        if (bat) log.info("Thanh toán QR MÔ PHỎNG đang bật (bshoes.thanh-toan.gia-lap) — chỉ dùng cho demo đồ án");
    }

    public boolean bat() {
        return bat;
    }

    /** Mã bảo vệ của một dòng thanh toán (16 ký tự base64url). */
    public String maBaoVe(int idThanhToan) {
        return hmac("tt:" + idThanhToan);
    }

    /** #276: mã bảo vệ QR tiền cọc của phiếu đặt trước — tiền tố riêng nên không dùng lẫn với QR đơn hàng. */
    public String maBaoVeCoc(int idDatTruoc) {
        return hmac("dt:" + idDatTruoc);
    }

    public boolean dungMaCoc(int idDatTruoc, String k) {
        if (k == null) return false;
        return MessageDigest.isEqual(maBaoVeCoc(idDatTruoc).getBytes(StandardCharsets.UTF_8), k.getBytes(StandardCharsets.UTF_8));
    }

    /** #276: đường dẫn trang thanh toán cọc mô phỏng (không gồm host). */
    public String duongDanCoc(int idDatTruoc) {
        return "/dat-coc-gia-lap/" + idDatTruoc + "?k=" + maBaoVeCoc(idDatTruoc);
    }

    private String hmac(String noiDung) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(khoa, "HmacSHA256"));
            byte[] h = mac.doFinal(noiDung.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(h).substring(0, 16);
        } catch (Exception e) {
            throw new IllegalStateException("Không tạo được mã bảo vệ", e);
        }
    }

    public boolean dungMa(int idThanhToan, String k) {
        if (k == null) return false;
        return MessageDigest.isEqual(maBaoVe(idThanhToan).getBytes(StandardCharsets.UTF_8), k.getBytes(StandardCharsets.UTF_8));
    }

    /** Đường dẫn trang thanh toán mô phỏng (không gồm host) — QR ghép thêm http://&lt;ip LAN&gt;:&lt;cổng&gt;. */
    public String duongDan(int idThanhToan) {
        return "/thanh-toan-gia-lap/" + idThanhToan + "?k=" + maBaoVe(idThanhToan);
    }

    /**
     * IP mạng LAN để điện thoại cùng Wi-Fi mở được. Hỏi hệ điều hành đường ra Internet (mở socket UDP,
     * không gửi gói nào) nên bỏ qua card ảo như VirtualBox 192.168.56.x. Không có mạng → null.
     */
    public String ipLan() {
        if (!hostCauHinh.isEmpty()) return hostCauHinh;
        try (DatagramSocket s = new DatagramSocket()) {
            s.connect(InetAddress.getByName("8.8.8.8"), 53);
            String ip = s.getLocalAddress().getHostAddress();
            return "0.0.0.0".equals(ip) ? null : ip;
        } catch (Exception e) {
            return null;
        }
    }
}
