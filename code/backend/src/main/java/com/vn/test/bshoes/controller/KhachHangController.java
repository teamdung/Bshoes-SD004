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

    /** UC-MH-04: khách boom hàng (setter: test dựng controller bằng constructor không phải đổi). */
    private com.vn.test.bshoes.service.BoomHangService boom;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setBoom(com.vn.test.bshoes.service.BoomHangService boom) {
        this.boom = boom;
    }

    /** UC-MH-04: số đơn boom hàng của khách / SĐT (cảnh báo ở màn bán hàng, hồ sơ khách). */
    @GetMapping("/boom")
    public java.util.Map<String, Object> boom(@RequestParam(required = false) Integer idKhachHang,
                                              @RequestParam(required = false) String soDienThoai) {
        int n = boom.dem(idKhachHang, soDienThoai);
        return java.util.Map.of("soLan", n, "nguong", boom.nguong(), "chanCod", n >= boom.nguong());
    }

    /** UC-MH-04: quản lý (MANAGER / ADMIN) gỡ hạn chế COD cho khách — ghi nhật ký thao tác. */
    @PostMapping("/{id}/go-han-che-cod")
    public java.util.Map<String, Object> goHanCheCod(@PathVariable int id,
            @RequestAttribute(name = "bshoes.session", required = false) com.vn.test.bshoes.security.SessionRegistry.Session s) {
        boom.goHanChe(id, s == null ? null : s.idNhanVien());
        return boom(id, null);
    }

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

    /** #184: công tắc Hoạt động ⇄ Không hoạt động. */
    @PutMapping("/{id}/trang-thai")
    public KhachHangDto doiTrangThai(@PathVariable int id, @RequestParam boolean hoatDong,
                                     @RequestAttribute(name = "bshoes.session", required = false) com.vn.test.bshoes.security.SessionRegistry.Session s) {
        return service.doiTrangThai(id, hoatDong, s != null ? s.ma() : null);
    }

    /** #184: trang Thêm khách hàng — khách + các địa chỉ lưu trong một giao dịch. */
    public record TaoKemDiaChi(KhachHangDto khachHang, List<com.vn.test.bshoes.dto.DiaChiDto> diaChi) { }

    private com.vn.test.bshoes.service.KhachHangKemDiaChiService kemDiaChi;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setKemDiaChi(com.vn.test.bshoes.service.KhachHangKemDiaChiService kemDiaChi) { this.kemDiaChi = kemDiaChi; }

    @PostMapping("/kem-dia-chi")
    public KhachHangDto createKemDiaChi(@RequestBody TaoKemDiaChi req,
                                        @RequestAttribute(name = "bshoes.session", required = false) com.vn.test.bshoes.security.SessionRegistry.Session s) {
        if (req == null || req.khachHang() == null) throw new IllegalArgumentException("Thiếu thông tin khách hàng.");
        return kemDiaChi.tao(req.khachHang(), req.diaChi(), s != null ? s.ma() : null);
    }

    /** #278: chỉ ADMIN xóa tài khoản khách (xóa mềm) — hủy luôn phiên đăng nhập của khách. */
    private com.vn.test.bshoes.service.PhamViNhanVien phamVi;
    private SessionRegistry sessions;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPhamVi(com.vn.test.bshoes.service.PhamViNhanVien phamVi) { this.phamVi = phamVi; }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setSessions(SessionRegistry sessions) { this.sessions = sessions; }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id,
                       @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        if (phamVi != null) phamVi.yeuCauAdmin(s == null ? null : s.idNhanVien());
        service.delete(id);
        if (sessions != null) sessions.revokeAllForKhach(id);
    }

    @GetMapping("/search")
    public List<KhachHangDto> search(@RequestParam String keyword) { return service.search(keyword); }
}
