package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.ThongBaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.function.IntFunction;

/**
 * Chuông thông báo của khách đang đăng nhập (UC-AD-45). /api/khach/** công khai ở ApiAuthFilter
 * nên mọi endpoint tự đòi token khách; id khách luôn lấy từ phiên, không từ request.
 */
@RestController
@RequestMapping("/api/khach/thong-bao")
public class ThongBaoController {

    private final ThongBaoService service;
    private final SessionRegistry sessions;

    public ThongBaoController(ThongBaoService service, SessionRegistry sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    private ResponseEntity<?> asKhach(String token, IntFunction<Object> action) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để dùng chức năng này"));
        }
        return ResponseEntity.ok(action.apply(s.idKhachHang()));
    }

    @GetMapping
    public ResponseEntity<?> danhSach(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, service::danhSach);
    }

    @GetMapping("/chua-doc")
    public ResponseEntity<?> demChuaDoc(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, id -> Map.of("soChuaDoc", service.demChuaDoc(id)));
    }

    @PutMapping("/{idThongBao}/doc")
    public ResponseEntity<?> docMot(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                    @PathVariable int idThongBao) {
        return asKhach(token, id -> {
            service.docMot(id, idThongBao);
            return Map.of("ok", true);
        });
    }

    @PutMapping("/doc-het")
    public ResponseEntity<?> docHet(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, id -> {
            service.docHet(id);
            return Map.of("ok", true);
        });
    }
}
