package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.CaLamService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Ca làm việc — /api/ca-lam/** theo quyền màn "lich-lam-viec" (Quản lý + Admin, ScreenPermissions):
 * ca mẫu, xếp lịch nhân viên (#226), bảng chấm công + sửa chấm công (#253). Ca bán hàng ở /api/ca-ban-hang.
 */
@RestController
@RequestMapping("/api/ca-lam")
public class CaLamController {

    private static final String SESSION = "bshoes.session";
    private final CaLamService ca;

    public CaLamController(CaLamService ca) {
        this.ca = ca;
    }

    /** #272: gioBatDau2 / gioKetThuc2 = khoảng 2 của ca gãy (bỏ trống = ca 1 khoảng). */
    public record CaRequest(String tenCa, String gioBatDau, String gioKetThuc, String gioBatDau2, String gioKetThuc2, String moTa, Boolean trangThai) {
    }

    public record LichRequest(Integer idNhanVien, Integer idCa, List<LocalDate> ngays, String ghiChu) {
    }

    public record SuaLichRequest(Integer idCa, LocalDate ngayLam, String ghiChu) {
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
        return ca.luuCa(null, r.tenCa(), r.gioBatDau(), r.gioKetThuc(), r.gioBatDau2(), r.gioKetThuc2(), r.moTa(), r.trangThai(), ten(s));
    }

    @PutMapping("/ca/{id}")
    public CaLamService.Ca suaCa(@PathVariable int id, @RequestBody CaRequest r,
                                 @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.luuCa(id, r.tenCa(), r.gioBatDau(), r.gioKetThuc(), r.gioBatDau2(), r.gioKetThuc2(), r.moTa(), r.trangThai(), ten(s));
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

    // ---- #253: chấm công
    /** #272: khoang = 1 / 2 (ca gãy), bỏ trống = 1. */
    public record SuaChamCongRequest(String gioVao, String gioRa, String lyDo, Integer khoang) {
    }

    @GetMapping("/cham-cong")
    public CaLamService.BangCong chamCong(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
                                          @RequestParam(required = false) Integer idNhanVien, @RequestParam(required = false) String q) {
        return ca.bangChamCong(tuNgay, denNgay, idNhanVien, q, CaLamService.bayGioVN());
    }

    @PutMapping("/cham-cong/{idLich}")
    public CaLamService.Lich suaChamCong(@PathVariable int idLich, @RequestBody SuaChamCongRequest r,
                                         @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.suaChamCong(idLich, r.khoang(), r.gioVao(), r.gioRa(), r.lyDo(), ten(s), CaLamService.bayGioVN());
    }
}
