package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.ThanhToanHoaDon;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import com.vn.test.bshoes.service.HoaDonService;
import com.vn.test.bshoes.service.QrGiaLap;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Thanh toán QR mô phỏng (UC-AD-69). /api/gio-hang/** công khai; quyền thao tác dựa vào mã bảo vệ k
 * (HMAC của id dòng thanh toán) có trong QR.
 */
@RestController
@RequestMapping("/api/gio-hang/thanh-toan-gia-lap")
public class ThanhToanGiaLapController {

    private static final int DA_HUY = 4;

    private final QrGiaLap qr;
    private final ThanhToanHoaDonRepository thanhToanRepo;
    private final HoaDonService hoaDonService;

    public ThanhToanGiaLapController(QrGiaLap qr, ThanhToanHoaDonRepository thanhToanRepo, HoaDonService hoaDonService) {
        this.qr = qr;
        this.thanhToanRepo = thanhToanRepo;
        this.hoaDonService = hoaDonService;
    }

    /** Giao diện hỏi: có bật QR mô phỏng không, IP LAN để ghép vào QR. */
    @GetMapping("/cau-hinh")
    public Map<String, Object> cauHinh() {
        Map<String, Object> m = new HashMap<>();
        m.put("bat", qr.bat());
        m.put("ipLan", qr.ipLan());
        return m;
    }

    /** Thông tin cho trang trên điện thoại: mã đơn, số tiền, trạng thái ('cho' | 'da-tra' | 'da-huy'). */
    @GetMapping("/{idThanhToan}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> thongTin(@PathVariable int idThanhToan, @RequestParam(required = false) String k) {
        ThanhToanHoaDon t = kiemTra(idThanhToan, k);
        return ResponseEntity.ok(thongTin(t));
    }

    /** Quét QR = khách đã chuyển khoản: ghi nhận như nhân viên xác nhận tiền về. Gọi lại nhiều lần không sao. */
    @PostMapping("/{idThanhToan}")
    @Transactional
    public ResponseEntity<?> thanhToan(@PathVariable int idThanhToan, @RequestParam(required = false) String k) {
        ThanhToanHoaDon t = kiemTra(idThanhToan, k);
        Map<String, Object> m = thongTin(t);
        if ("cho".equals(m.get("trangThai"))) {
            // #212: kho vừa hết → không cho thanh toán
            String het = hoaDonService.thieuHangDeThanhToan(t.getIdHoaDon().getId());
            if (het != null) throw new IllegalStateException(het);
            hoaDonService.xacNhanThanhToan(idThanhToan, "QR-MO-PHONG-" + idThanhToan, null);
            m.put("trangThai", "da-tra");
        } else if ("da-huy".equals(m.get("trangThai"))) {
            throw new IllegalStateException("Đơn " + m.get("maHoaDon") + " đã hủy vì quá hạn thanh toán — không thanh toán được nữa.");
        }
        return ResponseEntity.ok(m);
    }

    private ThanhToanHoaDon kiemTra(int idThanhToan, String k) {
        if (!qr.bat()) throw new IllegalStateException("Thanh toán QR mô phỏng đang tắt.");
        ThanhToanHoaDon t = thanhToanRepo.findById(idThanhToan).orElse(null);
        // Sai mã bảo vệ trả cùng câu như không tồn tại — không dò được id hợp lệ.
        if (t == null || !qr.dungMa(idThanhToan, k) || t.getIdPhuongThucThanhToan() == null
                || !"BANK".equals(t.getIdPhuongThucThanhToan().getMaPhuongThuc())) {
            throw new IllegalArgumentException("Mã QR thanh toán không hợp lệ.");
        }
        return t;
    }

    private static Map<String, Object> thongTin(ThanhToanHoaDon t) {
        HoaDon h = t.getIdHoaDon();
        String tt = Integer.valueOf(ThanhToanHoaDon.THANH_CONG).equals(t.getTrangThai()) ? "da-tra"
                : Integer.valueOf(DA_HUY).equals(h.getTrangThai()) || !Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai()) ? "da-huy"
                : "cho";
        Map<String, Object> m = new HashMap<>();
        m.put("maHoaDon", h.getMaHoaDon());
        m.put("soTien", t.getSoTien() == null ? BigDecimal.ZERO : t.getSoTien());
        m.put("trangThai", tt);
        return m;
    }
}
