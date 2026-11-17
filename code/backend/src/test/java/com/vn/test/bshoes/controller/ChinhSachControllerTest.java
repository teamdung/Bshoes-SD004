package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.entity.BangPhiShip;
import com.vn.test.bshoes.security.ScreenPermissions;
import com.vn.test.bshoes.service.PhiShipService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UC-AD-48: tham số trang chính sách lấy từ luật trong code / CSDL, công khai cho storefront. */
class ChinhSachControllerTest {

    @Test
    @DisplayName("Trả bảng phí ship + hạn đổi trả 30 ngày, cọc 15%, tự hoàn thành / hạn chuyển khoản theo cấu hình")
    void thamSo() {
        PhiShipService ship = mock(PhiShipService.class);
        BangPhiShip v = new BangPhiShip();
        v.setTenVung("Nội thành Hà Nội");
        v.setTinhThanh("Hà Nội");
        v.setPhiShip(new BigDecimal("20000"));
        v.setMienPhiTu(new BigDecimal("3000000"));
        v.setSoNgayGiao(1);
        when(ship.danhSach()).thenReturn(List.of(v));

        ChinhSachController.ChinhSach r = new ChinhSachController(ship, 7, 10, 7, false, 48).chinhSach();
        assertThat(r.phiShip()).hasSize(1);
        assertThat(r.phiShip().get(0).phiShip()).isEqualByComparingTo("20000");
        assertThat(r.phiShip().get(0).mienPhiTu()).isEqualByComparingTo("3000000");
        assertThat(r.hanTraHangNgay()).isEqualTo(30);
        assertThat(r.tyLeCocPhanTram()).isEqualTo(15);
        assertThat(r.soNgayTuHoanThanh()).isEqualTo(7);
        assertThat(r.hanChuyenKhoanPhut()).isEqualTo(10);          // #175
        assertThat(r.hanXacNhanCodGio()).isEqualTo(48);            // #174
        assertThat(r.baoHanhMacDinhThang()).isEqualTo(12);
        assertThat(r.thanhToanOnline()).anyMatch(s -> s.contains("COD")).anyMatch(s -> s.contains("VNPay"));
    }

    @Test
    @DisplayName("API chính sách công khai (không cần đăng nhập)")
    void congKhai() {
        assertThat(ScreenPermissions.isPublic("GET", "/api/gio-hang/chinh-sach")).isTrue();
    }
}
