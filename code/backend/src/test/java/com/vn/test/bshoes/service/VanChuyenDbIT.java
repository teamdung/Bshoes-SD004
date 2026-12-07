package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.ThanhToanRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UC-AD-91 trên SQL Server thật: đơn giao tạo tại quầy chọn hãng vận chuyển → server tự báo giá lại,
 * lưu hãng + phí + ngày giao dự kiến; hãng không giao được tới địa chỉ thì không tạo được đơn.
 * Chạy: {@code ./mvnw test -Dtest=VanChuyenDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class VanChuyenDbIT {

    private static final int NV = 3;
    private static final int TP_HCM = 79, PHUONG_SAI_GON = 26740;

    @Autowired HoaDonService hoaDon;
    @Autowired VanChuyenService vanChuyen;
    @Autowired JdbcTemplate jdbc;
    @PersistenceContext EntityManager em;

    private HoaDonDto donHaiDoi() {
        HoaDonDto hd = hoaDon.createEmpty(NV);
        AddItemRequest a = new AddItemRequest();
        a.setIdSanPhamChiTiet(15);
        a.setSoLuong(2);
        return hoaDon.addItem(hd.getId(), a);
    }

    private ThanhToanRequest giao(String hang, int maTinh, int maPhuong) {
        ThanhToanRequest r = new ThanhToanRequest();
        r.setIdNhanVien(NV);
        r.setGiaoHang(true);
        r.setTenNguoiNhan("Nguyễn Văn Nhận");
        r.setSoDienThoai("0912345678");
        r.setDiaChi("12 Lê Lợi, Phường Sài Gòn, Thành phố Hồ Chí Minh");
        r.setPhuongThucThanhToan("Tiền mặt");
        r.setMaTinh(maTinh);
        r.setMaPhuong(maPhuong);
        r.setHangVanChuyen(hang);
        return r;
    }

    @Test
    @DisplayName("Giao TP.HCM qua GHN: phí = báo giá server (2 đôi, liên miền, bảo hiểm), lưu hãng + ngày giao")
    void ghnTpHcm() {
        HoaDonDto hd = donHaiDoi();
        BigDecimal tamTinh = hd.getTongTien();
        VanChuyenService.BaoGia bg = vanChuyen.chon("GHN", TP_HCM, PHUONG_SAI_GON, tamTinh, 2);

        HoaDonDto xong = hoaDon.thanhToan(hd.getId(), giao("GHN", TP_HCM, PHUONG_SAI_GON));
        assertThat(xong.getPhiShip()).isEqualByComparingTo(bg.phi());
        assertThat(xong.getDonViVanChuyen()).isEqualTo("GHN");
        assertThat(xong.getNgayGiaoDuKien()).isEqualTo(bg.ngayGiaoDuKien().toString());

        em.flush();      // ghi JPA xuống trước khi đọc bằng JDBC trong cùng transaction
        Map<String, Object> dong = jdbc.queryForMap("SELECT don_vi_van_chuyen, phi_ship FROM hoa_don WHERE id_hoa_don = ?", hd.getId());
        assertThat(dong.get("don_vi_van_chuyen")).isEqualTo("GHN");
        assertThat((BigDecimal) dong.get("phi_ship")).isEqualByComparingTo(bg.phi());
        // 2 đôi liên miền: 38.000 + 2 nấc 0,5 kg × 5.000 + bảo hiểm 0,5% giá trị đơn
        assertThat(bg.phi()).isGreaterThanOrEqualTo(new BigDecimal("48000"));
    }

    @Test
    @DisplayName("Grab Express tới TP.HCM (ngoài nội thành Hà Nội) → không tạo được đơn")
    void grabNgoaiVung() {
        HoaDonDto hd = donHaiDoi();
        assertThatThrownBy(() -> hoaDon.thanhToan(hd.getId(), giao("GRAB", TP_HCM, PHUONG_SAI_GON)))
                .hasMessageContaining("không giao được");
    }
}
