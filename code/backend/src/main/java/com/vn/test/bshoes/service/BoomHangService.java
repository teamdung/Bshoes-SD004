package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.NhanVienRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * UC-MH-04: khách "boom hàng" — đơn đã chuyển hoàn hàng mà lần giao thất bại cuối do lỗi khách (không liên lạc
 * được / không nghe máy / từ chối nhận). Đếm theo tài khoản khách VÀ theo SĐT nhận (khách vãng lai vẫn bị đếm).
 * Từ {@code bshoes.boom.nguong} lần (mặc định 2) thì không cho chọn COD khi đặt online. Quản lý gỡ hạn chế =
 * đặt khach_hang.go_han_che_cod_luc: chỉ đếm các lần boom sau mốc này (boom tiếp thì lại bị chặn).
 */
@Service
public class BoomHangService {

    /**
     * Đơn đã vào Đang hoàn hàng sau mốc gỡ hạn chế, lý do giao thất bại cuối là lỗi khách. %1$s = điều kiện chủ đơn
     * trên h, %2$s = điều kiện hồ sơ khách (k) có mốc gỡ. So sánh thời gian hoàn toàn trong SQL (cột với cột) để
     * không lệch múi giờ giữa JDBC và Hibernate.
     */
    private static final String DEM = "SELECT COUNT(*) FROM hoa_don h WHERE (%1$s) "
            + "AND EXISTS (SELECT 1 FROM lich_su_hoa_don l WHERE l.id_hoa_don = h.id_hoa_don AND l.trang_thai_moi = 5 "
            + "AND l.thoi_gian_thay_doi > ISNULL((SELECT MAX(k.go_han_che_cod_luc) FROM khach_hang k WHERE %2$s), '19000101')) "
            + "AND (SELECT TOP 1 g.ly_do FROM lan_giao_hang g WHERE g.id_hoa_don = h.id_hoa_don AND g.ket_qua = 'THAT_BAI' "
            + "ORDER BY g.lan_thu DESC) IN ('KHONG_LIEN_LAC_DUOC', 'KHONG_NGHE_MAY', 'TU_CHOI_NHAN')";

    private final JdbcTemplate jdbc;
    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final int nguong;
    private NhatKyThaoTacService nhatKy;

    public BoomHangService(JdbcTemplate jdbc, KhachHangRepository khachHangRepository, NhanVienRepository nhanVienRepository,
                           @Value("${bshoes.boom.nguong:2}") int nguong) {
        this.jdbc = jdbc;
        this.khachHangRepository = khachHangRepository;
        this.nhanVienRepository = nhanVienRepository;
        this.nguong = nguong;
    }

    /** #198: COD chỉ cho khách đã đăng nhập + email đã xác thực. Test cũ (không về COD) tắt qua cấu hình. */
    @Value("${bshoes.cod.bat-buoc-xac-thuc:true}")
    private boolean batBuocXacThuc = true;

    /** #198: tối đa số đơn COD chưa giao xong cho mỗi tài khoản / SĐT / địa chỉ (0 = không giới hạn). */
    @Value("${bshoes.cod.toi-da-don-mo:2}")
    private int toiDaDonMo = 2;

    /** #198: trạng thái coi là "chưa giao xong": Chờ xác nhận, Đã xác nhận, Đang xử lý, Đang giao, Thiếu hàng, Đợi hàng về. */
    private static final String DON_COD_MO = "SELECT COUNT(*) FROM hoa_don h WHERE h.loai_hoa_don = 1 AND h.trang_thai IN (0, 1, 8, 2, 10, 11) "
            + "AND (%s) AND (ISNULL(h.tien_coc, 0) > 0 OR NOT EXISTS (SELECT 1 FROM thanh_toan_hoa_don t "
            + "JOIN phuong_thuc_thanh_toan p ON p.id_phuong_thuc_thanh_toan = t.id_phuong_thuc_thanh_toan "
            + "WHERE t.id_hoa_don = h.id_hoa_don AND t.trang_thai IN (0, 1) AND p.ma_phuong_thuc IN ('BANK', 'VNPAY', 'CARD')))";
    /** Địa chỉ so khớp bỏ hoa / thường, dấu cách, dấu phẩy, chấm, gạch (cùng cách với {@link #chuanHoaDiaChi}). */
    private static final String DIA_CHI_SQL = "LOWER(REPLACE(REPLACE(REPLACE(REPLACE(h.dia_chi, ' ', ''), ',', ''), '.', ''), '-', ''))";

