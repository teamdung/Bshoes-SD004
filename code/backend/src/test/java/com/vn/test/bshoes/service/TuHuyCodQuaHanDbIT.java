package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #174 trên SQL Server thật: chỉ đơn online COD còn Chờ xác nhận đặt trước mốc mới bị tự hủy; hoàn kho.
 * Chạy: ./mvnw test -Dtest=TuHuyCodQuaHanDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class TuHuyCodQuaHanDbIT {

    private static final int BT = 15, STAFF = 3;

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private HoaDonDto dat(String ht, String sdt) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách Test 174");
        r.setSoDienThoai(sdt);
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan(ht);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(1);   // #190: 1 đôi (< 8 triệu) — đơn COD thường, không phải cọc
        r.setItems(List.of(it));
        return hoaDon.datHangOnline(r);
    }

    /** Lùi thời điểm đặt (và dòng thanh toán) về 49 giờ trước. */
    private void luiNgay(int id) {
        em.flush();
        jdbc.update("UPDATE hoa_don SET ngay_tao = DATEADD(HOUR, -49, ngay_tao) WHERE id_hoa_don = ?", id);
        jdbc.update("UPDATE thanh_toan_hoa_don SET ngay_tao = DATEADD(HOUR, -49, ngay_tao) WHERE id_hoa_don = ?", id);
        em.clear();
    }

    private int trangThai(int id) {
        return jdbc.queryForObject("SELECT trang_thai FROM hoa_don WHERE id_hoa_don = ?", Integer.class, id);
    }

    private int ton() {
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, BT);
    }

    @Test
    @DisplayName("COD quá 48 giờ chưa xác nhận → Đã hủy (chưa trừ kho nên không cộng trả — #196); COD mới, COD đã xác nhận, chuyển khoản chờ → không đụng")
    void chiHuyCodQuaHan() {
        int tonDau = ton();
        HoaDonDto codCu = dat("COD", "0911740001");
        HoaDonDto codMoi = dat("COD", "0911740002");
        HoaDonDto codDaXn = dat("COD", "0911740003");
        HoaDonDto ck = dat("BANK", "0911740004");
        hoaDon.xacNhan(codDaXn.getId(), STAFF);
        luiNgay(codCu.getId());
        luiNgay(codDaXn.getId());
        luiNgay(ck.getId());
        // #196: COD không cọc chỉ trừ kho khi xác nhận; #212: chuyển khoản chỉ trừ khi tiền về — trừ: codDaXn
        assertThat(ton()).isEqualTo(tonDau - 1);

        int n = hoaDon.tuHuyCodQuaHanXacNhan(Instant.now().minus(Duration.ofHours(48)));
        em.flush();

        assertThat(n).as("có thể kèm đơn mẫu cũ trong CSDL test đã quá 48 giờ").isGreaterThanOrEqualTo(1);
        assertThat(trangThai(codCu.getId())).isEqualTo(4);
        assertThat(trangThai(codMoi.getId())).isZero();
        assertThat(trangThai(codDaXn.getId())).isEqualTo(1);
        assertThat(trangThai(ck.getId())).isZero();   // chuyển khoản do job hạn thanh toán xử lý
        assertThat(ton()).as("codCu chưa trừ kho → hủy không cộng trả").isEqualTo(tonDau - 1);
        assertThat(jdbc.queryForObject("SELECT TOP 1 ghi_chu FROM lich_su_hoa_don WHERE id_hoa_don = ? ORDER BY id_lich_su DESC",
                String.class, codCu.getId())).startsWith("Tự hủy: cửa hàng chưa xác nhận");
        assertThat(hoaDon.findById(codMoi.getId()).getHanXacNhan()).isNotNull();
    }
}
