package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.CaBanHangService;
import com.vn.test.bshoes.service.CaLamService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ca của nhân viên đang đăng nhập (mọi vai trò, chỉ cần đăng nhập) — #226 lịch của tôi; #253 chấm công (Vào ca / Tan ca)
 * và trạng thái ca bán hàng của cửa hàng (thanh ca ở màn Bán tại quầy).
 */
@RestController
@RequestMapping("/api/ca-cua-toi")
public class CaCuaToiController {

    private static final String SESSION = "bshoes.session";
    private final CaLamService ca;
    private final CaBanHangService banHang;

    public CaCuaToiController(CaLamService ca, CaBanHangService banHang) {
        this.ca = ca;
        this.banHang = banHang;
    }

    public record LichRequest(Integer idLich) {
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

    /** #253: chấm công — Vào ca theo lịch được xếp. */
    @PostMapping("/vao-ca")
    public CaLamService.Lich vaoCa(@RequestBody LichRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.vaoCa(toi(s), r.idLich(), CaLamService.bayGioVN());
    }

    /** #253: chấm công — Tan ca. */
    @PostMapping("/tan-ca")
    public CaLamService.Lich tanCa(@RequestBody LichRequest r, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return ca.tanCa(toi(s), r.idLich(), CaLamService.bayGioVN());
    }

    /** #253: ca bán hàng đang mở của cửa hàng (null nếu chưa mở) + người đăng nhập có quản lý ca được không. */
    @GetMapping("/ca-ban-hang")
    public Map<String, Object> caBanHang(@RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        Map<String, Object> m = new HashMap<>();
        m.put("ca", banHang.caDangMo());
        m.put("quanLy", ca.laQuanLy(toi(s)));
        return m;
    }

    /** Người đang đăng nhập có quyền quản lý ca không. */
    @GetMapping("/quyen")
    public Map<String, Object> quyen(@RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return Map.of("quanLy", ca.laQuanLy(toi(s)));
    }
}
