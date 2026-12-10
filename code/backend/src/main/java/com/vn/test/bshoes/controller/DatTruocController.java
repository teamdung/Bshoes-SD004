package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.DatTruocDto;
import com.vn.test.bshoes.dto.DatTruocRequest;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.DatCocRules;
import com.vn.test.bshoes.service.DatTruocService;
import com.vn.test.bshoes.service.QrGiaLap;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dat-truoc")
public class DatTruocController {

    private final DatTruocService service;
    private final SessionRegistry sessions;
    private QrGiaLap qr;

    /** #276: QR mô phỏng trả cọc (setter để test dựng controller không cần bean này). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setQr(QrGiaLap qr) { this.qr = qr; }

    public DatTruocController(DatTruocService service, SessionRegistry sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    @GetMapping
    public List<DatTruocDto> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public DatTruocDto findById(@PathVariable int id) { return service.findById(id); }

    /**
     * Khách đăng ký đặt trước từ trang cửa hàng. Phải đăng nhập (UC-AD-31): phiếu gắn với id
     * khách của PHIÊN, không tin idKhachHang trong body (cùng lý do với checkout, UC-MH-01).
     */
    @PostMapping
    public ResponseEntity<?> dangKy(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                    @RequestBody DatTruocRequest req) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để đặt trước"));
        }
        req.setIdKhachHang(s.idKhachHang());
        DatTruocDto d = service.dangKy(req);
        // #276: QR mô phỏng trả cọc — quét bằng điện thoại là ghi nhận Đã nhận cọc
        if (qr != null && qr.bat() && d.getTienCoc() != null && d.getTienCoc().signum() > 0
                && (d.getTrangThaiCoc() == null || d.getTrangThaiCoc() == DatCocRules.CHUA_NHAN)) {
            d.setQrGiaLap(qr.duongDanCoc(d.getId()));
        }
        return ResponseEntity.ok(d);
    }

    /** Số người đang chờ hàng của một biến thể (hiện trên trang cửa hàng). */
    @GetMapping("/dem")
    public Map<String, Long> demChoHang(@RequestParam int idSanPhamChiTiet) {
        return Map.of("choHang", service.demChoHang(idSanPhamChiTiet));
    }

    @PutMapping("/{id}/trang-thai")
    public DatTruocDto capNhatTrangThai(@PathVariable int id, @RequestParam Integer trangThai) {
        return service.capNhatTrangThai(id, trangThai);
    }

    /** Nhân viên xác nhận đã nhận tiền cọc chuyển khoản (UC-AD-31). */
    @PutMapping("/{id}/xac-nhan-coc")
    public DatTruocDto xacNhanCoc(@PathVariable int id) { return service.xacNhanCoc(id); }

    /** Tạo đơn giao hàng từ phiếu đã nhận cọc; tiền cọc trừ vào số phải trả (UC-AD-31). */
    @PostMapping("/{id}/chuyen-don")
    public DatTruocDto chuyenDon(@PathVariable int id, @RequestParam(required = false) Integer idNhanVien) {
        return service.chuyenDon(id, idNhanVien);
    }

    @DeleteMapping("/{id}")
    public void softDelete(@PathVariable int id) { service.softDelete(id); }
}
