package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.repository.KhachHangRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #198: chống bom hàng COD — COD chỉ cho khách đã đăng nhập + email đã xác thực (OTP), tối đa 2 đơn COD chưa giao
 * xong mỗi tài khoản / SĐT / địa chỉ. Chạy: ./mvnw test -Dtest=ChongBomCodDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1",
        "bshoes.cod.bat-buoc-xac-thuc=true",
        "bshoes.cod.toi-da-don-mo=2"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ChongBomCodDbIT {

    private static final int BT = 2;   // 2.890.000đ / đôi — dưới ngưỡng cọc
    private static final String DIA_CHI = "198 Tây Sơn, Phường Kim Liên, Thành phố Hà Nội";

    @Autowired HoaDonService hoaDon;
    @Autowired BoomHangService boom;
    @Autowired KhachHangRepository khachRepo;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    /** Bắt thư thay vì gửi thật. */
    static class ThuGia extends EmailService {
        final List<String> noiDung = new ArrayList<>();
        ThuGia() { super(null, "", "test"); }
        @Override public void gui(String toi, String tieuDe, String nd) { noiDung.add(nd); }
        String maCuoi() {
            Matcher m = Pattern.compile("(\\d{6})").matcher(noiDung.get(noiDung.size() - 1));
            assertThat(m.find()).isTrue();
            return m.group(1);
        }
    }

    @BeforeEach
    void ton() {
        jdbc.update("UPDATE san_pham_chi_tiet SET so_luong_ton = 50 WHERE id_san_pham_chi_tiet = ?", BT);
    }

    private int taoKhach(String sdt, String email, boolean daXacThuc) {
        jdbc.update("INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, so_dien_thoai, email, email_da_xac_thuc) VALUES (?, N'Khách Test', ?, ?, ?)",
                "T198" + sdt.substring(6), sdt, email, daXacThuc ? email : null);
        return jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WHERE so_dien_thoai = ? AND trang_thai_xoa = 0", Integer.class, sdt);
    }

    private HoaDonDto dat(Integer idKhach, String sdt, String diaChi, String hinhThuc) {
        CheckoutRequest r = new CheckoutRequest();
        r.setIdKhachHang(idKhach);
        r.setTenNguoiNhan("Khách Test");
        r.setSoDienThoai(sdt);
        r.setDiaChi(diaChi);
        r.setHinhThucThanhToan(hinhThuc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        HoaDonDto d = hoaDon.datHangOnline(r);
        em.flush();   // lần đặt sau đếm đơn bằng SQL thuần
        return d;
    }

    @Test
    @DisplayName("Khách vãng lai không chọn được COD, chuyển khoản vẫn được")
    void vangLai() {
        assertThatThrownBy(() -> dat(null, "0911980001", DIA_CHI, "COD"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("đã đăng nhập và xác thực email");
        assertThat(boom.kiemTraDuocCod(null, "0911980001", null).lyDo()).isEqualTo("DANG_NHAP");
        assertThat(dat(null, "0911980001", DIA_CHI, "BANK").getId()).isNotNull();
    }

    @Test
    @DisplayName("Tài khoản chưa xác thực email → không COD; nhập đúng OTP thì COD được; đổi email phải xác thực lại")
    void xacThucOtp() {
        int id = taoKhach("0911980002", "khach198b@example.invalid", false);
        assertThat(boom.kiemTraDuocCod(id, "0911980002", DIA_CHI).lyDo()).isEqualTo("XAC_THUC");
        assertThatThrownBy(() -> dat(id, "0911980002", DIA_CHI, "COD")).hasMessageContaining("xác thực email");

        ThuGia thu = new ThuGia();
        XacThucEmailService xt = new XacThucEmailService(khachRepo, thu);
        xt.guiMa(id);
        assertThatThrownBy(() -> xt.guiMa(id)).hasMessageContaining("đợi");   // gửi lại quá nhanh
        String ma = thu.maCuoi();
        String sai = ma.equals("000000") ? "111111" : "000000";
        assertThatThrownBy(() -> xt.xacThuc(id, sai)).hasMessageContaining("Còn 4 lần");
        xt.xacThuc(id, ma);
        em.flush();
        assertThat(khachRepo.findById(id).orElseThrow().daXacThucEmail()).isTrue();
        assertThat(dat(id, "0911980002", DIA_CHI, "COD").getId()).isNotNull();

        var k = khachRepo.findById(id).orElseThrow();
        k.setEmail("khac198b@example.invalid");
        khachRepo.save(k);
        em.flush();
        assertThat(boom.kiemTraDuocCod(id, "0911980002", null).lyDo()).isEqualTo("XAC_THUC");
    }

    @Test
    @DisplayName("Tối đa 2 đơn COD chưa giao xong; đơn thứ 3 phải trả trước; hủy bớt thì COD lại được")
    void toiDaHaiDon() {
        int id = taoKhach("0911980003", "khach198c@example.invalid", true);
        HoaDonDto d1 = dat(id, "0911980003", DIA_CHI, "COD");
        dat(id, "0911980003", DIA_CHI, "COD");
        assertThatThrownBy(() -> dat(id, "0911980003", DIA_CHI, "COD"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("2 đơn thanh toán khi nhận hàng chưa giao xong");
        assertThat(dat(id, "0911980003", DIA_CHI, "BANK").getId()).isNotNull();   // đơn trả trước không tính
        hoaDon.huy(d1.getId(), 3);
        em.flush();
        assertThat(dat(id, "0911980003", DIA_CHI, "COD").getId()).isNotNull();
    }

    @Test
    @DisplayName("Đổi SĐT / tài khoản nhưng cùng địa chỉ (khác hoa thường, dấu cách, dấu phẩy) vẫn bị tính")
    void cungDiaChi() {
        int a = taoKhach("0911980004", "khach198d@example.invalid", true);
        int b = taoKhach("0911980005", "khach198e@example.invalid", true);
        dat(a, "0911980004", DIA_CHI, "COD");
        dat(a, "0911980004", DIA_CHI, "COD");
        String diaChiKhac = "198  tây sơn phường kim liên, thành phố hà nội.";
        assertThat(boom.kiemTraDuocCod(b, "0911980005", diaChiKhac).lyDo()).isEqualTo("DON_MO");
        assertThatThrownBy(() -> dat(b, "0911980005", diaChiKhac, "COD")).hasMessageContaining("chưa giao xong");
        assertThat(dat(b, "0911980005", "5 Láng Hạ, Phường Láng, Thành phố Hà Nội", "COD").getId()).isNotNull();
    }
}
