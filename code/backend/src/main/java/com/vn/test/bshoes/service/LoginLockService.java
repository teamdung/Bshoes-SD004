package com.vn.test.bshoes.service;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * UC-AD-66: Khóa tạm tài khoản sau 5 lần đăng nhập sai liên tiếp.
 * Thời gian khóa tạm: 15 phút.
 */
@Service
public class LoginLockService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final Clock clock;
    private final Map<String, AttemptInfo> attempts = new ConcurrentHashMap<>();

    public LoginLockService() {
        this(Clock.systemUTC());
    }

    public LoginLockService(Clock clock) {
        this.clock = clock;
    }

    private static class AttemptInfo {
        int failedCount;
        Instant lockedUntil;

        AttemptInfo(int count) {
            this.failedCount = count;
        }
    }

    private String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase();
    }

    public synchronized boolean isLocked(String taiKhoan) {
        String key = normalize(taiKhoan);
        if (key.isEmpty()) return false;
        AttemptInfo info = attempts.get(key);
        if (info == null || info.lockedUntil == null) return false;
        Instant now = clock.instant();
        if (now.isBefore(info.lockedUntil)) {
            return true;
        }
        // Khóa đã hết hạn -> tự mở khóa và reset số lần sai
        attempts.remove(key);
        return false;
    }

    public synchronized long getRemainingLockMinutes(String taiKhoan) {
        String key = normalize(taiKhoan);
        AttemptInfo info = attempts.get(key);
        if (info == null || info.lockedUntil == null) return 0;
        Instant now = clock.instant();
        if (now.isBefore(info.lockedUntil)) {
            long seconds = Duration.between(now, info.lockedUntil).getSeconds();
            return Math.max(1, (seconds + 59) / 60);
        }
        return 0;
    }

    /**
     * Ghi nhận đăng nhập sai. Tăng số lần thử.
     * Nếu đạt 5 lần thì khóa tài khoản 15 phút.
     * @return số lần nhập sai hiện tại
     */
    public synchronized int recordFailure(String taiKhoan) {
        String key = normalize(taiKhoan);
        if (key.isEmpty()) return 0;
        AttemptInfo info = attempts.computeIfAbsent(key, k -> new AttemptInfo(0));
        info.failedCount++;
        if (info.failedCount >= MAX_FAILED_ATTEMPTS) {
            info.lockedUntil = clock.instant().plus(LOCK_DURATION);
        }
        return info.failedCount;
    }

    /** Đăng nhập thành công -> xóa bỏ bộ đếm sai. */
    public synchronized void recordSuccess(String taiKhoan) {
        String key = normalize(taiKhoan);
        attempts.remove(key);
    }

    public synchronized int getFailedCount(String taiKhoan) {
        String key = normalize(taiKhoan);
        AttemptInfo info = attempts.get(key);
        return info != null ? info.failedCount : 0;
    }

    public synchronized void resetAll() {
        attempts.clear();
    }
}
