package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.VongQuayService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * #230: Vòng quay may mắn.
 * <ul>
 *   <li>/api/khach/vong-quay/** — trang bán hàng (công khai): xem chương trình, nhập SĐT xem số lượt, quay; khách đăng nhập
 *       xem quà của mình + chọn cách nhận. Khách chưa đăng nhập: danh sách quà theo SĐT che mã nhận (mã chỉ hiện lúc trúng
 *       hoặc khi đăng nhập), chọn cách nhận phải kèm đúng mã nhận.</li>
 *   <li>/api/vong-quay-ql/** — quản lý (quyền màn Khuyến mãi): chương trình, quà, lượt quay, trao / gửi quà.</li>
 *   <li>/api/vong-quay-quay/** — tại quầy (quyền Bán tại quầy): quay cho khách, trao quà theo SĐT + mã.</li>
 * </ul>
 */
@RestController
public class VongQuayController {

    private static final String SESSION = "bshoes.session";
    private final VongQuayService vq;
    private final SessionRegistry sessions;
    private final JdbcTemplate jdbc;

    public VongQuayController(VongQuayService vq, SessionRegistry sessions, JdbcTemplate jdbc) {
        this.vq = vq;
        this.sessions = sessions;
        this.jdbc = jdbc;
    }

    public record SdtRequest(String soDienThoai) {
    }

    public record CachNhanRequest(Integer idLuot, String maNhan, String soDienThoai, Integer cach, String tenNguoiNhan,
                                  String sdtNguoiNhan, String diaChi) {
    }

    public record ChuongTrinhRequest(String ten, String moTa, LocalDate tuNgay, LocalDate denNgay, BigDecimal nguong, LocalDate hanQua,
                                     Boolean trangThai) {
    }

    public record QuaRequest(String ten, String loai, BigDecimal giaTri, BigDecimal giamToiDa, BigDecimal donToiThieu, Integer tiLe,
                             Integer soLuong, String mau, Integer thuTu, Boolean trangThai) {
    }

    public record TraoRequest(String maNhan, String soDienThoai) {
    }

    public record GuiRequest(Integer trangThai, String maVanDon) {
    }

    private SessionRegistry.KhachSession khach(String token) {
        return token == null ? null : sessions.getKhach(token);
    }

    private String sdtKhach(SessionRegistry.KhachSession s) {
        if (s == null) return null;
        List<String> ds = jdbc.queryForList("SELECT so_dien_thoai FROM khach_hang WHERE id_khach_hang = ?", String.class, s.idKhachHang());
        return ds.isEmpty() ? null : ds.get(0);
    }

    private static String ten(SessionRegistry.Session s) {
        return s == null ? null : s.ten();
    }

    /** Che mã nhận / mã voucher khi xem quà bằng SĐT mà chưa đăng nhập. */
    private static VongQuayService.Luot che(VongQuayService.Luot l) {
        String ma = l.maNhan() == null ? null : l.maNhan().substring(0, 4) + "****" + l.maNhan().substring(l.maNhan().length() - 2);
        String phieu = l.maPhieu() == null ? null : l.maPhieu().substring(0, 2) + "******";
        return new VongQuayService.Luot(l.id(), l.idKhachHang(), null, null, l.idQua(), l.tenQua(), l.loai(), ma, phieu, l.phieuDaDung(),
                l.kenh(), null, l.trangThaiNhan(), l.maHoaDonKem(), null, null, null, l.phiShip(), l.maVanDon(), null, l.ngayTrao(), l.ngayTao(), l.hanQua(),
                l.daThuHoi(), l.ghiChuThuHoi(), false);
    }

    // ================================================== khách (công khai)

    @GetMapping("/api/khach/vong-quay/chuong-trinh")
    public Map<String, Object> chuongTrinh(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        var ct = vq.chuongTrinh(VongQuayService.homNay());
        String sdt = sdtKhach(khach(token));
        return Map.of("chuongTrinh", ct, "o", vq.cacO(ct.id()), "sdtCuaToi", sdt == null ? "" : sdt);
    }

    @GetMapping("/api/khach/vong-quay/trang-thai")
    public VongQuayService.TrangThai trangThaiKhach(@RequestParam(required = false) String sdt,
                                                    @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        String s = sdt == null || sdt.isBlank() ? sdtKhach(khach(token)) : sdt;
        if (s == null) throw new IllegalArgumentException("Nhập số điện thoại đã dùng khi mua hàng.");
        return vq.trangThai(s, VongQuayService.homNay());
    }

    @PostMapping("/api/khach/vong-quay/quay")
    public VongQuayService.KetQua quayKhach(@RequestBody SdtRequest r) {
        return vq.quay(r.soDienThoai(), "WEB", null, VongQuayService.homNay());
    }

    /** Quà đã trúng: đăng nhập → đầy đủ; chưa đăng nhập (theo SĐT) → che mã. */
    @GetMapping("/api/khach/vong-quay/qua")
    public List<VongQuayService.Luot> quaKhach(@RequestParam(required = false) String sdt,
                                               @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        var s = khach(token);
        if (s != null && (sdt == null || sdt.isBlank() || VongQuayService.chuanHoaSdt(sdt).equals(sdtKhach(s)))) {
            return vq.quaCuaKhach(s.idKhachHang());
        }
        if (sdt == null || sdt.isBlank()) throw new IllegalArgumentException("Nhập số điện thoại.");
        return vq.quaCuaSdt(sdt).stream().map(VongQuayController::che).toList();
    }

