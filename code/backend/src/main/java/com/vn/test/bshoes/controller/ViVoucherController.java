package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.ViVoucherService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.function.IntFunction;

/**
 * Ví voucher (UC-AD-54). /api/khach/** công khai ở ApiAuthFilter nên mọi endpoint tự đòi token
 * khách; id khách lấy từ phiên.
 */
@RestController
@RequestMapping("/api/khach/vi-voucher")
public class ViVoucherController {

    private final ViVoucherService service;
    private final SessionRegistry sessions;

    public ViVoucherController(ViVoucherService service, SessionRegistry sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    private ResponseEntity<?> asKhach(String token, IntFunction<Object> action) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để lưu mã giảm giá"));
        }
        return ResponseEntity.ok(action.apply(s.idKhachHang()));
    }

    @GetMapping
    public ResponseEntity<?> lay(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, service::lay);
    }

    @PostMapping("/{idPhieu}")
    public ResponseEntity<?> luu(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                 @PathVariable int idPhieu) {
        return asKhach(token, id -> service.luu(id, idPhieu));
    }

    @DeleteMapping("/{idPhieu}")
    public ResponseEntity<?> xoa(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                 @PathVariable int idPhieu) {
        return asKhach(token, id -> service.xoa(id, idPhieu));
    }
}
