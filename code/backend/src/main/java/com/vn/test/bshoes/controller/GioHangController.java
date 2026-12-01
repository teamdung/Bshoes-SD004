package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.HoaDonService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Giỏ hàng phía khách. Giỏ nằm ở trình duyệt (localStorage) nên ở đây chỉ có
 * 3 việc chạm DB: đặt hàng, xem đơn của mình, xác nhận đã nhận.
 */
@RestController
@RequestMapping("/api/gio-hang")
public class GioHangController {

    private final HoaDonService hoaDonService;
    private final com.vn.test.bshoes.service.GiaBanService giaBanService;
    private final SessionRegistry sessions;
    private final com.vn.test.bshoes.service.GioHangKiemTraService gioHangKiemTra;
    private final com.vn.test.bshoes.service.GioHangKhachService gioHangKhach;
    /** UC-MH-04 (setter: test dựng controller bằng constructor không phải đổi). */
    private com.vn.test.bshoes.service.BoomHangService boomHangService;

    /** #230: quà vòng quay khách chọn "gửi kèm đơn tiếp theo" được gắn vào đơn online mới. */
    private com.vn.test.bshoes.service.VongQuayService vongQuay;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setVongQuay(com.vn.test.bshoes.service.VongQuayService vongQuay) {
        this.vongQuay = vongQuay;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setBoomHangService(com.vn.test.bshoes.service.BoomHangService boomHangService) {
        this.boomHangService = boomHangService;
    }

    public GioHangController(HoaDonService hoaDonService, com.vn.test.bshoes.service.GiaBanService giaBanService,
                             SessionRegistry sessions,
                             com.vn.test.bshoes.service.GioHangKiemTraService gioHangKiemTra,
                             com.vn.test.bshoes.service.GioHangKhachService gioHangKhach) {
        this.gioHangKiemTra = gioHangKiemTra;
        this.gioHangKhach = gioHangKhach;
        this.hoaDonService = hoaDonService;
        this.giaBanService = giaBanService;
        this.sessions = sessions;
    }

    /** Khách đặt hàng → hoá đơn Online "Chờ xác nhận" (COD), nhân viên xử lý ở màn Giao Hàng. */
    // Khách đã đăng nhập (token khách) thì đơn gắn với id khách của PHIÊN; không tin idKhachHang
    // trong body, nếu không ai cũng gắn được đơn vào hồ sơ người khác (UC-MH-01).
    @PostMapping("/checkout")
    public HoaDonDto checkout(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                              @RequestBody CheckoutRequest req) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        req.setIdKhachHang(s == null ? null : s.idKhachHang());
        HoaDonDto don = hoaDonService.datHangOnline(req);
        if (vongQuay != null && s != null && don != null && don.getId() != null) {
            try { vongQuay.ganDonTiepTheo(s.idKhachHang(), don.getId()); }
            catch (RuntimeException e) { org.slf4j.LoggerFactory.getLogger(getClass()).warn("Gắn quà vòng quay vào đơn {} lỗi: {}", don.getId(), e.toString()); }
        }
        return don;
    }

