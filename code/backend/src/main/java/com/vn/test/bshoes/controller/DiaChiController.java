package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.DiaChiDto;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.DiaChiService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Địa chỉ khách hàng phía nhân viên (M-11). Phía khách tự quản lý: KhachProfileController. */
@RestController
@RequestMapping("/api/dia-chi")
public class DiaChiController {

    private final DiaChiService service;

    public DiaChiController(DiaChiService service) {
        this.service = service;
    }

    @GetMapping
    public List<DiaChiDto> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public DiaChiDto findById(@PathVariable int id) { return service.findById(id); }

    @GetMapping("/by-khach-hang/{id}")
    public List<DiaChiDto> findByKhachHang(@PathVariable int id) { return service.findByKhachHang(id); }

    @PostMapping
    public DiaChiDto create(@RequestBody DiaChiDto dto,
                            @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.create(dto, s != null ? s.ma() : null);
    }

    @PutMapping("/{id}")
    public DiaChiDto update(@PathVariable int id, @RequestBody DiaChiDto dto,
                            @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return service.update(id, dto, s != null ? s.ma() : null);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id) { service.delete(id); }
}
