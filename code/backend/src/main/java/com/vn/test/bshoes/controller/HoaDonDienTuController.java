package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.HoaDonDienTuDto;
import com.vn.test.bshoes.dto.LapHoaDonDienTuRequest;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.HoaDonDienTuService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Hóa đơn điện tử mô phỏng (UC-AD-67). Lập / xem theo hóa đơn: nhân viên (quyền lich-su);
 * tra cứu theo mã: công khai.
 */
@RestController
@RequestMapping("/api/hoa-don-dien-tu")
public class HoaDonDienTuController {

    private final HoaDonDienTuService service;

    public HoaDonDienTuController(HoaDonDienTuService service) {
        this.service = service;
    }

    @PostMapping("/hoa-don/{idHoaDon}")
    public HoaDonDienTuDto lap(@PathVariable int idHoaDon, @RequestBody LapHoaDonDienTuRequest req,
                               @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.lap(idHoaDon, req, s == null ? null : s.ma());
    }

    /** 204 khi hóa đơn chưa có hóa đơn điện tử. */
    @GetMapping("/hoa-don/{idHoaDon}")
    public ResponseEntity<HoaDonDienTuDto> theoHoaDon(@PathVariable int idHoaDon) {
        return service.theoHoaDon(idHoaDon).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/tra-cuu/{maTraCuu}")
    public HoaDonDienTuDto traCuu(@PathVariable String maTraCuu) {
        return service.traCuu(maTraCuu);
    }
}
