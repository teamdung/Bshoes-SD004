package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.KhoDto;
import com.vn.test.bshoes.entity.BienDongTonKho;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UC-AD-58: kiểm tra / gộp dòng phiếu nhập, mã phiếu, tổng hợp lịch sử tồn. */
class KhoServiceTest {

    // Các hàm tĩnh nằm trong service.impl (package-private) — gọi qua reflection để test
    // không phải đặt cùng package với code.
    @SuppressWarnings("unchecked")
    private static List<KhoDto.DongNhap> gopDong(KhoDto.PhieuNhapRequest req) throws Exception {
        Method m = Class.forName("com.vn.test.bshoes.service.impl.KhoServiceImpl").getDeclaredMethod("gopDong", KhoDto.PhieuNhapRequest.class);
        m.setAccessible(true);
        try {
            return (List<KhoDto.DongNhap>) m.invoke(null, req);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw (Exception) e.getCause();
        }
    }

    private static Object goi(String ten, Class<?>[] kieu, Object... args) throws Exception {
        Method m = Class.forName("com.vn.test.bshoes.service.impl.KhoServiceImpl").getDeclaredMethod(ten, kieu);
        m.setAccessible(true);
        return m.invoke(null, args);
    }

    private static KhoDto.PhieuNhapRequest req(KhoDto.DongNhap... dong) {
        return new KhoDto.PhieuNhapRequest("test", new ArrayList<>(List.of(dong)));
    }

    private static KhoDto.DongNhap d(Integer id, Integer sl, String gia) {
        return new KhoDto.DongNhap(id, sl, gia == null ? null : new BigDecimal(gia));
    }

    @Test
    @DisplayName("Gộp dòng trùng biến thể: cộng số lượng, giá nhập lấy dòng sau có giá")
    void gopTrung() throws Exception {
        List<KhoDto.DongNhap> r = gopDong(req(d(1, 5, "100000"), d(2, 3, null), d(1, 2, "120000"), d(1, 1, null)));
        assertThat(r).hasSize(2);
        assertThat(r.get(0).getIdSanPhamChiTiet()).isEqualTo(1);
        assertThat(r.get(0).getSoLuong()).isEqualTo(8);
        assertThat(r.get(0).getGiaNhap()).isEqualByComparingTo("120000");
        assertThat(r.get(1).getSoLuong()).isEqualTo(3);
        assertThat(r.get(1).getGiaNhap()).isNull();
    }

    @Test
    @DisplayName("Từ chối: phiếu rỗng, thiếu biến thể, số lượng ≤ 0, giá âm, quá 100000, quá 100 dòng")
    void tuChoi() {
        assertThatThrownBy(() -> gopDong(req())).hasMessageContaining("ít nhất một dòng");
        assertThatThrownBy(() -> gopDong(null)).hasMessageContaining("ít nhất một dòng");
        assertThatThrownBy(() -> gopDong(req(d(null, 1, null)))).hasMessageContaining("thiếu biến thể");
        assertThatThrownBy(() -> gopDong(req(d(1, 0, null)))).hasMessageContaining("lớn hơn 0");
        assertThatThrownBy(() -> gopDong(req(d(1, null, null)))).hasMessageContaining("lớn hơn 0");
        assertThatThrownBy(() -> gopDong(req(d(1, 2, "-1")))).hasMessageContaining("không được âm");
        assertThatThrownBy(() -> gopDong(req(d(1, 60000, null), d(1, 50000, null)))).hasMessageContaining("tối đa 100000");
        KhoDto.DongNhap[] nhieu = new KhoDto.DongNhap[101];
        for (int i = 0; i < nhieu.length; i++) nhieu[i] = d(i + 1, 1, null);
        assertThatThrownBy(() -> gopDong(req(nhieu))).hasMessageContaining("Tối đa 100 dòng");
    }

    @Test
    @DisplayName("Mã phiếu PN + 5 chữ số")
    void maPhieu() throws Exception {
        assertThat(goi("maPhieu", new Class<?>[]{int.class}, 7)).isEqualTo("PN00007");
        assertThat(goi("maPhieu", new Class<?>[]{int.class}, 123456)).isEqualTo("PN123456");
    }

    private static BienDongTonKho bd(String loai, int x) {
        BienDongTonKho b = new BienDongTonKho();
        b.setLoai(loai);
        b.setSoLuongThayDoi(x);
        b.setTonTruoc(0);
        b.setTonSau(0);
        return b;
    }

    @Test
    @DisplayName("Tổng hợp lịch sử: tồn ban đầu + nhập − xuất + hoàn ± điều chỉnh = tồn hiện tại")
    void tongHop() throws Exception {
        List<BienDongTonKho> ds = List.of(bd("KHOI_TAO", 20), bd("XUAT", -3), bd("NHAP", 10), bd("HOAN", 1), bd("DIEU_CHINH", -2), bd("XUAT", -1));
        Class<?>[] kieu = {Integer.class, String.class, Integer.class, List.class};
        KhoDto.LichSuTon r = (KhoDto.LichSuTon) goi("tongHop", kieu, 5, "SKU-1", 25, ds);
        assertThat(r.getTongKhoiTao()).isEqualTo(20);
        assertThat(r.getTongNhap()).isEqualTo(10);
        assertThat(r.getTongXuat()).isEqualTo(4);
        assertThat(r.getTongHoan()).isEqualTo(1);
        assertThat(r.getTongDieuChinh()).isEqualTo(-2);
        assertThat(r.isKhop()).isTrue();
        assertThat(r.getDong()).extracting(KhoDto.BienDong::getNhan).contains("Nhập kho", "Xuất (bán / giữ hàng)");

        KhoDto.LichSuTon lech = (KhoDto.LichSuTon) goi("tongHop", kieu, 5, "SKU-1", 30, ds);
        assertThat(lech.isKhop()).isFalse();
    }
}
