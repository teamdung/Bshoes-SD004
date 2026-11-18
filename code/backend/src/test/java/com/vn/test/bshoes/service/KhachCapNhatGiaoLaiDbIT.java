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

import java.time.LocalDate;
import java.util.List;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #163 UC-AD-97: thông báo khách sau mỗi lần giao thất bại; khách tự cập nhật SĐT / địa chỉ (giữ tỉnh) / ngày hẹn.
 * Chạy: ./mvnw test -Dtest=KhachCapNhatGiaoLaiDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class KhachCapNhatGiaoLaiDbIT {

    private static final int NV = 3;
    private static final String SDT = "0911630163";

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private HoaDonDto donDangGiao(Integer idKhach) {
        CheckoutRequest r = new CheckoutRequest();
        r.setIdKhachHang(idKhach);
        r.setTenNguoiNhan("Khách Cập Nhật");
        r.setSoDienThoai(SDT);
        r.setDiaChi("1 Tây Sơn, Phường Kim Liên, Thành phố Hà Nội");
        r.setHinhThucThanhToan("COD");
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(15);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        HoaDonDto d = hoaDon.datHangOnline(r);
        hoaDon.xacNhan(d.getId(), NV);
        hoaDon.xuLy(d.getId(), NV, null);
        return hoaDon.dangGiao(d.getId(), NV);
    }

    private int so(String sql, Object... a) {
        em.flush();
        return jdbc.queryForObject(sql, Integer.class, a);
    }

    @Test
    @DisplayName("khách có tài khoản nhận thông báo sau mỗi lần giao thất bại (lý do, số lần còn lại); lần cuối báo hoàn hàng")
    void thongBao() {
        HoaDonDto d = donDangGiao(1);
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV);
        assertThat(so("SELECT COUNT(*) FROM thong_bao WHERE id_hoa_don = ? AND tieu_de LIKE N'%giao không thành công (lần 1)%' "
                + "AND noi_dung LIKE N'%Không nghe máy%' AND noi_dung LIKE N'%còn 2 lần%'", d.getId())).isEqualTo(1);
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV);
        assertThat(so("SELECT COUNT(*) FROM thong_bao WHERE id_hoa_don = ? AND tieu_de LIKE N'%hoàn về cửa hàng%'", d.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("vãng lai xác thực bằng SĐT đơn: sửa SĐT, địa chỉ cụ thể (giữ tỉnh), ngày hẹn → lịch sử + cờ 'khách đã cập nhật'")
    void capNhat() {
        HoaDonDto d = donDangGiao(null);
        assertThatThrownBy(() -> hoaDon.khachCapNhatGiaoLai(d.getId(), null, SDT, "0912345678", null, null))
                .isInstanceOf(IllegalStateException.class);                       // chưa có lần thất bại
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.SAI_DIA_CHI, null, null, NV);

        assertThatThrownBy(() -> hoaDon.khachCapNhatGiaoLai(d.getId(), null, "0999999999", "0912345678", null, null))
                .hasMessage("Không tìm thấy đơn hàng của bạn.");
        assertThatThrownBy(() -> hoaDon.khachCapNhatGiaoLai(d.getId(), 2, null, "0912345678", null, null))
                .hasMessage("Không tìm thấy đơn hàng của bạn.");
        assertThatThrownBy(() -> hoaDon.khachCapNhatGiaoLai(d.getId(), null, SDT, "12345", null, null))
                .hasMessage("Số điện thoại không hợp lệ.");
        assertThatThrownBy(() -> hoaDon.khachCapNhatGiaoLai(d.getId(), null, SDT, null, null, LocalDate.now().minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> hoaDon.khachCapNhatGiaoLai(d.getId(), null, SDT, SDT, null, null))
                .hasMessage("Bạn chưa thay đổi thông tin nào.");

        LocalDate hen = LocalDate.now().plusDays(1);
        HoaDonDto sau = hoaDon.khachCapNhatGiaoLai(d.getId(), null, SDT, "0912345678", "25 Láng Hạ, Phường Đống Đa", hen);
        assertThat(sau.getSoDienThoai()).isEqualTo("0912345678");
        assertThat(sau.getDiaChi()).isEqualTo("25 Láng Hạ, Phường Đống Đa, Thành phố Hà Nội");
        assertThat(sau.getKhachDaCapNhat()).isTrue();
        assertThat(sau.getLanGiao().get(0).getNgayHenGiaoLai()).isEqualTo(hen.toString());
        assertThat(sau.getLanGiao().get(0).getKhachCapNhat()).contains("SĐT", "địa chỉ", "hẹn giao");
        assertThat(sau.getPhiShip()).isEqualByComparingTo(d.getPhiShip());
        assertThat(sau.getTrangThaiCode()).isEqualTo(DANG_GIAO);
        assertThat(so("SELECT COUNT(*) FROM lich_su_hoa_don WHERE id_hoa_don = ? AND ghi_chu LIKE N'Khách đã cập nhật:%' AND nguoi_tao = N'Khách hàng'",
                d.getId())).isEqualTo(1);
        // lần thất bại mới → cờ về false tới khi khách cập nhật lại
        assertThat(hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV).getKhachDaCapNhat()).isFalse();
    }

    @Test
    @DisplayName("khách có tài khoản cập nhật bằng phiên; đơn đã chuyển hoàn hàng thì không sửa được")
    void taiKhoanVaHoanHang() {
        HoaDonDto d = donDangGiao(1);
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.HEN_NGAY_KHAC, null, null, NV);
        assertThat(hoaDon.khachCapNhatGiaoLai(d.getId(), 1, null, null, null, LocalDate.now().plusDays(2)).getKhachDaCapNhat()).isTrue();
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV);
        assertThatThrownBy(() -> hoaDon.khachCapNhatGiaoLai(d.getId(), 1, null, null, null, LocalDate.now().plusDays(3)))
                .hasMessageContaining("hoàn về cửa hàng");
    }
}
