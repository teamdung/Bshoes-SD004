package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.service.HoaDonService;
import com.vn.test.bshoes.service.VnPayService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * UC-AD-49: thanh toán online qua VNPay. Nằm dưới /api/gio-hang (công khai như giỏ hàng); các
 * thao tác của khách trên đơn phải kèm đúng SĐT chủ đơn, giống tra cứu / xác nhận nhận hàng.
 */
@RestController
@RequestMapping("/api/gio-hang/vnpay")
public class VnPayController {

    private final VnPayService vnPay;
    private final HoaDonService hoaDonService;

    public VnPayController(VnPayService vnPay, HoaDonService hoaDonService) {
        this.vnPay = vnPay;
        this.hoaDonService = hoaDonService;
    }

    /** Link sang cổng VNPay cho đơn (lần đầu sau khi đặt, hoặc thanh toán lại sau khi thất bại). */
    @PostMapping("/thanh-toan/{idHoaDon}")
    public Map<String, String> thanhToan(@PathVariable int idHoaDon,
                                         @RequestParam(required = false) String soDienThoai,
                                         HttpServletRequest request) {
        chuDon(idHoaDon, soDienThoai);
        return Map.of("url", vnPay.taoUrlThanhToan(idHoaDon, request.getRemoteAddr()));
    }

    /** Khách bỏ VNPay, trả khi nhận hàng. */
    @PostMapping("/doi-cod/{idHoaDon}")
    public HoaDonDto doiCod(@PathVariable int idHoaDon, @RequestParam(required = false) String soDienThoai) {
        return hoaDonService.doiSangCod(idHoaDon, soDienThoai);
    }

    /** IPN: VNPay gọi server báo kết quả. Luôn trả 200 kèm RspCode theo chuẩn VNPay. */
    @GetMapping("/ipn")
    public Map<String, String> ipn(@RequestParam Map<String, String> params) {
        return vnPay.xuLyKetQua(new HashMap<>(params)).choVnPay();
    }

    /**
     * Trang quay về của khách (/thanh-toan/vnpay) gửi lại query VNPay kèm theo. Cùng xử lý với IPN
     * (an toàn khi gọi nhiều lần) nên đơn vẫn được xác nhận cả khi IPN không tới được máy chạy thử.
     */
    @GetMapping("/ket-qua")
    public ResponseEntity<?> ketQua(@RequestParam Map<String, String> params) {
        VnPayService.KetQua kq = vnPay.xuLyKetQua(new HashMap<>(params));
        if ("97".equals(kq.rspCode())) {
            return ResponseEntity.badRequest().body(Map.of("error", true, "message", "Chữ ký VNPay không hợp lệ."));
        }
        if ("01".equals(kq.rspCode()) || "04".equals(kq.rspCode())) {
            return ResponseEntity.badRequest().body(Map.of("error", true, "message", "Không khớp đơn / số tiền thanh toán."));
        }
        Map<String, Object> body = new HashMap<>();
        body.put("daThanhToan", kq.daThanhToan());
        body.put("ma", kq.maDon());
        body.put("idHoaDon", kq.idHoaDon());
        body.put("maLoi", params.get("vnp_ResponseCode"));
        return ResponseEntity.ok(body);
    }

    /**
     * #282: trang cổng giả lập (máy chưa có khóa VNPay) gửi lại tham số của link kèm lựa chọn của khách
     * (thanh toán / hủy); trả link quay về trang kết quả, đã ký như VNPay.
     */
    @PostMapping("/gia-lap")
    public Map<String, String> giaLap(@RequestBody Map<String, Object> body) {
        Map<String, String> thamSo = new HashMap<>();
        if (body.get("thamSo") instanceof Map<?, ?> m) {
            m.forEach((k, v) -> { if (k != null && v != null) thamSo.put(k.toString(), v.toString()); });
        }
        return Map.of("url", vnPay.giaLapKetThuc(thamSo, Boolean.TRUE.equals(body.get("thanhToan"))));
    }

    private void chuDon(int idHoaDon, String soDienThoai) {
        HoaDonDto d = hoaDonService.findById(idHoaDon);
        if (d == null || soDienThoai == null || d.getSoDienThoai() == null || !d.getSoDienThoai().equals(soDienThoai.trim())) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
        }
    }
}
