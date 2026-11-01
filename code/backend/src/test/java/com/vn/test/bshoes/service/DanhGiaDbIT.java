package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UC-AD-44 trên SQL Server thật: chỉ người đã mua (đơn Hoàn thành) đánh giá được, mỗi dòng một lần;
 * đánh giá bị ẩn không tính vào điểm trung bình. Chạy:
 * {@code ./mvnw test -Dtest=DanhGiaDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class DanhGiaDbIT {

    @Autowired DanhGiaService danhGia;
    @Autowired JdbcTemplate jdbc;

    /** Dòng hóa đơn Hoàn thành chưa có đánh giá (seed để trống đúng một dòng): [idHdct, idKhach, idSanPham]. */
    private int[] dongChuaDanhGia() {
        Map<String, Object> r = jdbc.queryForMap("SELECT TOP 1 c.id_hoa_don_chi_tiet, h.id_khach_hang, v.id_san_pham "
                + "FROM hoa_don_chi_tiet c JOIN hoa_don h ON h.id_hoa_don = c.id_hoa_don "
                + "JOIN san_pham_chi_tiet v ON v.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet "
                + "WHERE h.trang_thai = 3 AND h.id_khach_hang IS NOT NULL "
                + "AND NOT EXISTS (SELECT 1 FROM danh_gia d WHERE d.id_hoa_don_chi_tiet = c.id_hoa_don_chi_tiet)");
        return new int[]{(Integer) r.get("id_hoa_don_chi_tiet"), (Integer) r.get("id_khach_hang"), (Integer) r.get("id_san_pham")};
    }

    private static DanhGiaService.GuiRequest req(int idHdct, int sao) {
        return new DanhGiaService.GuiRequest(idHdct, sao, "Giày đẹp", List.of());
    }

    @Test
    @DisplayName("Khách đánh giá dòng của đơn Hoàn thành; gửi lần hai bị chặn; hiện trong tab Đơn hàng")
    void guiMotLan() {
        int[] d = dongChuaDanhGia();
        long truoc = danhGia.theoSanPham(d[2], null, false).soLuot();
        DanhGiaService.DanhGiaCuaToi kq = danhGia.gui(d[1], req(d[0], 4));
        assertThat(kq.soSao()).isEqualTo(4);
        assertThat(danhGia.theoSanPham(d[2], null, false).soLuot()).isEqualTo(truoc + 1);
        assertThat(danhGia.dongCuaToi(d[1])).anyMatch(x -> x.idHoaDonChiTiet() == d[0] && x.danhGia() != null && x.danhGia().soSao() == 4);
        assertThatThrownBy(() -> danhGia.gui(d[1], req(d[0], 5))).hasMessageContaining("đã đánh giá");
    }

    @Test
    @DisplayName("Khách chưa mua (dòng của khách khác) hoặc đơn chưa Hoàn thành không gửi được")
    void chuaMua() {
        int[] d = dongChuaDanhGia();
        int khachKhac = jdbc.queryForObject("SELECT TOP 1 id_khach_hang FROM khach_hang WHERE id_khach_hang <> ?", Integer.class, d[1]);
        assertThatThrownBy(() -> danhGia.gui(khachKhac, req(d[0], 5))).hasMessageContaining("chưa mua");
        int idHd = jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don_chi_tiet WHERE id_hoa_don_chi_tiet = ?", Integer.class, d[0]);
        jdbc.update("UPDATE hoa_don SET trang_thai = 2 WHERE id_hoa_don = ?", idHd);
        assertThatThrownBy(() -> danhGia.gui(d[1], req(d[0], 5))).hasMessageContaining("Hoàn thành");
        assertThatThrownBy(() -> danhGia.gui(d[1], req(999999, 5))).hasMessageContaining("chưa mua");
    }

    @Test
    @DisplayName("Ẩn đánh giá: không hiện, không tính vào điểm trung bình; hiện lại thì tính lại; shop trả lời")
    void anVaTraLoi() {
        int[] d = dongChuaDanhGia();
        DanhGiaService.DanhGiaCuaToi kq = danhGia.gui(d[1], req(d[0], 1));
        DanhGiaService.TomTat co = danhGia.theoSanPham(d[2], null, false);
        danhGia.an(kq.id(), true, "Ngôn từ không phù hợp");
        DanhGiaService.TomTat an = danhGia.theoSanPham(d[2], null, false);
        assertThat(an.soLuot()).isEqualTo(co.soLuot() - 1);
        assertThat(an.ds()).noneMatch(x -> x.id().equals(kq.id()));
        if (an.soLuot() > 0) assertThat(an.trungBinh()).isGreaterThan(co.trungBinh());
        assertThat(danhGia.tongHop()).noneMatch(t -> t.idSanPham() == d[2] && t.soLuot() == co.soLuot());
        assertThatThrownBy(() -> danhGia.an(kq.id(), true, " ")).hasMessageContaining("lý do");
        danhGia.an(kq.id(), false, null);
        assertThat(danhGia.theoSanPham(d[2], null, false).soLuot()).isEqualTo(co.soLuot());
        DanhGiaService.DanhGiaQl tl = danhGia.traLoi(kq.id(), "Cảm ơn bạn, shop sẽ cải thiện.", "Dũng");
        assertThat(tl.traLoi()).startsWith("Cảm ơn");
        assertThat(danhGia.theoSanPham(d[2], 1, false).ds()).anyMatch(x -> x.id().equals(kq.id()) && x.traLoi() != null);
    }
}
