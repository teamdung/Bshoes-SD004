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

import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #215: ngân hàng / thẻ liên kết (mô phỏng) — kiểm tra khi thêm, chỉ lưu 4 số cuối; thanh toán đơn CARD bằng OTP.
 * Chạy: ./mvnw test -Dtest=LienKetThanhToanDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class LienKetThanhToanDbIT {

    private static final int BT = 2;
    private static final YearMonth THANG = YearMonth.of(2026, 11);
    private static final String VISA = "4111 1111 1111 1111";

    @Autowired LienKetThanhToanService lk;
    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int taoKhach(String sdt) {
        jdbc.update("INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, so_dien_thoai, email) VALUES (?, N'Khách Liên Kết', ?, ?)",
                "T215" + sdt.substring(6), sdt, "lk" + sdt + "@example.invalid");
        return jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WHERE so_dien_thoai = ? AND trang_thai_xoa = 0", Integer.class, sdt);
    }

    private LienKetThanhToanService.ThemRequest the(String so, String hetHan, String cvv) {
        return new LienKetThanhToanService.ThemRequest("THE", null, so, "Nguyễn Văn Đức", hetHan, cvv, null);
    }

    private int ton() {
        em.flush();
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, BT);
    }

    private void datTon(int n) {
        em.flush();
        jdbc.update("UPDATE san_pham_chi_tiet SET so_luong_ton = ? WHERE id_san_pham_chi_tiet = ?", n, BT);
        em.clear();
    }

    private HoaDonDto datThe(Integer idKhach, Integer idLienKet) {
        CheckoutRequest r = new CheckoutRequest();
        r.setIdKhachHang(idKhach);
        r.setTenNguoiNhan("Khách Liên Kết");
        r.setSoDienThoai("0912150215");
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan("CARD");
        r.setIdLienKet(idLienKet);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        HoaDonDto d = hoaDon.datHangOnline(r);
        em.flush();
        return d;
    }

    @Test
    @DisplayName("Thêm ngân hàng: chuẩn hóa tên in hoa không dấu, chỉ lưu 4 số cuối, cái đầu là mặc định; sai thì báo lỗi")
    void themNganHang() {
        int k = taoKhach("0912150001");
        var a = lk.them(k, new LienKetThanhToanService.ThemRequest("NGAN_HANG", "VCB", "0011 0023 4567 89", "nguyễn văn đức", null, null, null), THANG);
        assertThat(a.tenNganHang()).isEqualTo("Vietcombank");
        assertThat(a.soCuoi()).isEqualTo("6789");
        assertThat(a.chuTaiKhoan()).isEqualTo("NGUYEN VAN DUC");
        assertThat(a.macDinh()).isTrue();
        assertThatThrownBy(() -> lk.them(k, new LienKetThanhToanService.ThemRequest("NGAN_HANG", "XYZ", "12345678", "A B", null, null, null), THANG))
                .hasMessageContaining("Chọn ngân hàng");
        assertThatThrownBy(() -> lk.them(k, new LienKetThanhToanService.ThemRequest("NGAN_HANG", "TCB", "1234", "A B", null, null, null), THANG))
                .hasMessageContaining("8–19");
        assertThatThrownBy(() -> lk.them(k, new LienKetThanhToanService.ThemRequest("NGAN_HANG", "VCB", "001100234567 89", "Nguyen Van Duc", null, null, null), THANG))
                .hasMessageContaining("đã được liên kết");
        em.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM phuong_thuc_lien_ket WHERE id_khach_hang = ? AND so_cuoi <> '6789'", Integer.class, k)).isZero();
    }

    @Test
    @DisplayName("Thêm thẻ: Luhn, loại thẻ theo đầu số, hạn, CVV; không lưu số đầy đủ / CVV; mặc định + xóa")
    void themThe() {
        int k = taoKhach("0912150002");
        var v = lk.them(k, the(VISA, "12/28", "123"), THANG);
        assertThat(v.maNganHang()).isEqualTo("VISA");
        assertThat(v.soCuoi()).isEqualTo("1111");
        assertThat(v.hetHan()).isEqualTo("12/28");
        assertThatThrownBy(() -> lk.them(k, the("4111111111111112", "12/28", "123"), THANG)).hasMessageContaining("Số thẻ không hợp lệ");
        assertThatThrownBy(() -> lk.them(k, the("378282246310005", "12/28", "1234"), THANG)).hasMessageContaining("Visa, Mastercard hoặc JCB");
        assertThatThrownBy(() -> lk.them(k, the("5555555555554444", "10/26", "123"), THANG)).hasMessageContaining("hết hạn");
        assertThatThrownBy(() -> lk.them(k, the("5555555555554444", "13/28", "123"), THANG)).hasMessageContaining("MM/YY");
        assertThatThrownBy(() -> lk.them(k, the("5555555555554444", "12/28", "12"), THANG)).hasMessageContaining("CVV");
        var m = lk.them(k, the("5555 5555 5555 4444", "11/26", "123"), THANG);
        assertThat(m.maNganHang()).isEqualTo("MASTERCARD");
        assertThat(m.macDinh()).isFalse();
        assertThat(lk.them(k, the("3530111333300000", "01/30", "123"), THANG).maNganHang()).isEqualTo("JCB");
        em.flush();
        String tatCa = String.join("|", jdbc.queryForList("SELECT CONCAT(ma_ngan_hang, chu_tai_khoan, so_cuoi, het_han) FROM phuong_thuc_lien_ket WHERE id_khach_hang = ?", String.class, k));
        assertThat(tatCa).doesNotContain("4111111111111111").doesNotContain("123");

        lk.datMacDinh(k, m.id());
        assertThat(lk.danhSach(k).get(0).id()).isEqualTo(m.id());
        lk.xoa(k, m.id());
        assertThat(lk.danhSach(k)).hasSize(2).anyMatch(LienKetThanhToanService.LienKet::macDinh);
        int khac = taoKhach("0912150003");
        assertThatThrownBy(() -> lk.xoa(khac, v.id())).hasMessageContaining("Không tìm thấy");   // thẻ của người khác
    }

    @Test
    @DisplayName("Đặt đơn thẻ: chỉ khách đăng nhập; chưa trừ kho; OTP sai báo còn lượt; đúng → thanh toán xong, trừ kho")
    void thanhToanOtp() {
        datTon(10);
        int k = taoKhach("0912150004");
        var v = lk.them(k, the(VISA, "12/28", "123"), THANG);
        assertThatThrownBy(() -> datThe(null, v.id())).hasMessageContaining("đã đăng nhập");
        int khac = taoKhach("0912150005");
        assertThatThrownBy(() -> datThe(khac, v.id())).hasMessageContaining("Không tìm thấy");

        HoaDonDto d = datThe(k, v.id());
        assertThat(d.getChuaTruKho()).isTrue();
        assertThat(ton()).isEqualTo(10);
        assertThatThrownBy(() -> lk.guiOtp(khac, d.getId())).hasMessageContaining("Không tìm thấy");

        var o = lk.guiOtp(k, d.getId());
        assertThat(o.otpMoPhong()).matches("\\d{6}");
        assertThat(o.moTa()).contains("Visa •••• 1111");
        String sai = o.otpMoPhong().equals("000000") ? "111111" : "000000";
        assertThatThrownBy(() -> lk.xacNhanOtp(k, d.getId(), sai)).hasMessageContaining("Còn 4 lần");
        HoaDonDto x = lk.xacNhanOtp(k, d.getId(), o.otpMoPhong());
        assertThat(x.getChuaTruKho()).isFalse();
        assertThat(x.getTienConThieu()).isZero();
        assertThat(ton()).isEqualTo(9);
        em.flush();
        assertThat(jdbc.queryForObject("SELECT TOP 1 ghi_chu FROM thanh_toan_hoa_don WHERE id_hoa_don = ? ORDER BY id_thanh_toan DESC",
                String.class, d.getId())).isEqualTo("Đã thanh toán — Visa •••• 1111");
        assertThatThrownBy(() -> lk.guiOtp(k, d.getId())).hasMessageContaining("không có khoản");   // đã thanh toán
    }

    @Test
    @DisplayName("Kho vừa hết trước khi nhập OTP → chặn, không ghi nhận tiền")
    void hetHangChan() {
        datTon(10);
        int k = taoKhach("0912150006");
        var v = lk.them(k, the(VISA, "12/28", "123"), THANG);
        HoaDonDto d = datThe(k, v.id());
        var o = lk.guiOtp(k, d.getId());
        datTon(0);
        assertThatThrownBy(() -> lk.xacNhanOtp(k, d.getId(), o.otpMoPhong())).hasMessageContaining("vừa hết hàng");
        assertThatThrownBy(() -> lk.guiOtp(k, d.getId())).hasMessageContaining("vừa hết hàng");
        assertThat(hoaDon.findById(d.getId()).getTongTienDaThanhToan()).isZero();
    }
}
