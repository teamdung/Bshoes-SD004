package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.SanPhamDto;
import com.vn.test.bshoes.service.SanPhamService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/san-pham")
public class SanPhamController {

    private final SanPhamService service;

    public SanPhamController(SanPhamService service) {
        this.service = service;
    }

    @GetMapping
    public List<SanPhamDto> findAll() { return service.findAllActive(); }

    /** Trang chi tiết storefront: id không tồn tại trả 404 (không phải 200 rỗng). */
    @GetMapping("/{id}")
    public ResponseEntity<SanPhamDto> findById(@PathVariable int id) {
        SanPhamDto dto = service.findById(id);
        return dto == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(dto);
    }

    @GetMapping("/search")
    public List<SanPhamDto> search(@RequestParam String keyword) { return service.search(keyword); }
}
