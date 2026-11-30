package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.ThongBaoNhanVienService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** #226: chuông thông báo của nhân viên đang đăng nhập (chỉ cần đăng nhập). */
@RestController
@RequestMapping("/api/thong-bao-nv")
public class ThongBaoNhanVienController {

    private static final String SESSION = "bshoes.session";
    private final ThongBaoNhanVienService tb;

    public ThongBaoNhanVienController(ThongBaoNhanVienService tb) {
        this.tb = tb;
    }

    private static int toi(SessionRegistry.Session s) {
        if (s == null || s.idNhanVien() == null) throw new IllegalStateException("Vui lòng đăng nhập.");
        return s.idNhanVien();
    }

    @GetMapping
    public List<ThongBaoNhanVienService.ThongBaoNv> danhSach(@RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return tb.danhSach(toi(s));
    }

    @GetMapping("/dem")
    public Map<String, Object> dem(@RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return Map.of("chuaDoc", tb.demChuaDoc(toi(s)));
    }

    @PostMapping("/{id}/doc")
    public void doc(@PathVariable int id, @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        tb.docMot(toi(s), id);
    }

    @PostMapping("/doc-het")
    public void docHet(@RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        tb.docHet(toi(s));
    }
}
