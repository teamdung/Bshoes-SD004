package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.CaBanHangService;
import com.vn.test.bshoes.service.CaLamService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * #253: ca bán hàng toàn cửa hàng — /api/ca-ban-hang/** theo quyền màn "ca-ban-hang" (Quản lý + Admin):
 * mở / chốt ca, phiếu thu chi, loại thu chi, lịch sử ca. Nhân viên xem ca đang mở ở /api/ca-cua-toi/ca-ban-hang.
 */
@RestController
@RequestMapping("/api/ca-ban-hang")
public class CaBanHangController {

    private static final String SESSION = "bshoes.session";
    private final CaBanHangService service;

    public CaBanHangController(CaBanHangService service) {
        this.service = service;
    }

    public record MoCaRequest(BigDecimal tienDauCa, String ghiChu) {
    }

    public record ChotCaRequest(BigDecimal tienMatThucTe, String lyDo) {
    }

    public record PhieuRequest(Integer idLoai, BigDecimal soTien, String hinhThuc, String ghiChu) {
    }

    public record HuyRequest(String lyDo) {
    }

    public record LoaiRequest(String ten, String loai, Boolean trangThai) {
    }

    private static Integer nv(SessionRegistry.Session s) {
        if (s == null || s.idNhanVien() == null) throw new IllegalStateException("Vui lòng đăng nhập.");
        return s.idNhanVien();
    }

    /** Ca đang mở (null nếu chưa mở) + phiếu thu chi của ca. */
    @GetMapping("/dang-mo")
    public Map<String, Object> dangMo() {
        CaBanHangService.Ca c = service.caDangMo();
        Map<String, Object> m = new HashMap<>();
        m.put("ca", c);
        m.put("phieu", c == null ? List.of() : service.phieuCuaCa(c.id()));
        return m;
    }

    @PostMapping("/mo-ca")
    public CaBanHangService.Ca moCa(@RequestBody MoCaRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.moCa(nv(s), r.tienDauCa(), r.ghiChu(), CaLamService.bayGioVN());
    }

    @PostMapping("/chot-ca")
    public CaBanHangService.Ca chotCa(@RequestBody ChotCaRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.chotCa(nv(s), r.tienMatThucTe(), r.lyDo(), CaLamService.bayGioVN());
    }

    @PostMapping("/phieu")
    public CaBanHangService.Phieu lapPhieu(@RequestBody PhieuRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.lapPhieu(nv(s), r.idLoai(), r.soTien(), r.hinhThuc(), r.ghiChu(), CaLamService.bayGioVN());
    }

    @PostMapping("/phieu/{id}/huy")
    public CaBanHangService.Phieu huyPhieu(@PathVariable int id, @RequestBody HuyRequest r,
                                           @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.huyPhieu(nv(s), id, r.lyDo(), CaLamService.bayGioVN());
    }

    @GetMapping("/loai")
    public List<CaBanHangService.Loai> dsLoai(@RequestParam(required = false) Boolean dangDung) {
        return service.dsLoai(dangDung);
    }

    @PostMapping("/loai")
    public CaBanHangService.Loai themLoai(@RequestBody LoaiRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.luuLoai(null, r.ten(), r.loai(), r.trangThai(), s == null ? null : s.ten());
    }

    @PutMapping("/loai/{id}")
    public CaBanHangService.Loai suaLoai(@PathVariable int id, @RequestBody LoaiRequest r,
                                         @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.luuLoai(id, r.ten(), r.loai(), r.trangThai(), s == null ? null : s.ten());
    }

    @GetMapping
    public Map<String, Object> danhSach(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        var ds = service.danhSach(tuNgay, denNgay);
        return Map.of("ds", ds, "tong", service.tong(ds));
    }

    @GetMapping("/{id}")
    public CaBanHangService.ChiTiet chiTiet(@PathVariable int id) {
        return service.chiTiet(id);
    }
}
