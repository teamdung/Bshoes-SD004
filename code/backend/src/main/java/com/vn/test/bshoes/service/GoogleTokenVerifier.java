package com.vn.test.bshoes.service;

import tools.jackson.databind.json.JsonMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

/**
 * Xác minh ID token "Đăng nhập bằng Google" (UC-AD-62). Giao diện dùng Google Identity Services
 * lấy ID token rồi gửi lên; ở đây hỏi Google (tokeninfo) và tự kiểm tra lại: đúng Client ID của
 * BShoes (aud), do Google phát hành (iss), còn hạn, email đã được Google xác minh.
 *
 * Client ID đặt ở biến môi trường GOOGLE_CLIENT_ID. Luồng
 * ID token không cần client secret.
 *
 * Mô phỏng (UC-AD-70, đồ án): chưa có Client ID mà {@code bshoes.dang-nhap.gia-lap} bật (mặc định) thì
 * giao diện hiện hộp "chọn tài khoản Google" mô phỏng, gửi token dạng "gia-lap:&lt;email&gt;:&lt;tên&gt;".
 * Có Client ID thì chế độ mô phỏng tự tắt, chỉ nhận ID token thật. Không dùng mô phỏng khi chạy thật.
 */
@Service
public class GoogleTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(GoogleTokenVerifier.class);
    static final Set<String> ISS = Set.of("accounts.google.com", "https://accounts.google.com");

    public record GoogleUser(String sub, String email, String ten) {
    }

    private final String clientId;
    private final boolean giaLap;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json = JsonMapper.builder().build();

    public GoogleTokenVerifier(@Value("${bshoes.google.client-id:${GOOGLE_CLIENT_ID:}}") String clientId,
                               @Value("${bshoes.dang-nhap.gia-lap:true}") boolean giaLap) {
        this.clientId = clientId == null ? "" : clientId.trim();
        // có Client ID thật thì không bao giờ nhận token mô phỏng
        this.giaLap = giaLap && this.clientId.isEmpty();
        if (this.giaLap) log.warn("Đăng nhập Google đang ở chế độ MÔ PHỎNG (chưa có GOOGLE_CLIENT_ID) — chỉ dùng cho demo đồ án");
    }

    public String clientId() {
        return clientId;
    }

    public boolean giaLap() {
        return giaLap;
    }

    /** Có bật đăng nhập Google không (có Client ID, hoặc đang giả lập). */
    public boolean batDung() {
        return giaLap || !clientId.isEmpty();
    }

    public GoogleUser verify(String idToken) {
        if (idToken == null || idToken.isBlank()) throw new IllegalArgumentException("Thiếu thông tin đăng nhập Google");
        if (giaLap && idToken.startsWith("gia-lap:")) {
            String[] p = idToken.split(":", 3);
            String email = p.length > 1 ? p[1].trim().toLowerCase() : "";
            if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("Email Google không hợp lệ");
            return new GoogleUser("gia-lap-" + email, email, p.length > 2 ? p[2] : null);
        }
        if (clientId.isEmpty()) throw new IllegalStateException("Chưa cấu hình đăng nhập Google (GOOGLE_CLIENT_ID)");
        Map<String, Object> claims;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://oauth2.googleapis.com/tokeninfo?id_token="
                    + URLEncoder.encode(idToken, StandardCharsets.UTF_8))).timeout(Duration.ofSeconds(8)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new IllegalArgumentException("Phiên đăng nhập Google không hợp lệ hoặc đã hết hạn");
            @SuppressWarnings("unchecked")
            Map<String, Object> m = json.readValue(res.body(), Map.class);
            claims = m;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Không kết nối được Google, vui lòng thử lại");
        } catch (Exception e) {
            throw new IllegalStateException("Không kết nối được Google, vui lòng thử lại");
        }
        return kiemTra(claims, clientId, System.currentTimeMillis() / 1000);
    }

    /** Kiểm tra các trường của ID token (hàm thuần để test). */
    static GoogleUser kiemTra(Map<String, Object> c, String clientId, long nowGiay) {
        if (!clientId.equals(str(c.get("aud")))) throw new IllegalArgumentException("Token không dành cho BShoes");
        if (!ISS.contains(str(c.get("iss")))) throw new IllegalArgumentException("Token không do Google phát hành");
        long exp;
        try { exp = Long.parseLong(str(c.get("exp"))); } catch (NumberFormatException e) { exp = 0; }
        if (exp <= nowGiay) throw new IllegalArgumentException("Phiên đăng nhập Google đã hết hạn");
        if (!"true".equalsIgnoreCase(str(c.get("email_verified")))) throw new IllegalArgumentException("Email Google chưa được xác minh");
        String sub = str(c.get("sub"));
        String email = str(c.get("email"));
        if (sub.isEmpty() || email.isEmpty()) throw new IllegalArgumentException("Token Google thiếu thông tin tài khoản");
        return new GoogleUser(sub, email, str(c.get("name")));
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
