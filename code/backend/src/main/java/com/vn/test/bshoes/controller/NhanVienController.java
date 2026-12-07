package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.dto.NhanVienQuyenDto;
import com.vn.test.bshoes.service.NhanVienQuyenService;
import com.vn.test.bshoes.service.NhanVienService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/nhan-vien")
public class NhanVienController {

    private final NhanVienService service;
    private final NhanVienQuyenService quyenService;

    public NhanVienController(NhanVienService service, NhanVienQuyenService quyenService) {
        this.service = service;
        this.quyenService = quyenService;
    }

    @GetMapping
    public List<NhanVienDto> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public NhanVienDto findById(@PathVariable int id) {
        NhanVienDto d = service.findById(id);   // #261: không có → 404 JSON
        if (d == null) throw new java.util.NoSuchElementException("Không tìm thấy nhân viên id " + id + ".");
        return d;
    }

    @PostMapping
    public NhanVienDto create(@RequestBody NhanVienDto dto) { return service.create(dto); }

    @PutMapping
    public NhanVienDto update(@RequestBody NhanVienDto dto) { return service.update(dto); }

    /** #182: công tắc Đang làm / Đã nghỉ. */
    @PutMapping("/{id}/trang-thai")
    public NhanVienDto doiTrangThai(@PathVariable int id, @RequestParam boolean dangLam) { return service.doiTrangThai(id, dangLam); }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id) { service.delete(id); }

    @GetMapping("/search")
    public List<NhanVienDto> search(@RequestParam String ten, @RequestParam(defaultValue = "all") String gioiTinh) {
        return service.search(ten, gioiTinh);
    }

    // --- phân quyền (tab trong màn Nhân Viên) ---

    /** Bảng phân quyền chỉ xem: quyền cố định theo vai trò (UC-AD-17). Khai báo trước
     *  /{id} không sao — Spring ưu tiên segment tĩnh hơn biến đường dẫn. */
    @GetMapping("/quyen")
    public List<NhanVienQuyenDto> bangQuyen() { return quyenService.bangQuyen(); }
}
