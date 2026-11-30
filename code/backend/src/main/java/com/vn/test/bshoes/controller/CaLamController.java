package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.CaLamService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * #226: quản lý ca bán hàng — /api/ca-lam/** theo quyền màn "lich-lam-viec" (Quản lý + Admin, ScreenPermissions):
 * ca mẫu, xếp lịch nhân viên, báo cáo phiên ca (doanh thu ca làm) + xác nhận ca lệch tiền.
 */
@RestController
@RequestMapping("/api/ca-lam")
public class CaLamController {

    private static final String SESSION = "bshoes.session";
    private final CaLamService ca;

    public CaLamController(CaLamService ca) {
        this.ca = ca;
    }

    public record CaRequest(String tenCa, String gioBatDau, String gioKetThuc, String moTa, Boolean trangThai) {
    }

    public record LichRequest(Integer idNhanVien, Integer idCa, List<LocalDate> ngays, String ghiChu) {
    }

    public record SuaLichRequest(Integer idCa, LocalDate ngayLam, String ghiChu) {
    }

    public record XacNhanRequest(String ghiChu) {
    }

    private static String ten(SessionRegistry.Session s) {
        return s == null ? null : s.ten();
    }

    // ---- ca mẫu
    @GetMapping("/ca")
    public List<CaLamService.Ca> danhSachCa(@RequestParam(required = false) String q, @RequestParam(required = false) Boolean trangThai) {
        return ca.danhSachCa(q, trangThai);
    }

    @PostMapping("/ca")
    public CaLamService.Ca themCa(@RequestBody CaRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.luuCa(null, r.tenCa(), r.gioBatDau(), r.gioKetThuc(), r.moTa(), r.trangThai(), ten(s));
    }

    @PutMapping("/ca/{id}")
    public CaLamService.Ca suaCa(@PathVariable int id, @RequestBody CaRequest r,
                                 @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.luuCa(id, r.tenCa(), r.gioBatDau(), r.gioKetThuc(), r.moTa(), r.trangThai(), ten(s));
    }

    @PatchMapping("/ca/{id}/trang-thai")
    public void doiTrangThaiCa(@PathVariable int id, @RequestParam boolean hoatDong,
                               @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        ca.doiTrangThaiCa(id, hoatDong, ten(s));
    }

    // ---- lịch nhân viên
    @GetMapping("/nhan-vien")
    public List<Map<String, Object>> nhanVien() {
        return ca.nhanVienDangLam();
    }

    @GetMapping("/lich")
    public List<CaLamService.Lich> lich(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
                                        @RequestParam(required = false) Integer idNhanVien, @RequestParam(required = false) Integer idCa,
                                        @RequestParam(required = false) String q) {
        return ca.danhSachLich(tuNgay, denNgay, idNhanVien, idCa, q, CaLamService.bayGioVN());
    }

    @PostMapping("/lich")
    public Map<String, Object> themLich(@RequestBody LichRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return Map.of("soNgay", ca.themLich(r.idNhanVien(), r.idCa(), r.ngays(), r.ghiChu(), ten(s), CaLamService.bayGioVN()));
    }

    @PutMapping("/lich/{id}")
    public CaLamService.Lich suaLich(@PathVariable int id, @RequestBody SuaLichRequest r,
                                     @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.suaLich(id, r.idCa(), r.ngayLam(), r.ghiChu(), ten(s), CaLamService.bayGioVN());
    }

    @DeleteMapping("/lich/{id}")
    public void huyLich(@PathVariable int id, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        ca.huyLich(id, ten(s), CaLamService.bayGioVN());
    }

    // ---- doanh thu ca làm (mọi phiên)
    @GetMapping("/phien")
    public Map<String, Object> phien(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
                                     @RequestParam(required = false) Integer idNhanVien, @RequestParam(required = false) Integer trangThai,
                                     @RequestParam(required = false) String q) {
        var ds = ca.danhSachPhien(tuNgay, denNgay, idNhanVien, trangThai, q, CaLamService.bayGioVN());
        return Map.of("ds", ds, "tong", ca.tong(ds));
    }

    @PostMapping("/phien/{id}/xac-nhan")
    public CaLamService.Phien xacNhan(@PathVariable int id, @RequestBody(required = false) XacNhanRequest r,
                                      @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.xacNhanLech(id, r == null ? null : r.ghiChu(), ten(s), CaLamService.bayGioVN());
    }

}
