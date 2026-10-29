package com.vn.test.bshoes.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý phiên đăng nhập trong bộ nhớ (UC-TK-02, UC-AD-66).
 * Phiên tự hết hạn nếu không hoạt động (idle timeout, mặc định 30 phút).
 */
@Component
public class SessionRegistry {

    public static final Duration DEFAULT_IDLE_TIMEOUT = Duration.ofMinutes(30);

    private final Duration idleTimeout;
    private final Clock clock;

    public record Session(Integer idNhanVien, String ma, String ten, String vaiTro, String quyen, Instant lastSeen) {
        Session touch(Instant now) {
            return new Session(idNhanVien, ma, ten, vaiTro, quyen, now);
        }
    }

    public record KhachSession(Integer idKhachHang, String ma, String ten, Instant lastSeen) {
        KhachSession touch(Instant now) {
            return new KhachSession(idKhachHang, ma, ten, now);
        }
    }

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, KhachSession> khachSessions = new ConcurrentHashMap<>();

    public SessionRegistry() {
        this(DEFAULT_IDLE_TIMEOUT, Clock.systemUTC());
    }

    public SessionRegistry(Duration idleTimeout) {
        this(idleTimeout, Clock.systemUTC());
    }

    public SessionRegistry(Duration idleTimeout, Clock clock) {
        this.idleTimeout = idleTimeout != null ? idleTimeout : DEFAULT_IDLE_TIMEOUT;
        this.clock = clock != null ? clock : Clock.systemUTC();
    }

    public Duration getIdleTimeout() {
        return idleTimeout;
    }

    public String create(Integer idNhanVien, String ma, String ten, String vaiTro, String quyen) {
        purgeExpired();
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, new Session(idNhanVien, ma, ten, vaiTro, quyen, clock.instant()));
        return token;
    }

    public String createKhach(Integer idKhachHang, String ma, String ten) {
        purgeExpired();
        String token = UUID.randomUUID().toString().replace("-", "");
        khachSessions.put(token, new KhachSession(idKhachHang, ma, ten, clock.instant()));
        return token;
    }

    public Session get(String token) {
        if (token == null || token.isBlank()) return null;
        Session s = sessions.get(token);
        if (s == null) return null;
        Instant now = clock.instant();
        if (Duration.between(s.lastSeen(), now).compareTo(idleTimeout) > 0) {
            sessions.remove(token);
            return null;
        }
        s = s.touch(now);
        sessions.put(token, s);
        return s;
    }

    public KhachSession getKhach(String token) {
        if (token == null || token.isBlank()) return null;
        KhachSession s = khachSessions.get(token);
        if (s == null) return null;
        Instant now = clock.instant();
        if (Duration.between(s.lastSeen(), now).compareTo(idleTimeout) > 0) {
            khachSessions.remove(token);
            return null;
        }
        s = s.touch(now);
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
        Instant now = clock.instant();
        sessions.entrySet().removeIf(e -> Duration.between(e.getValue().lastSeen(), now).compareTo(idleTimeout) > 0);
        khachSessions.entrySet().removeIf(e -> Duration.between(e.getValue().lastSeen(), now).compareTo(idleTimeout) > 0);
    }
}
