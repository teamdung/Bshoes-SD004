package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.entity.BangPhiShip;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.PhiShipService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Phí vận chuyển (UC-AD-39). {@code /api/gio-hang/phi-ship} công khai để giỏ hàng và màn bán
 * tại quầy xem trước; số tiền thật vẫn do server tính lại lúc đặt / tạo đơn. Bảng giá theo vùng
 * sửa ở màn Hệ thống ({@code /api/phi-ship}, quyền he-thong).
 */
@RestController
public class PhiShipController {

    private final PhiShipService service;

    public PhiShipController(PhiShipService service) {
        this.service = service;
    }

    @GetMapping("/api/gio-hang/phi-ship")
    public PhiShipService.BaoGia baoGia(@RequestParam(required = false) String diaChi,
                                        @RequestParam(required = false) BigDecimal tamTinh) {
        return service.baoGia(diaChi, tamTinh);
    }

    @GetMapping("/api/phi-ship")
    public List<BangPhiShip> danhSach() {
        return service.danhSach();
    }

    @PutMapping("/api/phi-ship/{id}")
    public BangPhiShip capNhat(@PathVariable int id, @RequestBody PhiShipService.CapNhatVung req,
                               @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.capNhat(id, req, s == null ? null : s.ma());
    }
}
