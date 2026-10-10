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
    private final com.vn.test.bshoes.service.GiaBanService giaBanService;

    public GioHangController(HoaDonService hoaDonService, com.vn.test.bshoes.service.GiaBanService giaBanService) {
        this.hoaDonService = hoaDonService;
        this.giaBanService = giaBanService;
    }

    /** Khách đặt hàng → hoá đơn Online "Chờ xác nhận" (COD), nhân viên xử lý ở màn Giao Hàng. */
    @PostMapping("/checkout")
    public HoaDonDto checkout(@RequestBody CheckoutRequest req) { return hoaDonService.datHangOnline(req); }

    /** Tra cứu đơn của khách: SĐT + mã đơn (có thể nhiều mã: ?ma=HD7&ma=HD9). */
    @GetMapping("/don-hang")
    public List<HoaDonDto> donHang(@RequestParam(required = false) String soDienThoai,
                                   @RequestParam(name = "ma", required = false) List<String> ma) {
        // Thiếu mã đơn thì trả rỗng (service tự chặn), không để Spring ném lỗi 500.
        return hoaDonService.traCuu(soDienThoai, ma);
    }

    /** Khách xác nhận đã nhận hàng (Đang giao → Hoàn thành); phải đúng SĐT chủ đơn. */
    @PutMapping("/nhan-hang/{idHoaDon}")
    public HoaDonDto nhanHang(@PathVariable int idHoaDon, @RequestParam(required = false) String soDienThoai) {
        return hoaDonService.khachNhanHang(idHoaDon, soDienThoai);
    }

    /** Kiểm tra mã giảm giá trước khi đặt (công khai như cả /api/gio-hang). */
    @GetMapping("/phieu-giam-gia")
    public com.vn.test.bshoes.dto.PhieuGiamGiaDto kiemTraPhieu(@RequestParam(required = false) String ma,
                                                              @RequestParam(required = false) java.math.BigDecimal tongTien) {
        return hoaDonService.kiemTraPhieu(ma, tongTien);
    }

    /**
     * Giá khuyến mãi đang áp dụng cho các biến thể trong giỏ (UC-AD-25): ?ids=1&ids=2 →
     * { "1": {giaGoc, giaSauGiam, tenChuongTrinh, ...} }. Biến thể không có chương trình thì
     * vắng mặt. Đặt hàng tính lại giá ở server.
     */
    @GetMapping("/gia-khuyen-mai")
    public java.util.Map<Integer, com.vn.test.bshoes.service.GiaBanService.GiaApDung> giaKhuyenMai(
            @RequestParam(name = "ids", required = false) List<Integer> ids) {
        if (ids == null) return java.util.Map.of();
        return giaBanService.giaKhuyenMai(ids.stream().limit(100).toList());
    }
}