    public record KetQuaCod(boolean duoc, String lyDo, String message) {
        static final KetQuaCod DUOC = new KetQuaCod(true, null, null);
    }

    static String chuanHoaDiaChi(String diaChi) {
        if (diaChi == null) return null;
        String s = diaChi.toLowerCase().replaceAll("[\\s,.\\-]", "");
        return s.isEmpty() ? null : s;
    }

    /** #198: số đơn COD chưa giao xong của tài khoản, SĐT (gồm SĐT tài khoản) hoặc địa chỉ này. */
    @Transactional(readOnly = true)
    public int demDonCodMo(Integer idKhachHang, String soDienThoai, String diaChi) {
        List<String> dk = new ArrayList<>();
        List<Object> ts = new ArrayList<>();
        Set<String> sdt = new LinkedHashSet<>();
        if (soDienThoai != null && !soDienThoai.isBlank()) sdt.add(soDienThoai.trim());
        KhachHang k = idKhachHang == null ? null : khachHangRepository.findById(idKhachHang).orElse(null);
        if (k != null) {
            dk.add("h.id_khach_hang = ?"); ts.add(k.getId());
            if (k.getSoDienThoai() != null && !k.getSoDienThoai().isBlank()) sdt.add(k.getSoDienThoai().trim());
        }
        for (String s : sdt) { dk.add("h.so_dien_thoai = ?"); ts.add(s); }
        String dc = chuanHoaDiaChi(diaChi);
        if (dc != null) { dk.add(DIA_CHI_SQL + " = ?"); ts.add(dc); }
        if (dk.isEmpty()) return 0;
        Integer n = jdbc.queryForObject(String.format(DON_COD_MO, String.join(" OR ", dk)), Integer.class, ts.toArray());
        return n == null ? 0 : n;
    }

    /**
     * #198: được chọn COD không, nếu không thì vì sao. Thứ tự: boom hàng → chưa đăng nhập → email chưa xác thực →
     * quá số đơn COD đang mở. {@code diaChi} null thì bỏ qua so khớp địa chỉ (trang giỏ chưa nhập địa chỉ).
     */
    @Transactional(readOnly = true)
    public KetQuaCod kiemTraDuocCod(Integer idKhachHang, String soDienThoai, String diaChi) {
        int boom = dem(idKhachHang, soDienThoai);
        if (boom >= nguong) {
            return new KetQuaCod(false, "BOOM", "Số điện thoại / tài khoản này đã có " + boom + " đơn không nhận hàng nên tạm không dùng được "
                    + "thanh toán khi nhận hàng (COD). Vui lòng thanh toán trước bằng chuyển khoản hoặc VNPay.");
        }
        if (batBuocXacThuc) {
            KhachHang k = idKhachHang == null ? null : khachHangRepository.findById(idKhachHang).orElse(null);
            if (k == null) {
                return new KetQuaCod(false, "DANG_NHAP", "Thanh toán khi nhận hàng (COD) chỉ dành cho khách đã đăng nhập và xác thực email. "
                        + "Vui lòng đăng nhập, hoặc thanh toán trước bằng chuyển khoản / VNPay.");
            }
            if (!k.daXacThucEmail()) {
                return new KetQuaCod(false, "XAC_THUC", "Vui lòng xác thực email tài khoản để dùng thanh toán khi nhận hàng (COD), "
                        + "hoặc thanh toán trước bằng chuyển khoản / VNPay.");
            }
        }
        if (toiDaDonMo > 0) {
            int mo = demDonCodMo(idKhachHang, soDienThoai, diaChi);
            if (mo >= toiDaDonMo) {
                return new KetQuaCod(false, "DON_MO", "Bạn đang có " + mo + " đơn thanh toán khi nhận hàng chưa giao xong (tối đa " + toiDaDonMo
                        + " đơn). Vui lòng chờ các đơn này giao xong, hoặc thanh toán trước bằng chuyển khoản / VNPay.");
            }
        }
        return KetQuaCod.DUOC;
    }

