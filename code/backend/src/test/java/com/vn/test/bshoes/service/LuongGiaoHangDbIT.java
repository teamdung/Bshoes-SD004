package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.LichSuTrangThaiDto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #188: luồng 6 bước Chờ xác nhận → Đã xác nhận → Đang xử lý → Đang giao → Đã giao → Hoàn thành.
 * Chạy: ./mvnw test -Dtest=LuongGiaoHangDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class LuongGiaoHangDbIT {

    private static final int NV = 3;
    private static final int BT = 15;

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int ton() {
        em.flush();
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, BT);
    }

    private HoaDonDto donCod() {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách Luồng Giao");
        r.setSoDienThoai("0911880188");
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan("COD");
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        return hoaDon.datHangOnline(r);
    }

    @Test
    @DisplayName("đi đủ 6 bước: Đã giao thu COD nhưng chưa Hoàn thành; lịch sử có mã NV, ghi chú tự nhập; không nhảy cóc")
    void duSauBuoc() {
        HoaDonDto d = donCod();
        hoaDon.xacNhan(d.getId(), NV, null);
        assertThatThrownBy(() -> hoaDon.dangGiao(d.getId(), NV, null)).isInstanceOf(IllegalStateException.class);
        assertThat(hoaDon.xuLy(d.getId(), NV, "Đóng gói xong").getTrangThai()).isEqualTo("Đang xử lý");
        hoaDon.dangGiao(d.getId(), NV, null);
        assertThatThrownBy(() -> hoaDon.hoanThanh(d.getId(), NV, null)).isInstanceOf(IllegalStateException.class);
        HoaDonDto giao = hoaDon.daGiao(d.getId(), NV, null);
        assertThat(giao.getTrangThaiCode()).isEqualTo(DA_GIAO);
        assertThat(giao.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(hoaDon.hoanThanh(d.getId(), NV, null).getTrangThaiCode()).isEqualTo(HOAN_THANH);

        List<LichSuTrangThaiDto> ls = hoaDon.lichSu(d.getId());
        assertThat(ls).extracting(l -> l.trangThaiCu() + ">" + l.trangThaiMoi()).containsSubsequence("0>1", "1>8", "8>2", "2>9", "9>3");
        assertThat(ls).filteredOn(l -> l.trangThaiMoi() == DANG_XU_LY).singleElement()
                .satisfies(l -> { assertThat(l.moTa()).isEqualTo("Đóng gói xong"); assertThat(l.maNhanVien()).isNotBlank(); });
    }

    @Test
    @DisplayName("Đang xử lý vẫn hủy được, hoàn tồn kho")
    void huyKhiDangXuLy() {
        int truoc = ton();
        HoaDonDto d = donCod();
        hoaDon.xacNhan(d.getId(), NV);
        assertThatThrownBy(() -> hoaDon.xuLy(d.getId(), NV, "x".repeat(256))).hasMessage("Ghi chú tối đa 255 ký tự.");
        hoaDon.xuLy(d.getId(), NV, null);
        assertThat(ton()).isEqualTo(truoc - 1);
        assertThat(hoaDon.huy(d.getId(), NV).getTrangThaiCode()).isEqualTo(DA_HUY);
        assertThat(ton()).isEqualTo(truoc);
    }

    @Test
    @DisplayName("Đã giao quá N ngày → job tự Hoàn thành; chưa đủ ngày thì giữ Đã giao; khách bấm đã nhận → Hoàn thành")
    void tuHoanThanhSauDaGiao() {
        HoaDonDto a = donCod(), b = donCod();
        for (HoaDonDto d : List.of(a, b)) {
            hoaDon.xacNhan(d.getId(), NV);
            hoaDon.xuLy(d.getId(), NV, null);
            hoaDon.dangGiao(d.getId(), NV);
            hoaDon.daGiao(d.getId(), NV);
        }
        em.flush();
        jdbc.update("UPDATE lich_su_hoa_don SET thoi_gian_thay_doi = DATEADD(day, -10, SYSUTCDATETIME()) WHERE id_hoa_don = ? AND trang_thai_moi = 9", a.getId());
        hoaDon.tuHoanThanhDonDaGiao(Instant.now().minusSeconds(7L * 24 * 3600));
        em.clear();
        assertThat(hoaDon.findById(a.getId()).getTrangThaiCode()).isEqualTo(HOAN_THANH);
        assertThat(hoaDon.findById(b.getId()).getTrangThaiCode()).isEqualTo(DA_GIAO);

        assertThat(hoaDon.khachNhanHang(b.getId(), "0911880188").getTrangThaiCode()).isEqualTo(HOAN_THANH);
    }
}
