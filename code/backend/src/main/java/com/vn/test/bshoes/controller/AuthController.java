package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.dto.LoginRequest;
import com.vn.test.bshoes.dto.LoginResponse;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.AuthService;
import com.vn.test.bshoes.service.KhachHangService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;
    private final KhachHangService khachService;
    private final SessionRegistry sessions;

    public AuthController(AuthService service, KhachHangService khachService, SessionRegistry sessions) {
        this.service = service;
        this.khachService = khachService;
        this.sessions = sessions;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest req) {
        LoginResponse r = service.login(req.getTaiKhoan(), req.getMatKhau());
        if (r == null) {
            return ResponseEntity.status(401).build();
        }
        r.setToken(sessions.create(r.getId(), r.getMa(), r.getTen(), r.getVaiTro(), r.getQuyen()));
        return ResponseEntity.ok(r);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(
            @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        sessions.remove(token);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(
            @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.Session s = sessions.get(token);
        if (s == null) {
            return ResponseEntity.status(401).build();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", s.idNhanVien());
        body.put("ma", s.ma());
        body.put("ten", s.ten());
        body.put("vaiTro", s.vaiTro());
        body.put("quyen", s.quyen());
        return ResponseEntity.ok(body);
    }

    // --- Khach hang ---

    public static class KhachRegisterRequest {
        public String ten;
        public String email;
        public String sdt;
        public String matKhau;
    }

    @PostMapping("/khach/register")
    public ResponseEntity<?> registerKhach(@RequestBody KhachRegisterRequest req) {
        try {
            KhachHangDto dto = new KhachHangDto();
            dto.setTen(req.ten);
            dto.setEmail(req.email);
            dto.setSdt(req.sdt);
            KhachHangDto created = khachService.register(dto, req.matKhau);
            return ResponseEntity.ok(created);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/khach/login")
    public ResponseEntity<?> loginKhach(@RequestBody LoginRequest req) {
        KhachHangDto k = khachService.login(req.getTaiKhoan(), req.getMatKhau());
        if (k == null) return ResponseEntity.status(401).body(Map.of("message", "Sai tài khoản hoặc mật khẩu"));
        String t = sessions.createKhach(k.getId(), k.getMa(), k.getTen());
        return ResponseEntity.ok(Map.of("token", t, "id", k.getId(), "ten", k.getTen(), "ma", k.getMa()));
    }
    
    @PostMapping("/khach/logout")
    public ResponseEntity<?> logoutKhach(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        sessions.removeKhach(token);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/khach/me")
    public ResponseEntity<?> meKhach(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) return ResponseEntity.status(401).build();
        KhachHangDto k = khachService.findById(s.idKhachHang());
        return ResponseEntity.ok(k);
    }
}
