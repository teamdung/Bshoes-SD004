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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #196: đơn COD không cọc không trừ tồn lúc đặt, nhân viên xác nhận mới trừ. Thiếu hàng lúc xác nhận →
 * Chờ khách chọn (Hủy / Đợi hàng về, 48 giờ); đợi hàng về đủ tồn → quay về Chờ xác nhận.
 * Chạy: ./mvnw test -Dtest=ThieuHangCodDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ThieuHangCodDbIT {

    private static final int NV = 3;
    private static final int BT = 2;
    private static final String SDT = "0911960196";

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

    private int trangThai(int id) {
        em.flush();
        return jdbc.queryForObject("SELECT trang_thai FROM hoa_don WHERE id_hoa_don = ?", Integer.class, id);
    }

    private HoaDonDto dat(int soDoi, String hinhThuc) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách Thiếu Hàng");
        r.setSoDienThoai(SDT);
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan(hinhThuc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(soDoi);
        r.setItems(List.of(it));
        return hoaDon.datHangOnline(r);
    }

    @Test
    @DisplayName("COD: đặt không trừ tồn; nhân viên xác nhận mới trừ")
    void xacNhanMoiTru() {
        datTon(10);
        HoaDonDto d = dat(2, "COD");
        assertThat(d.getChuaTruKho()).isTrue();
        assertThat(ton()).isEqualTo(10);
        HoaDonDto x = hoaDon.xacNhan(d.getId(), NV);
        assertThat(x.getTrangThaiCode()).isEqualTo(DA_XAC_NHAN);
        assertThat(x.getChuaTruKho()).isFalse();
        assertThat(ton()).isEqualTo(8);
    }

    @Test
    @DisplayName("lúc đặt vẫn chặn khi không đủ tồn; chuyển khoản vẫn trừ ngay lúc đặt")
    void datVanKiemTra() {
        datTon(1);
        assertThatThrownBy(() -> dat(2, "COD")).hasMessageContaining("Không đủ tồn kho");
        datTon(5);
        HoaDonDto ck = dat(2, "BANK");
        assertThat(ck.getChuaTruKho()).isTrue();    // #212: chuyển khoản cũng chỉ trừ khi tiền về
        assertThat(ton()).isEqualTo(5);
    }

    @Test
    @DisplayName("xác nhận lúc thiếu hàng → Chờ khách chọn, không trừ; khách đợi → hàng về đủ → Chờ xác nhận → xác nhận trừ kho")
    void thieuRoiDoiHang() {
        datTon(5);
        HoaDonDto d = dat(2, "COD");
        datTon(1);
        HoaDonDto x = hoaDon.xacNhan(d.getId(), NV);
        assertThat(x.getTrangThaiCode()).isEqualTo(CHO_KHACH_CHON);
        assertThat(x.getHanChonThieuHang()).isNotNull();
        assertThat(ton()).isEqualTo(1);

        assertThatThrownBy(() -> hoaDon.khachDoiHang(d.getId(), null, "0900000000")).hasMessageContaining("Không tìm thấy");
        assertThat(hoaDon.khachDoiHang(d.getId(), null, SDT).getTrangThaiCode()).isEqualTo(DOI_HANG_VE);

        em.flush(); em.clear();
        hoaDon.donDoiHangDaVe();
        assertThat(trangThai(d.getId())).as("tồn 1 < 2 → vẫn đợi").isEqualTo(DOI_HANG_VE);

        datTon(4);
        hoaDon.donDoiHangDaVe();
        assertThat(trangThai(d.getId())).isEqualTo(CHO_XAC_NHAN);
        assertThat(ton()).as("quay về Chờ xác nhận chưa trừ").isEqualTo(4);

        // hạn 48h tính từ lúc quay về Chờ xác nhận, không phải ngày đặt
        em.flush();
        jdbc.update("UPDATE hoa_don SET ngay_tao = DATEADD(DAY, -5, ngay_tao) WHERE id_hoa_don = ?", d.getId());
        em.clear();
        hoaDon.tuHuyCodQuaHanXacNhan(Instant.now().minus(Duration.ofHours(48)));
        em.flush();
        assertThat(trangThai(d.getId())).isEqualTo(CHO_XAC_NHAN);

        assertThat(hoaDon.xacNhan(d.getId(), NV).getTrangThaiCode()).isEqualTo(DA_XAC_NHAN);
        assertThat(ton()).isEqualTo(2);
    }

    @Test
    @DisplayName("khách hủy đơn thiếu hàng / nhân viên hủy đơn chưa trừ kho → không cộng trả tồn")
    void huyKhongCongTon() {
        datTon(5);
        HoaDonDto d = dat(2, "COD");
        datTon(1);
        hoaDon.xacNhan(d.getId(), NV);
        HoaDonDto h = hoaDon.khachHuyDon(d.getId(), null, SDT, "Đổi ý, không muốn mua nữa", null);
        assertThat(h.getTrangThaiCode()).isEqualTo(DA_HUY);
        assertThat(ton()).isEqualTo(1);

        datTon(5);
        HoaDonDto e = dat(1, "COD");
        hoaDon.huy(e.getId(), NV);
        assertThat(ton()).isEqualTo(5);
    }

    @Test
    @DisplayName("Chờ khách chọn quá 48 giờ → tự hủy; chưa tới hạn thì giữ")
    void quaHanTuHuy() {
        datTon(5);
        HoaDonDto d = dat(2, "COD");
        datTon(1);
        hoaDon.xacNhan(d.getId(), NV);
        em.flush(); em.clear();
        hoaDon.tuHuyChoKhachChonQuaHan(Instant.now());
        assertThat(trangThai(d.getId())).isEqualTo(CHO_KHACH_CHON);

        jdbc.update("UPDATE lich_su_hoa_don SET thoi_gian_thay_doi = DATEADD(HOUR, -49, thoi_gian_thay_doi) WHERE id_hoa_don = ? AND trang_thai_moi = ?",
                d.getId(), CHO_KHACH_CHON);
        em.clear();
        hoaDon.tuHuyChoKhachChonQuaHan(Instant.now());
        em.flush();
        assertThat(trangThai(d.getId())).isEqualTo(DA_HUY);
        assertThat(ton()).isEqualTo(1);
    }
}
