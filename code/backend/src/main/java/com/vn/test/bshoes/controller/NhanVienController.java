package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.dto.NhanVienQuyenDto;
import com.vn.test.bshoes.security.SessionRegistry.Session;
import com.vn.test.bshoes.service.NhanVienQuyenService;
import com.vn.test.bshoes.service.NhanVienService;
import com.vn.test.bshoes.service.PhamViNhanVien;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Màn Tài khoản nhân viên. #270 (Dũng chốt 10/12): danh sách / bảng quyền hiện đủ mọi tài khoản; ADMIN thao tác mọi tài khoản,
 * MANAGER chỉ xem chi tiết / sửa / tắt / xóa tài khoản chức vụ Nhân viên và chỉ tạo / gán chức vụ Nhân viên — ngoài phạm vi
 * trả 403. Tài khoản của mình: /api/tai-khoan-cua-toi.
 */
@RestController
@RequestMapping("/api/nhan-vien")
public class NhanVienController {

    private static final String PHIEN = "bshoes.session";

    private final NhanVienService service;
    private final NhanVienQuyenService quyenService;
    private final PhamViNhanVien phamVi;

    public NhanVienController(NhanVienService service, NhanVienQuyenService quyenService, PhamViNhanVien phamVi) {
        this.service = service;
        this.quyenService = quyenService;
        this.phamVi = phamVi;
    }

    private static Integer nguoi(Session s) {
        return s == null ? null : s.idNhanVien();
    }

    @GetMapping
    public List<NhanVienDto> findAll(@RequestAttribute(name = PHIEN, required = false) Session s) {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public NhanVienDto findById(@PathVariable int id, @RequestAttribute(name = PHIEN, required = false) Session s) {
        phamVi.yeuCauQuanLy(nguoi(s), id);
        return service.findById(id);
    }

    @PostMapping
    public NhanVienDto create(@RequestBody NhanVienDto dto, @RequestAttribute(name = PHIEN, required = false) Session s) {
        phamVi.yeuCauGanVaiTro(nguoi(s), dto.getIdVaiTro());
        return service.create(dto);
    }

    @PutMapping
    public NhanVienDto update(@RequestBody NhanVienDto dto, @RequestAttribute(name = PHIEN, required = false) Session s) {
        phamVi.yeuCauQuanLy(nguoi(s), dto.getId());
        phamVi.yeuCauGanVaiTro(nguoi(s), dto.getIdVaiTro());
        return service.update(dto);
    }

    /** #182: công tắc Đang làm / Đã nghỉ. */
    @PutMapping("/{id}/trang-thai")
    public NhanVienDto doiTrangThai(@PathVariable int id, @RequestParam boolean dangLam,
                                    @RequestAttribute(name = PHIEN, required = false) Session s) {
        phamVi.yeuCauQuanLy(nguoi(s), id);
        return service.doiTrangThai(id, dangLam);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id, @RequestAttribute(name = PHIEN, required = false) Session s) {
        phamVi.yeuCauXoaNhanVien(nguoi(s), id);   // #278: chỉ ADMIN, không xóa ADMIN
        service.delete(id);
    }

    @GetMapping("/search")
    public List<NhanVienDto> search(@RequestParam String ten, @RequestParam(defaultValue = "all") String gioiTinh,
                                    @RequestAttribute(name = PHIEN, required = false) Session s) {
        return service.search(ten, gioiTinh);
    }

    // --- phân quyền (tab trong màn Nhân Viên) ---

    /** Bảng phân quyền chỉ xem: quyền cố định theo vai trò (UC-AD-17). Khai báo trước
     *  /{id} không sao — Spring ưu tiên segment tĩnh hơn biến đường dẫn. */
    @GetMapping("/quyen")
    public List<NhanVienQuyenDto> bangQuyen(@RequestAttribute(name = PHIEN, required = false) Session s) {
        return quyenService.bangQuyen();
    }
}
