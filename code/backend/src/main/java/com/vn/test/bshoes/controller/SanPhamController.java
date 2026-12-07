package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.GoiYSanPhamDto;
import com.vn.test.bshoes.service.GoiYSanPhamService;
import com.vn.test.bshoes.dto.FlashSaleDto;
import com.vn.test.bshoes.service.FlashSaleService;
import com.vn.test.bshoes.dto.SanPhamDto;
import com.vn.test.bshoes.service.SanPhamService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/san-pham")
public class SanPhamController {

    private final SanPhamService service;
    private final FlashSaleService flashSale;
    private final GoiYSanPhamService goiY;

    public SanPhamController(SanPhamService service, FlashSaleService flashSale, GoiYSanPhamService goiY) {
        this.service = service;
        this.flashSale = flashSale;
        this.goiY = goiY;
    }

    /** Trang chi tiết (UC-AD-59): sản phẩm tương tự + thường được mua cùng. */
    @GetMapping("/{id}/goi-y")
    public GoiYSanPhamDto goiY(@PathVariable int id) { return goiY.goiY(id); }

    /** Khối Flash Sale trang chủ (UC-AD-55): chương trình đang / sắp chạy, công khai như /api/san-pham. */
    @GetMapping("/flash-sale")
    public FlashSaleDto flashSale() { return flashSale.lay(); }

    @GetMapping
    public List<SanPhamDto> findAll() { return service.findAllActive(); }

    /** Trang chi tiết storefront: id không tồn tại trả 404 (không phải 200 rỗng). */
    @GetMapping("/{id}")
    public ResponseEntity<SanPhamDto> findById(@PathVariable int id) {
        SanPhamDto dto = service.findById(id);
        if (dto == null) throw new KhongTimThayException("Sản phẩm không tồn tại hoặc đã ngừng bán.");
        return ResponseEntity.ok(dto);
    }

    /** Đường dẫn thân thiện /san-pham/nike-air-force-1-white-sp001 tra theo mã (UC-AD-63); ẩn / sai mã → 404. */
    @GetMapping("/ma/{ma}")
    public ResponseEntity<SanPhamDto> findByMa(@PathVariable String ma) {
        SanPhamDto dto = service.findByMa(ma);
        if (dto == null) throw new KhongTimThayException("Sản phẩm không tồn tại hoặc đã ngừng bán.");
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/search")
    public List<SanPhamDto> search(@RequestParam String keyword) { return service.search(keyword); }
}
