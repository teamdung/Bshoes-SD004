package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import com.vn.test.bshoes.dto.PosSanPhamDto;
import com.vn.test.bshoes.dto.ThanhToanRequest;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.HoaDonService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/hoa-don")
public class HoaDonController {

    private final HoaDonService service;
    private final com.vn.test.bshoes.service.VanChuyenService vanChuyen;

    public HoaDonController(HoaDonService service, com.vn.test.bshoes.service.VanChuyenService vanChuyen,
                            com.vn.test.bshoes.service.DonTuHoanThanhJob tuHoanThanh) {
        this.service = service;
        this.vanChuyen = vanChuyen;
        this.tuHoanThanh = tuHoanThanh;
    }

    /** #226: nhân viên bán hàng phải đang mở ca; hóa đơn thanh toán trong ca gắn vào phiên ca. */
    private com.vn.test.bshoes.service.CaLamService caLam;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCaLam(com.vn.test.bshoes.service.CaLamService caLam) {
        this.caLam = caLam;
    }

    private final com.vn.test.bshoes.service.DonTuHoanThanhJob tuHoanThanh;

    /** #161 UC-AD-95: đơn COD đang giao quá hạn tự hoàn thành mà còn tiền chưa thu — cần đối soát. */
    @GetMapping("/can-doi-soat")
    public List<HoaDonDto> canDoiSoat() {
        return service.canDoiSoat(tuHoanThanh.mocDuNgay());
    }

    @GetMapping
    public List<HoaDonDto> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public HoaDonDto findById(@PathVariable int id) { return service.findById(id); }

    /** Hóa đơn chờ tại quầy của thu ngân đang đăng nhập (UC-AD-89). */
    @GetMapping("/cart")
    public List<HoaDonDto> findCart(@RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.findCart(staff(null, s));
    }

    @GetMapping("/pos-products")
    public List<PosSanPhamDto> posProducts() { return service.posProducts(); }

    /** UC-AD-91: báo giá các hãng vận chuyển (mô phỏng) cho đơn giao tạo tại quầy. */
    @GetMapping("/van-chuyen/bao-gia")
    public List<com.vn.test.bshoes.service.VanChuyenService.BaoGia> baoGiaVanChuyen(
            @RequestParam Integer maTinh, @RequestParam Integer maPhuong,
            @RequestParam(required = false) BigDecimal giaTri, @RequestParam(defaultValue = "1") int soDoi) {
        return vanChuyen.baoGia(maTinh, maPhuong, giaTri, soDoi);
    }

    @GetMapping("/vouchers-active")
    public List<PhieuGiamGiaDto> vouchersActive() { return service.vouchersActive(); }

    @GetMapping("/{idPhieu}/giam-gia")
    public BigDecimal tinhGiamGia(@PathVariable int idPhieu, @RequestParam BigDecimal tongTien) {
        return service.tinhGiamGia(idPhieu, tongTien);
    }

    @PostMapping
    public HoaDonDto create(@RequestBody HoaDonDto dto) { return service.create(dto); }

    /** Open a new empty pending invoice for the logged-in cashier (tối đa 5 / thu ngân — UC-AD-89). */
    @PostMapping("/create-empty")
    public HoaDonDto createEmpty(@RequestParam(required = false) Integer idNhanVien,
                                 @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        Integer nv = staff(idNhanVien, s);
        if (caLam != null) caLam.yeuCauDangTrongCa(nv, com.vn.test.bshoes.service.CaLamService.bayGioVN());
        return service.createEmpty(nv);
    }

    /** Add a variant to the invoice's cart — decrements stock and refreshes totals. */
    @PostMapping("/{id}/items")
    public HoaDonDto addItem(@PathVariable int id, @RequestBody AddItemRequest req) {
        return service.addItem(id, req);
    }

    /** Set a cart line's quantity (0 removes it); adjusts stock by the delta. */
    @PutMapping("/items/{idChiTiet}")
    public HoaDonDto updateItem(@PathVariable int idChiTiet, @RequestParam int soLuong) {
        return service.updateItemQuantity(idChiTiet, soLuong);
    }

    /** Remove a cart line and return its units to stock. */
    @DeleteMapping("/items/{idChiTiet}")
    public HoaDonDto removeItem(@PathVariable int idChiTiet) {
        return service.removeItem(idChiTiet);
    }

    /** Finalize payment for a pending invoice. */
    @PostMapping("/{id}/thanh-toan")
    public HoaDonDto thanhToan(@PathVariable int id, @RequestBody ThanhToanRequest req,
                               @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        Integer nv = staff(req.getIdNhanVien(), s);
        if (caLam != null) caLam.yeuCauDangTrongCa(nv, com.vn.test.bshoes.service.CaLamService.bayGioVN());
        HoaDonDto kq = service.thanhToan(id, req);
        if (caLam != null) caLam.ganHoaDon(id, nv, com.vn.test.bshoes.service.CaLamService.bayGioVN());
        return kq;
    }

    /** #157: hiện QR chuyển khoản tại quầy — tạo dòng chuyển khoản chờ đúng số tiền, trả link QR mô phỏng. */
    @PostMapping("/{id}/qr-chuyen-khoan")
    public java.util.Map<String, Object> taoQrChuyenKhoan(@PathVariable int id, @RequestParam BigDecimal soTien) {
        return service.taoChoChuyenKhoan(id, soTien);
    }

