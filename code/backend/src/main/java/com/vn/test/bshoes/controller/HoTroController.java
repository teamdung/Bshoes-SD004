package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.HoTroService;
import org.springframework.web.bind.annotation.*;

/**
 * Kênh hỗ trợ khách (UC-AD-61).
 * GET /api/gio-hang/ho-tro — công khai cho nút hỗ trợ ở storefront.
 * GET / PUT /api/cau-hinh/ho-tro — màn Hệ thống (quyền he-thong, xem ScreenPermissions).
 */
@RestController
public class HoTroController {

    private final HoTroService service;

    public HoTroController(HoTroService service) {
        this.service = service;
    }

    @GetMapping({"/api/gio-hang/ho-tro", "/api/cau-hinh/ho-tro"})
    public HoTroService.HoTro lay() {
        return service.lay();
    }

    @PutMapping("/api/cau-hinh/ho-tro")
    public HoTroService.HoTro luu(@RequestBody HoTroService.HoTroRequest req,
                                  @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.luu(req, s != null ? s.ma() : null);
    }
}
