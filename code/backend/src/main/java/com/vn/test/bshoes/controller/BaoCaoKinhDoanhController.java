package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto;
import com.vn.test.bshoes.service.BaoCaoKinhDoanhService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Báo cáo kinh doanh (UC-AD-65), cùng quyền màn dashboard (/api/thong-ke). */
@RestController
@RequestMapping("/api/thong-ke/bao-cao")
public class BaoCaoKinhDoanhController {

    private final BaoCaoKinhDoanhService service;

    public BaoCaoKinhDoanhController(BaoCaoKinhDoanhService service) {
        this.service = service;
    }

    /** Mặc định từ đầu tháng đến hôm nay, nhóm theo ngày; {@code nhom=thang} để nhóm theo tháng. */
    @GetMapping
    public BaoCaoKinhDoanhDto baoCao(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            @RequestParam(defaultValue = "ngay") String nhom) {
        LocalDate homNay = com.vn.test.bshoes.repository.GioVN.homNay();   // #181
        LocalDate den = denNgay == null ? homNay : denNgay;
        LocalDate tu = tuNgay == null ? den.withDayOfMonth(1) : tuNgay;
        return service.baoCao(tu, den, nhom, homNay);
    }
}
