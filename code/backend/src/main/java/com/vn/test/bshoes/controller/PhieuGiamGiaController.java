package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import com.vn.test.bshoes.service.PhieuGiamGiaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/phieu-giam-gia")
public class PhieuGiamGiaController {

    private final PhieuGiamGiaService service;

    public PhieuGiamGiaController(PhieuGiamGiaService service) {
        this.service = service;
    }

    @GetMapping
    public List<PhieuGiamGiaDto> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public PhieuGiamGiaDto findById(@PathVariable int id) { return service.findById(id); }

    @PostMapping
    public PhieuGiamGiaDto create(@RequestBody PhieuGiamGiaDto dto) { return service.create(dto); }

    @PutMapping
    public PhieuGiamGiaDto update(@RequestBody PhieuGiamGiaDto dto) { return service.update(dto); }

    /** #186: công tắc bật / tắt. */
    @PutMapping("/{id}/trang-thai")
    public PhieuGiamGiaDto doiTrangThai(@PathVariable int id, @RequestParam boolean bat) { return service.doiTrangThai(id, bat); }

    private com.vn.test.bshoes.service.PhieuCaNhanService caNhan;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCaNhan(com.vn.test.bshoes.service.PhieuCaNhanService caNhan) { this.caNhan = caNhan; }

    /** #186: bảng chọn khách nhận phiếu cá nhân — số đơn / số tiền trong kỳ [tu, den] (ngày VN), bỏ trống = mọi lúc. */
    @GetMapping("/khach-chon")
    public List<com.vn.test.bshoes.service.PhieuCaNhanService.KhachNhanPhieu> khachChon(
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate tu,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate den) {
        return caNhan.khachChoChon(tu, den == null ? null : den.plusDays(1));
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id) { service.delete(id); }

    @GetMapping("/search")
    public List<PhieuGiamGiaDto> search(@RequestParam String keyword) { return service.search(keyword); }
}
