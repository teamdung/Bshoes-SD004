package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.KhachHangService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/khach-hang")
public class KhachHangController {

    private final KhachHangService service;

    public KhachHangController(KhachHangService service) {
        this.service = service;
    }

    @GetMapping
    public List<KhachHangDto> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public KhachHangDto findById(@PathVariable int id) { return service.findById(id); }

    // ApiAuthFilter đã gắn phiên nhân viên vào request; mã NV ghi vào nguoi_tao_ma / nguoi_cap_nhat.
    @PostMapping
    public KhachHangDto create(@RequestBody KhachHangDto dto,
                               @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.create(dto, s != null ? s.ma() : null);
    }

    @PutMapping
    public KhachHangDto update(@RequestBody KhachHangDto dto,
                               @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.update(dto, s != null ? s.ma() : null);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id) { service.delete(id); }

    @GetMapping("/search")
    public List<KhachHangDto> search(@RequestParam String keyword) { return service.search(keyword); }
}
