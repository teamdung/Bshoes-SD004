package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.ChuongTrinhGiamGiaDto;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.ChuongTrinhGiamGiaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Chương trình giảm giá theo sản phẩm (UC-AD-25) — tab ở màn Khuyến mãi (M-14). */
@RestController
@RequestMapping("/api/chuong-trinh-giam-gia")
public class ChuongTrinhGiamGiaController {

    private static final String SESSION = "bshoes.session";

    private final ChuongTrinhGiamGiaService service;

    public ChuongTrinhGiamGiaController(ChuongTrinhGiamGiaService service) {
        this.service = service;
    }

    @GetMapping
    public List<ChuongTrinhGiamGiaDto> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public ChuongTrinhGiamGiaDto findById(@PathVariable int id) { return service.findById(id); }

    @PostMapping
    public ChuongTrinhGiamGiaDto create(@RequestBody ChuongTrinhGiamGiaDto dto,
                                        @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.create(dto, ten(s));
    }

    @PutMapping("/{id}")
    public ChuongTrinhGiamGiaDto update(@PathVariable int id, @RequestBody ChuongTrinhGiamGiaDto dto,
                                        @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.update(id, dto, ten(s));
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id) { service.delete(id); }

    /** Gán biến thể vào chương trình (gán lại thì cập nhật giới hạn và giá). */
    @PostMapping("/{id}/bien-the")
    public ChuongTrinhGiamGiaDto ganBienThe(@PathVariable int id, @RequestParam int idSanPhamChiTiet,
                                            @RequestParam(required = false) Integer gioiHanSoLuong) {
        return service.ganBienThe(id, idSanPhamChiTiet, gioiHanSoLuong);
    }

    /** #284: gán nhiều biến thể cùng lúc, 1 giới hạn suất chung (bỏ trống = không giới hạn). */
    public record GanNhieuRequest(java.util.List<Integer> idSanPhamChiTiets, Integer gioiHanSoLuong) {}

    @PostMapping("/{id}/bien-the/nhieu")
    public ChuongTrinhGiamGiaDto ganNhieu(@PathVariable int id, @RequestBody GanNhieuRequest req) {
        return service.ganNhieu(id, req == null ? null : req.idSanPhamChiTiets(), req == null ? null : req.gioiHanSoLuong());
    }

    @DeleteMapping("/bien-the/{idChuongTrinhSpct}")
    public ChuongTrinhGiamGiaDto boBienThe(@PathVariable int idChuongTrinhSpct) {
        return service.boBienThe(idChuongTrinhSpct);
    }

    private static String ten(SessionRegistry.Session s) {
        return s != null ? s.ten() : "admin";
    }
}
