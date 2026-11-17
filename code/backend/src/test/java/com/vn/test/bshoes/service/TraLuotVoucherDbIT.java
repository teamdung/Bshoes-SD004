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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #179 trên SQL Server thật: hủy đơn đã dùng voucher thì trả lại lượt — nhân viên hủy, khách hủy, chuyển khoản quá hạn.
 * Chạy: ./mvnw test -Dtest=TraLuotVoucherDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class TraLuotVoucherDbIT {

    private static final int BT = 15, STAFF = 3;
    private static final String MA = "SALE100";   // seed: đơn tối thiểu 1.000.000, có giới hạn lượt

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int luot() {
        em.flush();
        return jdbc.queryForObject("SELECT so_luong FROM phieu_giam_gia WHERE ma_phieu_giam = ?", Integer.class, MA);
    }

    private HoaDonDto dat(String ht, String sdt) {
        // phiếu còn hạn ở thời điểm chạy test
        jdbc.update("UPDATE phieu_giam_gia SET thoi_gian_bat_dau = DATEADD(DAY, -1, GETDATE()), thoi_gian_ket_thuc = DATEADD(DAY, 30, GETDATE()), "
                + "trang_thai = 1, so_luong = 100 WHERE ma_phieu_giam = ?", MA);
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách Test 179");
        r.setSoDienThoai(sdt);
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan(ht);
        r.setMaPhieuGiamGia(MA);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(2);
        r.setItems(List.of(it));
        HoaDonDto d = hoaDon.datHangOnline(r);
        assertThat(luot()).isEqualTo(99);
        return d;
    }

    @Test
    @DisplayName("nhân viên hủy đơn đã dùng voucher → trả lại 1 lượt")
    void nhanVienHuy() {
        HoaDonDto d = dat("COD", "0911790001");
        hoaDon.huy(d.getId(), STAFF);
        assertThat(luot()).isEqualTo(100);
    }

    @Test
    @DisplayName("khách tự hủy đơn Chờ xác nhận → trả lại 1 lượt")
    void khachHuy() {
        HoaDonDto d = dat("COD", "0911790002");
        hoaDon.khachHuyDon(d.getId(), null, "0911790002", HuyDonRules.KHAC, "đổi ý");
        assertThat(luot()).isEqualTo(100);
    }

    @Test
    @DisplayName("chuyển khoản quá hạn tự hủy → trả lại 1 lượt; đơn chuyển sang Đã hủy")
    void chuyenKhoanQuaHan() {
        HoaDonDto d = dat("BANK", "0911790003");
        em.flush();
        jdbc.update("UPDATE thanh_toan_hoa_don SET ngay_tao = DATEADD(MINUTE, -11, ngay_tao) WHERE id_hoa_don = ?", d.getId());
        em.clear();
        assertThat(hoaDon.tuHuyChuyenKhoanQuaHan(Instant.now().minus(Duration.ofMinutes(10)))).isEqualTo(1);
        assertThat(luot()).isEqualTo(100);
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM hoa_don WHERE id_hoa_don = ?", Integer.class, d.getId())).isEqualTo(4);
    }
}
