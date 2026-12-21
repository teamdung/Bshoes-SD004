package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.PhuongThucThanhToan;
import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.entity.ThanhToanHoaDon;
import com.vn.test.bshoes.repository.HoaDonChiTietRepository;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.LichSuHoaDonRepository;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.PhieuGiamGiaRepository;
import com.vn.test.bshoes.repository.PhuongThucThanhToanRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** UC-AD-49: thanh toán VNPay — ký / kiểm chữ ký, IPN idempotent, thất bại giữ đơn chờ, đổi sang COD. */
class VnPayServiceTest {

    private static final String SECRET = "TESTSECRETKEY";
    private final List<HoaDonChiTiet> dong = new ArrayList<>();
    private final List<ThanhToanHoaDon> tt = new ArrayList<>();
    private HoaDon don;
    private HoaDonServiceImpl hoaDon;
    private VnPayService vnPay;
    private ThanhToanHoaDonRepository ttRepo;

    @BeforeEach
    void setUp() {
        HoaDonRepository hoaDonRepo = mock(HoaDonRepository.class);
        HoaDonChiTietRepository chiTietRepo = mock(HoaDonChiTietRepository.class);
        SanPhamChiTietRepository spctRepo = mock(SanPhamChiTietRepository.class);
        ttRepo = mock(ThanhToanHoaDonRepository.class);
        PhuongThucThanhToanRepository ptRepo = mock(PhuongThucThanhToanRepository.class);
        hoaDon = spy(new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, spctRepo, mock(NhanVienRepository.class),
                mock(KhachHangRepository.class), mock(PhieuGiamGiaRepository.class), mock(LichSuHoaDonRepository.class),
                ttRepo, ptRepo, mock(GiaBanService.class)));
        when(hoaDonRepo.save(any(HoaDon.class))).thenAnswer(i -> {
            HoaDon h = i.getArgument(0);
            if (h.getId() == null) h.setId(42);
            don = h;
            return h;
        });
        when(hoaDonRepo.findById(42)).thenAnswer(i -> Optional.ofNullable(don));
        when(chiTietRepo.save(any(HoaDonChiTiet.class))).thenAnswer(i -> { dong.add(i.getArgument(0)); return i.getArgument(0); });
        when(chiTietRepo.findByHoaDon(anyInt())).thenAnswer(i -> new ArrayList<>(dong));
        when(ttRepo.save(any(ThanhToanHoaDon.class))).thenAnswer(i -> {
            ThanhToanHoaDon t = i.getArgument(0);
            if (t.getId() == null) { t.setId(tt.size() + 1); tt.add(t); }
            return t;
        });
        when(ttRepo.findByHoaDon(anyInt())).thenAnswer(i -> new ArrayList<>(tt));
        when(ttRepo.findById(anyInt())).thenAnswer(i -> tt.stream().filter(t -> t.getId().equals(i.getArgument(0))).findFirst());
        for (String ma : new String[]{"CASH", "BANK", "VNPAY"}) {
            when(ptRepo.findByMaPhuongThuc(ma)).thenReturn(Optional.of(new PhuongThucThanhToan(null, ma, ma, true, false)));
        }
        SanPham sp = new SanPham();
        sp.setTenSanPham("Nike Dunk Low Panda");
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setSoLuongTon(100);   // #196: lúc đặt kiểm tra đủ tồn (COD không cọc chưa trừ)
        v.setId(7);
        v.setIdSanPham(sp);
        v.setSku("DUNK-42");
        v.setDonGia(new BigDecimal("1000000"));
        when(spctRepo.findById(7)).thenReturn(Optional.of(v));
        when(spctRepo.decrementStock(anyInt(), anyInt())).thenReturn(1);

