package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.security.SessionRegistry.Session;
import com.vn.test.bshoes.service.NhanVienService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * #270: thông tin tài khoản của chính nhân viên đang đăng nhập (mọi vai trò — không gắn màn nào, chỉ cần đăng nhập).
 * Chỉ được đổi mật khẩu (đúng mật khẩu hiện tại) và ảnh đại diện; thông tin khác chỉ xem (Admin sửa ở màn Tài khoản).
 */
@RestController
@RequestMapping("/api/tai-khoan-cua-toi")
public class TaiKhoanCuaToiController {

    private final NhanVienService service;

    public TaiKhoanCuaToiController(NhanVienService service) {
        this.service = service;
    }

    private static int toi(Session s) {
        if (s == null || s.idNhanVien() == null) throw new KhongCoQuyenException("Bạn cần đăng nhập để dùng chức năng này.");
        return s.idNhanVien();
    }

    @GetMapping
    public NhanVienDto xem(@RequestAttribute(name = "bshoes.session", required = false) Session s) {
        NhanVienDto d = service.findById(toi(s));
        if (d == null) throw new KhongTimThayException("Không tìm thấy tài khoản của bạn.");
        return d;
    }

    public record DoiMatKhau(String matKhauCu, String matKhauMoi) { }

    @PutMapping("/mat-khau")
    public Map<String, Object> doiMatKhau(@RequestBody DoiMatKhau req, @RequestAttribute(name = "bshoes.session", required = false) Session s) {
        service.doiMatKhau(toi(s), req == null ? null : req.matKhauCu(), req == null ? null : req.matKhauMoi());
        return Map.of("ok", true);
    }

    public record DoiAnh(String anh) { }

    @PutMapping("/anh")
    public NhanVienDto doiAnh(@RequestBody DoiAnh req, @RequestAttribute(name = "bshoes.session", required = false) Session s) {
        return service.doiAnh(toi(s), req == null ? null : req.anh());
    }
}
