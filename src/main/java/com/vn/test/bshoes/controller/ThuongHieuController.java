package com.vn.test.bshoes.controller;
import com.vn.test.bshoes.dto.AttributeMoTaDto;
import com.vn.test.bshoes.service.ThuongHieuService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/thuong-hieu")
public class ThuongHieuController {
    private final ThuongHieuService service;
    public ThuongHieuController(ThuongHieuService service) { this.service = service; }
    @GetMapping public List<AttributeMoTaDto> findAll() { return service.findAll(); }
    @GetMapping("/{id}") public AttributeMoTaDto findById(@PathVariable int id) { return service.findById(id); }
    @PostMapping public AttributeMoTaDto create(@RequestBody AttributeMoTaDto dto) { return service.create(dto); }
    @PutMapping public AttributeMoTaDto update(@RequestBody AttributeMoTaDto dto) { return service.update(dto); }
    @DeleteMapping("/{id}") public void delete(@PathVariable int id) { service.delete(id); }
}
