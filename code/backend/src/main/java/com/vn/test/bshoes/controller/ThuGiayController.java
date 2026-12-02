package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.chat.ThuGiayService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

/**
 * #245: Thử giày cùng BShoes.
 * /api/khach/thu-giay — khách ĐÃ ĐĂNG NHẬP (token khách): xem cuộc trò chuyện, gửi chữ / ảnh, thử lên ảnh (#247), xóa.
 * /api/cau-hinh/thu-giay — giới hạn mỗi ngày, màn Hệ thống (quyền he-thong).
 */
@RestController
public class ThuGiayController {

    private final ThuGiayService service;
    private SessionRegistry sessions;

    public ThuGiayController(ThuGiayService service) {
        this.service = service;
    }

    @Autowired(required = false)
    public void setSessions(SessionRegistry sessions) {
        this.sessions = sessions;
    }

    private int khach(String token) {
        var s = token == null || sessions == null ? null : sessions.getKhach(token);
        if (s == null) throw new IllegalStateException("Vui lòng đăng nhập để dùng Thử giày AI.");
        return s.idKhachHang();
    }

    @GetMapping("/api/khach/thu-giay")
    public ThuGiayService.CuocThuGiay cuoc(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return service.cuoc(khach(token));
    }

    @PostMapping(value = "/api/khach/thu-giay/gui", consumes = "multipart/form-data")
    public ThuGiayService.KetQuaGui gui(@RequestParam(required = false) String noiDung,
                                       @RequestParam(value = "file", required = false) MultipartFile file,
                                       @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        int id = khach(token);
        try {
            return service.gui(id, noiDung, file == null || file.isEmpty() ? null : file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** #247: ghép mẫu (đã được AI gợi ý) vào ảnh khách gửi gần nhất. */
    @PostMapping("/api/khach/thu-giay/thu-anh/{idSanPham}")
    public ThuGiayService.KetQuaThuAnh thuAnh(@PathVariable int idSanPham,
                                             @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return service.thuLenAnh(khach(token), idSanPham);
    }

    @DeleteMapping("/api/khach/thu-giay")
    public Map<String, Integer> xoa(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return Map.of("daXoa", service.xoa(khach(token)));
    }

    @GetMapping("/api/cau-hinh/thu-giay")
    public ThuGiayService.CauHinh cauHinh() {
        return service.cauHinh();
    }

    @PutMapping("/api/cau-hinh/thu-giay")
    public ThuGiayService.CauHinh luuCauHinh(@RequestBody ThuGiayService.CauHinh c,
                                             @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.luuCauHinh(c, s != null ? s.ma() : null);
    }
}
