package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.service.HoaDonService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Giỏ hàng phía khách. Giỏ nằm ở trình duyệt (localStorage) nên ở đây chỉ có
 * 3 việc chạm DB: đặt hàng, xem đơn của mình, xác nhận đã nhận.
 */
@RestController
@RequestMapping("/api/gio-hang")
public class GioHangController {

    private final HoaDonService hoaDonService;

    public GioHangController(HoaDonService hoaDonService) {
        this.hoaDonService = hoaDonService;
    }

    /** Khách đặt hàng → hoá đơn Online "Chờ xác nhận" (COD), nhân viên xử lý ở màn Giao Hàng. */
    @PostMapping("/checkout")
    public HoaDonDto checkout(@RequestBody CheckoutRequest req) { return hoaDonService.datHangOnline(req); }

    /** Tra cứu đơn của khách: SĐT + mã đơn (có thể nhiều mã: ?ma=HD7&ma=HD9). */
    @GetMapping("/don-hang")
    public List<HoaDonDto> donHang(@RequestParam String soDienThoai, @RequestParam(name = "ma") List<String> ma) {
        return hoaDonService.traCuu(soDienThoai, ma);
    }

    /** Khách xác nhận đã nhận hàng (Đang giao → Hoàn thành); phải đúng SĐT chủ đơn. */
    @PutMapping("/nhan-hang/{idHoaDon}")
    public HoaDonDto nhanHang(@PathVariable int idHoaDon, @RequestParam String soDienThoai) {
        return hoaDonService.khachNhanHang(idHoaDon, soDienThoai);
    }

    /** Kiểm tra mã giảm giá trước khi đặt (công khai như cả /api/gio-hang). */
    @GetMapping("/phieu-giam-gia")
    public com.vn.test.bshoes.dto.PhieuGiamGiaDto kiemTraPhieu(@RequestParam String ma,
                                                              @RequestParam java.math.BigDecimal tongTien) {
        return hoaDonService.kiemTraPhieu(ma, tongTien);
    }
}
