package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.service.TrangThaiTaiKhoan;

import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.dto.LoginRequest;
import com.vn.test.bshoes.dto.LoginResponse;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.AuthService;
import com.vn.test.bshoes.service.KhachHangService;
import com.vn.test.bshoes.service.LoginLockService;
import com.vn.test.bshoes.service.NhatKyThaoTacService;
import com.vn.test.bshoes.service.QuenMatKhauService;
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
    private final QuenMatKhauService quenMatKhauService;
    private final LoginLockService loginLockService;
    private final NhatKyThaoTacService nhatKyThaoTacService;

    public AuthController(AuthService service,
                          KhachHangService khachService,
                          SessionRegistry sessions,
                          QuenMatKhauService quenMatKhauService,
                          LoginLockService loginLockService,
                          NhatKyThaoTacService nhatKyThaoTacService) {
        this.service = service;
        this.khachService = khachService;
        this.sessions = sessions;
        this.quenMatKhauService = quenMatKhauService;
        this.loginLockService = loginLockService;
        this.nhatKyThaoTacService = nhatKyThaoTacService;
    }

    /**
     * Xét tài khoản trước mật khẩu (Dũng chốt 08/12/2026): sai tài khoản → "Tài khoản không tồn tại";
     * tài khoản đã tắt → báo đã tắt, không cần biết mật khẩu đúng hay sai. Hai trường hợp này không tính vào
     * lượt nhập sai. Tài khoản hoạt động mới kiểm mật khẩu (sai → "Sai mật khẩu", đếm lượt khóa tạm).
     */
    static ResponseEntity<?> loiTaiKhoan(TrangThaiTaiKhoan tt) {
        if (tt == TrangThaiTaiKhoan.KHONG_TON_TAI) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Tài khoản không tồn tại."));
        }
        if (tt == TrangThaiTaiKhoan.DA_TAT) {
            return ResponseEntity.status(403).body(Map.of("error", true, "message",
                    "Hệ thống đã tắt sử dụng tài khoản này. Vui lòng liên hệ cửa hàng để được hỗ trợ."));
        }
        return null;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        if (req == null || req.getTaiKhoan() == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Nhập tài khoản và mật khẩu"));
        }
        String taiKhoan = req.getTaiKhoan().trim();
        ResponseEntity<?> loiTk = loiTaiKhoan(service.trangThaiTaiKhoan(taiKhoan));
        if (loiTk != null) return loiTk;
        if (loginLockService.isLocked(taiKhoan)) {
            long remaining = loginLockService.getRemainingLockMinutes(taiKhoan);
            return ResponseEntity.status(423).body(Map.of(
                    "error", true,
                    "locked", true,
                    "message", "Tài khoản bị tạm khóa do nhập sai mật khẩu 5 lần. Vui lòng thử lại sau " + remaining + " phút."
            ));
        }

        LoginResponse r = service.login(taiKhoan, req.getMatKhau());
        if (r == null) {
            int failed = loginLockService.recordFailure(taiKhoan);
            int remaining = Math.max(0, LoginLockService.MAX_FAILED_ATTEMPTS - failed);
            if (remaining == 0) {
                nhatKyThaoTacService.ghiLog("Hệ thống", "KHOA_TAI_KHOAN", "NHAN_VIEN", taiKhoan,
                        null, "Khóa 15 phút", "Tài khoản nhân viên '" + taiKhoan + "' bị tạm khóa 15 phút do nhập sai mật khẩu 5 lần liên tiếp");
                return ResponseEntity.status(423).body(Map.of(
                        "error", true,
                        "locked", true,
                        "message", "Tài khoản bị tạm khóa 15 phút do nhập sai mật khẩu 5 lần liên tiếp."
                ));
            }
            return ResponseEntity.status(401).body(Map.of(
                    "error", true,
                    "message", "Sai mật khẩu. Còn " + remaining + " lần thử trước khi bị khóa tạm thời."
            ));
        }
        loginLockService.recordSuccess(taiKhoan);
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

    // --- Khách hàng (UC-TK-01, UC-TK-02) ---
    // Token khách nằm trong map riêng của SessionRegistry: nó không bao giờ qua được
    // ApiAuthFilter, nên không gọi được API quản trị.

    public static class KhachRegisterRequest {
        public String ten;
        public String gioiTinh;
        public String email;
        public String sdt;
        public String matKhau;
    }

    /** Lỗi dữ liệu (trùng email/SĐT, mật khẩu ngắn...) -> IllegalArgumentException -> 400 qua GlobalExceptionHandler. */
    @PostMapping("/khach/register")
    public KhachHangDto registerKhach(@RequestBody KhachRegisterRequest req) {
        KhachHangDto dto = new KhachHangDto();
        dto.setTen(req.ten);
        dto.setGioiTinh(req.gioiTinh);
        dto.setEmail(req.email);
        dto.setSdt(req.sdt);
        return khachService.register(dto, req.matKhau);
    }

    @PostMapping("/khach/login")
    public ResponseEntity<?> loginKhach(@RequestBody LoginRequest req) {
        if (req == null || req.getTaiKhoan() == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Nhập email, số điện thoại hoặc tên đăng nhập và mật khẩu"));
        }
        String taiKhoan = req.getTaiKhoan().trim();
        TrangThaiTaiKhoan tt = khachService.trangThaiTaiKhoan(taiKhoan);
        if (tt == TrangThaiTaiKhoan.CHUA_CO_MAT_KHAU) {   // #271: hướng dẫn kích hoạt, không tính lượt sai
            ChuaKichHoatException loi = khachService.loiChuaKichHoat(taiKhoan, false);
            if (loi != null) throw loi;
        }
        ResponseEntity<?> loiTk = loiTaiKhoan(tt);
        if (loiTk != null) return loiTk;
        if (loginLockService.isLocked(taiKhoan)) {
            long remaining = loginLockService.getRemainingLockMinutes(taiKhoan);
            return ResponseEntity.status(423).body(Map.of(
                    "error", true,
                    "locked", true,
                    "message", "Tài khoản bị tạm khóa do nhập sai mật khẩu 5 lần. Vui lòng thử lại sau " + remaining + " phút."
            ));
        }

        KhachHangDto k = khachService.login(taiKhoan, req.getMatKhau());
        if (k == null) {
            int failed = loginLockService.recordFailure(taiKhoan);
            int remaining = Math.max(0, LoginLockService.MAX_FAILED_ATTEMPTS - failed);
            if (remaining == 0) {
                nhatKyThaoTacService.ghiLog("Hệ thống", "KHOA_TAI_KHOAN", "KHACH_HANG", taiKhoan,
                        null, "Khóa 15 phút", "Tài khoản khách hàng '" + taiKhoan + "' bị tạm khóa 15 phút do nhập sai mật khẩu 5 lần liên tiếp");
                return ResponseEntity.status(423).body(Map.of(
                        "error", true,
                        "locked", true,
                        "message", "Tài khoản bị tạm khóa 15 phút do nhập sai mật khẩu 5 lần liên tiếp."
                ));
            }
            return ResponseEntity.status(401).body(Map.of(
                    "error", true,
                    "message", "Sai mật khẩu. Còn " + remaining + " lần thử trước khi bị khóa tạm thời."
            ));
        }
        loginLockService.recordSuccess(taiKhoan);
        String t = sessions.createKhach(k.getId(), k.getMa(), k.getTen());
        return ResponseEntity.ok(Map.of("token", t, "id", k.getId(), "ten", k.getTen(), "ma", k.getMa()));
    }

    /** Hủy token phía server: token đã sao chép cũng hết dùng được ngay. */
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
        if (k == null) {   // khách bị xóa sau khi đăng nhập
            sessions.removeKhach(token);
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(k);
    }

    // --- Quên mật khẩu qua OTP email (UC-AD-46) ---

    public static class QuenMatKhauGuiOtpRequest {
        public String email;
        public String loai;
    }

    public static class QuenMatKhauXacNhanRequest {
        public String email;
        public String loai;
        public String otp;
        public String matKhauMoi;
    }

    @PostMapping("/quen-mat-khau/gui-otp")
    public ResponseEntity<?> guiOtpQuenMatKhau(@RequestBody QuenMatKhauGuiOtpRequest req) {
        return ResponseEntity.ok(quenMatKhauService.guiOtp(req != null ? req.email : null, req != null ? req.loai : null));
    }

    @PostMapping("/quen-mat-khau/dat-lai-mat-khau")
    public ResponseEntity<?> datLaiMatKhau(@RequestBody QuenMatKhauXacNhanRequest req) {
        if (req == null) throw new IllegalArgumentException("Dữ liệu yêu cầu không hợp lệ.");
        return ResponseEntity.ok(quenMatKhauService.datLaiMatKhau(req.email, req.loai, req.otp, req.matKhauMoi));
    }
}
