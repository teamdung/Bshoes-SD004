package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.XacThucEmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * #198: khách đã đăng nhập xác thực email bằng OTP (điều kiện dùng COD). /api/auth/** công khai ở ApiAuthFilter
 * nên tự kiểm tra token khách ở đây.
 */
@RestController
@RequestMapping("/api/auth/khach/xac-thuc-email")
public class XacThucEmailController {

    private final XacThucEmailService service;
    private final SessionRegistry sessions;

    public XacThucEmailController(XacThucEmailService service, SessionRegistry sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    public record XacThucRequest(String ma) {
    }

    private static ResponseEntity<?> canDangNhap() {
        return ResponseEntity.status(401).body(Map.of("error", true, "message", "Vui lòng đăng nhập."));
    }

    @PostMapping("/gui-ma")
    public ResponseEntity<?> guiMa(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        return s == null ? canDangNhap() : ResponseEntity.ok(service.guiMa(s.idKhachHang()));
    }

    @PostMapping
    public ResponseEntity<?> xacThuc(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                     @RequestBody(required = false) XacThucRequest req) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        return s == null ? canDangNhap() : ResponseEntity.ok(service.xacThuc(s.idKhachHang(), req == null ? null : req.ma()));
    }
}
