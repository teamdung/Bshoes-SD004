package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UC-AD-62: kiểm tra các trường của ID token Google trước khi tin. */
class GoogleTokenVerifierTest {

    private static final String CID = "123-abc.apps.googleusercontent.com";
    private static final long NOW = 1_800_000_000L;

    private static Map<String, Object> claims() {
        Map<String, Object> c = new HashMap<>();
        c.put("aud", CID);
        c.put("iss", "https://accounts.google.com");
        c.put("exp", String.valueOf(NOW + 600));
        c.put("email_verified", "true");
        c.put("sub", "1098765");
        c.put("email", "an@gmail.com");
        c.put("name", "Nguyễn An");
        return c;
    }

    @Test
    @DisplayName("Token hợp lệ → sub, email, tên")
    void hopLe() {
        GoogleTokenVerifier.GoogleUser u = GoogleTokenVerifier.kiemTra(claims(), CID, NOW);
        assertThat(u).isEqualTo(new GoogleTokenVerifier.GoogleUser("1098765", "an@gmail.com", "Nguyễn An"));
    }

    @Test
    @DisplayName("Sai Client ID / không do Google phát hành / hết hạn / email chưa xác minh / thiếu sub đều bị từ chối")
    void tuChoi() {
        Map<String, Object> c = claims(); c.put("aud", "app-khac.apps.googleusercontent.com");
        assertThatThrownBy(() -> GoogleTokenVerifier.kiemTra(c, CID, NOW)).hasMessageContaining("không dành cho BShoes");
        Map<String, Object> c2 = claims(); c2.put("iss", "evil.example");
        assertThatThrownBy(() -> GoogleTokenVerifier.kiemTra(c2, CID, NOW)).hasMessageContaining("Google phát hành");
        Map<String, Object> c3 = claims(); c3.put("exp", String.valueOf(NOW - 1));
        assertThatThrownBy(() -> GoogleTokenVerifier.kiemTra(c3, CID, NOW)).hasMessageContaining("hết hạn");
        Map<String, Object> c4 = claims(); c4.put("email_verified", "false");
        assertThatThrownBy(() -> GoogleTokenVerifier.kiemTra(c4, CID, NOW)).hasMessageContaining("chưa được xác minh");
        Map<String, Object> c5 = claims(); c5.remove("sub");
        assertThatThrownBy(() -> GoogleTokenVerifier.kiemTra(c5, CID, NOW)).hasMessageContaining("thiếu");
    }

    @Test
    @DisplayName("Mô phỏng (UC-AD-70): chỉ khi chưa có Client ID; cùng email → cùng tài khoản; có Client ID thì không nhận token mô phỏng")
    void giaLap() {
        GoogleTokenVerifier tat = new GoogleTokenVerifier("", false);
        assertThat(tat.batDung()).isFalse();
        assertThatThrownBy(() -> tat.verify("gia-lap:a@gmail.com:A")).isInstanceOf(IllegalStateException.class);
        GoogleTokenVerifier bat = new GoogleTokenVerifier("", true);
        assertThat(bat.giaLap()).isTrue();
        assertThat(bat.verify("gia-lap: An@Gmail.com :Nguyễn An")).isEqualTo(new GoogleTokenVerifier.GoogleUser("gia-lap-an@gmail.com", "an@gmail.com", "Nguyễn An"));
        assertThatThrownBy(() -> bat.verify("gia-lap:khong-phai-email:An")).hasMessageContaining("không hợp lệ");
        GoogleTokenVerifier that = new GoogleTokenVerifier(CID, true);
        assertThat(that.giaLap()).isFalse();
        assertThatThrownBy(() -> that.verify("gia-lap:an@gmail.com:An")).isNotNull();
    }
}