    /** #157: thu ngân hủy QR — bỏ dòng chuyển khoản chờ. */
    @DeleteMapping("/{id}/qr-chuyen-khoan")
    public void huyQrChuyenKhoan(@PathVariable int id) {
        service.huyChoChuyenKhoan(id);
    }

    /** Hủy hóa đơn Chờ xác nhận / Đã xác nhận (hoàn kho). */
    @PostMapping("/{id}/huy")
    public HoaDonDto huy(@PathVariable int id, @RequestParam(required = false) Integer idNhanVien,
                         @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.huy(id, staff(idNhanVien, s));
    }

    /** Xác nhận đơn online: Chờ xác nhận → Đã xác nhận. */
    @PostMapping("/{id}/xac-nhan")
    public HoaDonDto xacNhan(@PathVariable int id, @RequestParam(required = false) String ghiChu,
                             @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.xacNhan(id, staff(null, s), ghiChu);
    }

    /** #188: Đã xác nhận → Đang xử lý. */
    @PostMapping("/{id}/xu-ly")
    public HoaDonDto xuLy(@PathVariable int id, @RequestParam(required = false) String ghiChu,
                          @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.xuLy(id, staff(null, s), ghiChu);
    }

    /** Bắt đầu giao: Đang xử lý → Đang giao. */
    @PostMapping("/{id}/dang-giao")
    public HoaDonDto dangGiao(@PathVariable int id, @RequestParam(required = false) String ghiChu,
                              @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.dangGiao(id, staff(null, s), ghiChu);
    }

    /** Giao xong: Đang giao → Đã giao (thu COD). */
    @PostMapping("/{id}/da-giao")
    public HoaDonDto daGiao(@PathVariable int id, @RequestParam(required = false) String ghiChu,
                            @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.daGiao(id, staff(null, s), ghiChu);
    }

    /** #188: Đã giao → Hoàn thành. */
    @PostMapping("/{id}/hoan-thanh")
    public HoaDonDto hoanThanh(@PathVariable int id, @RequestParam(required = false) String ghiChu,
                               @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.hoanThanh(id, staff(null, s), ghiChu);
    }

    /** #188: lịch sử đổi trạng thái (trang chi tiết hóa đơn). */
    @GetMapping("/{id}/lich-su")
    public List<com.vn.test.bshoes.dto.LichSuTrangThaiDto> lichSu(@PathVariable int id) {
        return service.lichSu(id);
    }

    /** UC-AD-96: ghi một lần giao thất bại (lý do, ghi chú, ngày hẹn giao lại yyyy-MM-dd). */
    public record GiaoThatBaiRequest(String lyDo, String ghiChu, java.time.LocalDate ngayHenGiaoLai) {
    }

    /** UC-AD-98: đã nhận lại hàng của đơn Đang hoàn hàng (cộng tồn, trả voucher / suất / điểm). */
    @PostMapping("/{id}/nhan-lai-hang")
    public HoaDonDto nhanLaiHang(@PathVariable int id,
                                 @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.nhanLaiHang(id, staff(null, s));
    }

    /** UC-AD-99: đã hoàn tiền cho khách (đơn trả trước đã hoàn hàng). */
    @PostMapping("/{id}/xac-nhan-hoan-tien")
    public HoaDonDto xacNhanHoanTien(@PathVariable int id,
                                     @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.xacNhanHoanTien(id, staff(null, s));
    }

    /** UC-AD-99: khách đến cửa hàng lấy hàng (đơn quầy Chờ khách lấy). */
    @PostMapping("/{id}/khach-lay-hang")
    public HoaDonDto khachLayHang(@PathVariable int id,
                                  @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.khachLayHang(id, staff(null, s));
    }

    @PostMapping("/{id}/giao-that-bai")
    public HoaDonDto giaoThatBai(@PathVariable int id, @RequestBody GiaoThatBaiRequest req,
                                 @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.giaoThatBai(id, req.lyDo(), req.ghiChu(), req.ngayHenGiaoLai(), staff(null, s));
    }

    /** Trả cả hóa đơn Hoàn thành (hoàn kho, chuyển Đã hủy). */
    @PostMapping("/{id}/tra-hang")
    public HoaDonDto traHang(@PathVariable int id, @RequestParam(required = false) Integer idNhanVien,
                             @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.traHang(id, staff(idNhanVien, s));
    }

    /** Xác nhận đã nhận chuyển khoản cho một dòng thanh toán đang chờ (UC-MH-03). */
    @PostMapping("/thanh-toan/{idThanhToan}/xac-nhan")
    public HoaDonDto xacNhanThanhToan(@PathVariable int idThanhToan, @RequestParam(required = false) String maGiaoDich,
                                      @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.xacNhanThanhToan(idThanhToan, maGiaoDich, staff(null, s));
    }

    /** Không nhận được chuyển khoản: dòng chờ → thất bại, đơn thu COD. */
    @PostMapping("/thanh-toan/{idThanhToan}/that-bai")
    public HoaDonDto thanhToanThatBai(@PathVariable int idThanhToan,
                                      @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.thanhToanThatBai(idThanhToan, staff(null, s));
    }

    /** Request attribute ApiAuthFilter đặt sau khi xác thực token. */
    private static final String SESSION = "bshoes.session";

    /** Nhân viên thao tác: ưu tiên người đang đăng nhập, không có thì dùng tham số cũ. */
    private static Integer staff(Integer idNhanVien, SessionRegistry.Session s) {
        return s != null && s.idNhanVien() != null ? s.idNhanVien() : idNhanVien;
    }
}
