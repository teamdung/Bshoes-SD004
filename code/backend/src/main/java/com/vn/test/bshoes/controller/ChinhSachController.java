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
 * Tham số chính sách cho các trang chính sách ở storefront (UC-AD-48), lấy thẳng từ luật trong
 * code / CSDL để nội dung trang không mâu thuẫn với nghiệp vụ: bảng phí ship theo vùng, hạn đổi
 * trả, tỉ lệ cọc đặt trước, số ngày tự hoàn thành đơn. Công khai (nằm dưới /api/gio-hang/).
 */
@RestController
public class ChinhSachController {

    /** Bảo hành mặc định của sản phẩm (san_pham.thoi_han_bao_hanh DEFAULT 12). */
    static final int BAO_HANH_MAC_DINH_THANG = 12;

    public record VungShip(String tenVung, String tinhThanh, BigDecimal phiShip, BigDecimal mienPhiTu, Integer soNgayGiao) {
    }

    public record ChinhSach(List<VungShip> phiShip, int hanTraHangNgay, int tyLeCocPhanTram,
                            long soNgayTuHoanThanh, long hanChuyenKhoanPhut, int baoHanhMacDinhThang,
                            List<String> thanhToanOnline, List<String> thanhToanTaiQuay) {
    }

    private final PhiShipService phiShip;
    private final long soNgayTuHoanThanh;
    private final long hanChuyenKhoanPhut;

    public ChinhSachController(PhiShipService phiShip,
                               @Value("${bshoes.don.tu-hoan-thanh-ngay:7}") long soNgayTuHoanThanh,
                               @Value("${bshoes.don.han-chuyen-khoan-phut:60}") long hanChuyenKhoanPhut) {
        this.phiShip = phiShip;
        this.soNgayTuHoanThanh = soNgayTuHoanThanh;
        this.hanChuyenKhoanPhut = hanChuyenKhoanPhut;
    }

    @GetMapping("/api/gio-hang/chinh-sach")
    public ChinhSach chinhSach() {
        List<VungShip> vung = phiShip.danhSach().stream()
                .map(v -> new VungShip(v.getTenVung(), v.getTinhThanh(), v.getPhiShip(), v.getMienPhiTu(), v.getSoNgayGiao()))
                .toList();
        return new ChinhSach(vung, TraHangCodes.HAN_TRA_HANG_NGAY,
                DatCocRules.TY_LE.movePointRight(2).intValue(), soNgayTuHoanThanh, hanChuyenKhoanPhut, BAO_HANH_MAC_DINH_THANG,
                List.of("Thanh toán khi nhận hàng (COD)", "Chuyển khoản ngân hàng (quét mã VietQR)", "VNPay"),
                List.of("Tiền mặt", "Chuyển khoản", "Thẻ ngân hàng"));
    }
}
