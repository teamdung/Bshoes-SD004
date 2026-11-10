package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.service.KhoService;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.dto.KhoDto;
import com.vn.test.bshoes.dto.BienTheDto;
import com.vn.test.bshoes.dto.PosSanPhamDto;
import com.vn.test.bshoes.service.SanPhamChiTietService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/san-pham-chi-tiet")
public class SanPhamChiTietController {

    private final SanPhamChiTietService service;
    private final KhoService khoService;

    /** Request attribute ApiAuthFilter đặt sau khi xác thực token. */
    private static final String SESSION = "bshoes.session";

    public SanPhamChiTietController(SanPhamChiTietService service, KhoService khoService) {
        this.service = service;
        this.khoService = khoService;
    }

    @GetMapping("/available")
    public List<BienTheDto> findAvailable() { return service.findAvailable(); }

    /** Storefront catalogue — out-of-stock variants included (hiện nút "Đặt trước"). */
    @GetMapping("/store")
    public List<PosSanPhamDto> storeProducts() { return service.storeProducts(); }

    @GetMapping("/by-product/{idSanPham}")
    public List<BienTheDto> findByProduct(@PathVariable int idSanPham) { return service.findByProduct(idSanPham); }

    @GetMapping("/{id}")
    public BienTheDto findById(@PathVariable int id) { return service.findById(id); }

    /** QR/barcode scan lookup by variant code — returns a cart-ready item or 404. */
    @GetMapping("/by-ma/{ma}")
    public ResponseEntity<PosSanPhamDto> findByMa(@PathVariable String ma) {
        PosSanPhamDto dto = service.findPosByMa(ma);
        return dto != null ? ResponseEntity.ok(dto) : ResponseEntity.notFound().build();
    }

    // --- variant management (consolidated from the former /san-pham-chi-tiet-ql) ---
    @PostMapping("/product/{idSanPham}")
    public BienTheDto create(@PathVariable int idSanPham, @RequestBody BienTheDto dto) {
        return service.create(idSanPham, dto);
    }

    /** UC-AD-93: thêm nhiều biến thể một lúc (ma trận màu × size) — cả lô hoặc không gì cả. */
    @PostMapping("/product/{idSanPham}/hang-loat")
    public List<BienTheDto> createMany(@PathVariable int idSanPham, @RequestBody List<BienTheDto> ds) {
        return service.createMany(idSanPham, ds);
    }

    @PutMapping("/{id}")
    public BienTheDto update(@PathVariable int id, @RequestBody BienTheDto dto,
                             @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.update(id, dto, s != null ? s.ten() : null);
    }

    /** Nhập nhanh một biến thể — tạo phiếu nhập một dòng để lần nhập nào cũng có mã phiếu (UC-AD-58). */
    @PostMapping("/{id}/nhap-kho")
    public BienTheDto nhapKho(@PathVariable int id, @RequestParam int soLuong,
                              @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        khoService.taoPhieuNhap(new KhoDto.PhieuNhapRequest("Nhập nhanh",
                List.of(new KhoDto.DongNhap(id, soLuong, null))), s != null ? s.idNhanVien() : null, s != null ? s.ten() : null);
        return service.findById(id);
    }

    // --- kho (UC-AD-58) ---

    /** Phiếu nhập kho mới nhất trước. */
    @GetMapping("/phieu-nhap")
    public List<KhoDto.PhieuNhap> phieuNhap(@RequestParam(defaultValue = "50") int gioiHan) {
        return khoService.danhSachPhieuNhap(gioiHan);
    }

    @PostMapping("/phieu-nhap")
    public KhoDto.PhieuNhap taoPhieuNhap(@RequestBody KhoDto.PhieuNhapRequest req,
                                         @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return khoService.taoPhieuNhap(req, s != null ? s.idNhanVien() : null, s != null ? s.ten() : null);
    }

    /** Biến thể có tồn <= tồn tối thiểu. */
    @GetMapping("/sap-het")
    public List<KhoDto.SapHet> sapHet() {
        return khoService.sapHet();
    }

    /** Lịch sử biến động tồn của một biến thể (nhập, bán, hủy, trả, điều chỉnh). */
    @GetMapping("/{id}/lich-su-ton")
    public KhoDto.LichSuTon lichSuTon(@PathVariable int id) {
        return khoService.lichSuTon(id);
    }

    @DeleteMapping("/{id}")
    public void softDelete(@PathVariable int id) { service.softDelete(id); }

    /** Thùng rác biến thể — đối xứng với /api/san-pham-ql/recycle của sản phẩm. */
    @GetMapping("/recycle")
    public List<BienTheDto> findRecycle() { return service.findRecycle(); }

    @PostMapping("/{id}/restore")
    public void restore(@PathVariable int id) { service.restore(id); }
}
