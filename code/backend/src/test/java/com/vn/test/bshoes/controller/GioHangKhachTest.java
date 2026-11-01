package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.GiaBanService;
import com.vn.test.bshoes.service.HoaDonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** UC-MH-01 / UC-MH-02: đơn của khách đăng nhập luôn theo id khách của phiên, không theo body. */
class GioHangKhachTest {

    private HoaDonService hoaDonService;
    private SessionRegistry sessions;
    private GioHangController controller;

    @BeforeEach
    void setUp() {
        hoaDonService = mock(HoaDonService.class);
        sessions = new SessionRegistry();
        controller = new GioHangController(hoaDonService, mock(GiaBanService.class), sessions,
                mock(com.vn.test.bshoes.service.GioHangKiemTraService.class),
                mock(com.vn.test.bshoes.service.GioHangKhachService.class));
    }

    private Integer idKhachKhiDat(String token, Integer idTrongBody) {
        CheckoutRequest req = new CheckoutRequest();
        req.setIdKhachHang(idTrongBody);
        controller.checkout(token, req);
        ArgumentCaptor<CheckoutRequest> cap = ArgumentCaptor.forClass(CheckoutRequest.class);
        verify(hoaDonService).datHangOnline(cap.capture());
        return cap.getValue().getIdKhachHang();
    }

    @Test
    void khachDangNhapDatHang_ganIdKhachCuaPhien() {
        String t = sessions.createKhach(7, "KH7", "An");
        assertThat(idKhachKhiDat(t, 99)).isEqualTo(7);
    }

    @Test
    void khachVangLai_khongGanDuocDonVaoHoSoNguoiKhac() {
        assertThat(idKhachKhiDat(null, 3)).isNull();
    }

    @Test
    void tokenNhanVien_khongPhaiKhach_thiDonKhongGanKhach() {
        String nv = sessions.create(1, "NV1", "Admin", "ADMIN", "*");
        assertThat(idKhachKhiDat(nv, 3)).isNull();
    }

    @Test
    void donCuaToi_thieuToken_401() {
        ResponseEntity<?> r = controller.donCuaToi(null);
        assertThat(r.getStatusCode().value()).isEqualTo(401);
        verify(hoaDonService, never()).donCuaKhach(anyInt());
    }

    @Test
    void donCuaToi_layDungDonCuaKhachTrongToken() {
        String t = sessions.createKhach(5, "KH5", "Lan");
        HoaDonDto d = new HoaDonDto();
        when(hoaDonService.donCuaKhach(5)).thenReturn(List.of(d));
        ResponseEntity<?> r = controller.donCuaToi(t);
        assertThat(r.getStatusCode().value()).isEqualTo(200);
        assertThat(r.getBody()).isEqualTo(List.of(d));
    }
}
