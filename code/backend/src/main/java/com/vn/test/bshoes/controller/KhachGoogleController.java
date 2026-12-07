package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.GoogleTokenVerifier;
import com.vn.test.bshoes.service.KhachHangService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Đăng nhập Google cho khách (UC-AD-62). /api/auth/** công khai ở ApiAuthFilter.
 * Trả về cùng dạng với POST /api/auth/khach/login để giao diện lưu phiên như đăng nhập thường.
 */
@RestController
@RequestMapping("/api/auth/khach/google")
public class KhachGoogleController {

    private final GoogleTokenVerifier verifier;
    private final KhachHangService khachService;
    private final SessionRegistry sessions;

    public KhachGoogleController(GoogleTokenVerifier verifier, KhachHangService khachService, SessionRegistry sessions) {
        this.verifier = verifier;
        this.khachService = khachService;
        this.sessions = sessions;
    }

    /** Giao diện hỏi có bật đăng nhập Google không và Client ID nào (Client ID không phải bí mật). */
    @GetMapping("/cau-hinh")
    public Map<String, Object> cauHinh() {
        return Map.of("bat", verifier.batDung(), "clientId", verifier.clientId(), "giaLap", verifier.giaLap());
    }

    public record GoogleRequest(String idToken) {
    }

    @PostMapping
    public ResponseEntity<?> dangNhap(@RequestBody(required = false) GoogleRequest req) {
        if (!verifier.batDung()) {
            return ResponseEntity.status(503).body(Map.of("error", true, "message", "Đăng nhập Google chưa được bật"));
        }
        GoogleTokenVerifier.GoogleUser g = verifier.verify(req == null ? null : req.idToken());
        KhachHangDto k = khachService.dangNhapGoogle(g.sub(), g.email(), g.ten());
        String t = sessions.createKhach(k.getId(), k.getMa(), k.getTen());
        return ResponseEntity.ok(Map.of("token", t, "id", k.getId(), "ten", k.getTen(), "ma", k.getMa()));
    }
}
