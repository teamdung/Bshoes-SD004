package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;
import com.vn.test.bshoes.service.PhieuTraHangService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API đổi trả / bảo hành phía khách (công khai — xem ScreenPermissions.PUBLIC).
 * Khách xác thực bằng mã hóa đơn + SĐT cho tới khi có đăng nhập khách (UC-TK-02).
 */
@RestController
@RequestMapping("/api/tra-hang/khach")
public class TraHangKhachController {

    private final PhieuTraHangService service;

    public TraHangKhachController(PhieuTraHangService service) {
        this.service = service;
    }

    @GetMapping("/hoa-don")
    public HoaDonTraHangDto traCuuHoaDon(@RequestParam String ma, @RequestParam String sdt) {
        return service.traCuuHoaDon(ma, sdt);
    }

    @PostMapping("/phieu")
    public PhieuTraHangDto taoPhieu(@RequestBody TaoPhieuTraRequest req) {
        return service.taoPhieu(req, "KH " + (req == null ? "" : req.getSoDienThoai()));
    }

    @GetMapping("/phieu")
    public List<PhieuTraHangDto> danhSach(@RequestParam String maHoaDon, @RequestParam String sdt) {
        return service.danhSachCuaKhach(maHoaDon, sdt);
    }

    @GetMapping("/phieu/{ma}")
    public PhieuTraHangDto chiTiet(@PathVariable String ma, @RequestParam String sdt) {
        return service.chiTietCuaKhach(ma, sdt);
    }
}
