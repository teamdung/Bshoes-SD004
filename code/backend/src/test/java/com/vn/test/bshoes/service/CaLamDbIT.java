package com.vn.test.bshoes.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #226: ca bán hàng (mô hình chốt ca) — ca mẫu, xếp lịch (chồng giờ, ngày đã qua, thông báo), mở ca (khung giờ, muộn),
 * chặn bán ngoài ca, chốt ca (chỉ người mở, đối chiếu tiền mặt, lệch → chờ QL xác nhận).
 * Dùng ngày giả định năm 2030 để không đụng lịch mẫu.
 * Chạy: ./mvnw test -Dtest=CaLamDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class CaLamDbIT {

    @Autowired CaLamService ca;
    @Autowired ThongBaoNhanVienService thongBao;
    @Autowired JdbcTemplate jdbc;

    static final LocalDate NGAY = LocalDate.of(2030, 6, 3);   // thứ 2
    int staff, staff2, quanLy, caSang, caChieu, caHanhChinh;

    private int nv(String maVaiTro, int thuTu) {
        return jdbc.queryForList("SELECT n.id_nhan_vien FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro "
                + "WHERE v.ma_vai_tro = ? AND n.trang_thai = 1 AND n.trang_thai_xoa = 0 ORDER BY n.id_nhan_vien", Integer.class, maVaiTro).get(thuTu);
    }

    @BeforeEach
    void chuanBi() {
        staff = nv("STAFF", 0);
        staff2 = nv("STAFF", 1);
        quanLy = nv("MANAGER", 0);
        caSang = ca.luuCa(null, "T226 Sáng", "08:00", "12:00", null, true, "Test").id();
        caChieu = ca.luuCa(null, "T226 Chiều", "13:00", "17:00", null, true, "Test").id();
        caHanhChinh = ca.luuCa(null, "T226 HC", "08:00", "17:00", null, true, "Test").id();
    }

    private LocalDateTime luc(String hhmm) {
        return NGAY.atTime(java.time.LocalTime.parse(hhmm));
    }

    private int lichCua(int idNv, int idCa, LocalDate ngay) {
        return jdbc.queryForObject("SELECT id_lich FROM lich_lam_viec WHERE id_nhan_vien = ? AND id_ca = ? AND ngay_lam = ? AND da_huy = 0",
                Integer.class, idNv, idCa, ngay);
    }

    /** Hóa đơn tại quầy đã thanh toán, gắn vào phiên (như thanh toán qua màn quầy). */
    private void hoaDonTrongPhien(int idPhien, int idNv, String ma, long tienMat, long chuyenKhoan) {
        jdbc.update("INSERT INTO hoa_don (id_nhan_vien, ma_hoa_don, tong_tien_ban_dau, tong_tien_phai_tra, tong_tien_da_thanh_toan, trang_thai, loai_hoa_don, id_phien_ca) "
                + "VALUES (?, ?, ?, ?, ?, 3, 0, ?)", idNv, ma, tienMat + chuyenKhoan, tienMat + chuyenKhoan, tienMat + chuyenKhoan, idPhien);
        int id = jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don WHERE ma_hoa_don = ?", Integer.class, ma);
        for (Object[] d : List.of(new Object[]{"CASH", tienMat}, new Object[]{"BANK", chuyenKhoan})) {
            if ((long) d[1] == 0) continue;
            jdbc.update("INSERT INTO thanh_toan_hoa_don (id_hoa_don, id_phuong_thuc_thanh_toan, so_tien, trang_thai) "
                    + "SELECT ?, id_phuong_thuc_thanh_toan, ?, 1 FROM phuong_thuc_thanh_toan WHERE ma_phuong_thuc = ?", id, d[1], d[0]);
        }
    }

    @Test
    @DisplayName("Ca mẫu: giờ kết thúc phải sau giờ bắt đầu, tên không trùng; ca đang có lịch thì không đổi giờ")
    void caMau() {
        assertThatThrownBy(() -> ca.luuCa(null, "X", "12:00", "08:00", null, true, "T")).hasMessageContaining("sau giờ bắt đầu");
        assertThatThrownBy(() -> ca.luuCa(null, "T226 Sáng", "06:00", "07:00", null, true, "T")).hasMessageContaining("Đã có ca");
        assertThatThrownBy(() -> ca.luuCa(null, " ", "06:00", "07:00", null, true, "T")).hasMessageContaining("tên ca");
        ca.themLich(staff, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        // ngày test 2030 nằm sau hôm nay thật → lịch "từ hôm nay trở đi" chặn đổi giờ
        assertThatThrownBy(() -> ca.luuCa(caSang, "T226 Sáng", "07:00", "11:00", null, true, "T")).hasMessageContaining("không đổi giờ");
        assertThat(ca.luuCa(caSang, "T226 Sáng mới", "08:00", "12:00", "mô tả", true, "T").tenCa()).isEqualTo("T226 Sáng mới");
    }

    @Test
    @DisplayName("Xếp lịch hàng loạt: chặn trùng giờ + ngày đã qua (không thêm ngày nào), báo chuông cho nhân viên; sửa / hủy")
    void xepLich() {
        int truoc = thongBao.demChuaDoc(staff);
        assertThat(ca.themLich(staff, caSang, List.of(NGAY, NGAY.plusDays(1)), "Ghi chú", "QL", luc("07:00"))).isEqualTo(2);
        assertThat(thongBao.demChuaDoc(staff)).isEqualTo(truoc + 1);
        // Ca hành chính 08–17 chồng Ca sáng 08–12 ngày NGAY → không thêm cả ngày NGAY+2
        assertThatThrownBy(() -> ca.themLich(staff, caHanhChinh, List.of(NGAY.plusDays(2), NGAY), null, "QL", luc("07:00")))
                .hasMessageContaining("trùng giờ").hasMessageContaining("03/06/2030");
        assertThat(ca.danhSachLich(NGAY, NGAY.plusDays(6), staff, null, null, luc("07:00"))).hasSize(2);
        // ca chiều không chồng ca sáng
        assertThat(ca.themLich(staff, caChieu, List.of(NGAY), null, "QL", luc("07:00"))).isEqualTo(1);
        // ngày đã qua
        assertThatThrownBy(() -> ca.themLich(staff2, caSang, List.of(NGAY.minusDays(1)), null, "QL", luc("07:00"))).hasMessageContaining("ngày đã qua");
        // sửa sang ngày khác + hủy
        int id = lichCua(staff, caSang, NGAY.plusDays(1));
        assertThat(ca.suaLich(id, caHanhChinh, NGAY.plusDays(3), null, "QL", luc("07:00")).ngayLam()).isEqualTo(NGAY.plusDays(3));
        ca.huyLich(id, "QL", luc("07:00"));
        assertThat(ca.danhSachLich(NGAY, NGAY.plusDays(6), staff, null, null, luc("07:00"))).hasSize(2);
        // lịch ngày đã qua: chỉ xem
        int homNay = lichCua(staff, caSang, NGAY);
        assertThatThrownBy(() -> ca.huyLich(homNay, "QL", luc("07:00").plusDays(1))).hasMessageContaining("ngày đã qua");
    }

    @Test
    @DisplayName("Mở ca: từ 15 phút trước giờ bắt đầu, ghi phút muộn; không mở ca người khác; STAFF chưa mở ca thì không bán")
    void moCa() {
        ca.themLich(staff, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        int id = lichCua(staff, caSang, NGAY);
        assertThatThrownBy(() -> ca.yeuCauDangTrongCa(staff, luc("08:00"))).hasMessageContaining("chưa mở ca");
        ca.yeuCauDangTrongCa(quanLy, luc("08:00"));   // quản lý không bị chặn
        assertThatThrownBy(() -> ca.moCa(staff, id, BigDecimal.ZERO, luc("07:44"))).hasMessageContaining("Chưa đến giờ");
        assertThatThrownBy(() -> ca.moCa(staff2, id, BigDecimal.ZERO, luc("08:00"))).hasMessageContaining("không phải ca của bạn");
        assertThatThrownBy(() -> ca.moCa(staff, id, BigDecimal.ZERO, luc("12:00"))).hasMessageContaining("đã kết thúc");
        var p = ca.moCa(staff, id, BigDecimal.valueOf(500_000), luc("08:07"));
        assertThat(p.phutMuon()).isEqualTo(7);
        assertThat(ca.trangThaiCuaToi(staff, luc("08:10")).caHomNay()).singleElement().extracting(CaLamService.Lich::trangThai).isEqualTo("DANG_LAM");
        ca.yeuCauDangTrongCa(staff, luc("09:00"));   // đã mở ca → bán được
        // còn ca chưa chốt thì không mở ca khác; sang hôm sau chưa chốt thì không bán
        ca.themLich(staff, caChieu, List.of(NGAY), null, "QL", luc("07:00"));
        assertThatThrownBy(() -> ca.moCa(staff, lichCua(staff, caChieu, NGAY), BigDecimal.ZERO, luc("13:00"))).hasMessageContaining("chưa chốt");
        assertThatThrownBy(() -> ca.yeuCauDangTrongCa(staff, luc("09:00").plusDays(1))).hasMessageContaining("chưa chốt");
        assertThat(ca.trangThaiCuaToi(staff, luc("12:30")).phienDangMo().quaGio()).isTrue();
    }

    @Test
    @DisplayName("Chốt ca: chỉ người mở ca; tiền mặt dự kiến = đầu ca + tiền mặt thu; khớp → Đã chốt")
    void chotCaKhop() {
        ca.themLich(staff, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        var p = ca.moCa(staff, lichCua(staff, caSang, NGAY), BigDecimal.valueOf(500_000), luc("07:55"));
        hoaDonTrongPhien(p.id(), staff, "T226HD1", 300_000, 0);
        hoaDonTrongPhien(p.id(), staff, "T226HD2", 100_000, 250_000);
        var s = ca.soLieu(p.id());
        assertThat(s.soDon()).isEqualTo(2);
        assertThat(s.tienMat()).isEqualByComparingTo("400000");
        assertThat(s.chuyenKhoan()).isEqualByComparingTo("250000");
        assertThat(s.doanhThu()).isEqualByComparingTo("650000");
        assertThat(s.tienMatDuKien()).isEqualByComparingTo("900000");
        assertThatThrownBy(() -> ca.chotCa(quanLy, p.id(), BigDecimal.valueOf(900_000), null, luc("12:00")))
                .hasMessageContaining("Chỉ người mở ca");
        var chot = ca.chotCa(staff, p.id(), BigDecimal.valueOf(900_000), null, luc("12:02"));
        assertThat(chot.trangThai()).isEqualTo(CaLamService.DA_CHOT);
        assertThat(chot.chenhLech()).isEqualByComparingTo("0");
        assertThat(chot.doanhThu()).isEqualByComparingTo("650000");
        assertThatThrownBy(() -> ca.chotCa(staff, p.id(), BigDecimal.ZERO, "x", luc("12:03"))).hasMessageContaining("đã chốt");
        assertThat(ca.phienDangMo(staff, luc("12:03"))).isNull();
    }

    @Test
    @DisplayName("Chốt ca lệch: bắt buộc lý do → Chờ QL xác nhận + chuông cho quản lý; QL xác nhận → báo nhân viên")
    void chotCaLech() {
        ca.themLich(staff, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        var p = ca.moCa(staff, lichCua(staff, caSang, NGAY), BigDecimal.valueOf(200_000), luc("08:00"));
        hoaDonTrongPhien(p.id(), staff, "T226HD3", 150_000, 0);
        assertThatThrownBy(() -> ca.chotCa(staff, p.id(), BigDecimal.valueOf(330_000), " ", luc("12:00")))
                .hasMessageContaining("thiếu 20000").hasMessageContaining("lý do");
        int qlTruoc = thongBao.demChuaDoc(quanLy);
        var chot = ca.chotCa(staff, p.id(), BigDecimal.valueOf(330_000), "Thối nhầm tiền", luc("12:00"));
        assertThat(chot.trangThai()).isEqualTo(CaLamService.CHO_XAC_NHAN);
        assertThat(chot.chenhLech()).isEqualByComparingTo("-20000");
        assertThat(thongBao.demChuaDoc(quanLy)).isEqualTo(qlTruoc + 1);
        var tong = ca.tong(ca.danhSachPhien(NGAY, NGAY, staff, null, null, luc("12:05")));
        assertThat(tong.get("choXacNhan")).isEqualTo(1L);
        var xn = ca.xacNhanLech(p.id(), "Đã trừ lương", "Quản lý", luc("13:00"));
        assertThat(xn.trangThai()).isEqualTo(CaLamService.DA_XAC_NHAN);
        assertThat(xn.nguoiXacNhan()).isEqualTo("Quản lý");
        assertThatThrownBy(() -> ca.xacNhanLech(p.id(), null, "Quản lý", luc("13:01"))).hasMessageContaining("không chờ xác nhận");
    }

    @Test
    @DisplayName("Gắn hóa đơn: hóa đơn tại quầy thanh toán khi đang mở ca được gắn vào phiên của người thu")
    void ganHoaDon() {
        ca.themLich(staff, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        var p = ca.moCa(staff, lichCua(staff, caSang, NGAY), BigDecimal.ZERO, luc("08:00"));
        jdbc.update("INSERT INTO hoa_don (id_nhan_vien, ma_hoa_don, trang_thai, loai_hoa_don) VALUES (?, 'T226HD9', 3, 0)", staff);
        int id = jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don WHERE ma_hoa_don = 'T226HD9'", Integer.class);
        ca.ganHoaDon(id, quanLy, luc("09:00"));   // QL không có phiên → không gắn
        assertThat(jdbc.queryForObject("SELECT id_phien_ca FROM hoa_don WHERE id_hoa_don = ?", Integer.class, id)).isNull();
        ca.ganHoaDon(id, staff, luc("09:00"));
        assertThat(jdbc.queryForObject("SELECT id_phien_ca FROM hoa_don WHERE id_hoa_don = ?", Integer.class, id)).isEqualTo(p.id());
    }
}
