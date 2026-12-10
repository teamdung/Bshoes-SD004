package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.CuaHangDto;
import com.vn.test.bshoes.dto.PosSanPhamDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-AD-78 trên SQL Server thật: lưới cửa hàng lọc / gom / xếp / cắt trang trong SQL, khớp với danh sách
 * biến thể {@code /store} trước đây. Chạy: {@code ./mvnw test -Dtest=CuaHangDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class CuaHangDbIT {

    @Autowired CuaHangService cuaHang;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    /** #274: hàng đặt trước chỉ ở khối "Sắp ra mắt" trước ngày dự kiến → đặt ngày ra sau hôm nay (rollback sau test). */
    @BeforeEach
    void ngayRaMatTuongLai() {
        jdbc.update("UPDATE san_pham_chi_tiet SET ngay_du_kien_ra_mat = DATEADD(DAY, 10 + id_san_pham, CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE)), "
                + "ngay_du_kien_co_hang = DATEADD(DAY, 10 + id_san_pham, CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE)) WHERE trang_thai = 3");
    }
    @Autowired SanPhamChiTietService bienThe;
    @Autowired SanPhamService sanPham;
    @PersistenceContext EntityManager em;

    private static CuaHangService.Loc loc(String phamVi, Integer danhMuc, String tuKhoa, String thuongHieu, String sapXep) {
        return new CuaHangService.Loc(phamVi, danhMuc, tuKhoa, thuongHieu, null, null, null, null, sapXep);
    }

    /** Đi hết các trang, gom mọi thẻ. */
    private List<CuaHangDto.TheMau> tatCaTrang(CuaHangService.Loc l) {
        List<CuaHangDto.TheMau> kq = new ArrayList<>();
        for (int t = 1; ; t++) {
            CuaHangDto.Trang<CuaHangDto.TheMau> tr = cuaHang.timMau(l, t, 48);
            kq.addAll(tr.noiDung());
            if (t * 48 >= tr.tong()) return kq;
        }
    }

    private static boolean dt(PosSanPhamDto v) {
        return Integer.valueOf(3).equals(v.getTrangThai());
    }

    private static Set<Integer> mau(Collection<PosSanPhamDto> ds) {
        return ds.stream().map(PosSanPhamDto::getIdSanPham).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Tất cả: đúng số mẫu bày (bỏ hàng đặt trước), mỗi mẫu một thẻ, 10 / trang")
    void tatCa() {
        List<PosSanPhamDto> store = bienThe.storeProducts();
        CuaHangDto.Trang<CuaHangDto.TheMau> tr = cuaHang.timMau(loc(null, null, null, null, null), 1, 10);
        assertThat(tr.noiDung()).hasSize(10);
        assertThat(tr.tong()).isEqualTo(mau(store.stream().filter(v -> !dt(v)).toList()).size());
        List<CuaHangDto.TheMau> het = tatCaTrang(loc(null, null, null, null, null));
        assertThat(het).hasSize((int) tr.tong());
        assertThat(het.stream().map(CuaHangDto.TheMau::idSanPham).distinct().count()).isEqualTo(tr.tong());
    }

    @Test
    @DisplayName("Một danh mục: gồm cả hàng đặt trước, mẫu mua được luôn đứng trước (UC-AD-77); giá tăng dần trong từng nhóm")
    void danhMuc() {
        List<PosSanPhamDto> running = bienThe.storeProducts().stream().filter(v -> Objects.equals(v.getIdLoaiSanPham(), 2)).toList();
        List<CuaHangDto.TheMau> ds = tatCaTrang(loc(null, 2, null, null, "gia-tang"));
        assertThat(ds).hasSize(mau(running).size());
        assertThat(ds).allMatch(t -> t.idLoaiSanPham() == 2);
        int dauDatTruoc = ds.indexOf(ds.stream().filter(t -> !t.coTheMua()).findFirst().orElseThrow());
        assertThat(ds.subList(0, dauDatTruoc)).allMatch(CuaHangDto.TheMau::coTheMua);
        assertThat(ds.subList(dauDatTruoc, ds.size())).noneMatch(CuaHangDto.TheMau::coTheMua).allMatch(CuaHangDto.TheMau::datTruoc);
        List<BigDecimal> gia = ds.subList(0, dauDatTruoc).stream().map(CuaHangDto.TheMau::giaTu).toList();
        assertThat(gia).isSortedAccordingTo(BigDecimal::compareTo);
    }

    @Test
    @DisplayName("Thẻ: đủ màu / size của mẫu, có ảnh; khoảng giá giaTu ≤ giaDen")
    void the() {
        // "41" khớp cả size 41 của mẫu Pegasus khác → lấy đúng mẫu theo tên
        CuaHangDto.TheMau t = cuaHang.timMau(loc(null, 2, "pegasus 41", null, null), 1, 10).noiDung().stream()
                .filter(x -> x.ten().equals("Nike Pegasus 41")).findFirst().orElseThrow();
        assertThat(t.maus()).hasSize(3);
        assertThat(t.sizes()).startsWith("39").endsWith("43");
        assertThat(t.anh()).isNotBlank();
        cuaHang.timMau(loc(null, null, null, null, null), 1, 48).noiDung()
                .forEach(x -> assertThat(x.giaTu()).isLessThanOrEqualTo(x.giaDen()));
    }

    @Test
    @DisplayName("Từ khóa không dấu, khớp từng từ; thương hiệu; không khớp → 0 mẫu")
    void tuKhoa() {
        assertThat(tatCaTrang(loc("tat-ca", null, "xanh duong", null, null)))
                .isNotEmpty().allMatch(t -> t.maus().stream().anyMatch(m -> m.startsWith("Xanh")) || t.ten().toLowerCase().contains("xanh"));
        assertThat(cuaHang.timMau(loc(null, null, "biti hunter", null, null), 1, 10).noiDung())
                .isNotEmpty().allMatch(t -> t.thuongHieu().equals("Biti's"));
        assertThat(tatCaTrang(loc(null, null, null, "Nike", null))).isNotEmpty().allMatch(t -> t.thuongHieu().equals("Nike"));
        assertThat(cuaHang.timMau(loc(null, null, "khongcotukhoanay", null, null), 1, 10).tong()).isZero();
        // ký tự đặc biệt của LIKE được thoát, không làm vỡ câu truy vấn
        assertThat(cuaHang.timMau(loc(null, null, "100%_[x]!", null, null), 1, 10).tong()).isZero();
    }

    @Test
    @DisplayName("Giá khuyến mãi tính ở server: mẫu trong chương trình đang chạy có giá Từ < giá gốc và tên chương trình")
    void khuyenMai() {
        List<CuaHangDto.TheMau> km = tatCaTrang(loc(null, null, null, null, "giam-sau")).stream()
                .filter(t -> t.tenChuongTrinh() != null).toList();
        assertThat(km).isNotEmpty().allMatch(t -> t.giaTu().compareTo(t.giaGoc()) < 0 && t.phanTramGiam() > 0);
    }

    @Test
    @DisplayName("Khối đặt trước: chỉ hàng đặt trước, sắp về sớm nhất trước, 5 / trang")
    void datTruoc() {
        CuaHangDto.Trang<CuaHangDto.TheMau> tr = cuaHang.timMau(loc("dat-truoc", null, null, null, "sap-ve"), 1, 5);
        List<PosSanPhamDto> dts = bienThe.storeProducts().stream().filter(CuaHangDbIT::dt).toList();
        assertThat(tr.tong()).isEqualTo(mau(dts).size());
        assertThat(tr.noiDung()).hasSizeLessThanOrEqualTo(5).allMatch(t -> !t.coTheMua() && t.ngayDuKienCoHang() != null);
        assertThat(tr.noiDung().stream().map(CuaHangDto.TheMau::ngayDuKienCoHang).toList()).isSorted();
        assertThat(cuaHang.tongQuan().soMauDatTruoc()).isEqualTo(mau(dts).size());
    }

    @Test
    @DisplayName("#274: tới / quá ngày dự kiến ra mắt → rời khối Sắp ra mắt (cả số đếm), về lưới sản phẩm chính")
    void quaNgayRaMat() {
        int truoc = (int) cuaHang.timMau(loc("dat-truoc", null, null, null, "sap-ve"), 1, 48).tong();
        int luoiTruoc = (int) cuaHang.timMau(loc(null, null, null, null, null), 1, 48).tong();
        List<Integer> sps = jdbc.queryForList("SELECT DISTINCT TOP 2 id_san_pham FROM san_pham_chi_tiet WHERE trang_thai = 3 ORDER BY id_san_pham", Integer.class);
        assertThat(sps).hasSize(2);
        // 1 mẫu đúng hôm nay, 1 mẫu đã qua
        jdbc.update("UPDATE san_pham_chi_tiet SET ngay_du_kien_ra_mat = CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE) WHERE trang_thai = 3 AND id_san_pham = ?", sps.get(0));
        jdbc.update("UPDATE san_pham_chi_tiet SET ngay_du_kien_ra_mat = DATEADD(DAY, -5, CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE)) WHERE trang_thai = 3 AND id_san_pham = ?", sps.get(1));
        CuaHangDto.Trang<CuaHangDto.TheMau> dt = cuaHang.timMau(loc("dat-truoc", null, null, null, "sap-ve"), 1, 48);
        assertThat(dt.tong()).isEqualTo(truoc - 2);
        assertThat(dt.noiDung()).noneMatch(t -> sps.contains(t.idSanPham()));
        assertThat(cuaHang.tongQuan().soMauDatTruoc()).isEqualTo(truoc - 2);
        List<CuaHangDto.TheMau> luoi = tatCaTrang(loc(null, null, null, null, null));
        assertThat(luoi).hasSize(luoiTruoc + 2);
        assertThat(luoi.stream().map(CuaHangDto.TheMau::idSanPham)).contains(sps.get(0), sps.get(1));
    }

    @Test
    @DisplayName("Trang vượt quá trang cuối → trả trang cuối; mỗi trang tối đa 48 thẻ")
    void trangCuoi() {
        CuaHangDto.Trang<CuaHangDto.TheMau> tr = cuaHang.timMau(loc(null, null, null, null, null), 99, 10);
        assertThat(tr.trang()).isEqualTo((int) ((tr.tong() + 9) / 10));
        assertThat(tr.noiDung()).isNotEmpty();
        // #250: dữ liệu mẫu có thể ít hơn 48 mẫu — mỗi trang tối đa 48 thẻ, không quá tổng số mẫu
        CuaHangDto.Trang<CuaHangDto.TheMau> lon = cuaHang.timMau(loc(null, null, null, null, null), 1, 5000);
        assertThat(lon.noiDung()).hasSize((int) Math.min(CuaHangService.MOI_TRANG_TOI_DA, lon.tong()));
    }

    @Test
    @DisplayName("Gợi ý: tối đa 6, tên bắt đầu bằng từ khóa trước; dưới 2 ký tự → rỗng")
    void goiY() {
        assertThat(cuaHang.goiY("p").sanPham()).isEmpty();
        List<CuaHangDto.TheMau> g = cuaHang.goiY("nike").sanPham();
        assertThat(g).hasSizeLessThanOrEqualTo(CuaHangService.GOI_Y_TOI_DA).isNotEmpty();
        assertThat(g.get(0).ten().toLowerCase()).startsWith("nike");
        // UC-AD-81: gợi ý thương hiệu + loại giày
        CuaHangDto.GoiY bitis = cuaHang.goiY("biti");
        assertThat(bitis.thuongHieu()).extracting(CuaHangDto.GoiYNhom::ten).containsExactly("Biti's");
        assertThat(bitis.thuongHieu().get(0).soMau()).isPositive();
        assertThat(cuaHang.goiY("runn").danhMuc()).extracting(CuaHangDto.GoiYNhom::ten).containsExactly("Running");
        assertThat(cuaHang.goiY("runn").danhMuc().get(0).id()).isNotNull();
    }

    @Test
    @DisplayName("Đã xem gần đây: chỉ mẫu còn mua được; ẩn sản phẩm → biến mất khỏi lưới, gợi ý, tổng quan")
    void anSanPham() {
        Integer datTruocId = bienThe.storeProducts().stream().filter(CuaHangDbIT::dt).findFirst().orElseThrow().getIdSanPham();
        assertThat(cuaHang.theoId(List.of(1, datTruocId))).extracting(CuaHangDto.TheMau::idSanPham).containsExactly(1);
        long truoc = cuaHang.timMau(loc(null, null, null, null, null), 1, 10).tong();
        sanPham.softDelete("SP001");
        em.flush();       // xóa mềm qua JPA; lưới đọc bằng JDBC trong cùng transaction của test
        assertThat(cuaHang.theoId(List.of(1))).isEmpty();
        assertThat(cuaHang.timMau(loc(null, null, null, null, null), 1, 10).tong()).isEqualTo(truoc - 1);
        assertThat(cuaHang.goiY("air force").sanPham()).noneMatch(t -> t.idSanPham() == 1);
    }

    @Test
    @DisplayName("Tổng quan: số mẫu theo danh mục khớp /store, có ảnh; bộ lọc đặt trước là tập con của lưới")
    void tongQuan() {
        CuaHangDto.TongQuan tq = cuaHang.tongQuan();
        List<PosSanPhamDto> store = bienThe.storeProducts();
        tq.danhMuc().forEach(d -> {
            assertThat(d.soMau()).isEqualTo(mau(store.stream().filter(v -> Objects.equals(v.getIdLoaiSanPham(), d.id())).toList()).size());
            assertThat(d.anh()).isNotBlank();
        });
        assertThat(tq.locLuoi().thuongHieu()).containsAll(tq.locDatTruoc().thuongHieu());
        assertThat(tq.locLuoi().size()).isSortedAccordingTo((a, b) -> Double.compare(Double.parseDouble(a), Double.parseDouble(b)));
    }
}
