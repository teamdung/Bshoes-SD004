package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.DatTruocDto;
import com.vn.test.bshoes.entity.TrangThaiDatTruoc;
import com.vn.test.bshoes.service.DatCocRules;
import com.vn.test.bshoes.service.DatTruocService;
import com.vn.test.bshoes.service.QrGiaLap;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * #276: trả tiền cọc đặt trước bằng QR mô phỏng (như UC-AD-69 của đơn online). /api/gio-hang/** công khai; quyền thao tác
 * dựa vào mã bảo vệ k (HMAC riêng của phiếu đặt trước) có trong QR. Quét = khách đã chuyển cọc → Đã nhận cọc.
 */
@RestController
@RequestMapping("/api/gio-hang/dat-coc-gia-lap")
public class DatCocGiaLapController {

    private final QrGiaLap qr;
    private final DatTruocService service;

    public DatCocGiaLapController(QrGiaLap qr, DatTruocService service) {
        this.qr = qr;
        this.service = service;
    }

    /** Trạng thái cho trang trên điện thoại / khung đặt trước: mã phiếu, tiền cọc, 'cho' | 'da-tra' | 'da-huy'. */
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Map<String, Object> thongTin(@PathVariable int id, @RequestParam(required = false) String k) {
        return thongTin(kiemTra(id, k));
    }

    /** Quét QR = đã chuyển cọc: ghi nhận như nhân viên xác nhận cọc. Gọi lại nhiều lần không ghi trùng. */
    @PostMapping("/{id}")
    @Transactional
    public Map<String, Object> thanhToan(@PathVariable int id, @RequestParam(required = false) String k) {
        Map<String, Object> m = thongTin(kiemTra(id, k));
        if ("cho".equals(m.get("trangThai"))) {
            return thongTin(service.xacNhanCoc(id));
        }
        if ("da-huy".equals(m.get("trangThai"))) {
            throw new IllegalStateException("Phiếu đặt trước " + m.get("maHoaDon") + " đã hủy / đã đóng — không thanh toán cọc được nữa.");
        }
        return m;
    }

    private DatTruocDto kiemTra(int id, String k) {
        if (!qr.bat()) throw new IllegalStateException("Thanh toán QR mô phỏng đang tắt.");
        DatTruocDto d = qr.dungMaCoc(id, k) ? service.findById(id) : null;
        // Sai mã bảo vệ trả cùng câu như không tồn tại — không dò được id hợp lệ.
        if (d == null) throw new IllegalArgumentException("Mã QR thanh toán cọc không hợp lệ.");
        return d;
    }

    private static Map<String, Object> thongTin(DatTruocDto d) {
        Integer tt = d.getTrangThai(), coc = d.getTrangThaiCoc();
        String trangThai = coc != null && coc == DatCocRules.DA_NHAN ? "da-tra"
                : (tt != null && (tt == TrangThaiDatTruoc.HUY || tt == TrangThaiDatTruoc.DA_CHUYEN_DON)) || (coc != null && coc == DatCocRules.DA_HOAN) ? "da-huy"
                : "cho";
        Map<String, Object> m = new HashMap<>();
        m.put("loai", "dat-coc");
        m.put("maHoaDon", d.getMa());
        m.put("tenSanPham", d.getTenSanPham());
        m.put("soTien", d.getTienCoc() == null ? BigDecimal.ZERO : d.getTienCoc());
        m.put("trangThai", trangThai);
        return m;
    }
}
