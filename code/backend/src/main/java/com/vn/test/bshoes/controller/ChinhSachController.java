package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.service.DatCocRules;
import com.vn.test.bshoes.service.PhiShipService;
import com.vn.test.bshoes.service.TraHangCodes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * Số liệu cho các trang chính sách ở storefront (UC-AD-48). Trang chính sách đọc đúng các hằng số
 * / cấu hình mà nghiệp vụ đang dùng, nên đổi luật ở code là trang tự đổi theo, không mâu thuẫn.
 * Nằm dưới /api/gio-hang/ nên công khai như phần còn lại của giỏ hàng.
 */
@RestController
public class ChinhSachController {

    public record VungShip(String tenVung, BigDecimal phiShip, BigDecimal mienPhiTu, Integer soNgayGiao) {
    }

    public record SoLieu(int hanTraHangNgay, long tuHoanThanhNgay, long hanChuyenKhoanGio, BigDecimal tyLeCoc,
                         List<VungShip> phiShip) {
    }

    private final PhiShipService phiShipService;
    private final long tuHoanThanhNgay;
    private final long hanChuyenKhoanGio;

    public ChinhSachController(PhiShipService phiShipService,
                               @Value("${bshoes.don.tu-hoan-thanh-ngay:7}") long tuHoanThanhNgay,
                               @Value("${bshoes.don.han-chuyen-khoan-gio:24}") long hanChuyenKhoanGio) {
        this.phiShipService = phiShipService;
        this.tuHoanThanhNgay = tuHoanThanhNgay;
        this.hanChuyenKhoanGio = hanChuyenKhoanGio;
    }

    @GetMapping("/api/gio-hang/chinh-sach")
    public SoLieu soLieu() {
        List<VungShip> vung = phiShipService.danhSach().stream()
                .map(v -> new VungShip(v.getTenVung(), v.getPhiShip(), v.getMienPhiTu(), v.getSoNgayGiao()))
                .toList();
        return new SoLieu(TraHangCodes.HAN_TRA_HANG_NGAY, tuHoanThanhNgay, hanChuyenKhoanGio, DatCocRules.TY_LE, vung);
    }
}
