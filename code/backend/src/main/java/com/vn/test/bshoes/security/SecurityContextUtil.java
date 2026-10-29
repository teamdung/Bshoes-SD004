package com.vn.test.bshoes.security;

/**
 * Giữ phiên nhân viên đang thực hiện request trong ThreadLocal (UC-AD-66).
 * Được thiết lập bởi {@link ApiAuthFilter}.
 */
public final class SecurityContextUtil {

    private static final ThreadLocal<SessionRegistry.Session> CURRENT_SESSION = new ThreadLocal<>();

    private SecurityContextUtil() {}

    public static void set(SessionRegistry.Session session) {
        CURRENT_SESSION.set(session);
    }

    public static SessionRegistry.Session get() {
        return CURRENT_SESSION.get();
    }

    public static String getActorName() {
        SessionRegistry.Session s = CURRENT_SESSION.get();
        if (s != null) {
            if (s.ten() != null && !s.ten().isBlank() && s.ma() != null) {
                return s.ten() + " (" + s.ma() + ")";
            }
            if (s.ten() != null && !s.ten().isBlank()) return s.ten();
            if (s.ma() != null && !s.ma().isBlank()) return s.ma();
        }
        return "Hệ thống";
    }

    public static void clear() {
        CURRENT_SESSION.remove();
    }
}