    /** Chọn cách nhận quà hiện vật: đăng nhập (đúng chủ quà) hoặc SĐT + đúng mã nhận quà. */
    @PostMapping("/api/khach/vong-quay/cach-nhan")
    public VongQuayService.Luot cachNhan(@RequestBody CachNhanRequest r,
                                         @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        if (r.cach() == null) throw new IllegalArgumentException("Chọn cách nhận quà.");
        var s = khach(token);
        Integer idKhach;
        int idLuot;
        if (s != null && r.idLuot() != null) {
            idKhach = s.idKhachHang();
            idLuot = r.idLuot();
        } else {
            String ma = r.maNhan() == null ? "" : r.maNhan().trim().toUpperCase();
            String sdt = VongQuayService.chuanHoaSdt(r.soDienThoai());
            List<Map<String, Object>> ds = jdbc.queryForList("SELECT id_luot, id_khach_hang FROM luot_quay WHERE ma_nhan = ? AND so_dien_thoai = ?", ma, sdt);
            if (ds.isEmpty()) throw new IllegalArgumentException("Mã nhận quà hoặc số điện thoại không đúng.");
            idLuot = ((Number) ds.get(0).get("id_luot")).intValue();
            idKhach = ((Number) ds.get(0).get("id_khach_hang")).intValue();
        }
        return vq.chonCachNhan(idKhach, idLuot, r.cach(), r.tenNguoiNhan(), r.sdtNguoiNhan(), r.diaChi(), VongQuayService.homNay());
    }

    // ================================================== quản lý (Khuyến mãi)

    @GetMapping("/api/vong-quay-ql/chuong-trinh")
    public Map<String, Object> ql() {
        var ct = vq.chuongTrinh(VongQuayService.homNay());
        return Map.of("chuongTrinh", ct, "qua", vq.danhSachQua(ct.id()), "tongKet", vq.tongKet());
    }

    @PutMapping("/api/vong-quay-ql/chuong-trinh")
    public VongQuayService.ChuongTrinh luuCt(@RequestBody ChuongTrinhRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return vq.luuChuongTrinh(r.ten(), r.moTa(), r.tuNgay(), r.denNgay(), r.nguong(), r.hanQua(), r.trangThai(), ten(s));
    }

    @PostMapping("/api/vong-quay-ql/qua")
    public VongQuayService.Qua themQua(@RequestBody QuaRequest r) {
        return vq.luuQua(null, r.ten(), r.loai(), r.giaTri(), r.giamToiDa(), r.donToiThieu(), r.tiLe(), r.soLuong(), r.mau(), r.thuTu(), r.trangThai());
    }

    @PutMapping("/api/vong-quay-ql/qua/{id}")
    public VongQuayService.Qua suaQua(@PathVariable int id, @RequestBody QuaRequest r) {
        return vq.luuQua(id, r.ten(), r.loai(), r.giaTri(), r.giamToiDa(), r.donToiThieu(), r.tiLe(), r.soLuong(), r.mau(), r.thuTu(), r.trangThai());
    }

    /** #233: xác suất cả bảng (phần vạn), tổng các ô đang bật phải đúng 100%. */
    public record TiLeRequest(Map<Integer, Integer> tiLe) {
    }

    @PutMapping("/api/vong-quay-ql/ti-le")
    public List<VongQuayService.Qua> luuTiLe(@RequestBody TiLeRequest r) {
        return vq.luuTiLe(r.tiLe());
    }

    @GetMapping("/api/vong-quay-ql/luot")
    public List<VongQuayService.Luot> luot(@RequestParam(required = false) String q, @RequestParam(required = false) String loai,
                                           @RequestParam(required = false) Integer trangThaiNhan) {
        return vq.danhSachLuot(q, loai, trangThaiNhan);
    }

    @PostMapping("/api/vong-quay-ql/luot/{id}/gui")
    public VongQuayService.Luot gui(@PathVariable int id, @RequestBody GuiRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        if (r.trangThai() == null) throw new IllegalArgumentException("Thiếu trạng thái.");
        return vq.capNhatGui(id, r.trangThai(), r.maVanDon(), ten(s));
    }

    @PostMapping("/api/vong-quay-ql/trao")
    public VongQuayService.Luot traoQl(@RequestBody TraoRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return vq.traoQua(r.maNhan(), r.soDienThoai(), ten(s), VongQuayService.homNay());
    }

    // ================================================== tại quầy (Bán tại quầy)

    @GetMapping("/api/vong-quay-quay/trang-thai")
    public VongQuayService.TrangThai trangThaiQuay(@RequestParam String sdt) {
        return vq.trangThai(sdt, VongQuayService.homNay());
    }

    @PostMapping("/api/vong-quay-quay/quay")
    public VongQuayService.KetQua quayTaiQuay(@RequestBody SdtRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return vq.quay(r.soDienThoai(), "QUAY", ten(s), VongQuayService.homNay());
    }

    @GetMapping("/api/vong-quay-quay/qua")
    public List<VongQuayService.Luot> quaTaiQuay(@RequestParam String sdt) {
        return vq.quaCuaSdt(sdt);
    }

    @PostMapping("/api/vong-quay-quay/trao")
    public VongQuayService.Luot traoTaiQuay(@RequestBody TraoRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return vq.traoQua(r.maNhan(), r.soDienThoai(), ten(s), VongQuayService.homNay());
    }
}
