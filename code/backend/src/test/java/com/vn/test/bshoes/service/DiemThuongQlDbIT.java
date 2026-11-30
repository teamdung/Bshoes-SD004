package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.LichSuDiem;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.transaction.AfterTransaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #221: quản lý Điểm thưởng — cấu hình trong CSDL, điều chỉnh thủ công, tặng sinh nhật, ví hết hạn + báo trước,
 * dữ liệu màn quản lý. Chạy: ./mvnw test -Dtest=DiemThuongQlDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class DiemThuongQlDbIT {

    @Autowired DiemThuongService diem;
    @Autowired DiemThuongQlService ql;
    @Autowired DiemThuongTuDongService tuDong;
    @Autowired CauHinhDiemService cauHinh;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @Autowired com.vn.test.bshoes.controller.DiemThuongQlController controller;

    @AfterTransaction
    void datLai() {
        cauHinh.lamMoi();   // sau khi giao dịch test rollback cấu hình — đọc lại để áp mốc hạng gốc cho test khác
        cauHinh.lay();
    }

    private int taoKhach(String sdt, Integer thangSinh) {
        jdbc.update("INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, so_dien_thoai, email, ngay_sinh) VALUES (?, N'Khách Điểm', ?, ?, ?)",
                "T221" + sdt.substring(6), sdt, "d" + sdt + "@example.invalid",
                thangSinh == null ? null : java.sql.Date.valueOf(java.time.LocalDate.of(1995, thangSinh, 10)));
        return jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WHERE so_dien_thoai = ? AND trang_thai_xoa = 0", Integer.class, sdt);
    }

    private int diemCo(int id) {
        em.flush();
        return jdbc.queryForObject("SELECT diem_tich_luy FROM khach_hang WHERE id_khach_hang = ?", Integer.class, id);
    }

    /** Ghi điểm "cũ" thẳng vào CSDL (giờ UTC như Hibernate). */
    private void congDiemCu(int id, int soDiem, int soNgayTruoc) {
        jdbc.update("UPDATE khach_hang SET diem_tich_luy = diem_tich_luy + ? WHERE id_khach_hang = ?", soDiem, id);
        jdbc.update("INSERT INTO lich_su_diem (id_khach_hang, so_diem, loai, ghi_chu, ngay_tao) VALUES (?, ?, 'TICH', N'cũ', DATEADD(DAY, -?, SYSUTCDATETIME()))",
                id, soDiem, soNgayTruoc);
    }

    @Test
    @DisplayName("Cấu hình: lưu vào CSDL, áp ngay mốc hạng; mốc Vàng ≤ Bạc thì báo lỗi")
    void cauHinhApDung() {
        var c = cauHinh.lay();
        assertThat(DiemThuongService.Hang.theoChiTieu(BigDecimal.valueOf(6_000_000))).isEqualTo(DiemThuongService.Hang.BAC);
        var moi = new CauHinhDiemService.CauHinhDiem(2, 1000, 40, 8_000_000, 20_000_000, c.heSoDong(), c.heSoBac(), c.heSoVang(),
                6, 15, 10, 20, 30, false, null, null);
        cauHinh.luu(moi, "Test");
        assertThat(cauHinh.lay().phanTramTich()).isEqualTo(2);
        assertThat(DiemThuongService.Hang.theoChiTieu(BigDecimal.valueOf(6_000_000))).isEqualTo(DiemThuongService.Hang.DONG);
        assertThat(diem.toiDaDung(BigDecimal.valueOf(1_000_000))).isEqualTo(400);   // 40% / 1.000đ
        assertThatThrownBy(() -> cauHinh.luu(new CauHinhDiemService.CauHinhDiem(1, 1000, 50, 5_000_000, 5_000_000, c.heSoDong(),
                c.heSoBac(), c.heSoVang(), 12, 30, 50, 100, 200, false, null, null), "Test")).hasMessageContaining("Vàng phải lớn hơn");
    }

    @Test
    @DisplayName("Điều chỉnh thủ công: cộng / trừ có lý do; trừ quá số đang có hoặc thiếu lý do thì báo lỗi")
    void dieuChinh() {
        int id = taoKhach("0912210001", null);
        assertThat(diem.dieuChinh(id, 150, "Tặng khách thân thiết", "Quản lý A").diem()).isEqualTo(150);
        assertThat(diem.dieuChinh(id, -50, "Trừ nhầm", "Quản lý A").diem()).isEqualTo(100);
        assertThatThrownBy(() -> diem.dieuChinh(id, -500, "x", "Quản lý A")).hasMessageContaining("chỉ còn 100");
        assertThatThrownBy(() -> diem.dieuChinh(id, 10, " ", "Quản lý A")).hasMessageContaining("lý do");
        assertThatThrownBy(() -> diem.dieuChinh(id, 0, "x", "Quản lý A")).hasMessageContaining("khác 0");
        var ls = ql.lichSu(id, LichSuDiem.DIEU_CHINH, null, null, null, 1, 20);
        assertThat(ls.tong()).isEqualTo(2);
        assertThat(ls.noiDung().get(0).ghiChu()).contains("Trừ 50 điểm: Trừ nhầm");
    }

    @Test
    @DisplayName("Sinh nhật: khách sinh tháng này được tặng theo hạng (Đồng 50) một lần mỗi năm, có chuông")
    void sinhNhat() {
        int thang = Instant.now().atZone(ZoneId.of("Asia/Ho_Chi_Minh")).getMonthValue();
        int co = taoKhach("0912210002", thang);
        int khong = taoKhach("0912210003", thang == 12 ? 1 : thang + 1);
        tuDong.sinhNhat(Instant.now());
        assertThat(diemCo(co)).isEqualTo(50);
        assertThat(diemCo(khong)).isZero();
        tuDong.sinhNhat(Instant.now());
        assertThat(diemCo(co)).isEqualTo(50);   // không tặng lần 2 trong năm
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM thong_bao WHERE id_khach_hang = ? AND tieu_de LIKE N'%sinh nhật%'", Integer.class, co)).isEqualTo(1);
    }

    @Test
    @DisplayName("Hết hạn: 12 tháng không có đơn Hoàn thành → mất cả ví (HET_HAN), báo khách; điểm mới sau đó tính mốc lại")
    void hetHan() {
        int id = taoKhach("0912210004", null);
        congDiemCu(id, 500, 400);   // được cộng 400 ngày trước, chưa từng mua
        assertThat(diem.hanDiem(id)).isBefore(Instant.now());
        assertThat(tuDong.hetHan(Instant.now())).isGreaterThanOrEqualTo(1);
        assertThat(diemCo(id)).isZero();
        assertThat(ql.lichSu(id, LichSuDiem.HET_HAN, null, null, null, 1, 5).noiDung().get(0).soDiem()).isEqualTo(-500);
        diem.ghiKhongDon(id, 30, LichSuDiem.SINH_NHAT, "Quà");
        em.flush();
        assertThat(diem.hanDiem(id)).isAfter(Instant.now().plusSeconds(300L * 24 * 3600));   // mốc mới = lần cộng sau khi hết hạn
    }

    @Test
    @DisplayName("Báo trước 30 ngày: còn ≤ 30 ngày là hết hạn → báo một lần cho mỗi mốc")
    void baoTruoc() {
        int id = taoKhach("0912210005", null);
        congDiemCu(id, 200, 350);   // hết hạn sau ~15 ngày
        int sau = taoKhach("0912210006", null);
        congDiemCu(sau, 200, 100);  // còn xa
        tuDong.baoSapHetHan(Instant.now());
        tuDong.baoSapHetHan(Instant.now());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM thong_bao WHERE id_khach_hang = ? AND tieu_de = N'Điểm thưởng sắp hết hạn'", Integer.class, id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM thong_bao WHERE id_khach_hang = ?", Integer.class, sau)).isZero();
        assertThat(diemCo(id)).isEqualTo(200);   // chưa tới hạn → chưa mất
    }

    @Test
    @DisplayName("Màn quản lý: thành viên (hạng, hạn điểm, lọc), tổng quan (lưu hành, số khách theo hạng, sắp hết hạn)")
    void manQuanLy() {
        int id = taoKhach("0912210007", null);
        congDiemCu(id, 300, 350);
        var tv = ql.thanhVien(null, "Khách Điểm").stream().filter(t -> t.id() == id).findFirst().orElseThrow();
        assertThat(tv.maHang()).isEqualTo("DONG");
        assertThat(tv.diem()).isEqualTo(300);
        assertThat(tv.hanDiem()).isEqualTo(diem.hanDiem(id));
        assertThat(ql.thanhVien("VANG", null)).allMatch(t -> t.maHang().equals("VANG"));
        var tq = ql.tongQuan(Instant.now());
        assertThat(tq.diemLuuHanh()).isGreaterThanOrEqualTo(300);
        assertThat(tq.soKhachTheoHang()).containsKeys("DONG", "BAC", "VANG");
        assertThat(tq.sapHetHan()).anyMatch(t -> t.id() == id);
        assertThat(diem.tongQuan(id).hanDiem()).isNotNull();
    }

    @Test
    @DisplayName("Quyền điều chỉnh: theo mã vai trò thật (ADMIN / MANAGER), không theo tên hiển thị trong session")
    void quyenQuanLy() {
        java.util.function.Function<String, Integer> nv = ma -> jdbc.queryForList(
                "SELECT TOP 1 n.id_nhan_vien FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro WHERE v.ma_vai_tro = ?", Integer.class, ma)
                .stream().findFirst().orElse(null);
        Integer admin = nv.apply("ADMIN"), staff = nv.apply("STAFF");
        org.junit.jupiter.api.Assumptions.assumeTrue(admin != null && staff != null);
        var sAdmin = new com.vn.test.bshoes.security.SessionRegistry.Session(admin, "NV", "A", "Quản trị viên", "*", Instant.now());
        var sStaff = new com.vn.test.bshoes.security.SessionRegistry.Session(staff, "NV", "B", "Nhân viên", "", Instant.now());
        assertThat(controller.quyen(sAdmin)).containsEntry("quanLy", true);
        assertThat(controller.quyen(sStaff)).containsEntry("quanLy", false);
        int id = taoKhach("0912210008", null);
        assertThatThrownBy(() -> controller.dieuChinh(new com.vn.test.bshoes.controller.DiemThuongQlController.DieuChinhRequest(id, 10, "x"), sStaff))
                .hasMessageContaining("Chỉ Quản lý");
        assertThat(controller.dieuChinh(new com.vn.test.bshoes.controller.DiemThuongQlController.DieuChinhRequest(id, 10, "x"), sAdmin).diem()).isEqualTo(10);
    }

    @Test
    @DisplayName("#222 Tìm khách khi cộng / trừ điểm: không dấu, theo tên / mã / SĐT / email, tối đa N, có hạng + điểm")
    void timKhach() {
        jdbc.update("INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, so_dien_thoai, email) VALUES ('T222A', N'Đặng Thị Hường Zq', '0912220001', 'zq222@example.invalid')");
        int id = jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WHERE ma_khach_hang = 'T222A'", Integer.class);
        diem.dieuChinh(id, 70, "Test", "QL");
        em.flush();
        var kq = ql.timKhach("dang thi huong zq", 10);
        assertThat(kq).singleElement().satisfies(k -> {
            assertThat(k.id()).isEqualTo(id);
            assertThat(k.diem()).isEqualTo(70);
            assertThat(k.maHang()).isEqualTo("DONG");
        });
        assertThat(ql.timKhach("0912220001", 10)).extracting(DiemThuongQlService.GoiYKhach::id).containsExactly(id);
        assertThat(ql.timKhach("t222a", 10)).extracting(DiemThuongQlService.GoiYKhach::id).containsExactly(id);
        assertThat(ql.timKhach("ZQ222@EXAMPLE", 10)).extracting(DiemThuongQlService.GoiYKhach::id).containsExactly(id);
        assertThat(ql.timKhach("   ", 10)).isEmpty();
        assertThat(ql.timKhach("%", 10)).noneMatch(k -> k.id() == id);   // ký tự đại diện LIKE được thoát
        assertThat(ql.timKhach("a", 3)).hasSizeLessThanOrEqualTo(3);
    }
}
