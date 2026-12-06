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
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #253: ca bán hàng toàn cửa hàng — chỉ Admin / QL mở / chốt, chỉ 1 ca mở, chặn bán khi chưa mở ca, gắn hóa đơn,
 * phiếu thu chi (loại, tiền mặt / chuyển khoản, hủy khi ca mở), đối chiếu tiền mặt khi chốt.
 * Chạy: ./mvnw test -Dtest=CaBanHangDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class CaBanHangDbIT {

    @Autowired CaBanHangService ca;
    @Autowired JdbcTemplate jdbc;

    static final LocalDateTime LUC = LocalDateTime.of(2030, 6, 3, 8, 0);
    int staff, quanLy, admin, loaiChi, loaiThu;

    private int nv(String maVaiTro) {
        return jdbc.queryForList("SELECT n.id_nhan_vien FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro "
                + "WHERE v.ma_vai_tro = ? AND n.trang_thai = 1 AND n.trang_thai_xoa = 0 ORDER BY n.id_nhan_vien", Integer.class, maVaiTro).get(0);
    }

    @BeforeEach
    void chuanBi() {
        jdbc.update("UPDATE ca_ban_hang SET trang_thai = 1 WHERE trang_thai = 0");   // trong giao dịch test, rollback sau
        staff = nv("STAFF");
        quanLy = nv("MANAGER");
        admin = nv("ADMIN");
        loaiChi = ca.luuLoai(null, "T253 Chi vặt", "CHI", true, "Test").id();
        loaiThu = ca.luuLoai(null, "T253 Thu thêm", "THU", true, "Test").id();
    }

    /** Hóa đơn tại quầy đã thanh toán (tiền mặt + chuyển khoản), gắn vào ca đang mở như khi thanh toán ở quầy. */
    private void hoaDon(String ma, long tienMat, long chuyenKhoan) {
        jdbc.update("INSERT INTO hoa_don (id_nhan_vien, ma_hoa_don, tong_tien_ban_dau, tong_tien_phai_tra, tong_tien_da_thanh_toan, trang_thai, loai_hoa_don) "
                + "VALUES (?, ?, ?, ?, ?, 3, 0)", staff, ma, tienMat + chuyenKhoan, tienMat + chuyenKhoan, tienMat + chuyenKhoan);
        int id = jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don WHERE ma_hoa_don = ?", Integer.class, ma);
        for (Object[] d : List.of(new Object[]{"CASH", tienMat}, new Object[]{"BANK", chuyenKhoan})) {
            if ((long) d[1] == 0) continue;
            jdbc.update("INSERT INTO thanh_toan_hoa_don (id_hoa_don, id_phuong_thuc_thanh_toan, so_tien, trang_thai) "
                    + "SELECT ?, id_phuong_thuc_thanh_toan, ?, 1 FROM phuong_thuc_thanh_toan WHERE ma_phuong_thuc = ?", id, d[1], d[0]);
        }
        ca.ganHoaDon(id);
    }

    @Test
    @DisplayName("Chỉ Admin / QL mở ca; chưa mở ca thì không bán; đã có ca mở thì không mở ca thứ 2")
    void moCa() {
        assertThatThrownBy(() -> ca.yeuCauCaMo()).hasMessageContaining("Chưa mở ca bán hàng");
        assertThatThrownBy(() -> ca.moCa(staff, BigDecimal.valueOf(500_000), null, LUC)).hasMessageContaining("Admin hoặc Quản lý");
        assertThatThrownBy(() -> ca.moCa(quanLy, BigDecimal.valueOf(-1), null, LUC)).hasMessageContaining("tiền mặt đầu ca");
        CaBanHangService.Ca c = ca.moCa(quanLy, BigDecimal.valueOf(500_000), "Ca sáng", LUC);
        assertThat(c.maCa()).startsWith("CBH300603-");
        assertThat(c.trangThai()).isEqualTo(CaBanHangService.DANG_MO);
        assertThat(c.tienMatDuKien()).isEqualByComparingTo("500000");
        ca.yeuCauCaMo();   // không lỗi
        assertThatThrownBy(() -> ca.moCa(admin, BigDecimal.ZERO, null, LUC)).hasMessageContaining("chốt ca đó trước");
    }

    @Test
    @DisplayName("Thu chi: chỉ Admin / QL, phải có ca mở; chi tiền mặt không quá tiền trong két; hủy cần lý do; số liệu ca tính đúng")
    void thuChi() {
        assertThatThrownBy(() -> ca.lapPhieu(quanLy, loaiChi, BigDecimal.TEN, "TIEN_MAT", null, LUC)).hasMessageContaining("mở ca trước");
        ca.moCa(quanLy, BigDecimal.valueOf(500_000), null, LUC);
        hoaDon("T253HD1", 1_200_000, 800_000);
        assertThatThrownBy(() -> ca.lapPhieu(staff, loaiChi, BigDecimal.TEN, "TIEN_MAT", null, LUC)).hasMessageContaining("Admin hoặc Quản lý");
        assertThatThrownBy(() -> ca.lapPhieu(quanLy, loaiChi, BigDecimal.ZERO, "TIEN_MAT", null, LUC)).hasMessageContaining("lớn hơn 0");
        assertThatThrownBy(() -> ca.lapPhieu(quanLy, loaiChi, BigDecimal.TEN, "THE", null, LUC)).hasMessageContaining("hình thức");
        assertThatThrownBy(() -> ca.lapPhieu(quanLy, loaiChi, BigDecimal.valueOf(2_000_000), "TIEN_MAT", null, LUC)).hasMessageContaining("Két chỉ còn");
        CaBanHangService.Phieu chi = ca.lapPhieu(quanLy, loaiChi, BigDecimal.valueOf(150_000), "TIEN_MAT", "Mua túi", LUC);
        assertThat(chi.maPhieu()).startsWith("PC300603-");
        assertThat(chi.loai()).isEqualTo("CHI");
        ca.lapPhieu(admin, loaiThu, BigDecimal.valueOf(200_000), "TIEN_MAT", "Nạp tiền lẻ", LUC);
        ca.lapPhieu(admin, loaiChi, BigDecimal.valueOf(100_000), "CHUYEN_KHOAN", null, LUC);
        CaBanHangService.Ca c = ca.caDangMo();
        assertThat(c.soDon()).isEqualTo(1);
        assertThat(c.doanhThu()).isEqualByComparingTo("2000000");
        assertThat(c.thuTienMat()).isEqualByComparingTo("200000");
        assertThat(c.chiTienMat()).isEqualByComparingTo("150000");
        assertThat(c.tongChi()).isEqualByComparingTo("250000");
        // 500k đầu ca + 1.2tr tiền mặt bán + 200k thu − 150k chi tiền mặt
        assertThat(c.tienMatDuKien()).isEqualByComparingTo("1750000");
        assertThatThrownBy(() -> ca.huyPhieu(quanLy, chi.id(), " ", LUC)).hasMessageContaining("lý do hủy");
        assertThat(ca.huyPhieu(quanLy, chi.id(), "Lập nhầm", LUC).daHuy()).isTrue();
        assertThatThrownBy(() -> ca.huyPhieu(quanLy, chi.id(), "x", LUC)).hasMessageContaining("đã hủy");
        assertThat(ca.caDangMo().tienMatDuKien()).isEqualByComparingTo("1900000");
        assertThat(ca.phieuCuaCa(c.id())).hasSize(3);
    }

    @Test
    @DisplayName("Chốt ca: khớp → không lý do; lệch → bắt buộc lý do; ai trong Admin / QL cũng chốt; chốt xong không bán, không lập phiếu, không hủy phiếu")
    void chotCa() {
        CaBanHangService.Ca c = ca.moCa(quanLy, BigDecimal.valueOf(500_000), null, LUC);
        hoaDon("T253HD2", 300_000, 0);
        CaBanHangService.Phieu p = ca.lapPhieu(quanLy, loaiChi, BigDecimal.valueOf(50_000), "TIEN_MAT", null, LUC);
        assertThatThrownBy(() -> ca.chotCa(staff, BigDecimal.valueOf(750_000), null, LUC.plusHours(8))).hasMessageContaining("Admin hoặc Quản lý");
        assertThatThrownBy(() -> ca.chotCa(admin, BigDecimal.valueOf(700_000), null, LUC.plusHours(8)))
                .hasMessageContaining("thiếu 50.000").hasMessageContaining("lý do");
        CaBanHangService.Ca chot = ca.chotCa(admin, BigDecimal.valueOf(700_000), "Thối nhầm", LUC.plusHours(8));   // người chốt ≠ người mở
        assertThat(chot.trangThai()).isEqualTo(CaBanHangService.DA_CHOT);
        assertThat(chot.tenNvChot()).isNotBlank();
        assertThat(chot.tienMatDuKien()).isEqualByComparingTo("750000");
        assertThat(chot.chenhLech()).isEqualByComparingTo("-50000");
        assertThat(chot.lyDoLech()).isEqualTo("Thối nhầm");
        assertThatThrownBy(() -> ca.yeuCauCaMo()).hasMessageContaining("Chưa mở ca bán hàng");
        assertThatThrownBy(() -> ca.huyPhieu(quanLy, p.id(), "x", LUC)).hasMessageContaining("đã chốt");
        assertThat(ca.chiTiet(c.id()).hoaDon()).extracting(CaBanHangService.HoaDonCa::ma).containsExactly("T253HD2");
        assertThat(ca.danhSach(LUC.toLocalDate(), LUC.toLocalDate())).extracting(CaBanHangService.Ca::id).contains(c.id());
        // mở ca mới được sau khi chốt; chốt khớp không cần lý do
        ca.moCa(admin, BigDecimal.valueOf(100_000), null, LUC.plusHours(9));
        assertThat(ca.chotCa(quanLy, BigDecimal.valueOf(100_000), null, LUC.plusHours(10)).chenhLech()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Loại thu chi: tên không trùng, chỉ THU / CHI; loại ngừng dùng thì không lập phiếu; loại đã có phiếu không đổi thu ↔ chi")
    void loai() {
        assertThatThrownBy(() -> ca.luuLoai(null, "T253 Chi vặt", "CHI", true, "T")).hasMessageContaining("Đã có loại");
        assertThatThrownBy(() -> ca.luuLoai(null, "X", "KHAC", true, "T")).hasMessageContaining("thu hoặc chi");
        ca.moCa(quanLy, BigDecimal.valueOf(500_000), null, LUC);
        ca.lapPhieu(quanLy, loaiChi, BigDecimal.TEN, "TIEN_MAT", null, LUC);
        assertThatThrownBy(() -> ca.luuLoai(loaiChi, "T253 Chi vặt", "THU", true, "T")).hasMessageContaining("không đổi thu");
        ca.luuLoai(loaiThu, "T253 Thu thêm", "THU", false, "T");
        assertThatThrownBy(() -> ca.lapPhieu(quanLy, loaiThu, BigDecimal.TEN, "TIEN_MAT", null, LUC)).hasMessageContaining("ngừng dùng");
        assertThat(ca.dsLoai(true)).extracting(CaBanHangService.Loai::id).doesNotContain(loaiThu);
    }
}
