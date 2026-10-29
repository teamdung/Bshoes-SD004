package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.BienTheDto;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.KhoDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-AD-58 trên SQL Server thật (trigger TR_spct_bien_dong_ton, SESSION_CONTEXT). Chạy:
 * <pre>./mvnw test -Dtest=KhoDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT</pre>
 * Mỗi test rollback.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class KhoDbIT {

    private static final int NV = 1;

    @Autowired KhoService kho;
    @Autowired SanPhamChiTietService bienThe;
    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;

    private int id(String sku) {
        return jdbc.queryForObject("SELECT id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE sku = ?", Integer.class, sku);
    }

    private int ton(int id) {
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, id);
    }

    private int tongBienDong(int id) {
        return jdbc.queryForObject("SELECT ISNULL(SUM(so_luong_thay_doi), 0) FROM bien_dong_ton_kho WHERE id_san_pham_chi_tiet = ?", Integer.class, id);
    }

    @Test
    @DisplayName("Dữ liệu seed: mọi biến thể có tổng biến động = tồn hiện tại (tồn ban đầu do trigger ghi)")
    void seedKhop() {
        Integer lech = jdbc.queryForObject(
                "SELECT COUNT(*) FROM san_pham_chi_tiet s WHERE s.so_luong_ton <> " +
                "(SELECT ISNULL(SUM(b.so_luong_thay_doi), 0) FROM bien_dong_ton_kho b WHERE b.id_san_pham_chi_tiet = s.id_san_pham_chi_tiet)",
                Integer.class);
        assertThat(lech).isZero();
    }

    @Test
    @DisplayName("Phiếu nhập: cộng tồn, mã PN, giá nhập, lịch sử loại NHAP kèm mã phiếu và người nhập")
    void phieuNhap() {
        int a = id("AF1-WHT-40"), b = id("NB530-GRY-41");
        int tonA = ton(a), tonB = ton(b);
        KhoDto.PhieuNhap p = kho.taoPhieuNhap(new KhoDto.PhieuNhapRequest("Hàng về đợt 1", List.of(
                new KhoDto.DongNhap(a, 10, new BigDecimal("1500000")),
                new KhoDto.DongNhap(b, 4, null),
                new KhoDto.DongNhap(a, 2, null))), NV, "Nguyễn Đình Dũng");

        assertThat(p.getMa()).matches("PN\\d{5}");
        assertThat(p.getTongSoLuong()).isEqualTo(16);
        assertThat(p.getTongTien()).isEqualByComparingTo("18000000");   // 12 × 1.500.000 (dòng gộp lấy giá có)
        assertThat(p.getDong()).hasSize(2);
        assertThat(ton(a)).isEqualTo(tonA + 12);
        assertThat(ton(b)).isEqualTo(tonB + 4);
        assertThat(jdbc.queryForObject("SELECT gia_nhap FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", BigDecimal.class, a))
                .isEqualByComparingTo("1500000");

        KhoDto.LichSuTon ls = kho.lichSuTon(a);
        KhoDto.BienDong moi = ls.getDong().get(0);
        assertThat(moi.getLoai()).isEqualTo("NHAP");
        assertThat(moi.getSoLuongThayDoi()).isEqualTo(12);
        assertThat(moi.getThamChieu()).isEqualTo(p.getMa());
        assertThat(moi.getNguoi()).isEqualTo("Nguyễn Đình Dũng");
        assertThat(ls.isKhop()).isTrue();
        assertThat(kho.danhSachPhieuNhap(10).get(0).getMa()).isEqualTo(p.getMa());
    }

    @Test
    @DisplayName("Ngữ cảnh được xóa sau phiếu nhập: lần trừ tồn sau đó ghi XUAT, không bị ghi nhầm NHAP")
    void nguCanhKhongRo() {
        int a = id("CON-WHT-40");
        kho.taoPhieuNhap(new KhoDto.PhieuNhapRequest(null, List.of(new KhoDto.DongNhap(a, 3, null))), NV, "NV test");
        jdbc.update("UPDATE san_pham_chi_tiet SET so_luong_ton = so_luong_ton - 1 WHERE id_san_pham_chi_tiet = ?", a);
        KhoDto.BienDong moi = kho.lichSuTon(a).getDong().get(0);
        assertThat(moi.getLoai()).isEqualTo("XUAT");
        assertThat(moi.getThamChieu()).isNull();
        assertThat(moi.getNguoi()).isNull();
    }

    @Test
    @DisplayName("Bán tại quầy rồi bỏ dòng: XUAT rồi HOAN; trừ tồn có điều kiện vẫn chặn đúng khi hết hàng (trigger không làm sai số dòng)")
    void banVaHoan() {
        int a = id("MER-RED-42");
        int tonA = ton(a);
        HoaDonDto hd = hoaDon.createEmpty(NV);
        AddItemRequest r = new AddItemRequest();
        r.setIdSanPhamChiTiet(a);
        r.setSoLuong(2);
        hd = hoaDon.addItem(hd.getId(), r);
        assertThat(ton(a)).isEqualTo(tonA - 2);
        hoaDon.removeItem(hd.getChiTiet().get(0).getId());
        assertThat(ton(a)).isEqualTo(tonA);

        List<KhoDto.BienDong> ds = kho.lichSuTon(a).getDong();
        assertThat(ds.get(0).getLoai()).isEqualTo("HOAN");
        assertThat(ds.get(1).getLoai()).isEqualTo("XUAT");
        assertThat(tongBienDong(a)).isEqualTo(ton(a));

        // trừ quá tồn: UPDATE có điều kiện phải trả về 0 dòng dù trigger có chạy
        int soDong = jdbc.update("UPDATE san_pham_chi_tiet SET so_luong_ton = so_luong_ton - ? WHERE id_san_pham_chi_tiet = ? AND so_luong_ton >= ?",
                tonA + 1, a, tonA + 1);
        assertThat(soDong).isZero();
    }

    @Test
    @DisplayName("Sửa tồn trực tiếp ghi DIEU_CHINH; tồn tối thiểu đưa biến thể vào danh sách sắp hết")
    void dieuChinhVaSapHet() {
        int a = id("AJ1-BLK-41");
        BienTheDto v = bienThe.findById(a);
        v.setTon(3);
        v.setTonToiThieu(5);
        bienThe.update(a, v, "Người sửa");
        KhoDto.BienDong moi = kho.lichSuTon(a).getDong().get(0);
        assertThat(moi.getLoai()).isEqualTo("DIEU_CHINH");
        assertThat(moi.getNguoi()).isEqualTo("Người sửa");
        assertThat(kho.sapHet()).extracting(KhoDto.SapHet::getIdSanPhamChiTiet).contains(a);

        v.setTonToiThieu(2);
        bienThe.update(a, v, null);
        assertThat(kho.sapHet()).extracting(KhoDto.SapHet::getIdSanPhamChiTiet).doesNotContain(a);
        // biến thể đặt trước (tồn 0) không bị coi là sắp hết
        assertThat(kho.sapHet()).extracting(KhoDto.SapHet::getSku).noneMatch(s -> s.startsWith("CLIFTON9"));
    }

    @Test
    @DisplayName("Nhập hàng cho biến thể Đặt trước (tồn 0) chuyển sang Đang bán")
    void nhapMoBan() {
        int a = id("CLIFTON9-ORG-40");
        kho.taoPhieuNhap(new KhoDto.PhieuNhapRequest(null, List.of(new KhoDto.DongNhap(a, 5, null))), NV, null);
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, a)).isEqualTo(1);
    }
}
