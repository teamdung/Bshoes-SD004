package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.CuaHangDto;
import com.vn.test.bshoes.service.CuaHangService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * Trang chủ cửa hàng (UC-AD-78) — công khai, chỉ đọc. Lọc, gom mẫu, sắp xếp, phân trang ở server:
 * <ul>
 *   <li>GET /api/cua-hang/mau — lưới thẻ mẫu (phamVi = luoi | dat-truoc | dang-ban | tat-ca;
 *       sapXep = ban-chay | gia-tang | gia-giam | giam-sau | sap-ve)</li>
 *   <li>GET /api/cua-hang/tong-quan — số mẫu theo danh mục, lựa chọn bộ lọc</li>
 *   <li>GET /api/cua-hang/goi-y?q= — gợi ý khi gõ ô tìm kiếm</li>
 *   <li>GET /api/cua-hang/mau/theo-id?ids= — thẻ các mẫu đã xem gần đây còn bán</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/cua-hang")
public class CuaHangController {

    private final CuaHangService service;

    public CuaHangController(CuaHangService service) {
        this.service = service;
    }

    @GetMapping("/mau")
    public CuaHangDto.Trang<CuaHangDto.TheMau> mau(
            @RequestParam(required = false) String phamVi,
            @RequestParam(required = false) Integer danhMuc,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) String thuongHieu,
            @RequestParam(required = false) String mau,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) BigDecimal giaTu,
            @RequestParam(required = false) BigDecimal giaDen,
            @RequestParam(required = false) String sapXep,
            @RequestParam(defaultValue = "1") int trang,
            @RequestParam(defaultValue = "10") int moiTrang) {
        return service.timMau(new CuaHangService.Loc(phamVi, danhMuc, tuKhoa, thuongHieu, mau, size, giaTu, giaDen, sapXep),
                trang, moiTrang);
    }

    @GetMapping("/tong-quan")
    public CuaHangDto.TongQuan tongQuan() {
        return service.tongQuan();
    }

    @GetMapping("/goi-y")
    public CuaHangDto.GoiY goiY(@RequestParam(defaultValue = "") String q) {
        return service.goiY(q);
    }

    @GetMapping("/mau/theo-id")
    public List<CuaHangDto.TheMau> theoId(@RequestParam(required = false) List<Integer> ids) {
        return service.theoId(ids);
    }
}
