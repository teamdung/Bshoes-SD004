package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.MocThoiGianDto;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.DongThoiGianService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * UC-AD-50: dòng thời gian đơn cho khách. Hai cách chứng minh là chủ đơn, giống phần còn lại của
 * /api/gio-hang: SĐT đặt hàng (tra cứu đơn) hoặc token khách đã đăng nhập (tab Đơn hàng).
 */
@RestController
@RequestMapping("/api/gio-hang")
public class DongThoiGianController {

    private final DongThoiGianService service;
    private final SessionRegistry sessions;

    public DongThoiGianController(DongThoiGianService service, SessionRegistry sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    /** Tra cứu: phải đúng SĐT đặt hàng. */
    @GetMapping("/don-hang/{idHoaDon}/dong-thoi-gian")
    public List<MocThoiGianDto> theoSdt(@PathVariable int idHoaDon, @RequestParam(required = false) String soDienThoai) {
        String sdt = soDienThoai == null ? null : soDienThoai.trim();
        return service.choKhach(idHoaDon, h -> sdt != null && !sdt.isEmpty() && sdt.equals(h.getSoDienThoai()));
    }

    /** Khách đăng nhập: đơn phải gắn với id khách của phiên. */
    @GetMapping("/don-cua-toi/{idHoaDon}/dong-thoi-gian")
    public ResponseEntity<?> theoPhien(@PathVariable int idHoaDon,
                                       @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để xem đơn hàng"));
        }
        return ResponseEntity.ok(service.choKhach(idHoaDon,
                h -> h.getIdKhachHang() != null && s.idKhachHang().equals(h.getIdKhachHang().getId())));
    }
}