    /** Đơn của khách đang đăng nhập (tab Đơn hàng ở /tai-khoan, UC-MH-02); id khách lấy từ phiên. */
    @GetMapping("/don-cua-toi")
    public ResponseEntity<?> donCuaToi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để xem đơn hàng"));
        }
        return ResponseEntity.ok(hoaDonService.donCuaKhach(s.idKhachHang()));
    }

    /** Tra cứu đơn của khách: SĐT + mã đơn (có thể nhiều mã: ?ma=HD7&ma=HD9). */
    @GetMapping("/don-hang")
    public List<HoaDonDto> donHang(@RequestParam(required = false) String soDienThoai,
                                   @RequestParam(name = "ma", required = false) List<String> ma) {
        // Thiếu mã đơn thì trả rỗng (service tự chặn), không để Spring ném lỗi 500.
        return hoaDonService.traCuu(soDienThoai, ma);
    }

    /**
     * Kiểm tra lại giỏ trước khi đặt (UC-AD-43): tồn, giá hiện tại (kể cả giá khuyến mãi), mua được
     * hay không của từng dòng. Công khai như cả /api/gio-hang.
     */
    @PostMapping("/kiem-tra")
    public List<com.vn.test.bshoes.service.GioHangKiemTraService.KetQua> kiemTra(
            @RequestBody(required = false) List<com.vn.test.bshoes.service.GioHangKiemTraService.Dong> dong) {
        return gioHangKiemTra.kiemTra(dong);
    }

    // --- giỏ hàng lưu trên server cho khách đã đăng nhập (UC-AD-57); khách lấy từ token ---

    private ResponseEntity<?> canDangNhap() {
        return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để lưu giỏ hàng"));
    }

    @GetMapping("/cua-toi")
    public ResponseEntity<?> gioCuaToi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        return s == null ? canDangNhap() : ResponseEntity.ok(gioHangKhach.lay(s.idKhachHang()));
    }

    /** Thay toàn bộ giỏ (mỗi lần khách thêm / sửa / xóa trên trình duyệt). */
    @PutMapping("/cua-toi")
    public ResponseEntity<?> luuGio(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                    @RequestBody(required = false) List<com.vn.test.bshoes.service.GioHangKhachService.Dong> dong) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        return s == null ? canDangNhap() : ResponseEntity.ok(gioHangKhach.thay(s.idKhachHang(), dong));
    }

    /** Vừa đăng nhập: gộp giỏ trên máy vào giỏ server, không vượt tồn. */
    @PostMapping("/cua-toi/gop")
    public ResponseEntity<?> gopGio(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                    @RequestBody(required = false) List<com.vn.test.bshoes.service.GioHangKhachService.Dong> dong) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        return s == null ? canDangNhap() : ResponseEntity.ok(gioHangKhach.gop(s.idKhachHang(), dong));
    }

    /** Lý do hủy đơn chọn sẵn (UC-AD-41). */
    @GetMapping("/ly-do-huy")
    public List<String> lyDoHuy() { return com.vn.test.bshoes.service.HuyDonRules.LY_DO; }

    public record HuyDonRequest(String lyDo, String chiTiet) {
    }

    /**
     * Khách tự hủy đơn còn Chờ xác nhận (UC-AD-41). Đã đăng nhập: chủ đơn theo id khách trong phiên;
     * chưa đăng nhập (tra cứu bằng SĐT + mã đơn): phải đúng SĐT đặt hàng.
     */
    @PutMapping("/huy-don/{idHoaDon}")
    public HoaDonDto huyDon(@PathVariable int idHoaDon, @RequestParam(required = false) String soDienThoai,
                            @RequestBody(required = false) HuyDonRequest req,
                            @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        return hoaDonService.khachHuyDon(idHoaDon, s == null ? null : s.idKhachHang(), soDienThoai,
                req == null ? null : req.lyDo(), req == null ? null : req.chiTiet());
    }

    /** #196: đơn thiếu hàng (Chờ khách chọn) — khách chọn đợi hàng về. Chủ đơn: token khách hoặc SĐT đặt hàng. */
    @PutMapping("/doi-hang/{idHoaDon}")
    public HoaDonDto doiHang(@PathVariable int idHoaDon, @RequestParam(required = false) String soDienThoai,
                             @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        return hoaDonService.khachDoiHang(idHoaDon, s == null ? null : s.idKhachHang(), soDienThoai);
    }

    /** Khách xác nhận đã nhận hàng (Đang giao → Hoàn thành); phải đúng SĐT chủ đơn. */
    /** UC-AD-97: khách cập nhật SĐT / địa chỉ cụ thể / ngày hẹn cho đơn đang giao lại. Chủ đơn: token khách hoặc SĐT. */
    public record CapNhatGiaoLaiRequest(String soDienThoaiMoi, String diaChiCuThe, java.time.LocalDate ngayHenGiaoLai) {
    }

    @PutMapping("/giao-lai/{idHoaDon}")
    public HoaDonDto capNhatGiaoLai(@PathVariable int idHoaDon, @RequestParam(required = false) String soDienThoai,
                                    @RequestBody CapNhatGiaoLaiRequest req,
                                    @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        return hoaDonService.khachCapNhatGiaoLai(idHoaDon, s == null ? null : s.idKhachHang(), soDienThoai,
                req.soDienThoaiMoi(), req.diaChiCuThe(), req.ngayHenGiaoLai());
    }

    /**
     * UC-MH-04 + #198: còn được chọn COD không, nếu không thì lý do (BOOM / DANG_NHAP / XAC_THUC / DON_MO) và câu báo.
     */
    @GetMapping("/cod-duoc")
    public java.util.Map<String, Object> codDuoc(@RequestParam(required = false) String soDienThoai,
                                                 @RequestParam(required = false) String diaChi,
                                                 @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (boomHangService == null) return java.util.Map.of("codDuoc", true);
        var kq = boomHangService.kiemTraDuocCod(s == null ? null : s.idKhachHang(), soDienThoai, diaChi);
        if (kq.duoc()) return java.util.Map.of("codDuoc", true);
        return java.util.Map.of("codDuoc", false, "lyDo", kq.lyDo(), "message", kq.message());
    }

    @PutMapping("/nhan-hang/{idHoaDon}")
    public HoaDonDto nhanHang(@PathVariable int idHoaDon, @RequestParam(required = false) String soDienThoai) {
        return hoaDonService.khachNhanHang(idHoaDon, soDienThoai);
    }

    /** Kiểm tra mã giảm giá trước khi đặt (công khai như cả /api/gio-hang). */
    @GetMapping("/phieu-giam-gia")
    public com.vn.test.bshoes.dto.PhieuGiamGiaDto kiemTraPhieu(@RequestParam(required = false) String ma,
                                                              @RequestParam(required = false) java.math.BigDecimal tongTien,
                                                              @RequestParam(required = false) Integer idKhachHang,
                                                              @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return hoaDonService.kiemTraPhieu(ma, tongTien, khachDung(token, idKhachHang));
    }

    /**
     * #186: khách dùng phiếu = khách đang đăng nhập (token khách); ở quầy, nhân viên (token nhân viên) truyền
     * idKhachHang của khách đã chọn. Người ngoài truyền idKhachHang không có tác dụng (không lộ phiếu cá nhân).
     */
    private Integer khachDung(String token, Integer idKhachHang) {
        SessionRegistry.KhachSession k = sessions.getKhach(token);
        if (k != null) return k.idKhachHang();
        return idKhachHang != null && sessions.get(token) != null ? idKhachHang : null;
    }

    /** Danh sách mã giảm giá còn / hết hiệu lực để khách chọn ở giỏ hàng (UC-AD-29). */
    @GetMapping("/phieu-giam-gia/danh-sach")
    public List<com.vn.test.bshoes.dto.PhieuGiamGiaDto> phieuChoKhach(@RequestParam(required = false) Integer idKhachHang,
                                                                      @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return hoaDonService.phieuChoKhach(khachDung(token, idKhachHang));   // #186: + phiếu cá nhân của khách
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
