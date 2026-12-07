package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.CapNhatPhieuTraRequest;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.SanPhamTraVeDto;
import com.vn.test.bshoes.dto.XuLyTraVeRequest;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.PhieuTraHangService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Màn quản trị M-21 — phiếu trả hàng. Được bảo vệ bởi screen key
 * "tra-hang" (ScreenPermissions); người thao tác lấy từ phiên ApiAuthFilter gắn vào request.
 */
@RestController
@RequestMapping("/api/tra-hang")
public class TraHangController {

    private final PhieuTraHangService service;

    public TraHangController(PhieuTraHangService service) {
        this.service = service;
    }

    @GetMapping
    public List<PhieuTraHangDto> danhSach(@RequestParam(required = false) Integer trangThai) {
        return service.danhSach(trangThai);
    }

    /** #261 (TC-BH-08-01): nhập CSV yêu cầu trả hàng; trả kết quả từng hóa đơn (tạo được / lỗi). */
    @PostMapping("/nhap-csv")
    public List<com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.KetQua> nhapCsv(@RequestBody com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest req,
            @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.nhapCsv(req, ma(s) != null ? ma(s) : "NV");
    }

    @GetMapping("/{id}")
    public PhieuTraHangDto chiTiet(@PathVariable int id) {
        return service.chiTiet(id);
    }

    @PutMapping("/{id}/kiem-tra")
    public PhieuTraHangDto kiemTra(@PathVariable int id, @RequestBody CapNhatPhieuTraRequest req,
                                   @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.kiemTra(id, req, idNv(s), ma(s));
    }

    @PutMapping("/{id}/duyet")
    public PhieuTraHangDto duyet(@PathVariable int id, @RequestBody CapNhatPhieuTraRequest req,
                                 @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.duyet(id, req, idNv(s), ma(s));
    }

    /** UC-AD-52: phiếu trả hàng đã duyệt — xác nhận cửa hàng đã nhận được hàng khách gửi trả. */
    @PutMapping("/{id}/nhan-hang")
    public PhieuTraHangDto nhanHang(@PathVariable int id,
                                    @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.nhanHangTra(id, ma(s));
    }

    @PutMapping("/{id}/xu-ly")
    public PhieuTraHangDto xuLy(@PathVariable int id, @RequestBody CapNhatPhieuTraRequest req,
                                @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.xuLy(id, req, idNv(s), ma(s));
    }

    @GetMapping("/san-pham-tra-ve")
    public List<SanPhamTraVeDto> danhSachTraVe(@RequestParam(required = false) Integer trangThai) {
        return service.danhSachTraVe(trangThai);
    }

    @PutMapping("/san-pham-tra-ve/{id}")
    public SanPhamTraVeDto xuLyTraVe(@PathVariable int id, @RequestBody XuLyTraVeRequest req,
                                     @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.xuLyTraVe(id, req, idNv(s));
    }

    static Integer idNv(SessionRegistry.Session s) {
        return s == null ? null : s.idNhanVien();
    }

    static String ma(SessionRegistry.Session s) {
        return s == null ? null : s.ma();
    }
}
