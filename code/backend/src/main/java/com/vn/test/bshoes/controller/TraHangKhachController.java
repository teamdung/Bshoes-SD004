package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;
import com.vn.test.bshoes.service.PhieuTraHangService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * API trả hàng phía khách (công khai — xem ScreenPermissions.PUBLIC).
 * Khách xác thực bằng mã hóa đơn + SĐT cho tới khi có đăng nhập khách (UC-TK-02).
 */
@RestController
@RequestMapping("/api/tra-hang/khach")
public class TraHangKhachController {

    private final PhieuTraHangService service;
    private final com.vn.test.bshoes.service.TepTaiLenService tep;

    public TraHangKhachController(PhieuTraHangService service, com.vn.test.bshoes.service.TepTaiLenService tep) {
        this.service = service;
        this.tep = tep;
    }

    // ---------- #241: khách đã đăng nhập — đơn phải thuộc tài khoản (token khách), không cần nhập mã đơn + SĐT ----------
    private com.vn.test.bshoes.security.SessionRegistry sessions;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setSessions(com.vn.test.bshoes.security.SessionRegistry sessions) {
        this.sessions = sessions;
    }

    private com.vn.test.bshoes.security.SessionRegistry.KhachSession khach(String token) {
        var s = token == null || sessions == null ? null : sessions.getKhach(token);
        if (s == null) throw new IllegalStateException("Vui lòng đăng nhập để dùng chức năng này.");
        return s;
    }

    @GetMapping("/cua-toi")
    public List<PhieuTraHangDto> cuaToi(@RequestHeader(value = com.vn.test.bshoes.security.ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return service.danhSachCuaTaiKhoan(khach(token).idKhachHang());
    }

    @GetMapping("/cua-toi/hoa-don/{ma}")
    public HoaDonTraHangDto hoaDonCuaToi(@PathVariable String ma,
                                        @RequestHeader(value = com.vn.test.bshoes.security.ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return service.traCuuHoaDonCuaTaiKhoan(ma, khach(token).idKhachHang());
    }

    @PostMapping(value = "/cua-toi/bang-chung", consumes = "multipart/form-data")
    public Map<String, String> bangChungCuaToi(@RequestParam String maHoaDon, @RequestParam("file") MultipartFile file,
                                               @RequestHeader(value = com.vn.test.bshoes.security.ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        service.traCuuHoaDonCuaTaiKhoan(maHoaDon, khach(token).idKhachHang());
        String[] kq = tep.luuAnhHoacVideo(file, "th");
        return Map.of("url", kq[0], "loai", kq[1]);
    }

    @PostMapping("/cua-toi/phieu")
    public PhieuTraHangDto taoPhieuCuaToi(@RequestBody TaoPhieuTraRequest req,
                                          @RequestHeader(value = com.vn.test.bshoes.security.ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        var s = khach(token);
        return service.taoPhieuCuaTaiKhoan(req, s.idKhachHang(), "KH " + s.ma());
    }

    @PostMapping("/cua-toi/phieu/{ma}/huy")
    public PhieuTraHangDto huyCuaToi(@PathVariable String ma,
                                     @RequestHeader(value = com.vn.test.bshoes.security.ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        var s = khach(token);
        return service.huyCuaTaiKhoan(ma, s.idKhachHang(), "KH " + s.ma());
    }

    /** Lý do trả hàng chọn sẵn (UC-AD-52); "Khác" gửi kèm mô tả dạng "Khác: …". */
    @GetMapping("/ly-do")
    public List<String> lyDo() {
        return com.vn.test.bshoes.service.TraHangRules.LY_DO_TRA;
    }

    /**
     * Tải ảnh (JPG / PNG / WebP &lt; 1MB) hoặc video ngắn (MP4 / WebM / MOV ≤ 15MB) làm bằng chứng.
     * Phải đúng mã hóa đơn + SĐT như lúc tra cứu — không để ai cũng đẩy tệp lên máy chủ.
     */
    @PostMapping(value = "/bang-chung", consumes = "multipart/form-data")
    public Map<String, String> bangChung(@RequestParam String maHoaDon, @RequestParam String sdt,
                                         @RequestParam("file") MultipartFile file) {
        service.traCuuHoaDon(maHoaDon, sdt);
        String[] kq = tep.luuAnhHoacVideo(file, "th");
        return Map.of("url", kq[0], "loai", kq[1]);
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
