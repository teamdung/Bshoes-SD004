package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.ThanhToanDto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #190: đơn COD trên 8.000.000đ phải cọc 20% (chuyển khoản / VNPay), phần còn lại thu khi giao.
 * Biến thể 2 giá 2.890.000đ: 4 đôi (có khuyến mãi) vượt 8 triệu → phải cọc; 2 đôi → không.
 * Chạy: ./mvnw test -Dtest=CocCodDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class CocCodDbIT {

    private static final int NV = 3;
    private static final int BT = 2;
    private static final String SDT = "0911900190";

    @Autowired HoaDonService hoaDon;
    @Autowired CocCodRules coc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int ton() {
        em.flush();
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, BT);
    }

    private HoaDonDto dat(int soDoi, String hinhThucCoc) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách Cọc COD");
        r.setSoDienThoai(SDT);
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan("COD");
        r.setHinhThucCoc(hinhThucCoc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(soDoi);
        r.setItems(List.of(it));
        return hoaDon.datHangOnline(r);
    }

    private static ThanhToanDto cho(HoaDonDto d) {
        return d.getThanhToans().stream().filter(t -> t.getTrangThai() == 0).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("COD trên 8 triệu: khoản cọc 20% CHỜ (làm tròn lên 1.000đ), không có hạn xác nhận 48h; dưới ngưỡng không cọc")
    void datDon() {
        HoaDonDto d = dat(4, null);
        BigDecimal phaiTra = d.getTongTien();
        assertThat(phaiTra).isGreaterThan(new BigDecimal("8000000"));
        assertThat(d.getTienCoc()).isEqualByComparingTo(coc.tienCoc(phaiTra));
        ThanhToanDto t = cho(d);
        assertThat(t.getMaPhuongThuc()).isEqualTo("BANK");
        assertThat(t.getSoTien()).isEqualByComparingTo(d.getTienCoc());
        assertThat(d.getHanXacNhan()).as("đơn đã / đang cọc không áp hạn 48h").isNull();
        assertThat(d.getHanThanhToan()).as("có hạn trả cọc như chuyển khoản").isNotNull();

        HoaDonDto nho = dat(2, null);
        assertThat(nho.getTienCoc()).isNull();
        assertThat(nho.getThanhToans()).isEmpty();
        assertThat(nho.getHanXacNhan()).isNotNull();
    }

    @Test
    @DisplayName("tính cọc: đúng 8tr không cọc; 8.000.001 → 1.601.000; làm tròn lên 1.000đ")
    void tinhCoc() {
        assertThat(coc.tienCoc(new BigDecimal("8000000"))).isZero();
        assertThat(coc.tienCoc(new BigDecimal("8000001"))).isEqualByComparingTo("1601000");
        assertThat(coc.tienCoc(new BigDecimal("9000000"))).isEqualByComparingTo("1800000");
    }

    @Test
    @DisplayName("nhận cọc → còn thiếu = phải trả − cọc; giao xong thu nốt bằng tiền mặt")
    void nhanCocRoiGiao() {
        HoaDonDto d = dat(4, null);
        HoaDonDto sau = hoaDon.xacNhanThanhToan(cho(d).getId(), "FT-COC", NV);
        assertThat(sau.getTienConThieu()).isEqualByComparingTo(d.getTongTien().subtract(d.getTienCoc()));
        hoaDon.xacNhan(d.getId(), NV);
        hoaDon.xuLy(d.getId(), NV, null);
        hoaDon.dangGiao(d.getId(), NV);
        HoaDonDto giao = hoaDon.daGiao(d.getId(), NV);
        assertThat(giao.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(giao.getThanhToans()).filteredOn(t -> t.getTrangThai() == 1).extracting(ThanhToanDto::getMaPhuongThuc)
                .containsExactly("BANK", "CASH");
    }

    @Test
    @DisplayName("quá hạn chưa cọc → hệ thống tự hủy, trả tồn kho")
    void quaHanChuaCoc() {
        int truoc = ton();
        HoaDonDto d = dat(4, null);
        em.flush();
        jdbc.update("UPDATE thanh_toan_hoa_don SET ngay_tao = DATEADD(DAY, -1, ngay_tao) WHERE id_hoa_don = ?", d.getId());
        em.clear();
        assertThat(hoaDon.tuHuyChuyenKhoanQuaHan(Instant.now().minusSeconds(600))).isEqualTo(1);
        em.flush();
        em.clear();
        assertThat(hoaDon.findById(d.getId()).getTrangThaiCode()).isEqualTo(DA_HUY);
        assertThat(ton()).isEqualTo(truoc);
    }

    @Test
    @DisplayName("đã cọc rồi hủy trước khi giao → hoàn 100% cọc")
    void huyHoanCoc() {
        HoaDonDto d = dat(4, null);
        hoaDon.xacNhanThanhToan(cho(d).getId(), "FT-COC", NV);
        HoaDonDto h = hoaDon.huy(d.getId(), NV);
        assertThat(h.getTrangThaiCode()).isEqualTo(DA_HUY);
        assertThat(h.getThanhToans()).filteredOn(t -> t.getTrangThai().equals(com.vn.test.bshoes.entity.ThanhToanHoaDon.HOAN_TIEN)).singleElement()
                .satisfies(t -> assertThat(t.getSoTien()).isEqualByComparingTo(d.getTienCoc()));
    }

    @Test
    @DisplayName("đã cọc, khách từ chối nhận → nhận lại hàng: hoàn = cọc − phí ship 2 chiều")
    void boomTruPhiShip() {
        HoaDonDto d = dat(4, null);
        hoaDon.xacNhanThanhToan(cho(d).getId(), "FT-COC", NV);
        hoaDon.xacNhan(d.getId(), NV);
        hoaDon.xuLy(d.getId(), NV, null);
        hoaDon.dangGiao(d.getId(), NV);
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV);
        HoaDonDto x = hoaDon.nhanLaiHang(d.getId(), NV);
        assertThat(x.getTrangThaiCode()).isEqualTo(DA_HOAN_HANG);
        assertThat(x.getChiPhiHoanHang()).isPositive();
        assertThat(x.getTienHoan()).isEqualByComparingTo(d.getTienCoc().subtract(x.getChiPhiHoanHang()));
    }

    @Test
    @DisplayName("cọc bằng VNPay: không đổi sang COD bỏ cọc được; hình thức cọc lạ bị từ chối")
    void vnPay() {
        HoaDonDto d = dat(4, "VNPAY");
        assertThat(cho(d).getMaPhuongThuc()).isEqualTo("VNPAY");
        assertThatThrownBy(() -> hoaDon.doiSangCod(d.getId(), SDT)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cọc");
        assertThatThrownBy(() -> dat(4, "CASH")).isInstanceOf(IllegalArgumentException.class);
    }
}
