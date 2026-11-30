package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.LienKetThanhToanService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.function.IntFunction;

/**
 * #215: ngân hàng / thẻ liên kết của khách đang đăng nhập + thanh toán bằng OTP (mô phỏng).
 * /api/khach/** công khai ở ApiAuthFilter nên mọi endpoint tự đòi token khách; id khách lấy từ phiên.
 */
@RestController
@RequestMapping("/api/khach/lien-ket")
public class KhachLienKetController {

    private final LienKetThanhToanService service;
    private final SessionRegistry sessions;

    public KhachLienKetController(LienKetThanhToanService service, SessionRegistry sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    public record OtpRequest(String otp) {
    }

    private ResponseEntity<?> asKhach(String token, IntFunction<Object> action) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để dùng chức năng này"));
        }
        Object body = action.apply(s.idKhachHang());
        return body == null ? ResponseEntity.ok().build() : ResponseEntity.ok(body);
    }

    /** Danh sách đã liên kết + danh mục ngân hàng hỗ trợ. */
    @GetMapping
    public ResponseEntity<?> danhSach(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, id -> Map.of("lienKet", service.danhSach(id), "nganHang", LienKetThanhToanService.NGAN_HANG));
    }

    @PostMapping
    public ResponseEntity<?> them(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                  @RequestBody LienKetThanhToanService.ThemRequest req) {
        return asKhach(token, id -> service.them(id, req));
    }

    @DeleteMapping("/{idLienKet}")
    public ResponseEntity<?> xoa(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                 @PathVariable int idLienKet) {
        return asKhach(token, id -> { service.xoa(id, idLienKet); return null; });
    }

    @PutMapping("/{idLienKet}/mac-dinh")
    public ResponseEntity<?> macDinh(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                     @PathVariable int idLienKet) {
        return asKhach(token, id -> service.datMacDinh(id, idLienKet));
    }

    /** Gửi mã OTP thanh toán đơn (mô phỏng: trả mã để giao diện hiện như tin nhắn ngân hàng). */
    @PostMapping("/thanh-toan/{idHoaDon}/otp")
    public ResponseEntity<?> guiOtp(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                    @PathVariable int idHoaDon) {
        return asKhach(token, id -> service.guiOtp(id, idHoaDon));
    }

    @PostMapping("/thanh-toan/{idHoaDon}")
    public ResponseEntity<?> xacNhan(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                     @PathVariable int idHoaDon, @RequestBody(required = false) OtpRequest req) {
        return asKhach(token, id -> service.xacNhanOtp(id, idHoaDon, req == null ? null : req.otp()));
    }
}
