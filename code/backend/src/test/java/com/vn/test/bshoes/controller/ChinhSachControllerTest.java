package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.entity.BangPhiShip;
import com.vn.test.bshoes.service.DatCocRules;
import com.vn.test.bshoes.service.PhiShipService;
import com.vn.test.bshoes.service.TraHangCodes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/** UC-AD-48: số liệu trang chính sách lấy đúng từ luật đang chạy. */
class ChinhSachControllerTest {

    @Test
    @DisplayName("Hạn trả hàng, cọc lấy từ hằng số nghiệp vụ; tự hoàn thành, hạn chuyển khoản từ cấu hình; phí ship từ bảng vùng")
    void soLieuKhopLuat() {
        PhiShipService ship = mock(PhiShipService.class);
        BangPhiShip v = new BangPhiShip();
        v.setTenVung("Nội thành Hà Nội");
        v.setPhiShip(new BigDecimal("20000"));
        v.setMienPhiTu(new BigDecimal("3000000"));
        v.setSoNgayGiao(1);
        when(ship.danhSach()).thenReturn(List.of(v));

        ChinhSachController.SoLieu s = new ChinhSachController(ship, 7, 24).soLieu();

        assertThat(s.hanTraHangNgay()).isEqualTo(TraHangCodes.HAN_TRA_HANG_NGAY);
        assertThat(s.tyLeCoc()).isEqualByComparingTo(DatCocRules.TY_LE);
        assertThat(s.tuHoanThanhNgay()).isEqualTo(7);
        assertThat(s.hanChuyenKhoanGio()).isEqualTo(24);
        assertThat(s.phiShip()).singleElement().satisfies(z -> {
            assertThat(z.tenVung()).isEqualTo("Nội thành Hà Nội");
            assertThat(z.mienPhiTu()).isEqualByComparingTo("3000000");
            assertThat(z.soNgayGiao()).isEqualTo(1);
        });
    }
}