    /** #198: server kiểm tra lại lúc đặt / đổi sang COD — không tin trình duyệt. */
    public void kiemTraCodDatOnline(Integer idKhachHang, String soDienThoai, String diaChi) {
        KetQuaCod kq = kiemTraDuocCod(idKhachHang, soDienThoai, diaChi);
        if (!kq.duoc()) throw new IllegalStateException(kq.message());
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setNhatKy(NhatKyThaoTacService nhatKy) {
        this.nhatKy = nhatKy;
    }

    public int nguong() {
        return nguong;
    }

    /** Số đơn boom của khách (theo id) và / hoặc SĐT nhận; gồm cả SĐT của tài khoản khách. */
    @Transactional(readOnly = true)
    public int dem(Integer idKhachHang, String soDienThoai) {
        Set<String> sdt = new LinkedHashSet<>();
        if (soDienThoai != null && !soDienThoai.isBlank()) sdt.add(soDienThoai.trim());
        KhachHang k = idKhachHang == null ? null : khachHangRepository.findById(idKhachHang).orElse(null);
        if (k != null && k.getSoDienThoai() != null && !k.getSoDienThoai().isBlank()) sdt.add(k.getSoDienThoai().trim());
        List<String> dkDon = new ArrayList<>(), dkKhach = new ArrayList<>();
        List<Object> thamSoDon = new ArrayList<>(), thamSoKhach = new ArrayList<>();
        if (k != null) {
            dkDon.add("h.id_khach_hang = ?"); thamSoDon.add(k.getId());
            dkKhach.add("k.id_khach_hang = ?"); thamSoKhach.add(k.getId());
        }
        for (String s : sdt) {
            dkDon.add("h.so_dien_thoai = ?"); thamSoDon.add(s);
            // SĐT thuộc hồ sơ khách đã được quản lý gỡ hạn chế → mốc của hồ sơ đó cũng áp cho SĐT
            dkKhach.add("k.so_dien_thoai = ?"); thamSoKhach.add(s);
        }
        if (dkDon.isEmpty()) return 0;
        List<Object> thamSo = new ArrayList<>(thamSoDon);
        thamSo.addAll(thamSoKhach);
        Integer n = jdbc.queryForObject(String.format(DEM, String.join(" OR ", dkDon), String.join(" OR ", dkKhach)),
                Integer.class, thamSo.toArray());
        return n == null ? 0 : n;
    }

    /** Đạt ngưỡng → không cho thanh toán khi nhận hàng. */
    public boolean chanCod(Integer idKhachHang, String soDienThoai) {
        return dem(idKhachHang, soDienThoai) >= nguong;
    }

    /** Server kiểm tra lại lúc đặt / đổi sang COD — không tin trình duyệt. */
    public void kiemTraCod(Integer idKhachHang, String soDienThoai) {
        int n = dem(idKhachHang, soDienThoai);
        if (n >= nguong) {
            throw new IllegalStateException("Số điện thoại / tài khoản này đã có " + n + " đơn không nhận hàng nên tạm không dùng được "
                    + "thanh toán khi nhận hàng (COD). Vui lòng thanh toán trước bằng chuyển khoản hoặc VNPay.");
        }
    }

    /** Quản lý (MANAGER / ADMIN) gỡ hạn chế COD cho một khách — đặt lại bộ đếm từ bây giờ, ghi nhật ký. */
    @Transactional
    public void goHanChe(int idKhachHang, Integer idNhanVien) {
        NhanVien nv = idNhanVien == null ? null : nhanVienRepository.findById(idNhanVien).orElse(null);
        String vaiTro = nv != null && nv.getIdVaiTro() != null ? nv.getIdVaiTro().getMaVaiTro() : null;
        if (!"ADMIN".equals(vaiTro) && !"MANAGER".equals(vaiTro)) {
            throw new IllegalStateException("Chỉ quản lý (MANAGER / ADMIN) mới gỡ được hạn chế COD.");
        }
        KhachHang k = khachHangRepository.findById(idKhachHang)
                .orElseThrow(() -> new IllegalArgumentException("Khách hàng không tồn tại."));
        int truoc = dem(idKhachHang, null);
        k.setGoHanCheCodLuc(Instant.now());
        khachHangRepository.save(k);
        if (nhatKy != null) {
            nhatKy.ghiLog(nv.getTenNhanVien(), "GO_HAN_CHE_COD", "KHACH_HANG", k.getMaKhachHang(),
                    truoc + " đơn boom", "Đã gỡ hạn chế COD", "Gỡ hạn chế COD cho khách " + k.getMaKhachHang());
        }
    }
}
