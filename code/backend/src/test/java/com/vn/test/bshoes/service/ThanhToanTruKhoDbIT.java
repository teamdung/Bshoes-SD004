package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * #212: đơn chuyển khoản / VNPay chưa trừ kho lúc đặt — tiền về mới trừ. Kho vừa hết thì báo trước khi thanh toán;
 * tiền đã về mà hết hàng → Chờ khách chọn (hủy thì hoàn tiền). COD có cọc vẫn trừ lúc đặt.
 * Chạy: ./mvnw test -Dtest=ThanhToanTruKhoDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ThanhToanTruKhoDbIT {

    private static final int NV = 3;
    private static final int BT = 2;          // 2.890.000đ / đôi
    private static final String SDT = "0912120212";

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int ton() {
        em.flush();
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, BT);
    }

    private void datTon(int n) {
        em.flush();
        jdbc.update("UPDATE san_pham_chi_tiet SET so_luong_ton = ? WHERE id_san_pham_chi_tiet = ?", n, BT);
        em.clear();
    }

    private HoaDonDto dat(int soDoi, String hinhThuc) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách Trả Trước");
        r.setSoDienThoai(SDT);
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan(hinhThuc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(soDoi);
        r.setItems(List.of(it));
        return hoaDon.datHangOnline(r);
    }

    private int dongCho(int idHoaDon) {
        em.flush();
        return jdbc.queryForObject("SELECT TOP 1 id_thanh_toan FROM thanh_toan_hoa_don WHERE id_hoa_don = ? AND trang_thai = 0", Integer.class, idHoaDon);
    }

    private int trangThaiTT(int idHoaDon) {
        em.flush();
        return jdbc.queryForObject("SELECT TOP 1 trang_thai FROM thanh_toan_hoa_don WHERE id_hoa_don = ? ORDER BY id_thanh_toan DESC", Integer.class, idHoaDon);
    }

    @Test
    @DisplayName("Chuyển khoản: đặt không trừ kho; tiền về thì trừ; nhân viên xác nhận sau không trừ lần nữa")
    void tienVeMoiTru() {
        datTon(10);
        HoaDonDto d = dat(2, "BANK");
        assertThat(d.getChuaTruKho()).isTrue();
        assertThat(d.getHetHangThanhToan()).isNull();
        assertThat(ton()).isEqualTo(10);

        HoaDonDto x = hoaDon.xacNhanThanhToan(dongCho(d.getId()), "CK-TEST", NV);
        assertThat(x.getChuaTruKho()).isFalse();
        assertThat(x.getTrangThaiCode()).isEqualTo(CHO_XAC_NHAN);
        assertThat(ton()).isEqualTo(8);

        hoaDon.xacNhan(d.getId(), NV);
        assertThat(ton()).isEqualTo(8);
    }

    @Test
    @DisplayName("VNPay: đặt không trừ kho; chưa thanh toán mà tự hủy thì không cộng trả")
    void vnpayChuaTru() {
        datTon(10);
        HoaDonDto d = dat(1, "VNPAY");
        assertThat(d.getChuaTruKho()).isTrue();
        assertThat(ton()).isEqualTo(10);
        em.flush();
        jdbc.update("UPDATE thanh_toan_hoa_don SET ngay_tao = DATEADD(HOUR, -3, ngay_tao) WHERE id_hoa_don = ?", d.getId());
        em.clear();
        hoaDon.tuHuyChuyenKhoanQuaHan(Instant.now());
        assertThat(hoaDon.findById(d.getId()).getTrangThaiCode()).isEqualTo(DA_HUY);
        assertThat(ton()).isEqualTo(10);
    }

    @Test
    @DisplayName("Kho vừa hết trước khi thanh toán → báo hết hàng (ẩn QR / chặn VNPay)")
    void hetHangTruocKhiTra() {
        datTon(10);
        HoaDonDto d = dat(2, "BANK");
        datTon(1);
        assertThat(hoaDon.thieuHangDeThanhToan(d.getId())).contains("vừa hết hàng").contains("cần 2, còn 1");
        assertThat(hoaDon.findById(d.getId()).getHetHangThanhToan()).contains("chưa thanh toán được");
        datTon(5);
        assertThat(hoaDon.thieuHangDeThanhToan(d.getId())).isNull();
    }

    @Test
    @DisplayName("Tiền đã về mà kho vừa hết → Chờ khách chọn, không trừ; khách hủy → hoàn tiền")
    void tienVeMaHetHang() {
        datTon(10);
        HoaDonDto d = dat(2, "BANK");
        int dong = dongCho(d.getId());
        datTon(1);
        HoaDonDto x = hoaDon.xacNhanThanhToan(dong, "CK-TEST", NV);
        assertThat(x.getTrangThaiCode()).isEqualTo(CHO_KHACH_CHON);
        assertThat(x.getChuaTruKho()).isTrue();
        assertThat(ton()).isEqualTo(1);
        assertThat(trangThaiTT(d.getId())).isEqualTo(1);     // đã ghi nhận tiền
        em.flush();
        assertThat(jdbc.queryForObject("SELECT TOP 1 ghi_chu FROM lich_su_hoa_don WHERE id_hoa_don = ? ORDER BY id_lich_su DESC",
                String.class, d.getId())).contains("đã nhận tiền");

        HoaDonDto h = hoaDon.khachHuyDon(d.getId(), null, SDT, "Đổi ý, không muốn mua nữa", null);
        assertThat(h.getTrangThaiCode()).isEqualTo(DA_HUY);
        assertThat(trangThaiTT(d.getId())).isEqualTo(3);     // hoàn tiền
        assertThat(ton()).isEqualTo(1);
    }

    @Test
    @DisplayName("Tiền về mà hết hàng, khách không chọn 48 giờ → tự hủy và hoàn tiền")
    void tuHuyHoanTien() {
        datTon(10);
        HoaDonDto d = dat(1, "BANK");
        int dong = dongCho(d.getId());
        datTon(0);
        hoaDon.xacNhanThanhToan(dong, "CK-TEST", NV);
        em.flush();
        jdbc.update("UPDATE lich_su_hoa_don SET thoi_gian_thay_doi = DATEADD(HOUR, -49, thoi_gian_thay_doi) WHERE id_hoa_don = ? AND trang_thai_moi = 10", d.getId());
        em.clear();
        hoaDon.tuHuyChoKhachChonQuaHan(Instant.now());
        assertThat(hoaDon.findById(d.getId()).getTrangThaiCode()).isEqualTo(DA_HUY);
        assertThat(trangThaiTT(d.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("#214 COD có cọc: đặt chưa trừ kho; cọc thành công thì trừ; nhân viên xác nhận sau không trừ lần nữa")
    void codCocTraCocMoiTru() {
        datTon(10);
        HoaDonDto d = dat(4, "COD");          // 4 × 2.890.000đ (kể cả có giảm giá) > 8 triệu → cọc
        assertThat(d.getTienCoc()).isPositive();
        assertThat(d.getChuaTruKho()).isTrue();
        assertThat(ton()).isEqualTo(10);
        HoaDonDto x = hoaDon.xacNhanThanhToan(dongCho(d.getId()), "COC-TEST", NV);
        assertThat(x.getTienConThieu()).isPositive();   // phần còn lại thu khi giao
        assertThat(x.getChuaTruKho()).isFalse();
        assertThat(ton()).isEqualTo(6);
        hoaDon.xacNhan(d.getId(), NV);
        assertThat(ton()).isEqualTo(6);
    }

    @Test
    @DisplayName("#214 COD có cọc: hết hàng trước khi cọc → báo; cọc về lúc hết hàng → chờ khách chọn, hủy thì hoàn cọc")
    void codCocHetHang() {
        datTon(10);
        HoaDonDto d = dat(4, "COD");
        int dong = dongCho(d.getId());
        datTon(2);
        assertThat(hoaDon.findById(d.getId()).getHetHangThanhToan()).contains("vừa hết hàng");
        HoaDonDto x = hoaDon.xacNhanThanhToan(dong, "COC-TEST", NV);
        assertThat(x.getTrangThaiCode()).isEqualTo(CHO_KHACH_CHON);
        assertThat(ton()).isEqualTo(2);
        hoaDon.khachHuyDon(d.getId(), null, SDT, "Đổi ý, không muốn mua nữa", null);
        assertThat(trangThaiTT(d.getId())).isEqualTo(3);
        assertThat(ton()).isEqualTo(2);
    }
}
