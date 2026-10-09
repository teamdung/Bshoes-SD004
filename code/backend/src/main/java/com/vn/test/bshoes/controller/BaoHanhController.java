package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.PhieuTraHangService;
import com.vn.test.bshoes.service.TraHangCodes;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Màn Bảo hành M-13 (screen key "bao-hanh"). CSDL mới bỏ bảng bao_hanh: phiếu bảo hành
 * là phieu_tra_hang với loai_phieu = 1. Màn này tiếp nhận tại quầy và tra cứu / in phiếu;
 * kiểm tra, duyệt, xử lý làm ở màn Trả hàng (M-21, /api/tra-hang).
 */
@RestController
@RequestMapping("/api/bao-hanh")
public class BaoHanhController {

    private final PhieuTraHangService service;

    public BaoHanhController(PhieuTraHangService service) {
        this.service = service;
    }

    @GetMapping
    public List<PhieuTraHangDto> danhSach(@RequestParam(required = false) Integer trangThai) {
        return service.danhSach(trangThai, TraHangCodes.LOAI_BAO_HANH);
    }

    /** Nhân viên tra hóa đơn khách mang tới (mã HĐ + SĐT) để tiếp nhận bảo hành. */
    @GetMapping("/hoa-don")
    public HoaDonTraHangDto traCuuHoaDon(@RequestParam String ma, @RequestParam String sdt) {
        return service.traCuuHoaDon(ma, sdt);
    }

    /** Tiếp nhận bảo hành tại quầy: luôn tạo phiếu loại Bảo hành, người tạo là nhân viên. */
    @PostMapping
    public PhieuTraHangDto tiepNhan(@RequestBody TaoPhieuTraRequest req,
                                    @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        if (req != null) req.setLoaiPhieu(TraHangCodes.LOAI_BAO_HANH);
        return service.taoPhieu(req, s == null ? null : s.ma());
    }
}
