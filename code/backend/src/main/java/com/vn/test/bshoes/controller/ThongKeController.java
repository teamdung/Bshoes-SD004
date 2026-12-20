package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.ThongKeDoanhThuDto;
import com.vn.test.bshoes.dto.ThongKeDongTienDto;
import com.vn.test.bshoes.dto.ThongKeRetentionDto;
import com.vn.test.bshoes.dto.ThongKeRoiDto;
import com.vn.test.bshoes.dto.ThongKeSanPhamDto;
import com.vn.test.bshoes.dto.ThongKeTongQuanDto;
import com.vn.test.bshoes.dto.ThongKeTrendingDto;
import com.vn.test.bshoes.service.ThongKeService;
import org.springframework.web.bind.annotation.*;

import java.sql.Date;
import java.util.List;

@RestController
@RequestMapping("/api/thong-ke")
public class ThongKeController {

    private final ThongKeService service;

    public ThongKeController(ThongKeService service) {
        this.service = service;
    }

    // ---- #229: thống kê theo kỳ
    private com.vn.test.bshoes.service.ThongKeKyService ky;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setKy(com.vn.test.bshoes.service.ThongKeKyService ky) {
        this.ky = ky;
    }

    private static java.time.LocalDate ngayVN() {
        return java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    /** 4 ô Hôm nay / Tuần này / Tháng này / Năm nay (so với cùng kỳ trước). */
    @GetMapping("/bon-ky")
    public List<com.vn.test.bshoes.service.ThongKeKyService.The> bonKy() {
        return ky.bonKy(ngayVN());
    }

    /**
     * Biểu đồ doanh thu + lợi nhuận: kieu = THANG (từng ngày) / QUY (từng tuần) / NAM (từng tháng) cần nam;
     * NGAY (#280, từng ngày của khoảng) cần tuNgay + denNgay (yyyy-MM-dd).
     */
    @GetMapping("/bieu-do")
    public com.vn.test.bshoes.service.ThongKeKyService.BieuDo bieuDo(@RequestParam(defaultValue = "THANG") String kieu,
                                                                    @RequestParam(required = false) Integer nam,
                                                                    @RequestParam(required = false) Integer thang,
                                                                    @RequestParam(required = false) Integer quy,
                                                                    @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate tuNgay,
                                                                    @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate denNgay) {
        return ky.bieuDo(kieu, nam, thang, quy, tuNgay, denNgay);
    }

    /** Các bảng theo khoảng ngày: top bán chạy, đơn theo trạng thái, khách tiềm năng, bán chậm, theo danh mục, ROI. */
    @GetMapping("/khoang")
    public java.util.Map<String, Object> khoang(
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate tuNgay,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate denNgay) {
        return ky.khoang(tuNgay, denNgay, ngayVN());
    }

    @GetMapping("/hom-nay")
    public List<ThongKeDoanhThuDto> homNay() {
        return service.homNay();
    }

    @GetMapping("/theo-ngay")
    public List<ThongKeDoanhThuDto> theoNgay(@RequestParam String tuNgay, @RequestParam String denNgay) {
        Date from = Date.valueOf(tuNgay);
        Date to = Date.valueOf(denNgay);
        return service.theoNgay(from, to);
    }

    @GetMapping("/theo-thang")
    public List<ThongKeDoanhThuDto> theoThang(@RequestParam int thang, @RequestParam int nam) {
        return service.theoThang(thang, nam);
    }

    @GetMapping("/theo-nam")
    public List<ThongKeDoanhThuDto> theoNam(@RequestParam int nam) {
        return service.theoNam(nam);
    }

    @GetMapping("/san-pham")
    public List<ThongKeSanPhamDto> tatCaSanPham() {
        return service.tatCaSanPham();
    }

    @GetMapping("/nam")
    public List<Integer> loatNam() {
        return service.loatNam();
    }

    /** Dashboard summary tiles (revenue, profit, order counts by status, units sold). */
    @GetMapping("/tong-quan")
    public ThongKeTongQuanDto tongQuan() {
        return service.tongQuan();
    }

    /** Monthly cash flow for a year: doanh thu / giá vốn / lợi nhuận. */
    @GetMapping("/dong-tien")
    public List<ThongKeDongTienDto> dongTien(@RequestParam int nam) {
        return service.dongTien(nam);
    }

    /** ROI per product (top 8). */
    @GetMapping("/roi")
    public List<ThongKeRoiDto> roiSanPham() {
        return service.roiSanPham();
    }

    /** Customer retention (returning vs new). */
    @GetMapping("/retention")
    public ThongKeRetentionDto retention() {
        return service.retention();
    }

    /** Trending products: growth vs prior year. */
    @GetMapping("/trending")
    public List<ThongKeTrendingDto> trending(@RequestParam int nam) {
        return service.trending(nam);
    }

    /** Báo cáo tồn kho theo biến thể; nguong = mức tồn coi là sắp hết (mặc định 5). */
    @GetMapping("/ton-kho")
    public List<com.vn.test.bshoes.dto.ThongKeTonKhoDto> tonKho(@RequestParam(defaultValue = "5") int nguong) {
        return service.tonKho(Math.max(0, nguong));
    }
}
