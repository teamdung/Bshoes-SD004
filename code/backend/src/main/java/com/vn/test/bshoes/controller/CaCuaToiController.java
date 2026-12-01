package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.CaLamService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * #226: ca của nhân viên đang đăng nhập (mọi vai trò, chỉ cần đăng nhập) — lịch của tôi, mở ca / chốt ca,
 * doanh thu các ca của tôi. Ai mở ca thì chính người đó chốt ca.
 */
@RestController
@RequestMapping("/api/ca-cua-toi")
public class CaCuaToiController {

    private static final String SESSION = "bshoes.session";
    private final CaLamService ca;

    public CaCuaToiController(CaLamService ca) {
        this.ca = ca;
    }

    public record MoCaRequest(Integer idLich, BigDecimal tienDauCa) {
    }

    public record ChotCaRequest(Integer idPhien, BigDecimal tienMatThucTe, String lyDo) {
    }

    private static int toi(SessionRegistry.Session s) {
        if (s == null || s.idNhanVien() == null) throw new IllegalStateException("Vui lòng đăng nhập.");
        return s.idNhanVien();
    }

    @GetMapping("/trang-thai")
    public CaLamService.TrangThaiCuaToi trangThai(@RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.trangThaiCuaToi(toi(s), CaLamService.bayGioVN());
    }

    @GetMapping("/lich")
    public List<CaLamService.Lich> lich(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
                                        @RequestParam(required = false) String q,
                                        @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        int id = toi(s);
        String k = q == null ? "" : q.trim().toLowerCase();
        return ca.danhSachLich(tuNgay, denNgay, id, null, null, CaLamService.bayGioVN()).stream()
                .filter(l -> k.isEmpty() || l.tenCa().toLowerCase().contains(k)).toList();
    }

    @PostMapping("/mo-ca")
    public CaLamService.Phien moCa(@RequestBody MoCaRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.moCa(toi(s), r.idLich(), r.tienDauCa(), CaLamService.bayGioVN());
    }

    @PostMapping("/chot-ca")
    public CaLamService.Phien chotCa(@RequestBody ChotCaRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        if (r.idPhien() == null) throw new IllegalArgumentException("Thiếu phiên ca.");
        return ca.chotCa(toi(s), r.idPhien(), r.tienMatThucTe(), r.lyDo(), CaLamService.bayGioVN());
    }

    /** Doanh thu các ca của tôi; quản lý / admin xem mọi ca ở /api/ca-lam/phien. */
    @GetMapping("/phien")
    public Map<String, Object> phien(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
                                     @RequestParam(required = false) Integer trangThai,
                                     @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        var ds = ca.danhSachPhien(tuNgay, denNgay, toi(s), trangThai, null, CaLamService.bayGioVN());
        return Map.of("ds", ds, "tong", ca.tong(ds));
    }

    /** Người đang đăng nhập có quyền quản lý ca không (màn Doanh thu ca làm hiện mọi ca + nút xác nhận). */
    @GetMapping("/quyen")
    public Map<String, Object> quyen(@RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return Map.of("quanLy", ca.laQuanLy(toi(s)));
    }
}
