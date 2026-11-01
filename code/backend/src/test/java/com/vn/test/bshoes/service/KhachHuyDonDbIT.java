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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UC-AD-41 trên SQL Server thật: khách tự hủy đơn còn Chờ xác nhận. Chạy:
 * {@code ./mvnw test -Dtest=KhachHuyDonDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class KhachHuyDonDbIT {

    private static final String LY_DO = "Đặt nhầm size / màu";

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;

    private int idHd(String ma) {
        return jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don WHERE ma_hoa_don = ?", Integer.class, ma);
    }

    private int ton(int idSpct) {
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, idSpct);
    }

    private HoaDonDto datDon(Integer idKhach, String sdt, String hinhThuc, int idSpct, int sl) {
        CheckoutRequest r = new CheckoutRequest();
        r.setIdKhachHang(idKhach);
        r.setTenNguoiNhan("Khách thử");
        r.setSoDienThoai(sdt);
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan(hinhThuc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(idSpct);
        it.setSoLuong(sl);
        r.setItems(List.of(it));
        return hoaDon.datHangOnline(r);
    }

    @Test
    @DisplayName("Khách đăng nhập hủy đơn của mình: Đã hủy, hoàn kho, lịch sử ghi lý do")
    void huyDonCuaMinh() {
        int tonTruoc = ton(1);
        HoaDonDto d = datDon(5, "0911000005", "COD", 1, 2);
        assertThat(ton(1)).isEqualTo(tonTruoc - 2);
        HoaDonDto r = hoaDon.khachHuyDon(d.getId(), 5, null, LY_DO, null);
        assertThat(r.getTrangThaiCode()).isEqualTo(HoaDonTrangThai.DA_HUY);
        assertThat(ton(1)).isEqualTo(tonTruoc);
        String ghiChu = jdbc.queryForObject("SELECT TOP 1 ghi_chu FROM lich_su_hoa_don WHERE id_hoa_don = ? ORDER BY id_lich_su DESC", String.class, d.getId());
        assertThat(ghiChu).contains("Khách hủy đơn").contains(LY_DO);
    }

    @Test
    @DisplayName("Khách chưa đăng nhập hủy bằng đúng SĐT đặt hàng; sai SĐT / sai khách thì không thấy đơn")
    void chuDon() {
        int id = idHd("HD005");    // đơn online Chờ xác nhận của khách 5, SĐT 0911000005
        assertThatThrownBy(() -> hoaDon.khachHuyDon(id, 4, null, LY_DO, null)).hasMessage("Không tìm thấy đơn hàng của bạn.");
        assertThatThrownBy(() -> hoaDon.khachHuyDon(id, null, "0999999999", LY_DO, null)).hasMessage("Không tìm thấy đơn hàng của bạn.");
        assertThatThrownBy(() -> hoaDon.khachHuyDon(id, null, null, LY_DO, null)).hasMessage("Không tìm thấy đơn hàng của bạn.");
        assertThatThrownBy(() -> hoaDon.khachHuyDon(999999, null, "0911000005", LY_DO, null)).hasMessage("Không tìm thấy đơn hàng của bạn.");
        assertThat(hoaDon.khachHuyDon(id, null, " 0911000005 ", "Khác", "Đặt trùng").getTrangThaiCode()).isEqualTo(HoaDonTrangThai.DA_HUY);
    }

    @Test
    @DisplayName("Đơn Đã xác nhận / Đang giao / Hoàn thành và hóa đơn tại quầy: khách không tự hủy được")
    void khongHuyDuoc() {
        HoaDonDto d = datDon(5, "0911000005", "COD", 1, 1);
        hoaDon.xacNhan(d.getId(), 1);
        assertThatThrownBy(() -> hoaDon.khachHuyDon(d.getId(), 5, null, LY_DO, null)).hasMessageContaining("không tự hủy được");
        assertThatThrownBy(() -> hoaDon.khachHuyDon(idHd("HD003"), 3, null, LY_DO, null)).hasMessageContaining("không tự hủy được");
        assertThatThrownBy(() -> hoaDon.khachHuyDon(idHd("HD001"), 1, null, LY_DO, null)).hasMessage("Không tìm thấy đơn hàng của bạn.");
    }

    @Test
    @DisplayName("Lý do sai bị từ chối, đơn giữ nguyên Chờ xác nhận")
    void lyDoSai() {
        int id = idHd("HD005");
        assertThatThrownBy(() -> hoaDon.khachHuyDon(id, 5, null, "tự bịa", null)).hasMessageContaining("Chọn lý do");
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM hoa_don WHERE id_hoa_don = ?", Integer.class, id)).isZero();
    }

    @Test
    @DisplayName("Đơn chuyển khoản đã được xác nhận nhận tiền nhưng chưa xác nhận đơn: hủy thì dòng thanh toán thành Hoàn tiền")
    void canHoanTien() {
        HoaDonDto d = datDon(5, "0911000005", "BANK", 2, 1);
        int idTt = jdbc.queryForObject("SELECT id_thanh_toan FROM thanh_toan_hoa_don WHERE id_hoa_don = ?", Integer.class, d.getId());
        hoaDon.xacNhanThanhToan(idTt, "GD123", 1);
        hoaDon.khachHuyDon(d.getId(), 5, null, "Tìm được giá tốt hơn", null);
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM thanh_toan_hoa_don WHERE id_thanh_toan = ?", Integer.class, idTt))
                .isEqualTo(3);    // ThanhToanHoaDon.HOAN_TIEN
    }
}