        Clock dongHo = Clock.fixed(Instant.parse("2026-10-29T03:00:00Z"), ZoneOffset.UTC);
        vnPay = new VnPayService(ttRepo, hoaDon, dongHo, "TESTTMN", SECRET,
                "https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html", "http://localhost:5173/thanh-toan/vnpay");
    }

    private void datHang(String ht) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Nguyễn Văn A");
        r.setSoDienThoai("0912345678");
        r.setDiaChi("Hà Nội");
        r.setHinhThucThanhToan(ht);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(7);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        hoaDon.datHangOnline(r);
    }

    /** Tham số VNPay gửi về (giả lập cổng), ký bằng cùng khóa bí mật. */
    private Map<String, String> ketQuaVnPay(String txnRef, String amount, String rsp) {
        Map<String, String> p = new HashMap<>();
        p.put("vnp_TmnCode", "TESTTMN");
        p.put("vnp_TxnRef", txnRef);
        p.put("vnp_Amount", amount);
        p.put("vnp_ResponseCode", rsp);
        p.put("vnp_TransactionStatus", rsp);
        p.put("vnp_TransactionNo", "14123456");
        p.put("vnp_OrderInfo", "Thanh toan don HD42");
        p.put("vnp_SecureHash", VnPayService.hmacSha512(SECRET, VnPayService.chuoiKy(p)));
        return p;
    }

    private static Map<String, String> queryCua(String url) {
        Map<String, String> m = new HashMap<>();
        for (String kv : url.substring(url.indexOf('?') + 1).split("&")) {
            String[] a = kv.split("=", 2);
            m.put(a[0], URLDecoder.decode(a[1], StandardCharsets.US_ASCII));
        }
        return m;
    }

    @Test
    @DisplayName("Chuỗi ký: sắp theo tên, URL-encode, bỏ SecureHash")
    void chuoiKy() {
        Map<String, String> p = new HashMap<>(Map.of("vnp_OrderInfo", "Thanh toan don HD1", "vnp_Amount", "100", "vnp_SecureHash", "x"));
        assertThat(VnPayService.chuoiKy(p)).isEqualTo("vnp_Amount=100&vnp_OrderInfo=Thanh+toan+don+HD1");
        assertThat(VnPayService.hmacSha512("k", "a")).hasSize(128);
    }

    @Test
    @DisplayName("Đặt hàng VNPay → dòng Chờ; link sang VNPay đúng số tiền × 100, giờ VN, chữ ký kiểm lại được")
    void taoUrl() {
        datHang("VNPAY");
        assertThat(tt).singleElement().satisfies(t -> assertThat(t.getTrangThai()).isEqualTo(ThanhToanHoaDon.CHO_THANH_TOAN));
        String url = vnPay.taoUrlThanhToan(42, "10.0.0.5");
        Map<String, String> q = queryCua(url);
        assertThat(url).startsWith("https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html?");
        assertThat(q).containsEntry("vnp_Amount", "100000000").containsEntry("vnp_TmnCode", "TESTTMN")
                .containsEntry("vnp_CreateDate", "20261029100000").containsEntry("vnp_IpAddr", "10.0.0.5");
        assertThat(q.get("vnp_TxnRef")).startsWith("1-");
        assertThat(vnPay.dungChuKy(q)).isTrue();
    }

    @Test
    @DisplayName("IPN thành công → đã thanh toán, không cần nhân viên; gọi IPN lần 2 không cộng tiền lần nữa")
    void ipnIdempotent() {
        datHang("VNPAY");
        Map<String, String> p = ketQuaVnPay("1-1761706800", "100000000", "00");

        VnPayService.KetQua kq1 = vnPay.xuLyKetQua(p);
        assertThat(kq1.rspCode()).isEqualTo("00");
        assertThat(kq1.daThanhToan()).isTrue();
        assertThat(tt.get(0).getTrangThai()).isEqualTo(ThanhToanHoaDon.THANH_CONG);
        assertThat(tt.get(0).getMaGiaoDich()).isEqualTo("VNPAY-14123456");
        assertThat(don.getTongTienDaThanhToan()).isEqualByComparingTo("1000000");
        assertThat(don.getTienConThieu()).isEqualByComparingTo("0");

        VnPayService.KetQua kq2 = vnPay.xuLyKetQua(p);
        assertThat(kq2.rspCode()).isEqualTo("02");
        assertThat(don.getTongTienDaThanhToan()).isEqualByComparingTo("1000000");
        verify(hoaDon, times(1)).xacNhanThanhToan(anyInt(), any(), any());
    }

    @Test
    @DisplayName("Sai chữ ký → từ chối (97), không đụng đơn; sai số tiền → 04")
    void saiChuKySaiTien() {
        datHang("VNPAY");
        Map<String, String> p = ketQuaVnPay("1-1", "100000000", "00");
        p.put("vnp_Amount", "1000");                      // sửa số tiền sau khi ký
        assertThat(vnPay.xuLyKetQua(p).rspCode()).isEqualTo("97");
        assertThat(vnPay.xuLyKetQua(ketQuaVnPay("1-1", "500000", "00")).rspCode()).isEqualTo("04");
        assertThat(tt.get(0).getTrangThai()).isEqualTo(ThanhToanHoaDon.CHO_THANH_TOAN);
        verify(hoaDon, never()).xacNhanThanhToan(anyInt(), any(), any());
    }

    @Test
    @DisplayName("Thất bại / khách hủy → đơn vẫn Chờ, thanh toán lại được; đổi sang COD → dòng VNPay Thất bại")
    void thatBaiRoiDoiCod() {
        datHang("VNPAY");
        VnPayService.KetQua kq = vnPay.xuLyKetQua(ketQuaVnPay("1-1", "100000000", "24"));
        assertThat(kq.daThanhToan()).isFalse();
        assertThat(tt.get(0).getTrangThai()).isEqualTo(ThanhToanHoaDon.CHO_THANH_TOAN);
        assertThat(don.getTrangThai()).isEqualTo(CHO_XAC_NHAN);
        assertThat(vnPay.taoUrlThanhToan(42, null)).contains("vnp_TxnRef=1-");          // thanh toán lại

        assertThatThrownBy(() -> hoaDon.doiSangCod(42, "0900000000")).isInstanceOf(IllegalArgumentException.class);
        hoaDon.doiSangCod(42, "0912345678");
        assertThat(tt.get(0).getTrangThai()).isEqualTo(ThanhToanHoaDon.THAT_BAI);
        assertThat(don.getTienConThieu()).isEqualByComparingTo("1000000");           // thu khi giao
        assertThatThrownBy(() -> vnPay.taoUrlThanhToan(42, null)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("#282 Chưa có khóa VNPay → link sang cổng giả lập; kết quả ký bằng khóa thật không được nhận")
    void chuaCauHinh() {
        VnPayService rong = new VnPayService(ttRepo, hoaDon, Clock.fixed(Instant.parse("2026-10-29T03:00:00Z"), ZoneOffset.UTC),
                "", "", "u", "http://localhost:5173/thanh-toan/vnpay", 10);
        assertThat(rong.daCauHinh()).isFalse();
        assertThat(rong.dangGiaLap()).isTrue();
        datHang("VNPAY");
        String url = rong.taoUrlThanhToan(42, null);
        assertThat(url).startsWith("http://localhost:5173/thanh-toan/vnpay-gia-lap?");
        assertThat(queryCua(url)).containsEntry("vnp_TmnCode", VnPayService.MA_GIA_LAP).containsEntry("vnp_Amount", "100000000");
        assertThat(rong.xuLyKetQua(ketQuaVnPay("1-1", "100000000", "00")).rspCode()).isEqualTo("97");
        assertThatThrownBy(() -> vnPay.giaLapKetThuc(queryCua(url), true)).hasMessageContaining("cổng VNPay thật");
    }

    @Test
    @DisplayName("#282 Cổng giả lập: Hủy → đơn vẫn Chờ; Thanh toán → quay về trang kết quả, đơn đã thanh toán; link bị sửa / quá hạn bị chặn")
    void congGiaLap() {
        Clock dongHo = Clock.fixed(Instant.parse("2026-10-29T03:00:00Z"), ZoneOffset.UTC);
        VnPayService gl = new VnPayService(ttRepo, hoaDon, dongHo, "", "", "u", "http://localhost:5173/thanh-toan/vnpay", 10);
        datHang("VNPAY");
        Map<String, String> cong = queryCua(gl.taoUrlThanhToan(42, null));

        Map<String, String> sua = new HashMap<>(cong);
        sua.put("vnp_Amount", "100");
        assertThatThrownBy(() -> gl.giaLapKetThuc(sua, true)).hasMessageContaining("không hợp lệ");

        String huy = gl.giaLapKetThuc(cong, false);
        assertThat(huy).startsWith("http://localhost:5173/thanh-toan/vnpay?");
        VnPayService.KetQua kqHuy = gl.xuLyKetQua(queryCua(huy));
        assertThat(kqHuy.daThanhToan()).isFalse();
        assertThat(tt.get(0).getTrangThai()).isEqualTo(ThanhToanHoaDon.CHO_THANH_TOAN);

        VnPayService.KetQua kq = gl.xuLyKetQua(queryCua(gl.giaLapKetThuc(cong, true)));
        assertThat(kq.daThanhToan()).isTrue();
        assertThat(kq.maDon()).isEqualTo(don.getMaHoaDon());
        assertThat(tt.get(0).getTrangThai()).isEqualTo(ThanhToanHoaDon.THANH_CONG);
        assertThat(tt.get(0).getMaGiaoDich()).startsWith("VNPAY-");

        VnPayService muon = new VnPayService(ttRepo, hoaDon, Clock.offset(dongHo, java.time.Duration.ofMinutes(11)),
                "", "", "u", "r", 10);
        muon.dungKhoaGiaLapCua(gl);      // cùng khóa → chỉ khác đồng hồ: quá 10 phút hạn của link
        assertThatThrownBy(() -> muon.giaLapKetThuc(cong, true)).hasMessageContaining("quá thời gian");
        VnPayService khacKhoa = new VnPayService(ttRepo, hoaDon, dongHo, "", "", "u", "r", 10);
        assertThatThrownBy(() -> khacKhoa.giaLapKetThuc(cong, true)).hasMessageContaining("không hợp lệ");   // backend khởi động lại → link cũ hết dùng
    }
}
