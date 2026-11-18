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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #166 UC-MH-04: khách boom hàng — đếm theo tài khoản và SĐT nhận; đạt ngưỡng (2) thì không cho COD (server kiểm tra);
 * lỗi shop không đếm; quản lý gỡ hạn chế (đặt lại bộ đếm), nhân viên thường không gỡ được.
 * Chạy: ./mvnw test -Dtest=BoomHangDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class BoomHangDbIT {

    private static final int ADMIN = 1, MANAGER = 2, STAFF = 3;
    private static final String SDT = "0911660166";

    @Autowired HoaDonService hoaDon;
    @Autowired BoomHangService boom;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private CheckoutRequest dat(Integer idKhach, String sdt, String ht) {
        CheckoutRequest r = new CheckoutRequest();
        r.setIdKhachHang(idKhach);
        r.setTenNguoiNhan("Khách Boom");
        r.setSoDienThoai(sdt);
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan(ht);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(15);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        return r;
    }

    /** Đặt COD, giao thất bại tới khi hoàn hàng với lý do cho trước. */
    private HoaDonDto donBoom(Integer idKhach, String sdt, String lyDo) {
        HoaDonDto d = hoaDon.datHangOnline(dat(idKhach, sdt, "COD"));
        hoaDon.xacNhan(d.getId(), STAFF);
        hoaDon.xuLy(d.getId(), STAFF, null);
        hoaDon.dangGiao(d.getId(), STAFF);
        HoaDonDto x = null;
        for (int i = 0; i < 3 && (x == null || x.getTrangThaiCode() == 2); i++) {
            x = hoaDon.giaoThatBai(d.getId(), lyDo, "KHAC".equals(lyDo) ? "ghi chú" : null, null, STAFF);
        }
        em.flush();
        return x;
    }

    @Test
    @DisplayName("2 đơn từ chối nhận / không nghe máy theo SĐT (vãng lai) → chặn COD kể cả gọi thẳng service; chuyển khoản vẫn đặt được")
    void chanCodTheoSdt() {
        donBoom(null, SDT, GiaoHangLyDo.TU_CHOI_NHAN);
        assertThat(boom.dem(null, SDT)).isEqualTo(1);
        assertThat(boom.chanCod(null, SDT)).isFalse();
        donBoom(null, SDT, GiaoHangLyDo.KHONG_NGHE_MAY);
        assertThat(boom.dem(null, SDT)).isEqualTo(2);
        assertThat(boom.chanCod(null, SDT)).isTrue();

        assertThatThrownBy(() -> hoaDon.datHangOnline(dat(null, SDT, "COD")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("2 đơn không nhận hàng");
        assertThatThrownBy(() -> hoaDon.datHangOnline(dat(null, SDT, null))).isInstanceOf(IllegalStateException.class);
        HoaDonDto ck = hoaDon.datHangOnline(dat(null, SDT, "BANK"));
        assertThat(ck.getSoLanBoom()).isEqualTo(2);                        // cảnh báo ở màn xác nhận đơn
        assertThat(hoaDon.datHangOnline(dat(null, "0911660199", "COD")).getSoLanBoom()).isZero();
    }

    @Test
    @DisplayName("giao thất bại do lỗi shop (sai địa chỉ, khác) không bị đếm")
    void loiShopKhongDem() {
        donBoom(null, SDT, GiaoHangLyDo.SAI_DIA_CHI);
        donBoom(null, SDT, GiaoHangLyDo.KHAC);
        assertThat(boom.dem(null, SDT)).isZero();
    }

    @Test
    @DisplayName("đếm theo tài khoản khách dù mỗi đơn giao SĐT khác; đổi VNPay sang COD cũng bị chặn")
    void theoTaiKhoan() {
        donBoom(1, "0911660101", GiaoHangLyDo.TU_CHOI_NHAN);
        donBoom(1, "0911660102", GiaoHangLyDo.KHONG_LIEN_LAC_DUOC);
        assertThat(boom.dem(1, null)).isEqualTo(2);
        assertThatThrownBy(() -> hoaDon.datHangOnline(dat(1, "0911660103", "COD"))).isInstanceOf(IllegalStateException.class);
        HoaDonDto vnpay = hoaDon.datHangOnline(dat(1, "0911660103", "VNPAY"));
        assertThatThrownBy(() -> hoaDon.doiSangCod(vnpay.getId(), "0911660103")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("nhân viên thường không gỡ được; quản lý gỡ → đặt lại bộ đếm, ghi nhật ký; boom lại đủ ngưỡng thì chặn lại")
    void goHanChe() {
        donBoom(1, "0911660101", GiaoHangLyDo.TU_CHOI_NHAN);
        donBoom(1, "0911660102", GiaoHangLyDo.TU_CHOI_NHAN);
        assertThat(boom.chanCod(1, null)).isTrue();
        assertThatThrownBy(() -> boom.goHanChe(1, STAFF)).hasMessageContaining("Chỉ quản lý");

        boom.goHanChe(1, MANAGER);
        em.flush();
        assertThat(boom.dem(1, null)).isZero();
        assertThat(boom.chanCod(1, null)).isFalse();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM nhat_ky_thao_tac WHERE hanh_dong = 'GO_HAN_CHE_COD'", Integer.class)).isPositive();
        hoaDon.datHangOnline(dat(1, "0911660104", "COD"));                // COD lại được

        donBoom(1, "0911660105", GiaoHangLyDo.TU_CHOI_NHAN);
        donBoom(1, "0911660106", GiaoHangLyDo.TU_CHOI_NHAN);
        assertThat(boom.chanCod(1, null)).isTrue();
        boom.goHanChe(1, ADMIN);
    }
}
