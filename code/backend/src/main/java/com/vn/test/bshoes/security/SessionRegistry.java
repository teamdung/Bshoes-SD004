package com.vn.test.bshoes.security;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionRegistry {

    private static final Duration TTL = Duration.ofHours(8);

    public record Session(Integer idNhanVien, String ma, String ten, String vaiTro, String quyen, Instant lastSeen) {
        Session touch() {
            return new Session(idNhanVien, ma, ten, vaiTro, quyen, Instant.now());
        }
    }
    
    public record KhachSession(Integer idKhachHang, String ma, String ten, Instant lastSeen) {
        KhachSession touch() {
            return new KhachSession(idKhachHang, ma, ten, Instant.now());
        }
    }

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, KhachSession> khachSessions = new ConcurrentHashMap<>();

    public String create(Integer idNhanVien, String ma, String ten, String vaiTro, String quyen) {
        purgeExpired();
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, new Session(idNhanVien, ma, ten, vaiTro, quyen, Instant.now()));
        return token;
    }
    
    public String createKhach(Integer idKhachHang, String ma, String ten) {
        purgeExpired();
        String token = UUID.randomUUID().toString().replace("-", "");
        khachSessions.put(token, new KhachSession(idKhachHang, ma, ten, Instant.now()));
        return token;
    }

    public Session get(String token) {
        if (token == null || token.isBlank()) return null;
        Session s = sessions.get(token);
        if (s == null) return null;
        if (Duration.between(s.lastSeen(), Instant.now()).compareTo(TTL) > 0) {
            sessions.remove(token);
            return null;
        }
        s = s.touch();
        sessions.put(token, s);
        return s;
    }
    
    public KhachSession getKhach(String token) {
        if (token == null || token.isBlank()) return null;
        KhachSession s = khachSessions.get(token);
        if (s == null) return null;
        if (Duration.between(s.lastSeen(), Instant.now()).compareTo(TTL) > 0) {
            khachSessions.remove(token);
            return null;
        }
        s = s.touch();
        khachSessions.put(token, s);
        return s;
    }

    public void remove(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }
    
    /** Hủy toàn bộ phiên đăng nhập của nhân viên khi đổi mật khẩu (UC-AD-46). */
    public void revokeAllForNhanVien(Integer idNhanVien) {
        if (idNhanVien != null) sessions.entrySet().removeIf(e -> idNhanVien.equals(e.getValue().idNhanVien()));
    }

    /** Hủy toàn bộ phiên đăng nhập của khách khi đổi mật khẩu (UC-AD-46). */
    public void revokeAllForKhach(Integer idKhachHang) {
        if (idKhachHang != null) khachSessions.entrySet().removeIf(e -> idKhachHang.equals(e.getValue().idKhachHang()));
    }

    public void removeKhach(String token) {
        if (token != null) khachSessions.remove(token);
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        sessions.entrySet().removeIf(e -> Duration.between(e.getValue().lastSeen(), now).compareTo(TTL) > 0);
        khachSessions.entrySet().removeIf(e -> Duration.between(e.getValue().lastSeen(), now).compareTo(TTL) > 0);
    }
}
