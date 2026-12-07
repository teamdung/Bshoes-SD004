package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.YeuThichService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Sản phẩm yêu thích (UC-AD-56). /api/khach/** công khai ở ApiAuthFilter nên mọi endpoint của
 * khách tự đòi token khách; id khách lấy từ phiên. Riêng số người yêu thích thì ai cũng xem được.
 */
@RestController
@RequestMapping("/api/khach/yeu-thich")
public class YeuThichController {

    private final YeuThichService service;
    private final SessionRegistry sessions;

    public YeuThichController(YeuThichService service, SessionRegistry sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    private ResponseEntity<?> asKhach(String token, IntFunction<Object> action) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để lưu sản phẩm yêu thích"));
        }
        return ResponseEntity.ok(action.apply(s.idKhachHang()));
    }

    @GetMapping
    public ResponseEntity<?> lay(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, service::lay);
    }

    @PostMapping("/{idSanPham}")
    public ResponseEntity<?> them(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                  @PathVariable int idSanPham) {
        return asKhach(token, id -> service.them(id, idSanPham));
    }

    @DeleteMapping("/{idSanPham}")
    public ResponseEntity<?> xoa(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                 @PathVariable int idSanPham) {
        return asKhach(token, id -> service.xoa(id, idSanPham));
    }

    /** Vừa đăng nhập: gộp danh sách yêu thích trên máy vào tài khoản. */
    @PostMapping("/gop")
    public ResponseEntity<?> gop(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                 @RequestBody(required = false) List<Integer> idSanPham) {
        return asKhach(token, id -> service.gop(id, idSanPham));
    }

    /** Số người yêu thích một sản phẩm — hiện ở trang chi tiết, không cần đăng nhập. */
    @GetMapping("/so-nguoi/{idSanPham}")
    public Map<String, Long> soNguoi(@PathVariable int idSanPham) {
        return Map.of("soNguoi", service.soNguoi(idSanPham));
    }
}
