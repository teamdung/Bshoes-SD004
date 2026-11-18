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

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #162 UC-AD-96: ghi lần giao thất bại, giao lại tối đa 3 lần; lần 3 hoặc khách từ chối nhận → Đang hoàn hàng.
 * Chạy: ./mvnw test -Dtest=GiaoThatBaiDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class GiaoThatBaiDbIT {

    private static final int NV = 3;
    private static final int BT = 15;

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int ton() {
        em.flush();
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, BT);
    }

    /** Đơn online COD 1 đôi, đã xác nhận và đang giao. */
    private HoaDonDto donDangGiao() {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách Giao Thất Bại");
        r.setSoDienThoai("0911620162");
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan("COD");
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
    @DisplayName("đơn chưa Đang giao → từ chối; lý do sai / Khác không ghi chú / hẹn ngày đã qua → báo lỗi")
    void chan() {
        HoaDonDto d = donDangGiao();
        assertThatThrownBy(() -> hoaDon.giaoThatBai(d.getId(), "LY_DO_LA", null, null, NV)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHAC, " ", null, NV)).hasMessage("Ghi rõ lý do khác.");
        assertThatThrownBy(() -> hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.HEN_NGAY_KHAC, null, LocalDate.now().minusDays(1), NV))
                .isInstanceOf(IllegalArgumentException.class);
        hoaDon.daGiao(d.getId(), NV);
        assertThatThrownBy(() -> hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("thất bại 2 lần vẫn Đang giao (nhãn giao lại), giao lại thành công → Đã giao, thu COD, dòng thời gian 3 lần")
    void giaoLaiThanhCong() {
        HoaDonDto d = donDangGiao();
        HoaDonDto l1 = hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, "Gọi 3 lần", null, NV);
        assertThat(l1.getTrangThaiCode()).isEqualTo(DANG_GIAO);
        assertThat(l1.getSoLanGiaoThatBai()).isEqualTo(1);
        HoaDonDto l2 = hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.HEN_NGAY_KHAC, null, LocalDate.now().plusDays(2), NV);
        assertThat(l2.getTrangThaiCode()).isEqualTo(DANG_GIAO);
        assertThat(l2.getSoLanGiaoThatBai()).isEqualTo(2);
        assertThat(l2.getLanGiao().get(1).getNgayHenGiaoLai()).isEqualTo(LocalDate.now().plusDays(2).toString());

        HoaDonDto xong = hoaDon.daGiao(d.getId(), NV);
        assertThat(xong.getTrangThaiCode()).isEqualTo(DA_GIAO);
        assertThat(xong.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(xong.getLanGiao()).extracting(l -> l.getLanThu() + ":" + l.getKetQua() + ":" + l.getLyDo())
                .containsExactly("1:THAT_BAI:KHONG_NGHE_MAY", "2:THAT_BAI:HEN_NGAY_KHAC", "3:THANH_CONG:null");
        assertThat(xong.getLanGiao().get(0)).satisfies(l -> {
            assertThat(l.getLyDoText()).isEqualTo("Không nghe máy");
            assertThat(l.getGhiChu()).isEqualTo("Gọi 3 lần");
            assertThat(l.getNguoiGhi()).isNotBlank();
        });
        em.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lich_su_hoa_don WHERE id_hoa_don = ? AND ghi_chu LIKE N'Giao thất bại lần%'",
                Integer.class, d.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("lần thất bại thứ 3 → Đang hoàn hàng, tồn kho chưa cộng lại")
    void lanThuBa() {
        HoaDonDto d = donDangGiao();
        int tonSauDat = ton();
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_LIEN_LAC_DUOC, null, null, NV);
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV);
        HoaDonDto l3 = hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV);
        assertThat(l3.getTrangThaiCode()).isEqualTo(DANG_HOAN_HANG);
        assertThat(l3.getSoLanGiaoThatBai()).isEqualTo(3);
        assertThat(ton()).isEqualTo(tonSauDat);
        assertThatThrownBy(() -> hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("khách từ chối nhận ngay lần đầu → Đang hoàn hàng")
    void tuChoiNhan() {
        HoaDonDto d = donDangGiao();
        assertThat(hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV).getTrangThaiCode())
                .isEqualTo(DANG_HOAN_HANG);
    }

    @Test
    @DisplayName("#161: đơn có lần giao thất bại đang chờ giao lại → job không tự hoàn thành, không vào danh sách đối soát")
    void jobBoQuaDonGiaoThatBai() {
        HoaDonDto d = donDangGiao();
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV);
        em.flush();
        jdbc.update("UPDATE lich_su_hoa_don SET thoi_gian_thay_doi = DATEADD(day, -10, GETDATE()) WHERE id_hoa_don = ? AND trang_thai_moi = 2", d.getId());
        Instant moc = Instant.now().minusSeconds(7L * 24 * 3600);
        hoaDon.tuHoanThanhDonDaGiao(moc);
        assertThat(hoaDon.findById(d.getId()).getTrangThaiCode()).isEqualTo(DANG_GIAO);
        assertThat(hoaDon.canDoiSoat(moc)).noneMatch(x -> x.getId().equals(d.getId()));
    }
}
