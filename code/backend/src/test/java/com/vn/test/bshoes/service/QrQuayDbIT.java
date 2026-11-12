package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.ThanhToanDong;
import com.vn.test.bshoes.dto.ThanhToanRequest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #157 UC-AD-09: bán tại quầy chuyển khoản / kết hợp — QR mô phỏng như online. Hóa đơn vẫn là giỏ
 * tại quầy cho tới khi chốt; dòng chuyển khoản chờ được tạo khi hiện QR, quét = đã trả, chốt không ghi trùng.
 * Chạy: ./mvnw test -Dtest=QrQuayDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class QrQuayDbIT {

    private static final int NV = 3;

    @Autowired HoaDonService hoaDon;
    @Autowired QrGiaLap qr;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private HoaDonDto gioCoHang() {
        HoaDonDto hd = hoaDon.createEmpty(NV);
        AddItemRequest a = new AddItemRequest();
        a.setIdSanPhamChiTiet(15);
        a.setSoLuong(1);
        return hoaDon.addItem(hd.getId(), a);
    }

    private List<Map<String, Object>> dongBank(int idHoaDon) {
        em.flush();
        return jdbc.queryForList("SELECT t.so_tien, t.trang_thai FROM thanh_toan_hoa_don t JOIN phuong_thuc_thanh_toan p "
                + "ON p.id_phuong_thuc_thanh_toan = t.id_phuong_thuc_thanh_toan WHERE t.id_hoa_don = ? AND p.ma_phuong_thuc = 'BANK'", idHoaDon);
    }

    private ThanhToanRequest ketHop(BigDecimal tienMat, BigDecimal chuyenKhoan) {
        ThanhToanRequest r = new ThanhToanRequest();
        r.setIdNhanVien(NV);
        r.setThanhToans(List.of(new ThanhToanDong("CASH", tienMat, null), new ThanhToanDong("BANK", chuyenKhoan, null)));
        return r;
    }

    private static int id(Map<String, Object> m) {
        return ((Number) m.get("idThanhToan")).intValue();
    }

    @Test
    @DisplayName("hiện QR: tạo dòng chuyển khoản chờ đúng số tiền + link QR mô phỏng; hóa đơn vẫn là giỏ tại quầy")
    void taoQr() {
        HoaDonDto hd = gioCoHang();
        BigDecimal ck = hd.getTongTien().subtract(new BigDecimal("1000000"));
        Map<String, Object> m = hoaDon.taoChoChuyenKhoan(hd.getId(), ck);

        assertThat((BigDecimal) m.get("soTien")).isEqualByComparingTo(ck);
        assertThat((String) m.get("qrGiaLap")).isEqualTo(qr.duongDan(id(m)));
        assertThat(dongBank(hd.getId())).hasSize(1).first().satisfies(d -> {
            assertThat((BigDecimal) d.get("so_tien")).isEqualByComparingTo(ck);
            assertThat(((Number) d.get("trang_thai")).intValue()).isZero();
        });
        assertThat(hoaDon.findById(hd.getId()).getTrangThaiCode()).isEqualTo(CHO_XAC_NHAN);
    }

    @Test
    @DisplayName("hiện QR lần nữa (đổi tiền mặt) → thay dòng chờ cũ, không chồng; Hủy → xóa dòng chờ")
    void thayVaHuy() {
        HoaDonDto hd = gioCoHang();
        hoaDon.taoChoChuyenKhoan(hd.getId(), new BigDecimal("500000"));
        hoaDon.taoChoChuyenKhoan(hd.getId(), new BigDecimal("700000"));
        assertThat(dongBank(hd.getId())).hasSize(1).first()
                .satisfies(d -> assertThat((BigDecimal) d.get("so_tien")).isEqualByComparingTo("700000"));
        hoaDon.huyChoChuyenKhoan(hd.getId());
        assertThat(dongBank(hd.getId())).isEmpty();
    }

    @Test
    @DisplayName("khách quét QR → dòng đã trả, hóa đơn vẫn chờ; chốt kết hợp → Hoàn thành, chỉ 1 dòng chuyển khoản")
    void quetRoiChot() {
        HoaDonDto hd = gioCoHang();
        BigDecimal tm = new BigDecimal("1000000");
        BigDecimal ck = hd.getTongTien().subtract(tm);
        int idTt = id(hoaDon.taoChoChuyenKhoan(hd.getId(), ck));

        HoaDonDto sauQuet = hoaDon.xacNhanThanhToan(idTt, "QR-MO-PHONG-" + idTt, null);
        assertThat(sauQuet.getTrangThaiCode()).isEqualTo(CHO_XAC_NHAN);
        assertThat(((Number) dongBank(hd.getId()).get(0).get("trang_thai")).intValue()).isEqualTo(1);

        HoaDonDto xong = hoaDon.thanhToan(hd.getId(), ketHop(tm, ck));
        assertThat(xong.getTrangThaiCode()).isEqualTo(HOAN_THANH);
        assertThat(xong.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(xong.getTongTienDaThanhToan()).isEqualByComparingTo(hd.getTongTien());
        assertThat(dongBank(hd.getId())).hasSize(1);
        em.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM thanh_toan_hoa_don WHERE id_hoa_don = ? AND trang_thai = 1",
                Integer.class, hd.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("thu ngân bấm tay \"Đã chuyển khoản\" (chưa quét) → chốt thay dòng chờ bằng dòng đã trả, không còn dòng chờ")
    void bamTay() {
        HoaDonDto hd = gioCoHang();
        BigDecimal ck = hd.getTongTien();
        hoaDon.taoChoChuyenKhoan(hd.getId(), ck);
        HoaDonDto xong = hoaDon.thanhToan(hd.getId(), ketHop(BigDecimal.ZERO, ck));
        assertThat(xong.getTrangThaiCode()).isEqualTo(HOAN_THANH);
        assertThat(dongBank(hd.getId())).hasSize(1).first()
                .satisfies(d -> assertThat(((Number) d.get("trang_thai")).intValue()).isEqualTo(1));
    }

    @Test
    @DisplayName("đã nhận chuyển khoản thì không hủy / đổi QR được; số tiền QR phải > 0")
    void chan() {
        HoaDonDto hd = gioCoHang();
        int idTt = id(hoaDon.taoChoChuyenKhoan(hd.getId(), hd.getTongTien()));
        hoaDon.xacNhanThanhToan(idTt, null, null);
        assertThatThrownBy(() -> hoaDon.huyChoChuyenKhoan(hd.getId())).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> hoaDon.taoChoChuyenKhoan(hd.getId(), BigDecimal.ONE)).isInstanceOf(IllegalStateException.class);

        HoaDonDto hd2 = gioCoHang();
        assertThatThrownBy(() -> hoaDon.taoChoChuyenKhoan(hd2.getId(), BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }
}
