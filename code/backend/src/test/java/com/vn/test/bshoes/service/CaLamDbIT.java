package com.vn.test.bshoes.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Ca làm việc — #226 ca mẫu, xếp lịch (chồng giờ, ngày đã qua, thông báo); #253 chấm công (Vào ca / Tan ca, muộn / về sớm /
 * vắng / chưa ra), QL sửa chấm công, bảng chấm công. Ca bán hàng ở CaBanHangDbIT.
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
    @Autowired NhanVienService nhanVien;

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
    @DisplayName("Chấm công: Vào ca từ 15 phút trước giờ bắt đầu tới trước giờ kết thúc, chỉ ca của mình, 1 lần; Tan ca sau khi vào")
    void vaoTanCa() {
        ca.themLich(staff, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        int id = lichCua(staff, caSang, NGAY);
        assertThat(ca.danhSachLich(NGAY, NGAY, staff, null, null, luc("07:00")).get(0).trangThai()).isEqualTo("SAP_TOI");
        assertThatThrownBy(() -> ca.vaoCa(staff, id, luc("07:40"))).hasMessageContaining("07:45");
        assertThatThrownBy(() -> ca.vaoCa(staff2, id, luc("07:50"))).hasMessageContaining("không phải ca của bạn");
        assertThatThrownBy(() -> ca.tanCa(staff, id, luc("07:50"))).hasMessageContaining("chưa vào ca");
        CaLamService.Lich l = ca.vaoCa(staff, id, luc("08:03"));
        assertThat(l.trangThai()).isEqualTo("DANG_LAM");
        assertThat(l.phutMuon()).isZero();   // muộn 3 phút ≤ 5 phút cho phép
        assertThatThrownBy(() -> ca.vaoCa(staff, id, luc("08:10"))).hasMessageContaining("đã vào ca");
        // đã vào thì không sửa / hủy lịch
        assertThatThrownBy(() -> ca.huyLich(id, "QL", luc("08:10"))).hasMessageContaining("đã vào ca");
        l = ca.tanCa(staff, id, luc("11:40"));
        assertThat(l.trangThai()).isEqualTo("DA_XONG");
        assertThat(l.phutVeSom()).isEqualTo(20);
        assertThat(l.phutLam()).isEqualTo(217);   // 08:03 → 11:40
        assertThatThrownBy(() -> ca.tanCa(staff, id, luc("11:50"))).hasMessageContaining("đã tan ca");
        // ca chiều: hết giờ chưa vào → vắng, không tự vào được nữa
        ca.themLich(staff, caChieu, List.of(NGAY), null, "QL", luc("07:00"));
        int chieu = lichCua(staff, caChieu, NGAY);
        assertThatThrownBy(() -> ca.vaoCa(staff, chieu, luc("17:00"))).hasMessageContaining("đã kết thúc");
        assertThat(ca.danhSachLich(NGAY, NGAY, staff, caChieu, null, luc("17:00")).get(0).trangThai()).isEqualTo("VANG");
    }

    @Test
    @DisplayName("Đi muộn quá 5 phút; hết ca chưa Tan ca → Chưa ra; trạng thái của tôi có ca đang làm")
    void muonChuaRa() {
        ca.themLich(staff, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        int id = lichCua(staff, caSang, NGAY);
        assertThat(ca.vaoCa(staff, id, luc("08:20")).phutMuon()).isEqualTo(20);
        assertThat(ca.trangThaiCuaToi(staff, luc("09:00")).dangLam().id()).isEqualTo(id);
        assertThat(ca.danhSachLich(NGAY, NGAY, staff, null, null, luc("12:30")).get(0).trangThai()).isEqualTo("CHUA_RA");
    }

    @Test
    @DisplayName("QL sửa chấm công: bắt buộc lý do, giờ ra sau giờ vào, không giờ tương lai; xóa giờ vào → vắng; báo chuông nhân viên")
    void suaChamCong() {
        ca.themLich(staff, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        int id = lichCua(staff, caSang, NGAY);
        LocalDateTime sau = luc("18:00");
        assertThatThrownBy(() -> ca.suaChamCong(id, "08:00", "12:00", " ", "QL", sau)).hasMessageContaining("lý do");
        assertThatThrownBy(() -> ca.suaChamCong(id, "12:00", "08:00", "Quên bấm", "QL", sau)).hasMessageContaining("sau giờ vào");
        assertThatThrownBy(() -> ca.suaChamCong(id, "08:00", "19:00", "Quên bấm", "QL", sau)).hasMessageContaining("chưa tới");
        int truoc = thongBao.demChuaDoc(staff);
        CaLamService.Lich l = ca.suaChamCong(id, "08:00", "12:00", "Quên bấm", "QL", sau);
        assertThat(l.trangThai()).isEqualTo("DA_XONG");
        assertThat(l.phutLam()).isEqualTo(240);
        assertThat(l.lyDoSua()).isEqualTo("Quên bấm");
        assertThat(thongBao.demChuaDoc(staff)).isEqualTo(truoc + 1);
        assertThat(ca.suaChamCong(id, "", "", "Nghỉ không phép", "QL", sau).trangThai()).isEqualTo("VANG");
        assertThatThrownBy(() -> ca.suaChamCong(id, "08:00", null, "x", "QL", luc("07:00").minusDays(1))).hasMessageContaining("chưa tới ngày");
    }

    @Test
    @DisplayName("Bảng chấm công: mỗi nhân viên số ca xếp / đi làm / vắng / muộn / về sớm, giờ theo lịch và giờ làm thực tế; dòng Tổng")
    void bangChamCong() {
        ca.themLich(staff, caSang, List.of(NGAY, NGAY.plusDays(1)), null, "QL", luc("07:00"));
        ca.themLich(staff2, caChieu, List.of(NGAY), null, "QL", luc("07:00"));
        LocalDateTime sau = luc("08:00").plusDays(2);
        ca.suaChamCong(lichCua(staff, caSang, NGAY), "08:30", "12:00", "Bổ sung", "QL", sau);           // muộn 30', 210 phút
        ca.suaChamCong(lichCua(staff2, caChieu, NGAY), "13:00", "16:00", "Bổ sung", "QL", sau);          // về sớm 60', 180 phút
        CaLamService.BangCong b = ca.bangChamCong(NGAY, NGAY.plusDays(1), null, null, sau);
        CaLamService.DongCong a = b.nhanVien().stream().filter(d -> d.idNhanVien() == staff).findFirst().orElseThrow();
        assertThat(a.soCaXep()).isEqualTo(2);
        assertThat(a.soCaLam()).isEqualTo(1);
        assertThat(a.soVang()).isEqualTo(1);
        assertThat(a.soMuon()).isEqualTo(1);
        assertThat(a.phutLich()).isEqualTo(480);
        assertThat(a.phutLam()).isEqualTo(210);
        CaLamService.DongCong c = b.nhanVien().stream().filter(d -> d.idNhanVien() == staff2).findFirst().orElseThrow();
        assertThat(c.soVeSom()).isEqualTo(1);
        assertThat(c.phutLam()).isEqualTo(180);
        assertThat(b.tong().phutLam()).isGreaterThanOrEqualTo(390);
        assertThat(b.chiTiet()).hasSizeGreaterThanOrEqualTo(3);
    }

    // ================================================================ #272 ca gãy (2 khoảng)

    @Test
    @DisplayName("#272 Ca gãy: khoảng 2 phải sau khoảng 1 (có nghỉ giữa), ≥ 30 phút; khung giờ hiển thị đủ 2 khoảng")
    void caGayMau() {
        CaLamService.Ca g = ca.luuCa(null, "T272 Gãy", "08:00", "12:00", "17:00", "21:00", null, true, "Test");
        assertThat(g.khungGio()).isEqualTo("08:00–12:00, 17:00–21:00");
        assertThat(g.gioBatDau2()).isEqualTo("17:00");
        assertThatThrownBy(() -> ca.luuCa(null, "T272 X", "08:00", "12:00", "12:00", "16:00", null, true, "T")).hasMessageContaining("sau khi khoảng 1 kết thúc");
        assertThatThrownBy(() -> ca.luuCa(null, "T272 X", "08:00", "12:00", "17:00", "16:00", null, true, "T")).hasMessageContaining("khoảng 2");
        assertThatThrownBy(() -> ca.luuCa(null, "T272 X", "08:00", "12:00", "17:00", "17:20", null, true, "T")).hasMessageContaining("30 phút");
        assertThatThrownBy(() -> ca.luuCa(null, "T272 X", "08:00", "12:00", "17:00", null, null, true, "T")).hasMessageContaining("khoảng 2");
        // bỏ khoảng 2 khi sửa → thành ca 1 khoảng
        assertThat(ca.luuCa(g.id(), "T272 Gãy", "08:00", "12:00", null, null, null, true, "T").gioBatDau2()).isNull();
    }

    @Test
    @DisplayName("#272 Ca gãy: xếp lịch chặn trùng giờ khoảng 2; Vào / Tan theo từng khoảng, muộn / về sớm / giờ làm cộng 2 khoảng")
    void caGayChamCong() {
        int gay = ca.luuCa(null, "T272 Gãy", "08:00", "12:00", "17:00", "21:00", null, true, "Test").id();
        int toi = ca.luuCa(null, "T272 Tối", "18:00", "20:00", null, true, "Test").id();
        ca.themLich(staff, gay, List.of(NGAY), null, "QL", luc("07:00"));
        assertThatThrownBy(() -> ca.themLich(staff, toi, List.of(NGAY), null, "QL", luc("07:00"))).hasMessageContaining("trùng giờ T272 Gãy (08:00–12:00, 17:00–21:00)");
        ca.themLich(staff, caChieu, List.of(NGAY), null, "QL", luc("07:00"));   // 13:00–17:00 nằm trong giờ nghỉ → được
        int id = lichCua(staff, gay, NGAY);

        CaLamService.Lich l = ca.vaoCa(staff, id, luc("07:50"));
        assertThat(l.trangThai()).isEqualTo("DANG_LAM");
        assertThat(l.khoangHienTai()).isEqualTo(1);
        l = ca.tanCa(staff, id, luc("12:00"));
        // nghỉ giữa: sắp tới khoảng 2, vào từ 16:45
        l = ca.danhSachLich(NGAY, NGAY, staff, gay, null, luc("12:30")).get(0);
        assertThat(l.trangThai()).isEqualTo("SAP_TOI");
        assertThat(l.khoangHienTai()).isEqualTo(2);
        assertThat(l.gioVaoTu()).isEqualTo("16:45");
        assertThatThrownBy(() -> ca.vaoCa(staff, id, luc("12:30"))).hasMessageContaining("khoảng 2 từ 16:45");
        l = ca.vaoCa(staff, id, luc("17:10"));
        assertThat(l.khoang().get(1).phutMuon()).isEqualTo(10);
        assertThatThrownBy(() -> ca.vaoCa(staff, id, luc("17:20"))).hasMessageContaining("khoảng 2");
        l = ca.tanCa(staff, id, luc("20:00"));
        l = ca.danhSachLich(NGAY, NGAY, staff, gay, null, luc("21:30")).get(0);
        assertThat(l.trangThai()).isEqualTo("DA_XONG");
        assertThat(l.phutLich()).isEqualTo(480);
        assertThat(l.phutLam()).isEqualTo(250 + 170);
        assertThat(l.phutMuon()).isEqualTo(10);
        assertThat(l.phutVeSom()).isEqualTo(60);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM cham_cong WHERE id_lich = ?", Integer.class, id)).isEqualTo(2);
        assertThatThrownBy(() -> ca.tanCa(staff, id, luc("21:30"))).hasMessageContaining("đã tan ca lúc 20:00");
    }

    @Test
    @DisplayName("#272 Ca gãy: vắng khoảng 1 vẫn vào được khoảng 2 (không tính vắng cả ca); quản lý sửa chấm công theo khoảng")
    void caGayVangMotKhoang() {
        int gay = ca.luuCa(null, "T272 Gãy", "08:00", "12:00", "17:00", "21:00", null, true, "Test").id();
        ca.themLich(staff, gay, List.of(NGAY), null, "QL", luc("07:00"));
        int id = lichCua(staff, gay, NGAY);
        assertThat(ca.danhSachLich(NGAY, NGAY, staff, gay, null, luc("13:00")).get(0).khoang().get(0).trangThai()).isEqualTo("VANG");
        CaLamService.Lich l = ca.vaoCa(staff, id, luc("16:50"));
        assertThat(l.khoang().get(1).gioVao()).isNotNull();
        ca.tanCa(staff, id, luc("21:00"));
        CaLamService.DongCong d = ca.bangChamCong(NGAY, NGAY, staff, null, luc("22:00")).nhanVien().get(0);
        assertThat(d.soVang()).isZero();
        assertThat(d.soCaLam()).isEqualTo(1);
        assertThat(d.phutLam()).isEqualTo(250);
        // quản lý bổ sung khoảng 1, sửa khoảng 3 / ca thường khoảng 2 → lỗi
        l = ca.suaChamCong(id, 1, "08:00", "12:00", "Quên bấm", "QL", luc("22:00"));
        assertThat(l.phutLam()).isEqualTo(250 + 240);
        assertThat(l.khoang().get(0).trangThai()).isEqualTo("DA_XONG");
        assertThatThrownBy(() -> ca.suaChamCong(id, 3, "08:00", "12:00", "x", "QL", luc("22:00"))).hasMessageContaining("không có khoảng 3");
        ca.themLich(staff2, caSang, List.of(NGAY), null, "QL", luc("07:00"));
        int thuong = lichCua(staff2, caSang, NGAY);
        assertThatThrownBy(() -> ca.suaChamCong(thuong, 2, "08:00", "12:00", "x", "QL", luc("22:00"))).hasMessageContaining("không có khoảng 2");
        // xóa giờ vào khoảng 1 → chỉ khoảng 1 vắng
        l = ca.suaChamCong(id, 1, "", "", "Nhập nhầm", "QL", luc("22:00"));
        assertThat(l.khoang().get(0).gioVao()).isNull();
        assertThat(l.khoang().get(1).gioVao()).isNotNull();
    }

    @Test
    @DisplayName("#288: nhân viên nghỉ (tắt / xóa) → hủy lịch từ hôm nay trở đi chưa vào ca; lịch đã qua / đã chấm công giữ nguyên")
    void nhanVienNghiHuyLichSapToi() {
        ca.themLich(staff2, caSang, List.of(NGAY, NGAY.plusDays(1), NGAY.plusDays(2)), null, "QL", luc("07:00"));
        int daVao = lichCua(staff2, caSang, NGAY), mai = lichCua(staff2, caSang, NGAY.plusDays(1)), kia = lichCua(staff2, caSang, NGAY.plusDays(2));
        ca.vaoCa(staff2, daVao, luc("08:00"));
        // "hôm nay" = NGAY + 2: lịch ngày đã qua giữ nguyên, chỉ hủy lịch từ hôm nay
        assertThat(ca.huyLichSapToiCuaNhanVien(staff2, "T", NGAY.plusDays(2))).isEqualTo(1);
        assertThat(daHuy(kia)).isTrue();
        assertThat(daHuy(mai)).isFalse();
        // cho nghỉ thật (hôm nay < 2030): lịch chưa vào bị hủy, lịch đã vào ca giữ nguyên; bật lại không khôi phục
        nhanVien.doiTrangThai(staff2, false);
        assertThat(daHuy(mai)).isTrue();
        assertThat(daHuy(daVao)).isFalse();
        nhanVien.doiTrangThai(staff2, true);
        assertThat(daHuy(mai)).isTrue();
        // xóa nhân viên cũng hủy
        ca.themLich(staff2, caChieu, List.of(NGAY.plusDays(3)), null, "QL", luc("07:00"));
        int chieu = lichCua(staff2, caChieu, NGAY.plusDays(3));
        nhanVien.delete(staff2);
        assertThat(daHuy(chieu)).isTrue();
        assertThat(ca.danhSachLich(NGAY, NGAY.plusDays(3), staff2, null, null, luc("07:00"))).extracting(CaLamService.Lich::id).containsExactly(daVao);
    }

    private boolean daHuy(int idLich) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT da_huy FROM lich_lam_viec WHERE id_lich = ?", Boolean.class, idLich));
    }
}
