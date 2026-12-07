package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.GoogleTokenVerifier;
import com.vn.test.bshoes.service.KhachHangService;
import com.vn.test.bshoes.service.OtpDangNhapService;
import com.vn.test.bshoes.service.ZaloOAuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Các cách đăng nhập khác cho khách (UC-AD-70): số điện thoại + OTP, Zalo; cấu hình chung cho trang
 * đăng nhập (Google ở {@link KhachGoogleController}). /api/auth/** công khai ở ApiAuthFilter.
 * Kết quả cùng dạng POST /api/auth/khach/login để giao diện lưu phiên như đăng nhập thường.
 */
@RestController
@RequestMapping("/api/auth/khach")
public class KhachDangNhapKhacController {

    private final OtpDangNhapService otp;
    private final ZaloOAuthService zalo;
    private final GoogleTokenVerifier google;
    private final KhachHangService khachService;
    private final SessionRegistry sessions;

    public KhachDangNhapKhacController(OtpDangNhapService otp, ZaloOAuthService zalo, GoogleTokenVerifier google,
                                       KhachHangService khachService, SessionRegistry sessions) {
        this.otp = otp;
        this.zalo = zalo;
        this.google = google;
        this.khachService = khachService;
        this.sessions = sessions;
    }

    /** Trang đăng nhập hỏi: bật cách nào, thật hay mô phỏng, Client ID / App ID (không phải bí mật). */
    @GetMapping("/dang-nhap/cau-hinh")
    public Map<String, Object> cauHinh() {
        return Map.of(
                "sms", Map.of("giaLap", otp.giaLap()),
                "google", Map.of("bat", google.batDung(), "giaLap", google.giaLap(), "clientId", google.clientId()),
                "zalo", Map.of("bat", zalo.that() || zalo.giaLap(), "giaLap", zalo.giaLap(), "appId", zalo.appId()));
    }

    public record GuiOtpRequest(String soDienThoai) {
    }

    public record XacNhanOtpRequest(String soDienThoai, String otp) {
    }

    @PostMapping("/otp/gui")
    public Map<String, Object> guiOtp(@RequestBody GuiOtpRequest req) {
        return otp.gui(req == null ? null : req.soDienThoai());
    }

    @PostMapping("/otp/xac-nhan")
    public ResponseEntity<?> xacNhanOtp(@RequestBody XacNhanOtpRequest req) {
        String sdt = otp.xacNhan(req == null ? null : req.soDienThoai(), req == null ? null : req.otp());
        return phien(khachService.dangNhapOtp(sdt));
    }

    public record ZaloRequest(String code, String codeVerifier) {
    }

    public record ZaloGiaLapRequest(String soDienThoai, String ten) {
    }

    /** Zalo thật: code + code_verifier từ trang /dang-nhap/zalo. */
    @PostMapping("/zalo")
    public ResponseEntity<?> dangNhapZalo(@RequestBody ZaloRequest req) {
        ZaloOAuthService.ZaloUser u = zalo.dangNhap(req == null ? null : req.code(), req == null ? null : req.codeVerifier());
        return phien(khachService.dangNhapZalo(u.id(), u.ten()));
    }

    /** Zalo mô phỏng (chưa có App ID). */
    @PostMapping("/zalo/gia-lap")
    public ResponseEntity<?> dangNhapZaloGiaLap(@RequestBody ZaloGiaLapRequest req) {
        ZaloOAuthService.ZaloUser u = zalo.giaLap(req == null ? null : req.soDienThoai(), req == null ? null : req.ten());
        return phien(khachService.dangNhapZalo(u.id(), u.ten()));
    }

    private ResponseEntity<?> phien(KhachHangDto k) {
        String t = sessions.createKhach(k.getId(), k.getMa(), k.getTen());
        return ResponseEntity.ok(Map.of("token", t, "id", k.getId(), "ten", k.getTen(), "ma", k.getMa()));
    }
}
