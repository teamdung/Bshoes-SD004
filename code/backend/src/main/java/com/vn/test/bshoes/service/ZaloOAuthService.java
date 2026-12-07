package com.vn.test.bshoes.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * Đăng nhập Zalo (UC-AD-70) theo Zalo OAuth v4 có PKCE:
 * giao diện chuyển khách sang oauth.zaloapp.com → Zalo trả {@code code} về trang /dang-nhap/zalo →
 * backend đổi {@code code} + {@code code_verifier} lấy access token (kèm secret key, chỉ ở server) →
 * gọi graph.zalo.me lấy id + tên.
 *
 * Thật: đặt ZALO_APP_ID, ZALO_SECRET_KEY (đăng ký app tại developers.zalo.me, khai báo callback
 * http(s)://&lt;tên miền&gt;/dang-nhap/zalo). Chưa có mà {@code bshoes.dang-nhap.gia-lap} bật → mô phỏng.
 */
@Service
public class ZaloOAuthService {

    public record ZaloUser(String id, String ten) {
    }

    private final String appId;
    private final String secretKey;
    private final boolean giaLapBat;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json = JsonMapper.builder().build();

    public ZaloOAuthService(@Value("${bshoes.zalo.app-id:${ZALO_APP_ID:}}") String appId,
                            @Value("${bshoes.zalo.secret-key:${ZALO_SECRET_KEY:}}") String secretKey,
                            @Value("${bshoes.dang-nhap.gia-lap:true}") boolean giaLapBat) {
        this.appId = appId == null ? "" : appId.trim();
        this.secretKey = secretKey == null ? "" : secretKey.trim();
        this.giaLapBat = giaLapBat;
    }

    public boolean that() {
        return !appId.isEmpty() && !secretKey.isEmpty();
    }

    /** Chưa có App ID thật mà đang bật mô phỏng. */
    public boolean giaLap() {
        return !that() && giaLapBat;
    }

    public String appId() {
        return that() ? appId : "";
    }

    /** Mô phỏng: "tài khoản Zalo" gắn với số điện thoại khách nhập (Zalo thật cũng gắn với SĐT). */
    public ZaloUser giaLap(String soDienThoai, String ten) {
        if (!giaLap()) throw new IllegalStateException("Đăng nhập Zalo mô phỏng đang tắt.");
        String sdt = OtpDangNhapService.chuan(soDienThoai);
        return new ZaloUser("gia-lap-" + sdt, ten);
    }

    /** Thật: đổi code lấy access token rồi lấy hồ sơ Zalo. */
    public ZaloUser dangNhap(String code, String codeVerifier) {
        if (!that()) throw new IllegalStateException("Chưa cấu hình đăng nhập Zalo (ZALO_APP_ID, ZALO_SECRET_KEY).");
        if (code == null || code.isBlank() || codeVerifier == null || codeVerifier.isBlank()) {
            throw new IllegalArgumentException("Thiếu thông tin đăng nhập Zalo.");
        }
        try {
            String form = "app_id=" + enc(appId) + "&code=" + enc(code) + "&code_verifier=" + enc(codeVerifier)
                    + "&grant_type=authorization_code";
            HttpResponse<String> tok = http.send(HttpRequest.newBuilder(URI.create("https://oauth.zaloapp.com/v4/access_token"))
                    .timeout(Duration.ofSeconds(8)).header("Content-Type", "application/x-www-form-urlencoded")
                    .header("secret_key", secretKey).POST(HttpRequest.BodyPublishers.ofString(form)).build(),
                    HttpResponse.BodyHandlers.ofString());
            String accessToken = String.valueOf(docJson(tok.body()).getOrDefault("access_token", ""));
            if (accessToken.isBlank() || "null".equals(accessToken)) throw new IllegalArgumentException("Zalo từ chối đăng nhập, vui lòng thử lại.");
            HttpResponse<String> me = http.send(HttpRequest.newBuilder(URI.create("https://graph.zalo.me/v2.0/me?fields=id,name"))
                    .timeout(Duration.ofSeconds(8)).header("access_token", accessToken).GET().build(), HttpResponse.BodyHandlers.ofString());
            return hoSo(docJson(me.body()));
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Không kết nối được Zalo, vui lòng thử lại");
        } catch (Exception e) {
            throw new IllegalStateException("Không kết nối được Zalo, vui lòng thử lại");
        }
    }

    /** Hồ sơ Zalo → id + tên; thiếu id hoặc Zalo báo lỗi thì từ chối (hàm thuần để test). */
    static ZaloUser hoSo(Map<String, Object> m) {
        Object err = m.get("error");
        if (err != null && !"0".equals(String.valueOf(err))) throw new IllegalArgumentException("Zalo từ chối đăng nhập, vui lòng thử lại.");
        String id = m.get("id") == null ? "" : String.valueOf(m.get("id"));
        if (id.isBlank()) throw new IllegalArgumentException("Không lấy được tài khoản Zalo.");
        return new ZaloUser(id, m.get("name") == null ? null : String.valueOf(m.get("name")));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> docJson(String s) {
        return json.readValue(s, Map.class);
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
