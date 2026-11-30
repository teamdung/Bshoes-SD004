package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.DiemThuongDto;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.CauHinhDiemService;
import com.vn.test.bshoes.service.DiemThuongQlService;
import com.vn.test.bshoes.service.DiemThuongService;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * #221: màn quản lý Điểm thưởng (nhóm Khuyến Mãi) — /api/diem-thuong-ql/** theo quyền màn "phieu-giam-gia"
 * (ScreenPermissions). Cộng / trừ điểm thủ công và sửa cấu hình: chỉ Quản lý (MANAGER) + Admin.
 * /api/khach-hang/hang-diem: hạng + điểm cho cột ở màn Khách hàng (quyền màn khách hàng).
 */
@RestController
public class DiemThuongQlController {

    private final DiemThuongQlService ql;
    private final DiemThuongService diem;
    private final CauHinhDiemService cauHinh;

    public DiemThuongQlController(DiemThuongQlService ql, DiemThuongService diem, CauHinhDiemService cauHinh) {
        this.ql = ql;
        this.diem = diem;
        this.cauHinh = cauHinh;
    }

    public record DieuChinhRequest(Integer idKhachHang, Integer soDiem, String lyDo) {
    }

    /** Mã vai trò thật (ADMIN / MANAGER / STAFF) của nhân viên đăng nhập — session chỉ giữ tên hiển thị vai trò. */
    boolean laQuanLy(SessionRegistry.Session s) {
        return s != null && ql.laQuanLy(s.idNhanVien());
    }

    private String quanLy(SessionRegistry.Session s) {
        if (s == null) throw new IllegalStateException("Vui lòng đăng nhập.");
        if (!laQuanLy(s)) throw new IllegalStateException("Chỉ Quản lý / Admin mới điều chỉnh điểm / sửa cấu hình.");
        return s.ten();
    }

    /** Màn quản lý hỏi: người đang đăng nhập có được điều chỉnh / sửa cấu hình không. */
    @GetMapping("/api/diem-thuong-ql/quyen")
    public Map<String, Object> quyen(@RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return Map.of("quanLy", laQuanLy(s));
    }

    @GetMapping("/api/diem-thuong-ql/tong-quan")
    public DiemThuongQlService.TongQuan tongQuan() {
        return ql.tongQuan(Instant.now());
    }

    @GetMapping("/api/diem-thuong-ql/thanh-vien")
    public List<DiemThuongQlService.ThanhVien> thanhVien(@RequestParam(required = false) String hang,
                                                         @RequestParam(required = false) String q) {
        return ql.thanhVien(hang, q);
    }

    /** #222: ô tìm khách ở phần cộng / trừ điểm (tối đa 10 gợi ý). */
    @GetMapping("/api/diem-thuong-ql/tim-khach")
    public List<DiemThuongQlService.GoiYKhach> timKhach(@RequestParam(required = false) String q) {
        return ql.timKhach(q, 10);
    }

    @GetMapping("/api/diem-thuong-ql/khach/{idKhachHang}")
    public DiemThuongDto khach(@PathVariable int idKhachHang) {
        return diem.tongQuan(idKhachHang);
    }

    @GetMapping("/api/diem-thuong-ql/lich-su")
    public DiemThuongQlService.Trang<DiemThuongQlService.DongLichSu> lichSu(@RequestParam(required = false) Integer idKhachHang,
                                                                         @RequestParam(required = false) String loai,
                                                                         @RequestParam(required = false) String tuNgay,
                                                                         @RequestParam(required = false) String denNgay,
                                                                         @RequestParam(required = false) String q,
                                                                         @RequestParam(defaultValue = "1") int trang,
                                                                         @RequestParam(defaultValue = "20") int moiTrang) {
        return ql.lichSu(idKhachHang, loai, tuNgay, denNgay, q, trang, moiTrang);
    }

    @PostMapping("/api/diem-thuong-ql/dieu-chinh")
    public DiemThuongDto dieuChinh(@RequestBody DieuChinhRequest req,
                                   @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        String nguoi = quanLy(s);
        if (req == null || req.idKhachHang() == null) throw new IllegalArgumentException("Chọn khách hàng.");
        return diem.dieuChinh(req.idKhachHang(), req.soDiem(), req.lyDo(), nguoi);
    }

    @GetMapping("/api/diem-thuong-ql/cau-hinh")
    public CauHinhDiemService.CauHinhDiem layCauHinh() {
        return cauHinh.lay();
    }

    @PutMapping("/api/diem-thuong-ql/cau-hinh")
    public CauHinhDiemService.CauHinhDiem luuCauHinh(@RequestBody CauHinhDiemService.CauHinhDiem c,
                                                     @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return cauHinh.luu(c, quanLy(s));
    }

    /** Hạng + điểm của mọi khách (cột ở màn Khách hàng). */
    @GetMapping("/api/khach-hang/hang-diem")
    public List<Map<String, Object>> hangDiem() {
        return ql.thanhVien(null, null).stream()
                .map(t -> Map.<String, Object>of("id", t.id(), "maHang", t.maHang(), "tenHang", t.tenHang(), "diem", t.diem()))
                .toList();
    }
}
