package com.vn.test.bshoes.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Cách hash mật khẩu dùng chung cho nhân viên (UC-AD-18) và khách hàng (UC-TK-01):
 * BCrypt, chuỗi hash ~60 ký tự, vừa cột mat_khau VARCHAR(255).
 *
 * Static thay vì bean để các service vẫn tạo được bằng {@code new} trong unit test.
 */
public final class PasswordHasher {

    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private PasswordHasher() {
    }

    public static String hash(String raw) {
        return ENCODER.encode(raw);
    }

    /** False khi một trong hai rỗng, hoặc hash không phải BCrypt (vd. plaintext còn sót). */
    public static boolean matches(String raw, String hash) {
        if (raw == null || hash == null || !hash.startsWith("$2")) {
            return false;
        }
        return ENCODER.matches(raw, hash);
    }
}
