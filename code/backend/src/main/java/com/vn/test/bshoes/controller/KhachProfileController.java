package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.DiaChiDto;
import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.DiaChiService;
import com.vn.test.bshoes.service.DiemThuongService;
import com.vn.test.bshoes.service.KhachHangService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.function.IntFunction;

/**
 * Tài khoản của khách đang đăng nhập (M-19 /tai-khoan): hồ sơ (UC-TK-03) và sổ địa chỉ
 * (UC-TK-04).
 *
 * /api/khach/** nằm trong danh sách công khai của ApiAuthFilter (không cần token nhân viên),
 * nên MỌI endpoint ở đây phải tự đòi token khách. id khách luôn lấy từ phiên, không bao giờ
 * từ body hay path — nhờ vậy khách không đọc / sửa được dữ liệu của khách khác.
 */
@RestController
@RequestMapping("/api/khach")
public class KhachProfileController {

    private final KhachHangService khachService;
    private final DiaChiService diaChiService;
    private final SessionRegistry sessions;
    private final DiemThuongService diemThuongService;

    public KhachProfileController(KhachHangService khachService, DiaChiService diaChiService, SessionRegistry sessions,
                                  DiemThuongService diemThuongService) {
        this.khachService = khachService;
        this.diaChiService = diaChiService;
        this.sessions = sessions;
        this.diemThuongService = diemThuongService;
    }

    public static class DoiMatKhauRequest {
        public String matKhauCu;
        public String matKhauMoi;
    }

    /** Chạy {@code action} với id khách của phiên; 401 khi thiếu / hết hạn token khách. */
    private ResponseEntity<?> asKhach(String token, IntFunction<Object> action) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để dùng chức năng này"));
        }
        Object body = action.apply(s.idKhachHang());
        return body == null ? ResponseEntity.ok().build() : ResponseEntity.ok(body);
    }

    // ---- hồ sơ (UC-TK-03) ----

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, khachService::findById);
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                           @RequestBody KhachHangDto dto) {
        return asKhach(token, id -> khachService.updateProfile(id, dto));
    }

    /** UC-AD-62: đã có mật khẩu chưa (tài khoản tạo bằng Google thì chưa) / đã liên kết Google chưa. */
    @GetMapping("/bao-mat")
    public ResponseEntity<?> baoMat(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, khachService::baoMat);
    }

    /** Đổi mật khẩu; tài khoản chưa có mật khẩu (tạo bằng Google) thì đặt mới, bỏ qua mật khẩu cũ. */
    @PutMapping("/mat-khau")
    public ResponseEntity<?> doiMatKhau(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                        @RequestBody DoiMatKhauRequest req) {
        return asKhach(token, id -> {
            khachService.doiMatKhau(id, req.matKhauCu, req.matKhauMoi);
            return Map.of("ok", true);
        });
    }

    // ---- điểm thưởng & hạng thành viên (UC-AD-60) ----

    @GetMapping("/diem")
    public ResponseEntity<?> getDiem(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, diemThuongService::tongQuan);
    }

    // ---- sổ địa chỉ (UC-TK-04) ----

    @GetMapping("/dia-chi")
    public ResponseEntity<?> getDiaChi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, diaChiService::findByKhachHang);
    }

    @PostMapping("/dia-chi")
    public ResponseEntity<?> addDiaChi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                       @RequestBody DiaChiDto dto) {
        return asKhach(token, id -> diaChiService.createOfKhach(id, dto));
    }

    @PutMapping("/dia-chi/{idDiaChi}")
    public ResponseEntity<?> updateDiaChi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                          @PathVariable int idDiaChi, @RequestBody DiaChiDto dto) {
        return asKhach(token, id -> diaChiService.updateOfKhach(id, idDiaChi, dto));
    }

    @PutMapping("/dia-chi/{idDiaChi}/mac-dinh")
    public ResponseEntity<?> datMacDinh(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                        @PathVariable int idDiaChi) {
        return asKhach(token, id -> diaChiService.datMacDinh(id, idDiaChi));
    }

    @DeleteMapping("/dia-chi/{idDiaChi}")
    public ResponseEntity<?> deleteDiaChi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                          @PathVariable int idDiaChi) {
        return asKhach(token, id -> {
            diaChiService.deleteOfKhach(id, idDiaChi);
            return null;
        });
    }
}
