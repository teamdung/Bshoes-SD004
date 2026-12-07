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

import java.math.BigDecimal;
import java.util.List;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #164 UC-AD-98: hoàn hàng về kho — Đang hoàn hàng chưa cộng tồn; "Đã nhận lại hàng" cộng tồn, trả lượt voucher,
 * điểm đã dùng, không cộng điểm thưởng, không tính doanh thu.
 * Chạy: ./mvnw test -Dtest=HoanHangDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class HoanHangDbIT {

    private static final int NV = 3;
    private static final int BT = 15;
    private static final int KH = 1;

    @Autowired HoaDonService hoaDon;
    @Autowired ThongKeService thongKe;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int so(String sql, Object... args) {
        em.flush();
        Integer v = jdbc.queryForObject(sql, Integer.class, args);
        return v == null ? 0 : v;
    }

    private int ton() { return so("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", BT); }
    private int luot() { return so("SELECT so_luong FROM phieu_giam_gia WHERE ma_phieu_giam = 'SALE100'"); }
    private int diem() { return so("SELECT diem_tich_luy FROM khach_hang WHERE id_khach_hang = ?", KH); }

    /** Khách có điểm đặt online dùng mã SALE100 + 100 điểm, rồi đơn đang giao. */
    private HoaDonDto donDangGiaoCoVoucherVaDiem() {
        jdbc.update("UPDATE khach_hang SET diem_tich_luy = 1000 WHERE id_khach_hang = ?", KH);
        CheckoutRequest r = new CheckoutRequest();
        r.setIdKhachHang(KH);
        r.setTenNguoiNhan("Khách Hoàn Hàng");
        r.setSoDienThoai("0911640164");
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan("COD");
        r.setMaPhieuGiamGia("SALE100");
        r.setDiemSuDung(100);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        HoaDonDto d = hoaDon.datHangOnline(r);
        hoaDon.xacNhan(d.getId(), NV);
        hoaDon.xuLy(d.getId(), NV, null);
        return hoaDon.dangGiao(d.getId(), NV);
    }

    @Test
    @DisplayName("từ chối nhận → Đang hoàn hàng (tồn chưa đổi); nhận lại hàng → Đã hoàn hàng, tồn / lượt voucher / điểm trả đủ, không doanh thu")
    void nhanLaiHang() {
        int tonTruoc = ton(), luotTruoc = luot();
        BigDecimal doanhThuTruoc = thongKe.tongQuan().getDoanhThu();
        HoaDonDto d = donDangGiaoCoVoucherVaDiem();
        assertThat(ton()).isEqualTo(tonTruoc - 1);
        assertThat(luot()).isEqualTo(luotTruoc - 1);
        int diemSauDat = diem();
        assertThat(diemSauDat).isLessThan(1000);

        HoaDonDto dh = hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV);
        assertThat(dh.getTrangThaiCode()).isEqualTo(DANG_HOAN_HANG);
        assertThat(ton()).isEqualTo(tonTruoc - 1);           // hàng đang trên đường về, chưa cộng

        HoaDonDto xong = hoaDon.nhanLaiHang(d.getId(), NV);
        assertThat(xong.getTrangThaiCode()).isEqualTo(DA_HOAN_HANG);
        assertThat(xong.getTrangThai()).isEqualTo("Đã hoàn hàng");
        assertThat(ton()).isEqualTo(tonTruoc);
        assertThat(luot()).isEqualTo(luotTruoc);
        assertThat(diem()).isEqualTo(1000);
        assertThat(so("SELECT COUNT(*) FROM lich_su_diem WHERE id_hoa_don = ? AND loai = 'TICH'", d.getId())).isZero();
        assertThat(so("SELECT COUNT(*) FROM lich_su_diem WHERE id_hoa_don = ? AND loai = 'HOAN_DUNG' AND ghi_chu LIKE N'%hoàn hàng%'", d.getId())).isEqualTo(1);
        assertThat(thongKe.tongQuan().getDoanhThu()).isEqualByComparingTo(doanhThuTruoc);
        assertThat(so("SELECT COUNT(*) FROM lich_su_hoa_don WHERE id_hoa_don = ? AND trang_thai_moi = 6", d.getId())).isEqualTo(1);

        // bấm lại lần nữa không cộng tồn lần hai
        assertThatThrownBy(() -> hoaDon.nhanLaiHang(d.getId(), NV)).isInstanceOf(IllegalStateException.class);
        assertThat(ton()).isEqualTo(tonTruoc);
    }

    @Test
    @DisplayName("đơn không ở Đang hoàn hàng (vd. Đang giao) → không nhận lại hàng được")
    void chiDonDangHoanHang() {
        HoaDonDto d = donDangGiaoCoVoucherVaDiem();
        assertThatThrownBy(() -> hoaDon.nhanLaiHang(d.getId(), NV)).isInstanceOf(IllegalStateException.class);
    }
}
