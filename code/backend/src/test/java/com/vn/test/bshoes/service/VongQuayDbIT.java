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
import java.util.ArrayDeque;
import java.util.Deque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #230: vòng quay may mắn — lượt theo SĐT (đơn Hoàn thành trong thời gian chương trình), quay (voucher cá nhân / hiện vật
 * có mã / hết số lượng), trao quà đúng SĐT + mã, chọn cách nhận, gửi kèm đơn tiếp theo.
 * Chương trình thử năm 2031 (bảng lấy chương trình mới nhất). Chạy: ./mvnw test -Dtest=VongQuayDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class VongQuayDbIT {

    @Autowired VongQuayService vq;
    @Autowired JdbcTemplate jdbc;

    static final LocalDate NGAY = LocalDate.of(2031, 1, 10);
    static final String SDT = "0923000230";
    int quaVoucher, quaGiay, quaKhong;
    final Deque<Integer> soNgauNhien = new ArrayDeque<>();
    int stt;

    @org.junit.jupiter.api.AfterEach
    void datLai() {
        vq.datNgauNhien(null);
    }

    @BeforeEach
    void chuanBi() {
        jdbc.update("INSERT INTO vong_quay (ten, tu_ngay, den_ngay, nguong, han_qua) VALUES (N'T230 thử', '2031-01-01', '2031-01-31', 3000000, '2031-03-31')");
        int id = jdbc.queryForObject("SELECT MAX(id_vong_quay) FROM vong_quay", Integer.class);
        jdbc.update("INSERT INTO vong_quay_qua (id_vong_quay, ten, loai, gia_tri, don_toi_thieu, ti_le, so_luong, thu_tu) VALUES (?, N'Voucher 50k', 'VOUCHER_TIEN', 50000, 300000, 50, NULL, 1)", id);
        jdbc.update("INSERT INTO vong_quay_qua (id_vong_quay, ten, loai, ti_le, so_luong, thu_tu) VALUES (?, N'Giày', 'HIEN_VAT', 30, 1, 2)", id);
        jdbc.update("INSERT INTO vong_quay_qua (id_vong_quay, ten, loai, ti_le, so_luong, thu_tu) VALUES (?, N'Chúc may mắn', 'KHONG_TRUNG', 20, NULL, 3)", id);
        quaVoucher = jdbc.queryForObject("SELECT id_qua FROM vong_quay_qua WHERE id_vong_quay = ? AND thu_tu = 1", Integer.class, id);
        quaGiay = jdbc.queryForObject("SELECT id_qua FROM vong_quay_qua WHERE id_vong_quay = ? AND thu_tu = 2", Integer.class, id);
        quaKhong = jdbc.queryForObject("SELECT id_qua FROM vong_quay_qua WHERE id_vong_quay = ? AND thu_tu = 3", Integer.class, id);
        vq.datNgauNhien(n -> soNgauNhien.isEmpty() ? 0 : Math.min(soNgauNhien.poll(), n - 1));
    }

    /** Đơn online khách vãng lai (chỉ có SĐT) ngày VN 10:00. */
    private void don(String ngay, long tien, int trangThai, String sdt) {
        jdbc.update("INSERT INTO hoa_don (ma_hoa_don, so_dien_thoai, tong_tien_ban_dau, tong_tien_phai_tra, trang_thai, loai_hoa_don, ngay_tao) "
                + "VALUES (?, ?, ?, ?, ?, 1, ?)", "T230HD" + (++stt), sdt, tien, tien, trangThai, ngay + " 03:00:00");
    }

    @Test
    @DisplayName("SĐT: chuẩn hóa +84 / khoảng trắng; sai định dạng báo lỗi")
    void sdt() {
        assertThat(VongQuayService.chuanHoaSdt("+84 923 000 230")).isEqualTo(SDT);
        assertThat(VongQuayService.chuanHoaSdt("0923.000.230")).isEqualTo(SDT);
        assertThatThrownBy(() -> VongQuayService.chuanHoaSdt("12345")).hasMessageContaining("không hợp lệ");
    }

    @Test
    @DisplayName("Lượt theo SĐT: mỗi 3 triệu đơn Hoàn thành trong thời gian chương trình = 1 lượt; đơn hủy / ngoài kỳ không tính")
    void trangThai() {
        don("2031-01-05", 4_000_000, 3, SDT);
        don("2031-01-06", 3_500_000, 3, SDT);
        don("2031-01-06", 9_000_000, 4, SDT);       // hủy
        don("2030-12-31", 9_000_000, 3, SDT);       // trước chương trình
        var tt = vq.trangThai("+84923000230", NGAY);
        assertThat(tt.daMua()).isEqualByComparingTo("7500000");
        assertThat(tt.soLuotDuoc()).isEqualTo(2);
        assertThat(tt.conLai()).isEqualTo(2);
        assertThat(tt.conThieu()).isEqualByComparingTo("1500000");
        assertThat(tt.soDienThoai()).isEqualTo("0923***230");
        assertThat(tt.o()).hasSize(3);
    }

    @Test
    @DisplayName("Quay: voucher → phiếu cá nhân trong ví khách; hiện vật → mã nhận; ô hết số lượng không ra nữa; hết lượt báo còn thiếu")
    void quay() {
        don("2031-01-05", 9_200_000, 3, SDT);   // 3 lượt
        soNgauNhien.addAll(java.util.List.of(0, 60, 60));   // voucher, giày, (giày hết → chọn lại) voucher
        var k1 = vq.quay(SDT, "WEB", null, NGAY);
        assertThat(k1.luot().loai()).isEqualTo("VOUCHER_TIEN");
        assertThat(k1.luot().maPhieu()).startsWith("VQ");
        int idKhach = k1.luot().idKhachHang();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM phieu_giam_gia_khach_hang pk JOIN phieu_giam_gia p ON p.id_phieu_giam_gia = pk.id_phieu_giam_gia "
                + "WHERE pk.id_khach_hang = ? AND p.loai_phieu = 1 AND p.so_luong = 1 AND p.ma_phieu_giam = ?", Integer.class, idKhach, k1.luot().maPhieu())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM vi_voucher WHERE id_khach_hang = ?", Integer.class, idKhach)).isEqualTo(1);
        var k2 = vq.quay(SDT, "QUAY", "NV Test", NGAY);
        assertThat(k2.luot().idQua()).isEqualTo(quaGiay);
        assertThat(k2.luot().maNhan()).matches("QUA-[A-Z0-9]{6}");
        assertThat(k2.luot().trangThaiNhan()).isEqualTo(VongQuayService.CHUA_CHON);
        assertThat(k2.viTriO()).isEqualTo(1);
        var k3 = vq.quay(SDT, "WEB", null, NGAY);   // giày (so_luong 1) đã hết → không ra giày
        assertThat(k3.luot().idQua()).isNotEqualTo(quaGiay);
        assertThat(k3.trangThai().conLai()).isZero();
        assertThatThrownBy(() -> vq.quay(SDT, "WEB", null, NGAY)).hasMessageContaining("Hết lượt").hasMessageContaining("2.800.000");
        assertThatThrownBy(() -> vq.quay(SDT, "WEB", null, LocalDate.of(2031, 2, 1))).hasMessageContaining("đã kết thúc");
        assertThat(vq.quaCuaSdt(SDT)).hasSize(2);   // ô "chúc may mắn" không tính là quà
        assertThat(k3.luot().idQua()).isEqualTo(quaKhong);
    }

    @Test
    @DisplayName("Trao quà tại quầy: phải đúng SĐT + mã; trao rồi không trao lại")
    void traoQua() {
        don("2031-01-05", 3_000_000, 3, SDT);
        soNgauNhien.add(60);
        var l = vq.quay(SDT, "WEB", null, NGAY).luot();
        assertThatThrownBy(() -> vq.traoQua(l.maNhan(), "0923000231", "NV", NGAY)).hasMessageContaining("không khớp");
        assertThat(vq.traoQua(l.maNhan().toLowerCase(), SDT, "NV", NGAY).trangThaiNhan()).isEqualTo(VongQuayService.DA_NHAN);
        assertThatThrownBy(() -> vq.traoQua(l.maNhan(), SDT, "NV", NGAY)).hasMessageContaining("đã được trao");
    }

    @Test
    @DisplayName("Cách nhận: gửi ship tính phí theo địa chỉ; gửi kèm đơn → đơn online mới tiếp theo được gắn quà + ghi chú")
    void cachNhan() {
        don("2031-01-05", 6_000_000, 3, SDT);
        soNgauNhien.addAll(java.util.List.of(60, 99));
        var giay = vq.quay(SDT, "WEB", null, NGAY).luot();
        int idKhach = giay.idKhachHang();
        assertThatThrownBy(() -> vq.chonCachNhan(idKhach + 1, giay.id(), 1, null, null, null, NGAY)).hasMessageContaining("không phải của bạn");
        var ship = vq.chonCachNhan(idKhach, giay.id(), VongQuayService.GUI_SHIP, "Người Nhận", "0923000231", "1 Tây Sơn, Đống Đa, Hà Nội", NGAY);
        assertThat(ship.trangThaiNhan()).isEqualTo(VongQuayService.GUI_SHIP);
        assertThat(ship.phiShip()).isNotNull();
        assertThat(vq.chonCachNhan(idKhach, giay.id(), VongQuayService.KEM_DON, null, null, null, NGAY).diaChi()).isNull();
        jdbc.update("INSERT INTO hoa_don (id_khach_hang, ma_hoa_don, trang_thai, loai_hoa_don, ghi_chu) VALUES (?, 'T230KEM', 0, 1, N'Giao giờ hành chính')", idKhach);
        int idDon = jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don WHERE ma_hoa_don = 'T230KEM'", Integer.class);
        assertThat(vq.ganDonTiepTheo(idKhach, idDon)).singleElement().asString().contains(giay.maNhan());
        assertThat(jdbc.queryForObject("SELECT ghi_chu FROM hoa_don WHERE id_hoa_don = ?", String.class, idDon))
                .startsWith("Giao giờ hành chính | Gửi kèm quà vòng quay: Giày");
        assertThat(vq.luot(giay.id()).maHoaDonKem()).isEqualTo("T230KEM");
        assertThatThrownBy(() -> vq.chonCachNhan(idKhach, giay.id(), 1, null, null, null, NGAY)).hasMessageContaining("đã gắn vào đơn");
        assertThat(vq.capNhatGui(giay.id(), VongQuayService.DA_GUI, null, "NV").trangThaiNhan()).isEqualTo(VongQuayService.DA_GUI);
        assertThat(vq.capNhatGui(giay.id(), VongQuayService.DA_NHAN, null, "NV").trangThaiNhan()).isEqualTo(VongQuayService.DA_NHAN);
    }

    @Test
    @DisplayName("#233 Xác suất theo %: lưu cả bảng phải tổng đúng 100%; sửa quà không gửi xác suất thì giữ nguyên; quà mới 0%")
    void tiLePhanTram() {
        assertThatThrownBy(() -> vq.luuTiLe(java.util.Map.of(quaVoucher, 5000))).hasMessageContaining("50,5%").hasMessageContaining("đúng 100%");
        assertThatThrownBy(() -> vq.luuTiLe(java.util.Map.of(quaVoucher, 12000))).hasMessageContaining("từ 0% đến 100%");
        var ds = vq.luuTiLe(java.util.Map.of(quaVoucher, 6050, quaGiay, 3900, quaKhong, 50));
        assertThat(ds).extracting(VongQuayService.Qua::tiLe).containsExactly(6050, 3900, 50);
        var sua = vq.luuQua(quaGiay, "Giày mới", "HIEN_VAT", null, null, null, null, 1, "#123456", 2, true);
        assertThat(sua.tiLe()).isEqualTo(3900);
        assertThat(sua.ten()).isEqualTo("Giày mới");
        var moi = vq.luuQua(null, "Mũ", "HIEN_VAT", null, null, null, null, 10, null, 9, true);
        assertThat(moi.tiLe()).isZero();
    }

    /** #239: đơn online (chưa hoàn thành) + dòng thanh toán thành công theo phương thức. */
    private int donTra(String ngay, long tongDon, int trangThai, String phuongThuc, long daTra) {
        String ma = "T239HD" + (++stt);
        jdbc.update("INSERT INTO hoa_don (ma_hoa_don, so_dien_thoai, tong_tien_ban_dau, tong_tien_phai_tra, trang_thai, loai_hoa_don, ngay_tao) "
                + "VALUES (?, ?, ?, ?, ?, 1, ?)", ma, SDT, tongDon, tongDon, trangThai, ngay + " 03:00:00");
        int id = jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don WHERE ma_hoa_don = ?", Integer.class, ma);
        if (daTra > 0) jdbc.update("INSERT INTO thanh_toan_hoa_don (id_hoa_don, id_phuong_thuc_thanh_toan, so_tien, trang_thai) "
                + "SELECT ?, id_phuong_thuc_thanh_toan, ?, 1 FROM phuong_thuc_thanh_toan WHERE ma_phuong_thuc = ?", id, daTra, phuongThuc);
        return id;
    }

    @Test
    @DisplayName("#239 Tiền tính lượt: trả đủ online tính ngay; COD có cọc tính phần cọc; COD không cọc / tiền mặt chưa tính; hoàn thành tính đủ")
    void tienOnline() {
        donTra("2031-01-05", 3_000_000, 1, "BANK", 3_000_000);     // chuyển khoản đủ, chưa hoàn thành → 3tr
        donTra("2031-01-05", 8_000_000, 0, "VNPAY", 1_600_000);    // COD cọc 20% qua VNPay → 1,6tr
        donTra("2031-01-06", 5_000_000, 2, null, 0);               // COD không cọc đang giao → 0
        donTra("2031-01-06", 2_000_000, 9, "CASH", 2_000_000);     // đã giao, thu tiền mặt COD nhưng chưa hoàn thành → 0
        donTra("2031-01-07", 1_000_000, 3, null, 0);               // hoàn thành → đủ 1tr
        donTra("2031-01-07", 9_000_000, 4, "BANK", 9_000_000);     // đã hủy → 0
        var tt = vq.trangThai(SDT, NGAY);
        assertThat(tt.daMua()).isEqualByComparingTo("5600000");
        assertThat(tt.soLuotDuoc()).isEqualTo(1);
    }

    @Test
    @DisplayName("#239 Thu hồi: đơn trả online bị hủy → thu hồi lượt mới nhất (voucher vô hiệu + gỡ khỏi ví, hiện vật trả kho); quà đã trao không thu hồi → cần xử lý")
    void thuHoi() {
        int don = donTra("2031-01-05", 6_000_000, 1, "BANK", 6_000_000);   // 2 lượt
        soNgauNhien.addAll(java.util.List.of(60, 0));                    // lượt 1: giày, lượt 2: voucher
        var giay = vq.quay(SDT, "WEB", null, NGAY).luot();
        var voucher = vq.quay(SDT, "WEB", null, NGAY).luot();
        vq.traoQua(giay.maNhan(), SDT, "NV", NGAY);                      // giày đã trao → không thu hồi được
        jdbc.update("UPDATE hoa_don SET trang_thai = 4 WHERE id_hoa_don = ?", don);
        var ct = vq.chuongTrinh(NGAY);
        assertThat(vq.thuHoi(voucher.idKhachHang(), SDT, ct)).isEqualTo(1);
        var v = vq.luot(voucher.id());
        assertThat(v.daThuHoi()).isTrue();
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM phieu_giam_gia WHERE ma_phieu_giam = ?", Boolean.class, v.maPhieu())).isFalse();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM vi_voucher WHERE id_khach_hang = ?", Integer.class, v.idKhachHang())).isZero();
        var g = vq.luot(giay.id());
        assertThat(g.daThuHoi()).isFalse();
        assertThat(g.canXuLy()).isTrue();
        assertThat(vq.thuHoi(voucher.idKhachHang(), SDT, ct)).isZero();   // chạy lại không thu hồi thêm
        assertThat(vq.tongKet()).containsEntry("canXuLy", 1);
        assertThatThrownBy(() -> vq.chonCachNhan(v.idKhachHang(), v.id(), 1, null, null, null, NGAY)).hasMessageContaining("thu hồi");
    }

    @Test
    @DisplayName("#239 Thu hồi hiện vật chưa trao: trả lại kho quà; quay lại được khi mua bù")
    void thuHoiHienVat() {
        int don = donTra("2031-01-05", 3_000_000, 1, "CARD", 3_000_000);
        soNgauNhien.add(60);
        var giay = vq.quay(SDT, "WEB", null, NGAY).luot();
        assertThat(jdbc.queryForObject("SELECT da_trung FROM vong_quay_qua WHERE id_qua = ?", Integer.class, quaGiay)).isEqualTo(1);
        jdbc.update("UPDATE hoa_don SET trang_thai = 6 WHERE id_hoa_don = ?", don);   // đã hoàn hàng
        assertThatThrownBy(() -> vq.quay(SDT, "WEB", null, NGAY)).hasMessageContaining("Hết lượt");   // quay() tự thu hồi trước → hết lượt
        assertThat(vq.luot(giay.id()).daThuHoi()).isTrue();
        assertThat(jdbc.queryForObject("SELECT da_trung FROM vong_quay_qua WHERE id_qua = ?", Integer.class, quaGiay)).isZero();
        donTra("2031-01-08", 3_000_000, 3, null, 0);                                  // mua bù (hoàn thành) → có lại 1 lượt
        soNgauNhien.add(0);
        var moi = vq.quay(SDT, "WEB", null, NGAY);
        assertThat(moi.luot().loai()).isEqualTo("VOUCHER_TIEN");
        assertThat(moi.trangThai().conLai()).isZero();
    }
}
