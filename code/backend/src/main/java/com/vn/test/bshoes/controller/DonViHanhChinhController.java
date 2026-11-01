package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.service.DonViHanhChinhService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Danh mục tỉnh → phường / xã cho ô chọn địa chỉ (UC-AD-40). Công khai: khách vãng lai cũng
 * cần khi nhập địa chỉ ở giỏ hàng. Danh mục ít đổi nên cho trình duyệt cache 1 ngày.
 */
@RestController
@RequestMapping("/api/dvhc")
public class DonViHanhChinhController {

    private final DonViHanhChinhService service;

    public DonViHanhChinhController(DonViHanhChinhService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<DonViHanhChinhService.Tinh>> danhSach() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .body(service.danhSach());
    }
}
