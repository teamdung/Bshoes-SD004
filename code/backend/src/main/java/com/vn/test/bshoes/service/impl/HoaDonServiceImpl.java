package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonChiTietDto;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import com.vn.test.bshoes.dto.PosSanPhamDto;
import com.vn.test.bshoes.dto.ThanhToanDong;
import com.vn.test.bshoes.dto.ThanhToanDto;
import com.vn.test.bshoes.dto.ThanhToanRequest;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.LichSuHoaDon;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.entity.PhieuGiamGia;
import com.vn.test.bshoes.entity.PhuongThucThanhToan;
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
import com.vn.test.bshoes.service.DiemThuongService;
import com.vn.test.bshoes.service.GiaBanService;
import com.vn.test.bshoes.service.MaHoaDon;
import com.vn.test.bshoes.service.HoaDonService;
import com.vn.test.bshoes.service.HuyDonRules;
import com.vn.test.bshoes.service.ThongBaoService;
import com.vn.test.bshoes.service.VoucherRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;

@Service
public class HoaDonServiceImpl implements HoaDonService {

    private static final Logger log = LoggerFactory.getLogger(HoaDonServiceImpl.class);

    /** UC-AD-89: số hóa đơn chờ tại quầy tối đa MỖI thu ngân mở cùng lúc. */
    public static final int MAX_PENDING = 5;
    /** Tên người thao tác ghi vào lịch sử khi không phải nhân viên. */
    public static final String HE_THONG = "Hệ thống";
    public static final String KHACH_HANG = "Khách hàng";
    /** Hình thức khách phải trả trước khi giao (quá hạn thì đơn tự hủy — UC-AD-42). */
    private static final java.util.Set<String> THANH_TOAN_TRUOC = java.util.Set.of("BANK", "VNPAY", "CARD");   // #215: + ngân hàng / thẻ liên kết

    /** UC-AD-42 / UC-AD-68: số phút khách có để chuyển khoản trước khi đơn tự hủy (bshoes.don.han-chuyen-khoan-phut). */
    @org.springframework.beans.factory.annotation.Value("${bshoes.don.han-chuyen-khoan-phut:10}")
    private long hanChuyenKhoanPhut = 10;

    /** #174: số giờ nhân viên có để xác nhận đơn COD trước khi hệ thống tự hủy (bshoes.don.han-xac-nhan-cod-gio). */
    @org.springframework.beans.factory.annotation.Value("${bshoes.don.han-xac-nhan-cod-gio:48}")
    private long hanXacNhanCodGio = 48;
    /** UC-AD-99: số ngày giữ hàng chờ khách đến lấy (đơn quầy giao thất bại). */
    @org.springframework.beans.factory.annotation.Value("${bshoes.don.giu-hang-ngay:7}")
    private long giuHangNgay = 7;
    /** UC-AD-99: hoàn tiền đơn trả trước giao thất bại do lỗi khách thì trừ phí ship (mặc định hoàn đủ). */
    @org.springframework.beans.factory.annotation.Value("${bshoes.giao-that-bai.tru-phi-ship-loi-khach:false}")
    private boolean truPhiShipLoiKhach = false;

    /** UC-AD-69: QR thanh toán mô phỏng (setter để test dựng bằng constructor không phải đổi). */
    private com.vn.test.bshoes.service.QrGiaLap qrGiaLap;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setQrGiaLap(com.vn.test.bshoes.service.QrGiaLap qrGiaLap) {
        this.qrGiaLap = qrGiaLap;
    }

    /** #186: phiếu giảm giá cá nhân (setter như trên). */
    private com.vn.test.bshoes.service.PhieuCaNhanService phieuCaNhan;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPhieuCaNhan(com.vn.test.bshoes.service.PhieuCaNhanService phieuCaNhan) {
        this.phieuCaNhan = phieuCaNhan;
    }

    /** UC-MH-04: khách boom hàng — chặn COD (setter như trên). */
    private com.vn.test.bshoes.service.BoomHangService boomHangService;

    /** #215: ngân hàng / thẻ khách liên kết (thanh toán OTP mô phỏng). */
    private com.vn.test.bshoes.service.LienKetThanhToanService lienKetService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setLienKetService(@org.springframework.context.annotation.Lazy com.vn.test.bshoes.service.LienKetThanhToanService lienKetService) {
        this.lienKetService = lienKetService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setBoomHangService(com.vn.test.bshoes.service.BoomHangService boomHangService) {
        this.boomHangService = boomHangService;
    }

    /** UC-AD-96: các lần giao hàng (setter như trên). */
    private com.vn.test.bshoes.repository.LanGiaoHangRepository lanGiaoHangRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setLanGiaoHangRepository(com.vn.test.bshoes.repository.LanGiaoHangRepository lanGiaoHangRepository) {
        this.lanGiaoHangRepository = lanGiaoHangRepository;
    }

    /** Ghi chú lịch sử khi job tự hủy đơn quá hạn — ThongBaoService dựa vào để báo đúng lý do cho khách. */
    public static final String TU_HUY_QUA_HAN = "Tự hủy: quá hạn chuyển khoản - ";
    /** #174: ghi chú lịch sử khi hệ thống hủy đơn COD quá hạn xác nhận (khách nhận thông báo kèm câu này). */
    /** #196: ghi chú lịch sử khi khách không chọn Hủy / Đợi hàng về trong hạn. */
    public static final String TU_HUY_THIEU_HANG = "Tự hủy: khách không chọn Hủy đơn / Đợi hàng về trong thời hạn - ";
    /** #196: hạn khách chọn khi thiếu hàng (giờ). */
    @org.springframework.beans.factory.annotation.Value("${bshoes.don.han-chon-thieu-hang-gio:48}")
    private long hanChonThieuHangGio = 48;
    public static final String TU_HUY_COD_QUA_HAN = "Tự hủy: cửa hàng chưa xác nhận đơn trong thời hạn - ";
    /** #161: ghi chú lịch sử khi job bỏ qua đơn COD quá hạn chưa thu tiền. */
    public static final String CAN_DOI_SOAT = "Cần đối soát: ";

    /** UC-AD-39: tính phí ship. Không có (test dựng service bằng tay) thì đơn không có phí ship. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.vn.test.bshoes.service.PhiShipService phiShipService;

    /** UC-AD-91: báo giá hãng vận chuyển (mô phỏng) cho đơn giao tạo tại quầy. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.vn.test.bshoes.service.VanChuyenService vanChuyenService;

    private final HoaDonRepository hoaDonRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final NhanVienRepository nhanVienRepository;
    private final KhachHangRepository khachHangRepository;
    private final PhieuGiamGiaRepository phieuGiamGiaRepository;
    private final LichSuHoaDonRepository lichSuHoaDonRepository;
    private final ThanhToanHoaDonRepository thanhToanHoaDonRepository;
    private final PhuongThucThanhToanRepository phuongThucThanhToanRepository;
    private final GiaBanService giaBanService;

    /** Nhãn hình thức thanh toán cũ của màn POS → ma_phuong_thuc trong CSDL mới. */
    private static final Map<String, String> MA_THEO_NHAN = Map.of(
            "Tiền mặt", "CASH", "Chuyển khoản", "BANK", "Thẻ", "CARD", "QR", "QR", "COD", "CASH");

    public HoaDonServiceImpl(HoaDonRepository hoaDonRepository,
                             HoaDonChiTietRepository hoaDonChiTietRepository,
                             SanPhamChiTietRepository sanPhamChiTietRepository,
                             NhanVienRepository nhanVienRepository,
                             KhachHangRepository khachHangRepository,
                             PhieuGiamGiaRepository phieuGiamGiaRepository,
                             LichSuHoaDonRepository lichSuHoaDonRepository,
                             ThanhToanHoaDonRepository thanhToanHoaDonRepository,
                             PhuongThucThanhToanRepository phuongThucThanhToanRepository,
                             GiaBanService giaBanService) {
        this.hoaDonRepository = hoaDonRepository;
        this.hoaDonChiTietRepository = hoaDonChiTietRepository;
        this.sanPhamChiTietRepository = sanPhamChiTietRepository;
        this.nhanVienRepository = nhanVienRepository;
        this.khachHangRepository = khachHangRepository;
        this.phieuGiamGiaRepository = phieuGiamGiaRepository;
        this.lichSuHoaDonRepository = lichSuHoaDonRepository;
        this.thanhToanHoaDonRepository = thanhToanHoaDonRepository;
        this.phuongThucThanhToanRepository = phuongThucThanhToanRepository;
        this.giaBanService = giaBanService;
    }

    // UC-AD-66: nhật ký thao tác. Các dịch vụ dưới đây tiêm qua setter (không bắt buộc) để các
    // test dựng service bằng constructor không phải đổi; null = tắt chức năng đó.
    private com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService;

    @Autowired(required = false)
    public void setNhatKyThaoTacService(com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService) {
        this.nhatKyThaoTacService = nhatKyThaoTacService;
    }

    // UC-AD-45: thông báo trạng thái đơn.
    private ThongBaoService thongBaoService;

    @Autowired(required = false)
    public void setThongBaoService(ThongBaoService thongBaoService) {
        this.thongBaoService = thongBaoService;
    }

    private void thongBao(Consumer<ThongBaoService> viec) {
        if (thongBaoService != null) viec.accept(thongBaoService);
    }

    // UC-AD-60: điểm thưởng.
    private DiemThuongService diemThuongService;

    @Autowired(required = false)
    public void setDiemThuongService(DiemThuongService diemThuongService) {
        this.diemThuongService = diemThuongService;
    }

    /** Trừ điểm khách dùng cho đơn (đã lưu); trả tiền được giảm. */
    private BigDecimal dungDiem(HoaDon h, Integer soDiem, BigDecimal tienHang) {
        if (soDiem == null || soDiem == 0) return BigDecimal.ZERO;
        if (diemThuongService == null) throw new IllegalStateException("Chức năng điểm thưởng đang tắt.");
        return diemThuongService.dungDiem(h, soDiem, tienHang);
    }

    private static BigDecimal giamDiem(HoaDon h) {
        return h.getTienGiamDiem() != null ? h.getTienGiamDiem() : BigDecimal.ZERO;
    }

    // ------------------------------------------------------------------ mapping

    /** Đọc từ snapshot của dòng hàng, không từ biến thể hiện tại (giá/tên có thể đã đổi). */
    private HoaDonChiTietDto chiTietToDto(HoaDonChiTiet h) {
        SanPhamChiTiet spct = h.getIdSanPhamChiTiet();
        HoaDonChiTietDto dto = new HoaDonChiTietDto();
        dto.setId(h.getId());
        dto.setIdSanPhamChiTiet(spct != null ? spct.getId() : null);
        dto.setTen(h.getTenSanPham());
        dto.setSku(h.getSku());
        dto.setSoLuong(h.getSoLuong());
        dto.setDonGia(h.getDonGia());
        dto.setThanhTien(h.getThanhTien());
        return dto;
    }

    private HoaDonDto toDto(HoaDon h) {
        HoaDonDto dto = new HoaDonDto();
        dto.setId(h.getId());
        dto.setMa(h.getMaHoaDon());
        dto.setKhach(h.getIdKhachHang() != null ? h.getIdKhachHang().getTenKhachHang() : h.getTenNguoiNhan());
        dto.setNhanVien(h.getIdNhanVien() != null ? h.getIdNhanVien().getTenNhanVien() : null);
        dto.setMaNhanVien(h.getIdNhanVien() != null ? h.getIdNhanVien().getMaNhanVien() : null);
        dto.setEmailKhach(h.getIdKhachHang() != null ? h.getIdKhachHang().getEmail() : null);
        dto.setNgayTao(h.getNgayTao() != null ? h.getNgayTao().toString() : null);
        dto.setTongTien(h.getTongTienPhaiTra());
        dto.setTrangThai(label(h.getTrangThai()));
        dto.setTrangThaiCode(h.getTrangThai());
        dto.setOnline(Boolean.TRUE.equals(h.getLoaiHoaDon()));
        dto.setSoDienThoai(h.getSoDienThoai());
        dto.setTenNguoiNhan(h.getTenNguoiNhan());
        dto.setDiaChi(h.getDiaChi());
        dto.setGhiChu(h.getGhiChu());
        dto.setTongTienBanDau(h.getTongTienBanDau());
        dto.setTienGiamGia(h.getTienGiamGia());
        dto.setPhiShip(phiShip(h));
        dto.setTienGiamPhiShip(h.getTienGiamPhiShip() == null ? BigDecimal.ZERO : h.getTienGiamPhiShip());
        dto.setMaPhieuFreeship(h.getIdPhieuFreeship() != null ? h.getIdPhieuFreeship().getMaPhieuGiam() : null);
        dto.setDiemSuDung(h.getDiemSuDung() != null ? h.getDiemSuDung() : 0);
        dto.setTienGiamDiem(giamDiem(h));
        dto.setNgayGiaoDuKien(h.getNgayGiaoDuKien() != null ? h.getNgayGiaoDuKien().toString() : null);
        dto.setDonViVanChuyen(h.getDonViVanChuyen());
        dto.setTongTienDaThanhToan(h.getTongTienDaThanhToan());
        dto.setTienConThieu(h.getTienConThieu());
        List<ThanhToanHoaDon> dongTT = h.getId() == null ? List.of() : thanhToanHoaDonRepository.findByHoaDon(h.getId());
        List<ThanhToanDto> tts = dongTT.stream().map(this::thanhToanToDto).toList();
        dto.setThanhToans(tts);
        // UC-AD-96: dòng thời gian các lần giao + số lần thất bại (nhãn "Giao lại lần n")
        List<com.vn.test.bshoes.entity.LanGiaoHang> lanGiao = h.getId() == null ? List.of() : lanGiao(h.getId());
        dto.setLanGiao(lanGiao.stream().map(l -> new com.vn.test.bshoes.dto.LanGiaoHangDto(l.getLanThu(),
                l.getThoiGian() != null ? l.getThoiGian().toString() : null, l.getKetQua(), l.getLyDo(),
                com.vn.test.bshoes.service.GiaoHangLyDo.ten(l.getLyDo()), l.getGhiChu(), l.getNguoiGhi(),
                l.getNgayHenGiaoLai() != null ? l.getNgayHenGiaoLai().toString() : null, l.getKhachCapNhat())).toList());
        dto.setSoLanGiaoThatBai((int) lanGiao.stream().filter(l -> com.vn.test.bshoes.entity.LanGiaoHang.THAT_BAI.equals(l.getKetQua())).count());
        dto.setKhachDaCapNhat(!lanGiao.isEmpty() && lanGiao.get(lanGiao.size() - 1).getKhachCapNhat() != null);
        dto.setChiPhiHoanHang(h.getChiPhiHoanHang());
        dto.setTienHoan(h.getTienHoan());
        dto.setTienCoc(h.getTienCoc());
        dto.setChuaTruKho(Boolean.TRUE.equals(h.getChuaTruKho()));
        // #212: còn khoản CK / VNPay đang chờ mà kho vừa hết → báo, giao diện ẩn QR / nút VNPay
        if (Boolean.TRUE.equals(h.getChuaTruKho()) && h.getId() != null && dongTT.stream().anyMatch(x ->
                Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(x.getTrangThai()) && x.getIdPhuongThucThanhToan() != null
                        && THANH_TOAN_TRUOC.contains(x.getIdPhuongThucThanhToan().getMaPhuongThuc()))) {
            dto.setHetHangThanhToan(thieuHangDeThanhToan(h));
        }
        if (Integer.valueOf(CHO_KHACH_CHON).equals(h.getTrangThai()) && h.getId() != null) {
            Instant vao = hoaDonRepository.lanVaoTrangThai(h.getId(), CHO_KHACH_CHON);
            if (vao != null) dto.setHanChonThieuHang(vao.plus(java.time.Duration.ofHours(hanChonThieuHangGio)).toString());
        }
        dto.setNgayHoanTien(h.getNgayHoanTien() != null ? h.getNgayHoanTien().toString() : null);
        dto.setHanLayHang(h.getHanLayHang() != null ? h.getHanLayHang().toString() : null);
        if (boomHangService != null && Boolean.TRUE.equals(h.getLoaiHoaDon())
                && (Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai()) || Integer.valueOf(DA_XAC_NHAN).equals(h.getTrangThai()))) {
            dto.setSoLanBoom(boomHangService.dem(h.getIdKhachHang() != null ? h.getIdKhachHang().getId() : null, h.getSoDienThoai()));
        }
        Instant han = hanThanhToan(h, dongTT);
        dto.setHanThanhToan(han != null ? han.toString() : null);
        // #174: đơn COD chờ xác nhận (không có khoản trả trước đang chờ / đã thu) có hạn xác nhận
        if (Boolean.TRUE.equals(h.getLoaiHoaDon()) && Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai()) && h.getNgayTao() != null
                && dongTT.stream().noneMatch(t -> (Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai())
                        || Integer.valueOf(ThanhToanHoaDon.THANH_CONG).equals(t.getTrangThai()))
                        && t.getIdPhuongThucThanhToan() != null && THANH_TOAN_TRUOC.contains(t.getIdPhuongThucThanhToan().getMaPhuongThuc()))) {
            dto.setHanXacNhan(h.getNgayTao().plus(java.time.Duration.ofHours(hanXacNhanCodGio)).toString());
        }
        // UC-AD-69: QR mô phỏng cho khoản chuyển khoản đang chờ của đơn còn hạn
        if (qrGiaLap != null && qrGiaLap.bat() && han != null) {
            dongTT.stream().filter(t -> Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai())
                            && t.getIdPhuongThucThanhToan() != null && "BANK".equals(t.getIdPhuongThucThanhToan().getMaPhuongThuc()))
                    .findFirst().ifPresent(t -> dto.setQrGiaLap(qrGiaLap.duongDan(t.getId())));
        }
        // UC-AD-51: hạn yêu cầu trả hàng = ngày hoàn thành + HAN_TRA_HANG_NGAY (đơn Hoàn thành
        // không còn sửa gì nên ngay_cap_nhat chính là lúc hoàn thành).
        if (Integer.valueOf(HOAN_THANH).equals(h.getTrangThai()) && h.getNgayCapNhat() != null) {
            dto.setHanTraHang(h.getNgayCapNhat().plus(java.time.Duration.ofDays(
                    com.vn.test.bshoes.service.TraHangCodes.HAN_TRA_HANG_NGAY)).toString());
        }
        // Chuỗi hiển thị cũ (in hóa đơn, danh sách): các phương thức đã thu thành công.
        String pt = tts.stream().filter(t -> Integer.valueOf(ThanhToanHoaDon.THANH_CONG).equals(t.getTrangThai()))
                .map(ThanhToanDto::getPhuongThuc).distinct().collect(Collectors.joining(" + "));
        dto.setPhuongThucThanhToan(pt.isEmpty() ? null : pt);
        List<HoaDonChiTietDto> chiTiet = activeLines(h.getId()).stream()
                .map(this::chiTietToDto).toList();
        dto.setChiTiet(chiTiet);
        return dto;
    }

    private PhieuGiamGiaDto voucherToDto(PhieuGiamGia p) {
        PhieuGiamGiaDto dto = new PhieuGiamGiaDto();
        dto.setId(p.getId());
        dto.setMa(p.getMaPhieuGiam());
        dto.setTen(p.getTenPhieuGiam());
        dto.setLoai(p.getLoaiGiamGia());
        dto.setGiaTri(p.getGiaTriGiam());
        dto.setDonToiThieu(p.getDonToiThieu());
        dto.setGiamToiDa(p.getGiamToiDa());
        dto.setSoLuong(p.getSoLuong());
        dto.setBatDau(p.getThoiGianBatDau() != null ? p.getThoiGianBatDau().toString() : null);
        dto.setKetThuc(p.getThoiGianKetThuc() != null ? p.getThoiGianKetThuc().toString() : null);
        dto.setTrangThai(p.getTrangThai());
        dto.setLoaiPhieu(p.getLoaiPhieu());
        return dto;
    }

    private ThanhToanDto thanhToanToDto(ThanhToanHoaDon t) {
        PhuongThucThanhToan pt = t.getIdPhuongThucThanhToan();
        return new ThanhToanDto(t.getId(),
                pt != null ? pt.getMaPhuongThuc() : null,
                pt != null ? pt.getTenPhuongThuc() : null,
                t.getSoTien(), t.getTrangThai(), t.getMaGiaoDich(),
                t.getThoiGianThanhToan() != null ? t.getThoiGianThanhToan().toString() : null,
                t.getGhiChu());
    }

    // ------------------------------------------------------------------ reads

    @Override
    @Transactional(readOnly = true)
    public List<HoaDonDto> findAll() {
        return hoaDonRepository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HoaDonDto findById(int id) {
        return hoaDonRepository.findById(id).map(h -> ganAnh(h, toDto(h))).orElse(null);
    }

    private com.vn.test.bshoes.repository.SanPhamAnhRepository sanPhamAnhRepository;

    private com.vn.test.bshoes.service.CocCodRules cocCodRules;

    @Autowired(required = false)
    public void setCocCodRules(com.vn.test.bshoes.service.CocCodRules r) {
        this.cocCodRules = r;
    }

    @Autowired(required = false)
    public void setSanPhamAnhRepository(com.vn.test.bshoes.repository.SanPhamAnhRepository r) {
        this.sanPhamAnhRepository = r;
    }

    /** #188: ảnh từng dòng hàng (ảnh đúng màu của biến thể, không có thì ảnh đầu của sản phẩm) — chỉ khi xem một hóa đơn. */
    private HoaDonDto ganAnh(HoaDon h, HoaDonDto dto) {
        if (sanPhamAnhRepository == null || dto.getChiTiet() == null || dto.getChiTiet().isEmpty()) return dto;
        java.util.Map<Integer, SanPhamChiTiet> bt = new java.util.HashMap<>();
        for (HoaDonChiTiet l : activeLines(h.getId())) if (l.getIdSanPhamChiTiet() != null) bt.put(l.getId(), l.getIdSanPhamChiTiet());
        java.util.Set<Integer> sp = new java.util.HashSet<>();
        bt.values().forEach(v -> { if (v.getIdSanPham() != null) sp.add(v.getIdSanPham().getId()); });
        if (sp.isEmpty()) return dto;
        java.util.List<com.vn.test.bshoes.entity.SanPhamAnh> anh = sanPhamAnhRepository.findByProducts(sp);
        for (HoaDonChiTietDto d : dto.getChiTiet()) {
            SanPhamChiTiet v = bt.get(d.getId());
            if (v == null || v.getIdSanPham() == null) continue;
            Integer idSp = v.getIdSanPham().getId(), idMau = v.getIdMauSac() != null ? v.getIdMauSac().getId() : null;
            anh.stream().filter(a -> a.getIdSanPham().getId().equals(idSp) && a.getIdMauSac() != null && a.getIdMauSac().getId().equals(idMau))
                    .findFirst().or(() -> anh.stream().filter(a -> a.getIdSanPham().getId().equals(idSp)).findFirst())
                    .ifPresent(a -> d.setAnh(a.getDuongDan()));
        }
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<HoaDonDto> findCart() {
        return hoaDonRepository.findByTrangThaiAndLoaiHoaDon(CHO_XAC_NHAN, POS).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HoaDonDto> findCart(Integer idNhanVien) {
        if (idNhanVien == null) return findCart();
        return hoaDonRepository.findByTrangThaiAndLoaiHoaDonAndIdNhanVien_Id(CHO_XAC_NHAN, POS, idNhanVien)
                .stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PosSanPhamDto> posProducts() {
        List<SanPhamChiTiet> ds = sanPhamChiTietRepository.findAvailable();
        Map<Integer, GiaBanService.GiaApDung> km = giaBanService.giaKhuyenMai(ds.stream().map(SanPhamChiTiet::getId).toList());
        return ds.stream()
                .map(s -> {
                    PosSanPhamDto dto = new PosSanPhamDto();
                    dto.setId(s.getId());
                    dto.setMa(s.getSku());
                    dto.setIdSanPham(s.getIdSanPham() != null ? s.getIdSanPham().getId() : null);
                    dto.setTen(s.getIdSanPham() != null ? s.getIdSanPham().getTenSanPham() : null);
                    // #284: mã sản phẩm cha + hãng — hộp "Gán sản phẩm" của chương trình giảm giá nhóm / tìm theo đó
                    dto.setMaSanPham(s.getIdSanPham() != null ? s.getIdSanPham().getMaSanPham() : null);
                    dto.setThuongHieu(s.getIdSanPham() != null && s.getIdSanPham().getIdThuongHieu() != null
                            ? s.getIdSanPham().getIdThuongHieu().getTenThuongHieu() : null);
                    dto.setMau(s.getIdMauSac() != null ? s.getIdMauSac().getTenMauSac() : null);
                    dto.setSize(s.getIdKichCo() != null ? s.getIdKichCo().getTenKichCo() : null);
                    dto.setTon(s.getSoLuongTon());
                    GiaBanService.GiaApDung g = km == null ? null : km.get(s.getId());
                    dto.setGiaGoc(s.getDonGia());
                    dto.setGia(g != null ? g.giaSauGiam() : s.getDonGia());
                    dto.setChuongTrinh(g != null ? g.tenChuongTrinh() : null);
                    dto.setImageUrl(s.getImageUrl());
                    return dto;
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PhieuGiamGiaDto> vouchersActive() {
        return phieuGiamGiaRepository.findDangHieuLuc(Instant.now()).stream()
                .filter(p -> !VoucherRules.laFreeship(p.getLoaiGiamGia()))   // mã freeship chỉ cho đơn online
                .filter(p -> !com.vn.test.bshoes.service.PhieuCaNhanService.laCaNhan(p))   // #186: phiếu cá nhân không bày chung
                .map(this::voucherToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal tinhGiamGia(int idPhieu, BigDecimal tongTien) {
        return phieuGiamGiaRepository.findById(idPhieu).map(p -> tinhGiam(p, tongTien)).orElse(BigDecimal.ZERO);
    }

    private static BigDecimal tinhGiam(PhieuGiamGia p, BigDecimal tong) {
        return VoucherRules.tinhGiam(p.getLoaiGiamGia(), p.getGiaTriGiam(), p.getDonToiThieu(), p.getGiamToiDa(), tong);
    }

    // ------------------------------------------------------------------ cart / write

    @Override
    @Transactional
    public HoaDonDto create(HoaDonDto dto) {
        return createEmpty(null);
    }

    @Override
    @Transactional
    public HoaDonDto createEmpty(Integer idNhanVien) {
        // UC-AD-89: giới hạn tính theo từng thu ngân, không chung cả cửa hàng.
        long dangMo = idNhanVien != null
                ? hoaDonRepository.countByTrangThaiAndLoaiHoaDonAndIdNhanVien_Id(CHO_XAC_NHAN, POS, idNhanVien)
                : hoaDonRepository.countByTrangThaiAndLoaiHoaDonAndIdNhanVienIsNull(CHO_XAC_NHAN, POS);
        if (dangMo >= MAX_PENDING) {
            throw new IllegalStateException("Bạn đang mở đủ " + MAX_PENDING + " hóa đơn chờ — hãy thanh toán hoặc hủy bớt rồi mở đơn mới.");
        }
        HoaDon h = newHoaDon(POS);
        if (idNhanVien != null) {
            nhanVienRepository.findById(idNhanVien).ifPresent(h::setIdNhanVien);
            h.setNguoiTao(h.getIdNhanVien() != null ? h.getIdNhanVien().getTenNhanVien() : null);
        }
        h = saveWithMa(h);
        return toDto(h);
    }

    @Override
    @Transactional
    public HoaDonDto addItem(int idHoaDon, AddItemRequest req) {
        HoaDon h = requirePending(idHoaDon);
        int qty = (req.getSoLuong() == null || req.getSoLuong() < 1) ? 1 : req.getSoLuong();
        Integer spctId = req.getIdSanPhamChiTiet();
        if (spctId == null) throw new IllegalArgumentException("Thiếu id sản phẩm chi tiết.");
        SanPhamChiTiet spct = sanPhamChiTietRepository.findById(spctId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm chi tiết không tồn tại."));

        // Decrement stock atomically first — abort if not enough on hand.
        if (sanPhamChiTietRepository.decrementStock(spctId, qty) == 0) {
            throw new IllegalStateException("Không đủ tồn kho cho " + spct.getSku());
        }

        HoaDonChiTiet line = hoaDonChiTietRepository.findByHoaDonAndVariant(idHoaDon, spctId);
        if (line != null) {
            datSoLuong(line, line.getSoLuong() + qty);
        } else {
            line = newLine(h, spct, qty);
        }
        hoaDonChiTietRepository.save(line);
        recomputeTotals(h);
        return toDto(h);
    }

    @Override
    @Transactional
    public HoaDonDto updateItemQuantity(int idChiTiet, int soLuong) {
        HoaDonChiTiet line = hoaDonChiTietRepository.findById(idChiTiet)
                .orElseThrow(() -> new IllegalArgumentException("Dòng hoá đơn không tồn tại."));
        HoaDon h = requirePending(line.getIdHoaDon().getId());
        SanPhamChiTiet spct = line.getIdSanPhamChiTiet();
        int oldQty = line.getSoLuong() == null ? 0 : line.getSoLuong();

        if (soLuong <= 0) {
            // remove: return everything to stock and delete
            sanPhamChiTietRepository.incrementStock(spct.getId(), oldQty);
            hoaDonChiTietRepository.delete(line);
            recomputeTotals(h);
            return toDto(h);
        }

        int delta = soLuong - oldQty;
        if (delta > 0) {
            if (sanPhamChiTietRepository.decrementStock(spct.getId(), delta) == 0) {
                throw new IllegalStateException("Không đủ tồn kho cho " + spct.getSku());
            }
        } else if (delta < 0) {
            sanPhamChiTietRepository.incrementStock(spct.getId(), -delta);
        }
        datSoLuong(line, soLuong);
        hoaDonChiTietRepository.save(line);
        recomputeTotals(h);
        return toDto(h);
    }

    @Override
    @Transactional
    public HoaDonDto removeItem(int idChiTiet) {
        HoaDonChiTiet line = hoaDonChiTietRepository.findById(idChiTiet)
                .orElseThrow(() -> new IllegalArgumentException("Dòng hoá đơn không tồn tại."));
        HoaDon h = requirePending(line.getIdHoaDon().getId());
        int qty = line.getSoLuong() == null ? 0 : line.getSoLuong();
        sanPhamChiTietRepository.incrementStock(line.getIdSanPhamChiTiet().getId(), qty);
        hoaDonChiTietRepository.delete(line);
        recomputeTotals(h);
        return toDto(h);
    }

    @Override
    @Transactional
    public HoaDonDto thanhToan(int idHoaDon, ThanhToanRequest req) {
        HoaDon h = requirePending(idHoaDon);
        List<HoaDonChiTiet> lines = activeLines(idHoaDon);
        if (lines.isEmpty()) {
            throw new IllegalStateException("Giỏ hàng trống, không thể thanh toán.");
        }

        // customer / staff / recipient
        if (req.getIdNhanVien() != null) {
            nhanVienRepository.findById(req.getIdNhanVien()).ifPresent(h::setIdNhanVien);
        }
        if (req.getIdKhachHang() != null) {
            khachHangRepository.findById(req.getIdKhachHang()).ifPresent(h::setIdKhachHang);
        }
        if (req.getTenNguoiNhan() != null) h.setTenNguoiNhan(req.getTenNguoiNhan());
        if (req.getSoDienThoai() != null) h.setSoDienThoai(req.getSoDienThoai());
        if (req.getDiaChi() != null) h.setDiaChi(req.getDiaChi());
        if (req.getGhiChu() != null) h.setGhiChu(req.getGhiChu());

        // totals + voucher
        BigDecimal banDau = sumLines(lines);
        BigDecimal giam = BigDecimal.ZERO;
        if (req.getIdPhieuGiamGia() != null) {
            PhieuGiamGia pgg = phieuGiamGiaRepository.findById(req.getIdPhieuGiamGia())
                    .orElseThrow(() -> new IllegalArgumentException("Phiếu giảm giá không tồn tại."));

            // Re-check validity at APPLY time, not just at list time: the client
            // posts a raw id, and the voucher may have expired, been switched
            // off, been soft-deleted or run out of uses since the list loaded.
            String loi = VoucherRules.validate(pgg.getTrangThai(), pgg.getTrangThaiXoa(),
                    pgg.getThoiGianBatDau(), pgg.getThoiGianKetThuc(),
                    pgg.getSoLuong(), Instant.now());
            if (loi != null) {
                throw new IllegalStateException(loi);
            }
            if (VoucherRules.laFreeship(pgg.getLoaiGiamGia())) {
                throw new IllegalStateException("Mã miễn phí vận chuyển chỉ dùng cho đơn đặt online.");
            }
            // #186: phiếu cá nhân chỉ dùng cho đúng khách được tặng (đã chọn khách ở quầy), mỗi khách 1 lần
            if (phieuCaNhan != null) phieuCaNhan.dung(pgg, h.getIdKhachHang() != null ? h.getIdKhachHang().getId() : null, h.getId());

            // Consume one use. Conditional on so_luong > 0 so two tills paying at
            // the same moment cannot both take the last one.
            if (pgg.getSoLuong() != null && phieuGiamGiaRepository.consumeOne(pgg.getId()) == 0) {
                throw new IllegalStateException("Phiếu giảm giá đã hết lượt sử dụng.");
            }
            // #256: consumeOne clearAutomatically → h bị tách khỏi phiên; gắn lại (merge) để đọc nhân viên / khách không lỗi
            if (pgg.getSoLuong() != null) h = hoaDonRepository.save(h);

            h.setIdPhieuGiamGia(pgg);
            giam = tinhGiam(pgg, banDau);
        }
        h.setTongTienBanDau(banDau);
        h.setTienGiamGia(giam);
        // UC-AD-60: khách đã chọn dùng điểm thì trừ tiếp sau voucher (tối đa % tiền hàng).
        BigDecimal tienDiem = dungDiem(h, req.getDiemSuDung(), banDau.subtract(giam).max(BigDecimal.ZERO));
        // UC-AD-39: đơn giao tạo tại quầy cộng phí ship server tính theo địa chỉ nhận.
        boolean giao = Boolean.TRUE.equals(req.getGiaoHang());
        if (giao && req.getHangVanChuyen() != null && !req.getHangVanChuyen().isBlank() && vanChuyenService != null) {
            datPhiShipHang(h, req, lines);      // UC-AD-91: giao qua hãng vận chuyển
        } else {
            datPhiShip(h, giao);
        }
        BigDecimal phaiTra = banDau.subtract(giam).subtract(tienDiem).max(BigDecimal.ZERO).add(phiShip(h));
        h.setTongTienPhaiTra(phaiTra);

        // Chương trình giảm giá (UC-AD-25): chốt đơn mới trừ suất. Hết suất thì dừng cả giao dịch.
        giuSuatKhuyenMai(lines);
        // #256: giữ suất / trừ lượt voucher là UPDATE clearAutomatically → h đã bị tách khỏi phiên, nhân viên
        // của hóa đơn còn là proxy chưa nạp (request không gửi idNhanVien) → staffName() lỗi no session.
        // save() (merge) trả về bản đang được quản lý, giống chuyenTrangThai().
        h = hoaDonRepository.save(h);

        // Thanh toán nhiều dòng (UC-AD-09): mỗi phương thức là một dòng thanh_toan_hoa_don.
        List<ThanhToanDong> dongs = dongThanhToan(req, phaiTra);
        BigDecimal daTra = dongs.stream().map(ThanhToanDong::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (daTra.compareTo(phaiTra) > 0) {
            throw new IllegalArgumentException("Tổng thanh toán " + daTra + " vượt số phải trả " + phaiTra + ".");
        }
        // Bán tại quầy phải thu đủ mới Hoàn thành. Đơn giao hàng được thu thiếu: phần còn
        // lại thu khi giao (COD), ghi ở daGiao().
        if (!giao && daTra.compareTo(phaiTra) < 0) {
            throw new IllegalStateException("Khách còn thiếu " + phaiTra.subtract(daTra) + " — chưa thể hoàn thành hóa đơn.");
        }
        String nguoiThu = staffName(h.getIdNhanVien());
        // #157: chuyển khoản khách đã quét QR tại quầy tính vào phần BANK, không ghi trùng. Dòng chờ còn
        // lại (thu ngân bấm tay "Đã chuyển khoản") bỏ đi, ghi dòng đã trả theo yêu cầu như trước.
        thanhToanHoaDonRepository.deleteAll(dongBank(idHoaDon, ThanhToanHoaDon.CHO_THANH_TOAN));
        BigDecimal daNhanQr = dongBank(idHoaDon, ThanhToanHoaDon.THANH_CONG).stream()
                .map(ThanhToanHoaDon::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        for (ThanhToanDong d : dongs) {
            if (daNhanQr.signum() > 0 && "BANK".equalsIgnoreCase(d.getMaPhuongThuc().trim())) {
                BigDecimal tru = daNhanQr.min(d.getSoTien());
                daNhanQr = daNhanQr.subtract(tru);
                if (d.getSoTien().compareTo(tru) > 0) {
                    ghiThanhToan(h, new ThanhToanDong("BANK", d.getSoTien().subtract(tru), d.getMaGiaoDich()),
                            ThanhToanHoaDon.THANH_CONG, nguoiThu, null);
                }
                continue;
            }
            ghiThanhToan(h, d, ThanhToanHoaDon.THANH_CONG, nguoiThu, null);
        }
        if (daNhanQr.signum() > 0) {
            throw new IllegalStateException("Đã nhận chuyển khoản qua QR nhiều hơn phần chuyển khoản của hóa đơn — kiểm tra lại số tiền.");
        }
        h.setTongTienDaThanhToan(daTra);
        h.setTienConThieu(phaiTra.subtract(daTra));

        // Bán tại quầy xong là Hoàn thành; đơn giao hàng tạo tại quầy vào thẳng Đã xác
        // nhận, nhân viên giao tiếp ở màn Giao hàng.
        int cu = h.getTrangThai();
        h.setTrangThai(giao ? DA_XAC_NHAN : HOAN_THANH);
        h.setNgayCapNhat(Instant.now());
        h.setNguoiCapNhat(staffName(h.getIdNhanVien()));
        hoaDonRepository.save(h);

        writeHistory(h, cu, null, (giao ? "Đặt hàng giao tại quầy - " : "Thanh toán hóa đơn: ") + h.getMaHoaDon()
                + " | Tổng tiền: " + h.getTongTienPhaiTra());
        return toDto(h);
    }

    @Override
    @Transactional
    public HoaDonDto xacNhan(int idHoaDon, Integer idNhanVien) {
        return xacNhan(idHoaDon, idNhanVien, null);
    }

    @Override
    @Transactional
    public HoaDonDto xacNhan(int idHoaDon, Integer idNhanVien, String ghiChu) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Boolean.TRUE.equals(h.getLoaiHoaDon()) || !Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ đơn online 'Chờ xác nhận' mới xác nhận được.");
        }
        // #196: đơn COD chưa trừ kho — trừ bây giờ; thiếu thì trả lại phần đã trừ và chờ khách chọn.
        if (Boolean.TRUE.equals(h.getChuaTruKho())) {
            List<String> thieu = truKhoKhiXacNhan(h.getId());
            if (!thieu.isEmpty()) {
                return chuyenTrangThai(h, CHO_KHACH_CHON, idNhanVien, "Không đủ tồn kho: " + String.join("; ", thieu)
                        + " — chờ khách chọn Hủy đơn / Đợi hàng về - " + h.getMaHoaDon());
            }
            h.setChuaTruKho(false);
        }
        return chuyenTrangThai(h, DA_XAC_NHAN, idNhanVien, moTa(ghiChu, "Xác nhận đơn - " + h.getMaHoaDon()));
    }

    /**
     * #196: trừ tồn các dòng của đơn (atomic từng dòng). Có dòng thiếu thì cộng trả các dòng đã trừ và trả về
     * danh sách "tên (màu, size): cần N, còn M"; rỗng = đã trừ đủ.
     */
    private List<String> truKhoKhiXacNhan(int idHoaDon) {
        List<HoaDonChiTiet> lines = activeLines(idHoaDon);
        List<String> thieu = dongThieu(lines);
        if (!thieu.isEmpty()) return thieu;
        List<HoaDonChiTiet> daTru = new java.util.ArrayList<>();
        for (HoaDonChiTiet l : lines) {
            if (sanPhamChiTietRepository.decrementStock(l.getIdSanPhamChiTiet().getId(), l.getSoLuong()) == 0) {
                // có đơn khác vừa lấy mất hàng giữa lúc kiểm tra và trừ
                daTru.forEach(d -> sanPhamChiTietRepository.incrementStock(d.getIdSanPhamChiTiet().getId(), d.getSoLuong()));
                SanPhamChiTiet v = sanPhamChiTietRepository.findById(l.getIdSanPhamChiTiet().getId()).orElse(null);
                return List.of((v != null ? moTaBienThe(v) : "Sản phẩm") + ": cần " + l.getSoLuong() + ", còn "
                        + (v == null || v.getSoLuongTon() == null ? 0 : v.getSoLuongTon()));
            }
            daTru.add(l);
        }
        return List.of();
    }

    /** Các dòng không đủ tồn: "tên (màu, size): cần N, còn M"; rỗng = đủ. */
    private List<String> dongThieu(List<HoaDonChiTiet> lines) {
        List<String> thieu = new java.util.ArrayList<>();
        for (HoaDonChiTiet l : lines) {
            SanPhamChiTiet v = sanPhamChiTietRepository.findById(l.getIdSanPhamChiTiet().getId()).orElse(null);
            int ton = v == null || v.getSoLuongTon() == null ? 0 : v.getSoLuongTon();
            if (v == null || ton < l.getSoLuong()) {
                thieu.add((v != null ? moTaBienThe(v) : "Sản phẩm") + ": cần " + l.getSoLuong() + ", còn " + ton);
            }
        }
        return thieu;
    }

    @Override
    @Transactional(readOnly = true)
    public String thieuHangDeThanhToan(int idHoaDon) {
        HoaDon h = requireHoaDon(idHoaDon);
        return thieuHangDeThanhToan(h);
    }

    private String thieuHangDeThanhToan(HoaDon h) {
        if (!Boolean.TRUE.equals(h.getChuaTruKho()) || !Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai())) return null;
        List<String> thieu = dongThieu(activeLines(h.getId()));
        return thieu.isEmpty() ? null : "Rất tiếc, sản phẩm vừa hết hàng (" + String.join("; ", thieu)
                + ") nên đơn " + h.getMaHoaDon() + " chưa thanh toán được. Bạn có thể hủy đơn và đặt lại khi có hàng.";
    }

    /** #188: ghi chú nhân viên nhập ở hộp xác nhận (tối đa 255 ký tự); trống thì dùng mô tả mặc định. */
    private static String moTa(String ghiChu, String macDinh) {
        if (ghiChu == null || ghiChu.isBlank()) return macDinh;
        String g = ghiChu.trim();
        if (g.length() > 255) throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        return g;
    }

    @Override
    @Transactional
    public HoaDonDto xuLy(int idHoaDon, Integer idNhanVien, String ghiChu) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(DA_XAC_NHAN).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ đơn 'Đã xác nhận' mới chuyển sang 'Đang xử lý'.");
        }
        return chuyenTrangThai(h, DANG_XU_LY, idNhanVien, moTa(ghiChu, "Chuyển sang đang xử lý - " + h.getMaHoaDon()));
    }

    @Override
    @Transactional
    public HoaDonDto dangGiao(int idHoaDon, Integer idNhanVien) {
        return dangGiao(idHoaDon, idNhanVien, null);
    }

    @Override
    @Transactional
    public HoaDonDto dangGiao(int idHoaDon, Integer idNhanVien, String ghiChu) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(DANG_XU_LY).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ đơn 'Đang xử lý' mới chuyển sang 'Đang giao'.");
        }
        return chuyenTrangThai(h, DANG_GIAO, idNhanVien, moTa(ghiChu, "Bắt đầu giao hàng - " + h.getMaHoaDon()));
    }

    @Override
    @Transactional
    public HoaDonDto daGiao(int idHoaDon, Integer idNhanVien) {
        return daGiao(idHoaDon, idNhanVien, null);
    }

    /** #188: Đang giao → Đã giao — thu nốt COD, ghi lần giao thành công (nếu trước đó có lần thất bại). */
    @Override
    @Transactional
    public HoaDonDto daGiao(int idHoaDon, Integer idNhanVien, String ghiChu) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(DANG_GIAO).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ đơn 'Đang giao' mới chuyển sang 'Đã giao'.");
        }
        NhanVien nv = idNhanVien != null ? nhanVienRepository.findById(idNhanVien).orElse(null) : null;
        thuConThieuKhiGiao(h, staffName(nv != null ? nv : h.getIdNhanVien()));
        // UC-AD-96: giao lại thành công sau các lần thất bại — dòng thời gian các lần giao có thêm lần này
        List<com.vn.test.bshoes.entity.LanGiaoHang> lan = lanGiao(idHoaDon);
        if (!lan.isEmpty()) ghiLanGiao(h, lan.size() + 1, com.vn.test.bshoes.entity.LanGiaoHang.THANH_CONG, null, null, null, nv);
        return chuyenTrangThai(h, DA_GIAO, idNhanVien, moTa(ghiChu, "Đã giao hàng - " + h.getMaHoaDon()));
    }

    /** #188: Đã giao → Hoàn thành (tính doanh thu, bắt đầu hạn trả hàng). */
    @Override
    @Transactional
    public HoaDonDto hoanThanh(int idHoaDon, Integer idNhanVien, String ghiChu) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(DA_GIAO).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ đơn 'Đã giao' mới chuyển sang 'Hoàn thành'.");
        }
        return chuyenTrangThai(h, HOAN_THANH, idNhanVien, moTa(ghiChu, "Hoàn thành đơn - " + h.getMaHoaDon()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<com.vn.test.bshoes.dto.LichSuTrangThaiDto> lichSu(int idHoaDon) {
        requireHoaDon(idHoaDon);
        return lichSuHoaDonRepository.findByHoaDon(idHoaDon).stream()
                .sorted(java.util.Comparator.comparing(LichSuHoaDon::getThoiGianThayDoi, java.util.Comparator.nullsFirst(java.util.Comparator.naturalOrder()))
                        .thenComparing(LichSuHoaDon::getId))
                .map(l -> new com.vn.test.bshoes.dto.LichSuTrangThaiDto(l.getId(), l.getTrangThaiCu(), l.getTrangThaiMoi(),
                        label(l.getTrangThaiMoi()), l.getThoiGianThayDoi() != null ? l.getThoiGianThayDoi().toString() : null,
                        l.getIdNhanVien() != null ? l.getIdNhanVien().getMaNhanVien() : null,
                        l.getIdNhanVien() != null ? l.getIdNhanVien().getTenNhanVien() : l.getNguoiTao(),
                        l.getGhiChu()))
                .toList();
    }

    @Override
    @Transactional
    public HoaDonDto giaoThatBai(int idHoaDon, String lyDo, String ghiChu, java.time.LocalDate ngayHenGiaoLai, Integer idNhanVien) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(DANG_GIAO).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ ghi giao thất bại cho đơn 'Đang giao'.");
        }
        if (lyDo == null || !com.vn.test.bshoes.service.GiaoHangLyDo.TEN.containsKey(lyDo)) {
            throw new IllegalArgumentException("Chọn lý do giao thất bại.");
        }
        String gc = ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim();
        if (com.vn.test.bshoes.service.GiaoHangLyDo.KHAC.equals(lyDo) && gc == null) {
            throw new IllegalArgumentException("Ghi rõ lý do khác.");
        }
        if (gc != null && gc.length() > 255) throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        if (ngayHenGiaoLai != null && ngayHenGiaoLai.isBefore(java.time.LocalDate.now())) {
            throw new IllegalArgumentException("Ngày hẹn giao lại không được trước hôm nay.");
        }
        NhanVien nv = idNhanVien != null ? nhanVienRepository.findById(idNhanVien).orElse(null) : null;
        List<com.vn.test.bshoes.entity.LanGiaoHang> lan = lanGiao(idHoaDon);
        long thatBai = lan.stream().filter(l -> com.vn.test.bshoes.entity.LanGiaoHang.THAT_BAI.equals(l.getKetQua())).count() + 1;
        ghiLanGiao(h, lan.size() + 1, com.vn.test.bshoes.entity.LanGiaoHang.THAT_BAI, lyDo, gc, ngayHenGiaoLai, nv);
        boolean hoanHang = thatBai >= com.vn.test.bshoes.service.GiaoHangLyDo.TOI_DA_LAN_GIAO
                || com.vn.test.bshoes.service.GiaoHangLyDo.TU_CHOI_NHAN.equals(lyDo);
        HoaDon donTB = h;
        int lanTB = (int) thatBai;
        thongBao(tb -> tb.giaoThatBai(donTB, lanTB, com.vn.test.bshoes.service.GiaoHangLyDo.ten(lyDo),
                com.vn.test.bshoes.service.GiaoHangLyDo.TOI_DA_LAN_GIAO - lanTB, hoanHang));
        String moTa = "Giao thất bại lần " + thatBai + ": " + com.vn.test.bshoes.service.GiaoHangLyDo.ten(lyDo)
                + (gc != null ? " — " + gc : "")
                + (ngayHenGiaoLai != null ? " · hẹn giao lại " + ngayHenGiaoLai.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "");
        // Lần thất bại thứ 3, hoặc khách từ chối nhận: không giao lại nữa, chuyển hoàn hàng (UC-AD-98).
        if (hoanHang) {
            return chuyenTrangThai(h, DANG_HOAN_HANG, idNhanVien, moTa + " → chuyển hoàn hàng - " + h.getMaHoaDon());
        }
        h.setNgayCapNhat(Instant.now());
        h.setNguoiCapNhat(staffName(nv));
        hoaDonRepository.save(h);
        ghiLichSu(h, h.getTrangThai(), nv, moTa, HE_THONG);
        return toDto(h);
    }

    @Override
    @Transactional
    public HoaDonDto nhanLaiHang(int idHoaDon, Integer idNhanVien) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(DANG_HOAN_HANG).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ nhận lại hàng cho đơn 'Đang hoàn hàng'.");
        }
        // UC-AD-99: đơn mua tại quầy cần ship — giữ hàng ở cửa hàng chờ khách đến lấy (chưa cộng tồn).
        if (!Boolean.TRUE.equals(h.getLoaiHoaDon())) {
            Instant han = Instant.now().plus(java.time.Duration.ofDays(giuHangNgay));
            h.setHanLayHang(han);
            if (nhatKyThaoTacService != null) {
                nhatKyThaoTacService.ghiLog(null, "NHAN_LAI_HANG", "HOA_DON", h.getMaHoaDon(), "Đang hoàn hàng", "Chờ khách lấy",
                        "Hàng hoàn về cửa hàng, giữ chờ khách lấy: " + h.getMaHoaDon());
            }
            HoaDon donCho = h;
            HoaDonDto kq = chuyenTrangThai(h, CHO_KHACH_LAY, idNhanVien, "Hàng hoàn đã về cửa hàng, giữ chờ khách lấy tới "
                    + java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).format(han) + " - " + h.getMaHoaDon());
            thongBao(tb -> tb.choKhachLay(donCho, han));
            return kq;
        }
        hoanKho(idHoaDon);
        traSuatKhuyenMai(activeLines(idHoaDon));
        traLuotPhieu(h);
        if (nhatKyThaoTacService != null) {
            nhatKyThaoTacService.ghiLog(null, "NHAN_LAI_HANG", "HOA_DON", h.getMaHoaDon(), "Đang hoàn hàng", "Đã hoàn hàng",
                    "Nhận lại hàng hoàn, cộng tồn kho: " + h.getMaHoaDon());
        }
        // UC-AD-99: đã trả trước → yêu cầu hoàn tiền (trừ phí ship nếu bật chính sách và lỗi do khách);
        // COD chưa thu → không hoàn, ghi phí ship 2 chiều là chi phí giao thất bại.
        BigDecimal daTra = nz(h.getTongTienDaThanhToan());
        if (daTra.signum() > 0 && nz(h.getTienCoc()).signum() > 0) {
            // #190: đơn COD đã cọc giao thất bại — cọc bù phí ship 2 chiều, phần dư hoàn cho khách
            BigDecimal chiPhi = phiShipGoc(h).multiply(BigDecimal.valueOf(2));
            h.setChiPhiHoanHang(chiPhi);
            h.setTienHoan(daTra.subtract(chiPhi).max(BigDecimal.ZERO));
        } else if (daTra.signum() > 0) {
            List<com.vn.test.bshoes.entity.LanGiaoHang> lan = lanGiao(idHoaDon);
            String lyDoCuoi = lan.isEmpty() ? null : lan.get(lan.size() - 1).getLyDo();
            BigDecimal tru = truPhiShipLoiKhach && com.vn.test.bshoes.service.GiaoHangLyDo.LOI_KHACH.contains(lyDoCuoi)
                    ? nz(h.getPhiShip()).min(daTra) : BigDecimal.ZERO;
            h.setTienHoan(daTra.subtract(tru));
        } else {
            h.setChiPhiHoanHang(phiShipGoc(h).multiply(BigDecimal.valueOf(2)));
        }
        HoaDon donHoan = h;
        // Điểm khách đã dùng trả qua DiemThuongService khi đổi trạng thái (ghiLichSu).
        HoaDonDto kq = chuyenTrangThai(h, DA_HOAN_HANG, idNhanVien, "Đã nhận lại hàng hoàn, cộng tồn kho - " + h.getMaHoaDon()
                + (h.getTienHoan() != null ? " | cần hoàn " + h.getTienHoan().toPlainString() + " đ" : ""));
        if (donHoan.getTienHoan() != null && donHoan.getTienHoan().signum() > 0) {
            thongBao(tb -> tb.seHoanTien(donHoan, donHoan.getTienHoan()));
        }
        return kq;
    }

    @Override
    @Transactional
    public HoaDonDto xacNhanHoanTien(int idHoaDon, Integer idNhanVien) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(DA_HOAN_HANG).equals(h.getTrangThai()) || h.getTienHoan() == null
                || h.getTienHoan().signum() <= 0 || h.getNgayHoanTien() != null) {
            throw new IllegalStateException("Đơn không có yêu cầu hoàn tiền đang chờ.");
        }
        NhanVien nv = idNhanVien != null ? nhanVienRepository.findById(idNhanVien).orElse(null) : null;
        hoanTien(h);
        h.setNgayHoanTien(Instant.now());
        h.setNgayCapNhat(Instant.now());
        h.setNguoiCapNhat(staffName(nv));
        hoaDonRepository.save(h);
        String soTien = h.getTienHoan().toPlainString();
        ghiLichSu(h, h.getTrangThai(), nv, "Đã hoàn tiền " + soTien + " đ cho khách - " + h.getMaHoaDon(), HE_THONG);
        if (nhatKyThaoTacService != null) {
            nhatKyThaoTacService.ghiLog(staffName(nv), "HOAN_TIEN", "HOA_DON", h.getMaHoaDon(), "Chờ hoàn tiền", "Đã hoàn " + soTien + " đ",
                    "Hoàn tiền đơn giao thất bại " + h.getMaHoaDon());
        }
        HoaDon don = h;
        thongBao(tb -> tb.daHoanTien(don, don.getTienHoan()));
        return toDto(h);
    }

    @Override
    @Transactional
    public HoaDonDto khachLayHang(int idHoaDon, Integer idNhanVien) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(CHO_KHACH_LAY).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ đơn 'Chờ khách lấy' mới giao tại cửa hàng được.");
        }
        NhanVien nv = idNhanVien != null ? nhanVienRepository.findById(idNhanVien).orElse(null) : null;
        thuConThieuKhiGiao(h, staffName(nv != null ? nv : h.getIdNhanVien()));
        return chuyenTrangThai(h, HOAN_THANH, idNhanVien, "Khách đã đến lấy hàng tại cửa hàng - " + h.getMaHoaDon());
    }

    @Override
    @Transactional
    public int huyDonQuaHanLayHang(Instant bayGio) {
        int n = 0;
        for (HoaDon h : hoaDonRepository.findChoKhachLayQuaHan(bayGio)) {
            hoanKho(h.getId());
            traSuatKhuyenMai(activeLines(h.getId()));
            traLuotPhieu(h);
            h = hoaDonRepository.save(h);
            BigDecimal daTra = nz(h.getTongTienDaThanhToan());
            if (daTra.signum() > 0) {
                hoanTien(h);
                h.setTienHoan(daTra);
                h.setNgayHoanTien(Instant.now());
            }
            int cu = h.getTrangThai();
            h.setTrangThai(DA_HUY);
            h.setNgayCapNhat(Instant.now());
            h.setNguoiCapNhat(HE_THONG);
            hoaDonRepository.save(h);
            ghiLichSu(h, cu, null, "Quá hạn lấy hàng: hoàn " + daTra.toPlainString() + " đ khách đã trả, hủy đơn - " + h.getMaHoaDon(), HE_THONG);
            log.info("Hủy đơn quầy {} vì quá hạn lấy hàng, hoàn {} đ", h.getMaHoaDon(), daTra);
            n++;
        }
        return n;
    }

    @Override
    @Transactional
    public HoaDonDto khachCapNhatGiaoLai(int idHoaDon, Integer idKhachHang, String soDienThoaiXacThuc,
                                         String soDienThoaiMoi, String diaChiCuThe, java.time.LocalDate ngayHenGiaoLai) {
        HoaDon h = hoaDonRepository.findById(idHoaDon).orElse(null);
        // Cùng thông báo cho "không có đơn" và "đơn của người khác" (như khachHuyDon).
        boolean laChu = h != null && (idKhachHang != null
                ? h.getIdKhachHang() != null && idKhachHang.equals(h.getIdKhachHang().getId())
                : soDienThoaiXacThuc != null && h.getSoDienThoai() != null && h.getSoDienThoai().equals(soDienThoaiXacThuc.trim()));
        if (!laChu) throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
        if (Integer.valueOf(DANG_HOAN_HANG).equals(h.getTrangThai())) {
            throw new IllegalStateException("Đơn đã được chuyển hoàn về cửa hàng, không cập nhật được nữa.");
        }
        List<com.vn.test.bshoes.entity.LanGiaoHang> lan = lanGiao(idHoaDon);
        com.vn.test.bshoes.entity.LanGiaoHang cuoi = lan.isEmpty() ? null : lan.get(lan.size() - 1);
        if (!Integer.valueOf(DANG_GIAO).equals(h.getTrangThai()) || cuoi == null
                || !com.vn.test.bshoes.entity.LanGiaoHang.THAT_BAI.equals(cuoi.getKetQua())) {
            throw new IllegalStateException("Chỉ cập nhật được khi đơn đang chờ giao lại sau lần giao không thành công.");
        }
        List<String> doi = new ArrayList<>();
        String sdt = soDienThoaiMoi == null || soDienThoaiMoi.isBlank() ? null : soDienThoaiMoi.trim();
        if (sdt != null && !sdt.equals(h.getSoDienThoai())) {
            if (!sdt.matches("^0\\d{9,10}$")) throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
            doi.add("SĐT " + h.getSoDienThoai() + " → " + sdt);
            h.setSoDienThoai(sdt);
        }
        String cuThe = diaChiCuThe == null || diaChiCuThe.isBlank() ? null : diaChiCuThe.trim().replaceAll("\\s+", " ");
        if (cuThe != null) {
            // Giữ nguyên tỉnh / thành (phần sau dấu phẩy cuối) nên phí ship không đổi.
            String cu = h.getDiaChi() == null ? "" : h.getDiaChi();
            int phay = cu.lastIndexOf(',');
            if (phay < 0) throw new IllegalStateException("Địa chỉ đơn không có tỉnh / thành — liên hệ cửa hàng để đổi địa chỉ.");
            String moi = cuThe + ", " + cu.substring(phay + 1).trim();
            if (moi.length() > 255) throw new IllegalArgumentException("Địa chỉ quá dài.");
            if (!moi.equals(cu)) {
                doi.add("địa chỉ → " + moi);
                h.setDiaChi(moi);
            }
        }
        if (ngayHenGiaoLai != null && !ngayHenGiaoLai.equals(cuoi.getNgayHenGiaoLai())) {
            if (ngayHenGiaoLai.isBefore(java.time.LocalDate.now())) throw new IllegalArgumentException("Ngày hẹn giao lại không được trước hôm nay.");
            cuoi.setNgayHenGiaoLai(ngayHenGiaoLai);
            doi.add("hẹn giao " + ngayHenGiaoLai.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        }
        if (doi.isEmpty()) throw new IllegalArgumentException("Bạn chưa thay đổi thông tin nào.");
        String tomTat = String.join("; ", doi);
        cuoi.setKhachCapNhat(tomTat.length() > 255 ? tomTat.substring(0, 255) : tomTat);
        lanGiaoHangRepository.save(cuoi);
        h.setNgayCapNhat(Instant.now());
        hoaDonRepository.save(h);
        ghiLichSu(h, h.getTrangThai(), null, "Khách đã cập nhật: " + tomTat, KHACH_HANG);
        return toDto(h);
    }

    private List<com.vn.test.bshoes.entity.LanGiaoHang> lanGiao(int idHoaDon) {
        return lanGiaoHangRepository == null ? List.of() : lanGiaoHangRepository.findByHoaDon(idHoaDon);
    }

    private void ghiLanGiao(HoaDon h, int lanThu, String ketQua, String lyDo, String ghiChu,
                            java.time.LocalDate ngayHen, NhanVien nv) {
        if (lanGiaoHangRepository == null) return;
        com.vn.test.bshoes.entity.LanGiaoHang l = new com.vn.test.bshoes.entity.LanGiaoHang();
        l.setIdHoaDon(h);
        l.setLanThu(lanThu);
        l.setThoiGian(Instant.now());
        l.setKetQua(ketQua);
        l.setLyDo(lyDo);
        l.setGhiChu(ghiChu);
        l.setNgayHenGiaoLai(ngayHen);
        l.setNguoiGhi(nv != null ? nv.getTenNhanVien() : HE_THONG);
        lanGiaoHangRepository.save(l);
    }

    /** tien_con_thieu phải về 0 thì mới Hoàn thành: phần còn thiếu là tiền COD thu lúc giao. */
    private void thuConThieuKhiGiao(HoaDon h, String nguoiThu) {
        BigDecimal thieu = h.getTienConThieu() == null ? BigDecimal.ZERO : h.getTienConThieu();
        if (thieu.signum() > 0) {
            // Chuyển khoản chưa được xác nhận mà đã giao xong = thu tiền mặt thay: dòng chờ thành thất bại.
            for (ThanhToanHoaDon t : thanhToanHoaDonRepository.findByHoaDon(h.getId())) {
                if (Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai())) {
                    t.setTrangThai(ThanhToanHoaDon.THAT_BAI);
                    t.setGhiChu("Không xác nhận được chuyển khoản — đã thu tiền khi giao");
                    thanhToanHoaDonRepository.save(t);
                }
            }
            ghiThanhToan(h, new ThanhToanDong("CASH", thieu, null), ThanhToanHoaDon.THANH_CONG,
                    nguoiThu, "Thu tiền khi giao hàng (COD)");
            h.setTongTienDaThanhToan(nz(h.getTongTienDaThanhToan()).add(thieu));
            h.setTienConThieu(BigDecimal.ZERO);
        }
    }

    @Override
    @Transactional
    public int tuHoanThanhDonDaGiao(Instant moc) {
        int n = 0;
        // #188: Đã giao (COD đã thu khi giao) quá N ngày, khách không khiếu nại → Hoàn thành
        for (HoaDon h : hoaDonRepository.findDaGiaoQuaHan(moc)) {
            int cu = h.getTrangThai();
            h.setTrangThai(HOAN_THANH);
            h.setNgayCapNhat(Instant.now());
            h.setNguoiCapNhat(HE_THONG);
            hoaDonRepository.save(h);
            ghiLichSu(h, cu, null, "Tự hoàn thành: đã giao, khách không khiếu nại - " + h.getMaHoaDon(), HE_THONG);
            n++;
        }
        for (HoaDon h : hoaDonRepository.findDangGiaoQuaHan(moc)) {
            // #161: còn tiền COD chưa thu → không biết khách đã nhận hàng chưa, không tự ghi đã thu tiền
            // mặt; để nhân viên đối soát. Lịch sử chỉ ghi lần đầu (job chạy mỗi giờ).
            if (nz(h.getTienConThieu()).signum() > 0) {
                boolean daGhi = lichSuHoaDonRepository.findByHoaDon(h.getId()).stream()
                        .anyMatch(l -> l.getGhiChu() != null && l.getGhiChu().startsWith(CAN_DOI_SOAT));
                if (!daGhi) {
                    ghiLichSu(h, h.getTrangThai(), null, CAN_DOI_SOAT + "đang giao quá hạn, còn "
                            + nz(h.getTienConThieu()).toPlainString() + " đ COD chưa thu — không tự hoàn thành", HE_THONG);
                }
                continue;
            }
            int cu = h.getTrangThai();
            h.setTrangThai(HOAN_THANH);
            h.setNgayCapNhat(Instant.now());
            h.setNguoiCapNhat(HE_THONG);
            hoaDonRepository.save(h);
            ghiLichSu(h, cu, null, "Tự hoàn thành: đã giao, khách không khiếu nại - " + h.getMaHoaDon(), HE_THONG);
            log.info("Tự hoàn thành đơn {} (Đang giao từ trước {})", h.getMaHoaDon(), moc);
            n++;
        }
        return n;
    }

    @Override
    @Transactional(readOnly = true)
    public List<HoaDonDto> canDoiSoat(Instant moc) {
        return hoaDonRepository.findDangGiaoQuaHan(moc).stream()
                .filter(h -> nz(h.getTienConThieu()).signum() > 0)
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HoaDonDto> traCuu(String soDienThoai, List<String> maHoaDon) {
        if (soDienThoai == null || soDienThoai.isBlank() || maHoaDon == null) return List.of();
        List<String> mas = maHoaDon.stream().filter(m -> m != null && !m.isBlank())
                .map(m -> m.trim().toUpperCase()).distinct().limit(50).toList();
        if (mas.isEmpty()) return List.of();
        return hoaDonRepository.traCuu(soDienThoai.trim(), mas).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)   // toDto đọc khách hàng (lazy): cần session mở
    public List<HoaDonDto> donCuaKhach(int idKhachHang) {
        return hoaDonRepository.findDonCuaKhach(idKhachHang).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public HoaDonDto khachNhanHang(int idHoaDon, String soDienThoai) {
        HoaDon h = requireHoaDon(idHoaDon);
        // Cùng thông báo cho "không có đơn" và "sai chủ đơn": không để lộ đơn nào tồn tại.
        if (soDienThoai == null || h.getSoDienThoai() == null || !h.getSoDienThoai().equals(soDienThoai.trim())) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
        }
        if (!Integer.valueOf(DANG_GIAO).equals(h.getTrangThai()) && !Integer.valueOf(DA_GIAO).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ xác nhận đã nhận khi đơn đang được giao.");
        }
        // #188: khách đã nhận hàng = đã giao + hoàn thành
        if (Integer.valueOf(DANG_GIAO).equals(h.getTrangThai())) daGiao(idHoaDon, null, "Khách xác nhận đã nhận hàng - " + h.getMaHoaDon());
        return hoanThanh(idHoaDon, null, "Khách xác nhận đã nhận hàng - " + h.getMaHoaDon());
    }

    @Override
    @Transactional
    public HoaDonDto datHangOnline(CheckoutRequest req) {
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng trống.");
        }
        if (req.getTenNguoiNhan() == null || req.getTenNguoiNhan().isBlank()) {
            throw new IllegalArgumentException("Nhập tên người nhận.");
        }
        if (req.getSoDienThoai() == null || req.getSoDienThoai().isBlank()) {
            throw new IllegalArgumentException("Nhập số điện thoại.");
        }
        if (req.getDiaChi() == null || req.getDiaChi().isBlank()) {
            throw new IllegalArgumentException("Nhập địa chỉ nhận hàng.");
        }
        // UC-MH-04 + #198: COD — chưa boom đủ ngưỡng, đã đăng nhập + xác thực email, chưa quá số đơn COD đang mở.
        if (boomHangService != null && (req.getHinhThucThanhToan() == null || "COD".equalsIgnoreCase(req.getHinhThucThanhToan().trim()))) {
            boomHangService.kiemTraCodDatOnline(req.getIdKhachHang(), req.getSoDienThoai(), req.getDiaChi());
        }

        // Đơn online chờ nhân viên xác nhận ở màn Giao hàng; COD nên chưa thu tiền.
        HoaDon h = newHoaDon(ONLINE);
        if (req.getIdKhachHang() != null) {
            khachHangRepository.findById(req.getIdKhachHang()).ifPresent(h::setIdKhachHang);
        }
        h.setTenNguoiNhan(req.getTenNguoiNhan().trim());
        h.setSoDienThoai(req.getSoDienThoai().trim());
        h.setDiaChi(req.getDiaChi().trim());
        h.setGhiChu(req.getGhiChu());
        h.setNguoiTao(h.getTenNguoiNhan());
        h = saveWithMa(h);

        for (AddItemRequest item : req.getItems()) {
            Integer spctId = item.getIdSanPhamChiTiet();
            if (spctId == null) throw new IllegalArgumentException("Thiếu id sản phẩm chi tiết.");
            int qty = (item.getSoLuong() == null || item.getSoLuong() < 1) ? 1 : item.getSoLuong();
            SanPhamChiTiet spct = sanPhamChiTietRepository.findById(spctId)
                    .orElseThrow(() -> new IllegalArgumentException("Sản phẩm chi tiết không tồn tại."));
            // #196: lúc đặt chỉ KIỂM TRA đủ tồn; trừ kho sau khi biết hình thức (COD không cọc trừ lúc xác nhận).
            if (spct.getSoLuongTon() == null || spct.getSoLuongTon() < qty) {
                // Nói rõ sản phẩm nào (tên, màu, size) thay vì chỉ SKU (UC-AD-43).
                throw new IllegalStateException("Không đủ tồn kho cho " + moTaBienThe(spct)
                        + " (còn " + (spct.getSoLuongTon() == null ? 0 : spct.getSoLuongTon())
                        + ") — vui lòng giảm số lượng, xóa khỏi giỏ hoặc đặt trước.");
            }
            HoaDonChiTiet line = hoaDonChiTietRepository.save(newLine(h, spct, qty));
            giuSuatKhuyenMai(List.of(line));
        }
        recomputeTotals(h);

        // Mã giảm giá khách nhập: kiểm tra hiệu lực + đơn tối thiểu, trừ một lượt dùng.
        if (req.getMaPhieuGiamGia() != null && !req.getMaPhieuGiamGia().isBlank()) {
            PhieuGiamGia pgg = phieuApDungDuoc(req.getMaPhieuGiamGia(), h.getTongTienBanDau());
            if (VoucherRules.laFreeship(pgg.getLoaiGiamGia())) {
                throw new IllegalStateException("Mã " + pgg.getMaPhieuGiam() + " là mã miễn phí vận chuyển — chọn ở mục mã freeship.");
            }
            if (phieuCaNhan != null) phieuCaNhan.dung(pgg, req.getIdKhachHang(), h.getId());   // #186
            if (pgg.getSoLuong() != null && phieuGiamGiaRepository.consumeOne(pgg.getId()) == 0) {
                throw new IllegalStateException("Phiếu giảm giá đã hết lượt sử dụng.");
            }
            BigDecimal giam = tinhGiam(pgg, h.getTongTienBanDau());
            h.setIdPhieuGiamGia(pgg);
            h.setTienGiamGia(giam);
            h.setTongTienPhaiTra(h.getTongTienBanDau().subtract(giam).max(BigDecimal.ZERO));
        }
        // UC-AD-60: dùng điểm của khách đăng nhập, trừ sau voucher.
        dungDiem(h, req.getDiemSuDung(), h.getTongTienBanDau().subtract(h.getTienGiamGia()).max(BigDecimal.ZERO));
        // UC-AD-54: mã freeship (tối đa 1, cùng lúc với 1 mã giảm giá) — giảm vào phí ship.
        PhieuGiamGia freeship = null;
        if (req.getMaPhieuFreeship() != null && !req.getMaPhieuFreeship().isBlank()) {
            freeship = phieuApDungDuoc(req.getMaPhieuFreeship(), h.getTongTienBanDau());
            if (!VoucherRules.laFreeship(freeship.getLoaiGiamGia())) {
                throw new IllegalStateException("Mã " + freeship.getMaPhieuGiam() + " không phải mã miễn phí vận chuyển.");
            }
            if (phieuCaNhan != null) phieuCaNhan.dung(freeship, req.getIdKhachHang(), h.getId());   // #186
            h.setIdPhieuFreeship(freeship);
        }
        // UC-AD-39: server tự tính phí ship theo địa chỉ + tạm tính, không nhận số từ client.
        datPhiShip(h, true);
        if (freeship != null) {
            if (h.getTienGiamPhiShip().signum() == 0) {
                h.setIdPhieuFreeship(null);       // đơn đã miễn phí ship: không trừ lượt mã freeship
            } else if (freeship.getSoLuong() != null && phieuGiamGiaRepository.consumeOne(freeship.getId()) == 0) {
                throw new IllegalStateException("Mã miễn phí vận chuyển đã hết lượt sử dụng.");
            }
        }
        h.setTongTienPhaiTra(h.getTongTienBanDau().subtract(h.getTienGiamGia()).subtract(giamDiem(h))
                .max(BigDecimal.ZERO).add(phiShip(h)));
        h.setTienConThieu(h.getTongTienPhaiTra());
        hoaDonRepository.save(h);

        // Chuyển khoản: ghi dòng CHỜ thanh toán, nội dung CK = mã đơn. Chưa cộng vào
        // tong_tien_da_thanh_toan cho tới khi nhân viên xác nhận đã nhận tiền.
        String ht = req.getHinhThucThanhToan() == null ? "COD" : req.getHinhThucThanhToan().trim().toUpperCase();
        if (!ht.equals("COD") && !ht.equals("BANK") && !ht.equals("VNPAY") && !ht.equals("CARD")) {
            throw new IllegalArgumentException("Hình thức thanh toán không hợp lệ: " + req.getHinhThucThanhToan());
        }
        // #215: ngân hàng / thẻ liên kết — chỉ khách đăng nhập, đúng thẻ của mình; ghi khoản CHỜ, khách nhập OTP thì xong
        if (ht.equals("CARD") && h.getTongTienPhaiTra().signum() > 0) {
            if (h.getIdKhachHang() == null || lienKetService == null) {
                throw new IllegalStateException("Thanh toán bằng ngân hàng / thẻ liên kết chỉ dành cho khách đã đăng nhập.");
            }
            if (req.getIdLienKet() == null) throw new IllegalArgumentException("Chọn ngân hàng / thẻ để thanh toán.");
            var lk = lienKetService.lay(h.getIdKhachHang().getId(), req.getIdLienKet());
            ghiThanhToan(h, new ThanhToanDong("CARD", h.getTongTienPhaiTra(), null), ThanhToanHoaDon.CHO_THANH_TOAN,
                    h.getTenNguoiNhan(), "Chờ xác thực OTP — " + com.vn.test.bshoes.service.LienKetThanhToanService.moTa(lk));
        }
        if (ht.equals("BANK") && h.getTongTienPhaiTra().signum() > 0) {
            ghiThanhToan(h, new ThanhToanDong("BANK", h.getTongTienPhaiTra(), null), ThanhToanHoaDon.CHO_THANH_TOAN,
                    h.getTenNguoiNhan(), "Chờ xác nhận chuyển khoản, nội dung: " + h.getMaHoaDon());
        }
        // #190: COD vượt ngưỡng → khoản cọc CHỜ (chuyển khoản / VNPay), phần còn lại thu khi giao. Chưa cọc
        // trong hạn chuyển khoản thì đơn tự hủy như đơn chuyển khoản (findChuyenKhoanQuaHan).
        BigDecimal coc = ht.equals("COD") && cocCodRules != null ? cocCodRules.tienCoc(h.getTongTienPhaiTra()) : BigDecimal.ZERO;
        if (coc.signum() > 0) {
            String htCoc = req.getHinhThucCoc() == null || req.getHinhThucCoc().isBlank() ? "BANK" : req.getHinhThucCoc().trim().toUpperCase();
            if (!htCoc.equals("BANK") && !htCoc.equals("VNPAY")) {
                throw new IllegalArgumentException("Tiền cọc chỉ trả bằng chuyển khoản hoặc VNPay.");
            }
            h.setTienCoc(coc);
            hoaDonRepository.save(h);
            ghiThanhToan(h, new ThanhToanDong(htCoc, coc, null), ThanhToanHoaDon.CHO_THANH_TOAN, h.getTenNguoiNhan(),
                    "Chờ cọc " + cocCodRules.tyLe() + "% đơn COD, nội dung: " + h.getMaHoaDon());
        }
        // UC-AD-49: VNPay ghi dòng CHỜ; IPN / trang quay về của VNPay xác nhận, không cần nhân viên.
        if (ht.equals("VNPAY") && h.getTongTienPhaiTra().signum() > 0) {
            ghiThanhToan(h, new ThanhToanDong("VNPAY", h.getTongTienPhaiTra(), null), ThanhToanHoaDon.CHO_THANH_TOAN,
                    h.getTenNguoiNhan(), "Chờ thanh toán VNPay");
        }
        HoaDon don = h;
        // UC-AD-68: đơn trả trước (chuyển khoản / VNPay) chưa thanh toán thì báo "chờ thanh toán", chưa
        // phải "đặt hàng thành công" — báo thành công khi tiền về (daNhanChuyenKhoan).
        boolean choTraTruoc = (!ht.equals("COD") && h.getTongTienPhaiTra().signum() > 0) || coc.signum() > 0;
        // #196: COD không cọc chưa trừ kho — nhân viên xác nhận mới trừ.
        // #212: chuyển khoản / VNPay (có tiền phải trả) cũng chưa trừ — tiền về (xacNhanThanhToan) mới trừ.
        // #214: COD có cọc cũng chưa trừ — cọc thành công (xacNhanThanhToan) mới trừ.
        // Còn lại (đơn trả trước 0đ) trừ ngay (atomic, thiếu thì rollback cả đơn).
        boolean traTruoc = (ht.equals("BANK") || ht.equals("VNPAY") || ht.equals("CARD")) && h.getTongTienPhaiTra().signum() > 0;
        if (ht.equals("COD") || traTruoc) {
            h.setChuaTruKho(true);
            hoaDonRepository.save(h);
        } else {
            for (HoaDonChiTiet line : activeLines(h.getId())) {
                SanPhamChiTiet spct = line.getIdSanPhamChiTiet();
                if (sanPhamChiTietRepository.decrementStock(spct.getId(), line.getSoLuong()) == 0) {
                    throw new IllegalStateException("Không đủ tồn kho cho " + moTaBienThe(spct)
                            + " — vui lòng giảm số lượng, xóa khỏi giỏ hoặc đặt trước.");
                }
            }
        }
        thongBao(tb -> tb.datDon(don, choTraTruoc ? hanChuyenKhoanPhut : null));
        return toDto(h);
    }

    @Override
    @Transactional
    public HoaDonDto xacNhanThanhToan(int idThanhToan, String maGiaoDich, Integer idNhanVien) {
        ThanhToanHoaDon t = requireThanhToanCho(idThanhToan);
        HoaDon h = t.getIdHoaDon();
        if (Integer.valueOf(DA_HUY).equals(h.getTrangThai())) {
            throw new IllegalStateException("Đơn đã hủy, không xác nhận thanh toán.");
        }
        // #157: hóa đơn còn là giỏ tại quầy (khách quét QR lúc thu ngân chưa chốt) — chỉ đánh dấu dòng
        // đã trả; màn quầy thấy thì chốt hóa đơn, thanhToan() tính dòng này vào số đã trả.
        if (laGioTaiQuay(h)) {
            t.setTrangThai(ThanhToanHoaDon.THANH_CONG);
            if (maGiaoDich != null && !maGiaoDich.isBlank()) t.setMaGiaoDich(maGiaoDich.trim());
            t.setThoiGianThanhToan(Instant.now());
            t.setGhiChu("Đã nhận chuyển khoản tại quầy");
            thanhToanHoaDonRepository.save(t);
            return toDto(h);
        }
        BigDecimal thieu = nz(h.getTienConThieu());
        if (t.getSoTien().compareTo(thieu) > 0) {
            throw new IllegalStateException("Số tiền chuyển khoản lớn hơn số còn thiếu " + thieu + ".");
        }
        t.setTrangThai(ThanhToanHoaDon.THANH_CONG);
        if (maGiaoDich != null && !maGiaoDich.isBlank()) t.setMaGiaoDich(maGiaoDich.trim());
        t.setThoiGianThanhToan(Instant.now());
        // #215: ngân hàng / thẻ liên kết — giữ tên thẻ trong ghi chú
        boolean laThe = t.getIdPhuongThucThanhToan() != null && "CARD".equals(t.getIdPhuongThucThanhToan().getMaPhuongThuc());
        t.setGhiChu(laThe && t.getGhiChu() != null && t.getGhiChu().startsWith("Chờ xác thực OTP — ")
                ? "Đã thanh toán — " + t.getGhiChu().substring("Chờ xác thực OTP — ".length()) : "Đã xác nhận chuyển khoản");
        thanhToanHoaDonRepository.save(t);
        h.setTongTienDaThanhToan(nz(h.getTongTienDaThanhToan()).add(t.getSoTien()));
        h.setTienConThieu(thieu.subtract(t.getSoTien()));
        NhanVien nv = idNhanVien != null ? nhanVienRepository.findById(idNhanVien).orElse(null) : null;
        h.setNguoiCapNhat(staffName(nv != null ? nv : h.getIdNhanVien()));
        h.setNgayCapNhat(Instant.now());
        hoaDonRepository.save(h);
        thongBao(tb -> tb.daNhanChuyenKhoan(h, t.getSoTien()));
        if (nhatKyThaoTacService != null) {
            nhatKyThaoTacService.ghiLog(staffName(nv != null ? nv : h.getIdNhanVien()), "XAC_NHAN_THANH_TOAN", "HOA_DON", h.getMaHoaDon(), "Chờ xác nhận CK", "Đã thanh toán " + t.getSoTien() + " đ", "Xác nhận chuyển khoản cho hóa đơn " + h.getMaHoaDon());
        }
        // #212: đơn trả trước chưa trừ kho — trả đủ thì trừ bây giờ; #214: đơn COD cọc — đủ tiền cọc thì trừ.
        // Kho vừa hết thì không trừ, chờ khách chọn Hủy đơn (hoàn tiền) / Đợi hàng về như #196.
        boolean daCocDu = nz(h.getTienCoc()).signum() > 0 && nz(h.getTongTienDaThanhToan()).compareTo(h.getTienCoc()) >= 0;
        if (Boolean.TRUE.equals(h.getChuaTruKho()) && Boolean.TRUE.equals(h.getLoaiHoaDon())
                && Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai()) && (nz(h.getTienConThieu()).signum() <= 0 || daCocDu)) {
            List<String> thieuHang = truKhoKhiXacNhan(h.getId());
            if (!thieuHang.isEmpty()) {
                return chuyenTrangThai(h, CHO_KHACH_CHON, idNhanVien, "Không đủ tồn kho: " + String.join("; ", thieuHang)
                        + " — đã nhận tiền, chờ khách chọn Hủy đơn (hoàn tiền) / Đợi hàng về - " + h.getMaHoaDon());
            }
            h.setChuaTruKho(false);
            hoaDonRepository.save(h);
        }
        return toDto(h);
    }

    @Override
    @Transactional
    public Map<String, Object> taoChoChuyenKhoan(int idHoaDon, BigDecimal soTien) {
        HoaDon h = requirePending(idHoaDon);
        if (soTien == null || soTien.signum() <= 0) {
            throw new IllegalArgumentException("Số tiền chuyển khoản phải lớn hơn 0.");
        }
        if (!dongBank(idHoaDon, ThanhToanHoaDon.THANH_CONG).isEmpty()) {
            throw new IllegalStateException("Hóa đơn đã nhận chuyển khoản — chốt hóa đơn, không tạo mã QR mới.");
        }
        // Thu ngân đổi tiền mặt rồi hiện QR lại: thay dòng chờ cũ, không chồng.
        thanhToanHoaDonRepository.deleteAll(dongBank(idHoaDon, ThanhToanHoaDon.CHO_THANH_TOAN));
        ghiThanhToan(h, new ThanhToanDong("BANK", soTien, null), ThanhToanHoaDon.CHO_THANH_TOAN,
                staffName(h.getIdNhanVien()), "Chờ khách quét QR tại quầy");
        ThanhToanHoaDon t = dongBank(idHoaDon, ThanhToanHoaDon.CHO_THANH_TOAN).get(0);
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("idThanhToan", t.getId());
        m.put("soTien", t.getSoTien());
        m.put("qrGiaLap", qrGiaLap != null && qrGiaLap.bat() ? qrGiaLap.duongDan(t.getId()) : null);
        return m;
    }

    @Override
    @Transactional
    public void huyChoChuyenKhoan(int idHoaDon) {
        requirePending(idHoaDon);
        if (!dongBank(idHoaDon, ThanhToanHoaDon.THANH_CONG).isEmpty()) {
            throw new IllegalStateException("Khách đã chuyển khoản — không hủy được, hãy chốt hóa đơn.");
        }
        thanhToanHoaDonRepository.deleteAll(dongBank(idHoaDon, ThanhToanHoaDon.CHO_THANH_TOAN));
    }

    /** Dòng chuyển khoản (BANK) của hóa đơn ở một trạng thái. */
    private List<ThanhToanHoaDon> dongBank(int idHoaDon, int trangThai) {
        return thanhToanHoaDonRepository.findByHoaDon(idHoaDon).stream()
                .filter(t -> Integer.valueOf(trangThai).equals(t.getTrangThai()) && t.getIdPhuongThucThanhToan() != null
                        && "BANK".equals(t.getIdPhuongThucThanhToan().getMaPhuongThuc()))
                .toList();
    }

    /** Hóa đơn tại quầy chưa chốt (giỏ của thu ngân). */
    private static boolean laGioTaiQuay(HoaDon h) {
        return Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai()) && !Boolean.TRUE.equals(h.getLoaiHoaDon());
    }

    @Override
    @Transactional
    public HoaDonDto thanhToanThatBai(int idThanhToan, Integer idNhanVien) {
        ThanhToanHoaDon t = requireThanhToanCho(idThanhToan);
        t.setTrangThai(ThanhToanHoaDon.THAT_BAI);
        t.setGhiChu("Không nhận được chuyển khoản — thu tiền khi giao");
        thanhToanHoaDonRepository.save(t);
        return toDto(t.getIdHoaDon());
    }

    @Override
    @Transactional
    public HoaDonDto ghiTienCoc(int idHoaDon, BigDecimal soTien, String ghiChu) {
        HoaDon h = requireHoaDon(idHoaDon);
        BigDecimal thieu = nz(h.getTienConThieu());
        BigDecimal coc = nz(soTien).min(thieu);
        if (coc.signum() <= 0) return toDto(h);
        ghiThanhToan(h, new ThanhToanDong("BANK", coc, null), ThanhToanHoaDon.THANH_CONG, h.getTenNguoiNhan(), ghiChu);
        h.setTongTienDaThanhToan(nz(h.getTongTienDaThanhToan()).add(coc));
        h.setTienConThieu(thieu.subtract(coc));
        hoaDonRepository.save(h);
        return toDto(h);
    }

    private ThanhToanHoaDon requireThanhToanCho(int idThanhToan) {
        ThanhToanHoaDon t = thanhToanHoaDonRepository.findById(idThanhToan)
                .orElseThrow(() -> new IllegalArgumentException("Dòng thanh toán không tồn tại."));
        if (!Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai())) {
            throw new IllegalStateException("Dòng thanh toán này đã được xử lý.");
        }
        return t;
    }

    @Override
    @Transactional(readOnly = true)
    public PhieuGiamGiaDto kiemTraPhieu(String ma, BigDecimal tongTien) {
        return kiemTraPhieu(ma, tongTien, null);
    }

    /** #186: phiếu cá nhân chỉ hợp lệ với khách được tặng (idKhachHang = khách đăng nhập / khách đã chọn ở quầy). */
    @Override
    @Transactional(readOnly = true)
    public PhieuGiamGiaDto kiemTraPhieu(String ma, BigDecimal tongTien, Integer idKhachHang) {
        PhieuGiamGia p = phieuApDungDuoc(ma, tongTien == null ? BigDecimal.ZERO : tongTien);
        if (phieuCaNhan != null) phieuCaNhan.kiemTra(p, idKhachHang);
        return voucherToDto(p);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PhieuGiamGiaDto> phieuChoKhach() {
        return phieuChoKhach(null);
    }

    /** #186: phiếu công khai + phiếu cá nhân CHƯA DÙNG của khách này (người khác không thấy phiếu cá nhân). */
    @Override
    @Transactional(readOnly = true)
    public List<PhieuGiamGiaDto> phieuChoKhach(Integer idKhachHang) {
        Instant now = Instant.now();
        java.util.Set<Integer> cuaKhach = phieuCaNhan != null ? phieuCaNhan.phieuChuaDung(idKhachHang) : java.util.Set.of();
        return phieuGiamGiaRepository.findActive().stream()
                .filter(p -> !com.vn.test.bshoes.service.PhieuCaNhanService.laCaNhan(p) || cuaKhach.contains(p.getId()))
                .map(p -> {
                    PhieuGiamGiaDto dto = voucherToDto(p);
                    String loi = VoucherRules.validate(p.getTrangThai(), p.getTrangThaiXoa(),
                            p.getThoiGianBatDau(), p.getThoiGianKetThuc(), p.getSoLuong(), now);
                    dto.setConHieuLuc(loi == null);
                    dto.setLyDo(loi);
                    return dto;
                })
                // còn hiệu lực trước, rồi theo ngày kết thúc gần nhất
                .sorted(java.util.Comparator.comparing((PhieuGiamGiaDto d) -> !d.getConHieuLuc())
                        .thenComparing(PhieuGiamGiaDto::getKetThuc, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
                .toList();
    }

    /** Phiếu theo mã, còn hiệu lực và đơn đạt tối thiểu; không thì ném lỗi có lý do cho khách. */
    private PhieuGiamGia phieuApDungDuoc(String ma, BigDecimal tongTien) {
        String m = ma == null ? "" : ma.trim().toUpperCase();
        if (m.isEmpty()) throw new IllegalArgumentException("Nhập mã giảm giá.");
        PhieuGiamGia pgg = phieuGiamGiaRepository.findByMaPhieuGiam(m)
                .orElseThrow(() -> new IllegalArgumentException("Mã giảm giá không tồn tại."));
        String loi = VoucherRules.validate(pgg.getTrangThai(), pgg.getTrangThaiXoa(),
                pgg.getThoiGianBatDau(), pgg.getThoiGianKetThuc(), pgg.getSoLuong(), Instant.now());
        if (loi != null) throw new IllegalStateException(loi);
        if (pgg.getDonToiThieu() != null && tongTien.compareTo(pgg.getDonToiThieu()) < 0) {
            throw new IllegalStateException("Đơn tối thiểu " + pgg.getDonToiThieu().toBigInteger() + "đ mới dùng được mã này.");
        }
        return pgg;
    }

    @Override
    @Transactional
    public HoaDonDto traHang(int idHoaDon, Integer idNhanVien) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(HOAN_THANH).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ hóa đơn 'Hoàn thành' mới có thể trả hàng.");
        }
        hoanKho(idHoaDon);
        hoanTien(h);
        traSuatKhuyenMai(activeLines(idHoaDon));
        if (nhatKyThaoTacService != null) {
            nhatKyThaoTacService.ghiLog(null, "HOAN_TIEN", "HOA_DON", h.getMaHoaDon(), "Hoàn thành", "Đã hoàn tiền", "Trả hàng, hoàn tiền hóa đơn " + h.getMaHoaDon());
        }
        // Chuyển Đã hủy để rút khỏi doanh thu (doanh thu chỉ cộng Hoàn thành).
        return chuyenTrangThai(h, DA_HUY, idNhanVien, "Trả hàng, hoàn tiền - " + h.getMaHoaDon());
    }

    @Override
    @Transactional
    public int tuHuyChuyenKhoanQuaHan(Instant moc) {
        int n = 0;
        for (HoaDon h : hoaDonRepository.findChuyenKhoanQuaHan(moc)) {
            hoanKho(h.getId());
            traSuatKhuyenMai(activeLines(h.getId()));
            traLuotPhieu(h);                                     // #179
            for (ThanhToanHoaDon t : thanhToanHoaDonRepository.findByHoaDon(h.getId())) {
                if (Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai())) {
                    t.setTrangThai(ThanhToanHoaDon.THAT_BAI);
                    t.setGhiChu("Quá hạn chuyển khoản, hệ thống tự hủy đơn");
                    thanhToanHoaDonRepository.save(t);
                }
            }
            int cu = h.getTrangThai();
            h.setTrangThai(DA_HUY);
            h.setNgayCapNhat(Instant.now());
            h.setNguoiCapNhat(HE_THONG);
            h = hoaDonRepository.save(h);       // traLuotPhieu đã tách h khỏi phiên → dùng bản merge
            ghiLichSu(h, cu, null, TU_HUY_QUA_HAN + h.getMaHoaDon(), HE_THONG);
            log.info("Tự hủy đơn {} vì quá hạn chuyển khoản (tạo trước {})", h.getMaHoaDon(), moc);
            if (nhatKyThaoTacService != null) {
                nhatKyThaoTacService.ghiLog("Hệ thống", "HUY_DON", "HOA_DON", h.getMaHoaDon(), "Chờ thanh toán", "Đã hủy", "Tự hủy đơn quá hạn chuyển khoản: " + h.getMaHoaDon());
            }
            n++;
        }
        return n;
    }

    /**
     * #174: hủy đơn COD quá hạn xác nhận — như nhân viên hủy (hoàn kho, trả suất khuyến mãi) và trả lượt voucher;
     * lịch sử / nhật ký ghi "Hệ thống"; ghiLichSu gửi thông báo cho khách và hoàn điểm đã dùng.
     */
    @Override
    @Transactional
    public int tuHuyCodQuaHanXacNhan(Instant moc) {
        int n = 0;
        for (HoaDon h : hoaDonRepository.findCodQuaHanXacNhan(moc)) {
            hoanKho(h.getId());
            traSuatKhuyenMai(activeLines(h.getId()));
            traLuotPhieu(h);
            h = hoaDonRepository.save(h);
            int cu = h.getTrangThai();
            h.setTrangThai(DA_HUY);
            h.setNgayCapNhat(Instant.now());
            h.setNguoiCapNhat(HE_THONG);
            hoaDonRepository.save(h);
            ghiLichSu(h, cu, null, TU_HUY_COD_QUA_HAN + h.getMaHoaDon(), HE_THONG);
            log.info("Tự hủy đơn COD {} vì quá {} giờ chưa xác nhận", h.getMaHoaDon(), hanXacNhanCodGio);
            if (nhatKyThaoTacService != null) {
                nhatKyThaoTacService.ghiLog("Hệ thống", "HUY_DON", "HOA_DON", h.getMaHoaDon(), "Chờ xác nhận", "Đã hủy",
                        "Tự hủy đơn COD quá hạn xác nhận " + hanXacNhanCodGio + " giờ: " + h.getMaHoaDon());
            }
            n++;
        }
        return n;
    }

    @Override
    @Transactional
    public HoaDonDto doiSangCod(int idHoaDon, String soDienThoai) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (soDienThoai == null || h.getSoDienThoai() == null || !h.getSoDienThoai().equals(soDienThoai.trim())) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
        }
        if (!Boolean.TRUE.equals(h.getLoaiHoaDon()) || !Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ đổi hình thức thanh toán khi đơn còn Chờ xác nhận.");
        }
        // #190: đơn cọc — khoản VNPay đang chờ chính là tiền cọc, không bỏ được
        if (nz(h.getTienCoc()).signum() > 0) {
            throw new IllegalStateException("Đơn trên " + (cocCodRules != null ? cocCodRules.nguong().toBigInteger() : "") + "đ thanh toán khi nhận hàng "
                    + "phải cọc trước " + h.getTienCoc().toBigInteger() + "đ — vui lòng thanh toán tiền cọc.");
        }
        // UC-MH-04 + #198: cùng điều kiện COD như lúc đặt (đơn này đang là đơn trả trước nên không tự đếm vào)
        if (boomHangService != null) {
            boomHangService.kiemTraCodDatOnline(h.getIdKhachHang() != null ? h.getIdKhachHang().getId() : null, h.getSoDienThoai(), h.getDiaChi());
        }
        boolean coDong = false;
        for (ThanhToanHoaDon t : thanhToanHoaDonRepository.findByHoaDon(idHoaDon)) {
            if (Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai())
                    && t.getIdPhuongThucThanhToan() != null && "VNPAY".equals(t.getIdPhuongThucThanhToan().getMaPhuongThuc())) {
                t.setTrangThai(ThanhToanHoaDon.THAT_BAI);
                t.setGhiChu("Khách đổi sang thanh toán khi nhận hàng (COD)");
                thanhToanHoaDonRepository.save(t);
                coDong = true;
            }
        }
        if (!coDong) throw new IllegalStateException("Đơn không có khoản VNPay nào đang chờ.");
        h.setNgayCapNhat(Instant.now());
        hoaDonRepository.save(h);
        return toDto(h);
    }

    /**
     * UC-AD-42: hạn khách phải chuyển khoản = lúc tạo dòng chuyển khoản đang chờ + N giờ. Chỉ có
     * khi đơn online còn Chờ xác nhận và chưa thu được đồng nào; còn lại trả null.
     */
    private Instant hanThanhToan(HoaDon h, List<ThanhToanHoaDon> dong) {
        if (!Boolean.TRUE.equals(h.getLoaiHoaDon()) || !Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai())) return null;
        if (dong.stream().anyMatch(t -> Integer.valueOf(ThanhToanHoaDon.THANH_CONG).equals(t.getTrangThai()))) return null;
        return dong.stream()
                .filter(t -> Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai())
                        && t.getIdPhuongThucThanhToan() != null && THANH_TOAN_TRUOC.contains(t.getIdPhuongThucThanhToan().getMaPhuongThuc())
                        && t.getNgayTao() != null)
                .map(t -> t.getNgayTao().plus(java.time.Duration.ofMinutes(hanChuyenKhoanPhut)))
                .min(Instant::compareTo).orElse(null);
    }

    @Override
    @Transactional
    public HoaDonDto huy(int idHoaDon, Integer idNhanVien) {
        return huy(idHoaDon, idNhanVien, null);
    }

    /** ghiChuLichSu null = "Huỷ hóa đơn: <mã>" như cũ; khách tự hủy thì ghi kèm lý do (UC-AD-41). */
    private HoaDonDto huy(int idHoaDon, Integer idNhanVien, String ghiChuLichSu) {
        HoaDon h = requireHoaDon(idHoaDon);
        Integer tt = h.getTrangThai();
        if (tt == null || !(tt == CHO_XAC_NHAN || tt == DA_XAC_NHAN || tt == DANG_XU_LY || tt == CHO_KHACH_CHON || tt == DOI_HANG_VE)) {
            throw new IllegalStateException("Chỉ hủy được hóa đơn 'Chờ xác nhận', 'Đã xác nhận', 'Đang xử lý', 'Chờ khách chọn' hoặc 'Đợi hàng về'.");
        }
        // UC-AD-87: hóa đơn chờ ở quầy chưa có khoản thanh toán nào chỉ là giỏ tạm của thu ngân —
        // hủy tại quầy thì hoàn kho rồi xóa hẳn, không thành hóa đơn "Đã hủy" trong lịch sử.
        if (tt == CHO_XAC_NHAN && !Boolean.TRUE.equals(h.getLoaiHoaDon()) && ghiChuLichSu == null
                && thanhToanHoaDonRepository.findByHoaDon(idHoaDon).isEmpty()) {
            HoaDonDto truoc = toDto(h);
            hoanKho(idHoaDon);
            hoaDonChiTietRepository.deleteAll(hoaDonChiTietRepository.findByHoaDon(idHoaDon));
            lichSuHoaDonRepository.deleteAll(lichSuHoaDonRepository.findByHoaDon(idHoaDon));
            hoaDonRepository.delete(h);
            truoc.setTrangThai(label(DA_HUY));
            return truoc;
        }
        hoanKho(idHoaDon);
        hoanTien(h);
        boolean gioTam = tt == CHO_XAC_NHAN && !Boolean.TRUE.equals(h.getLoaiHoaDon());
        if (!gioTam) traSuatKhuyenMai(activeLines(idHoaDon));   // giỏ tạm ở quầy chưa giữ suất
        traLuotPhieu(h);                                         // #179: nhân viên / khách hủy → trả lượt voucher
        // Hóa đơn chờ ở quầy chỉ là giỏ tạm: bỏ luôn dòng hàng. Đơn đã đặt thì giữ dòng
        // để còn biết khách đã đặt gì.
        if (tt == CHO_XAC_NHAN && !Boolean.TRUE.equals(h.getLoaiHoaDon())) {
            activeLines(idHoaDon).forEach(hoaDonChiTietRepository::delete);
        }
        if (nhatKyThaoTacService != null) {
            nhatKyThaoTacService.ghiLog(null, "HUY_DON", "HOA_DON", h.getMaHoaDon(), label(tt),
                    "Đã hủy", ghiChuLichSu != null ? ghiChuLichSu : "Hủy hóa đơn: " + h.getMaHoaDon());
        }
        return chuyenTrangThai(h, DA_HUY, idNhanVien,
                ghiChuLichSu != null ? ghiChuLichSu : "Huỷ hóa đơn: " + h.getMaHoaDon());
    }

    @Override
    @Transactional
    public HoaDonDto khachHuyDon(int idHoaDon, Integer idKhachHang, String soDienThoai, String lyDo, String chiTiet) {
        HoaDon h = hoaDonRepository.findById(idHoaDon).orElse(null);
        // Cùng thông báo cho "không có đơn" và "đơn của người khác": không để lộ đơn nào tồn tại.
        boolean laChu = h != null && Boolean.TRUE.equals(h.getLoaiHoaDon()) && (idKhachHang != null
                ? h.getIdKhachHang() != null && idKhachHang.equals(h.getIdKhachHang().getId())
                : soDienThoai != null && h.getSoDienThoai() != null && h.getSoDienThoai().equals(soDienThoai.trim()));
        if (!laChu) throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
        Integer ttKhach = h.getTrangThai();
        if (ttKhach == null || !(ttKhach == CHO_XAC_NHAN || ttKhach == CHO_KHACH_CHON || ttKhach == DOI_HANG_VE)) {
            throw new IllegalStateException("Đơn đã được cửa hàng xác nhận, không tự hủy được — vui lòng liên hệ cửa hàng.");
        }
        String ld = HuyDonRules.chuanHoa(lyDo, chiTiet);
        return huy(idHoaDon, null, "Khách hủy đơn " + h.getMaHoaDon() + " — lý do: " + ld);
    }

    @Override
    @Transactional
    public HoaDonDto khachDoiHang(int idHoaDon, Integer idKhachHang, String soDienThoai) {
        HoaDon h = hoaDonRepository.findById(idHoaDon).orElse(null);
        boolean laChu = h != null && Boolean.TRUE.equals(h.getLoaiHoaDon()) && (idKhachHang != null
                ? h.getIdKhachHang() != null && idKhachHang.equals(h.getIdKhachHang().getId())
                : soDienThoai != null && h.getSoDienThoai() != null && h.getSoDienThoai().equals(soDienThoai.trim()));
        if (!laChu) throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
        if (!Integer.valueOf(CHO_KHACH_CHON).equals(h.getTrangThai())) {
            throw new IllegalStateException("Đơn không ở trạng thái chờ bạn chọn.");
        }
        int cu = h.getTrangThai();
        h.setTrangThai(DOI_HANG_VE);
        h.setNgayCapNhat(Instant.now());
        h.setNguoiCapNhat(KHACH_HANG);
        h = hoaDonRepository.save(h);
        ghiLichSu(h, cu, null, "Khách chọn đợi hàng về - " + h.getMaHoaDon(), KHACH_HANG);
        return toDto(h);
    }

    @Override
    @Transactional
    public int tuHuyChoKhachChonQuaHan(Instant bayGio) {
        int n = 0;
        Instant moc = bayGio.minus(java.time.Duration.ofHours(hanChonThieuHangGio));
        for (HoaDon h : hoaDonRepository.findChoKhachChonQuaHan(moc)) {
            hoanKho(h.getId());                                   // đơn chưa trừ kho → bỏ qua
            hoanTien(h);                                          // #212: đơn đã nhận tiền → hoàn
            traSuatKhuyenMai(activeLines(h.getId()));
            traLuotPhieu(h);
            h = hoaDonRepository.save(h);
            int cu = h.getTrangThai();
            h.setTrangThai(DA_HUY);
            h.setNgayCapNhat(Instant.now());
            h.setNguoiCapNhat(HE_THONG);
            hoaDonRepository.save(h);
            ghiLichSu(h, cu, null, TU_HUY_THIEU_HANG + h.getMaHoaDon(), HE_THONG);
            log.info("Tự hủy đơn {} vì khách không chọn trong {} giờ (thiếu hàng)", h.getMaHoaDon(), hanChonThieuHangGio);
            if (nhatKyThaoTacService != null) {
                nhatKyThaoTacService.ghiLog("Hệ thống", "HUY_DON", "HOA_DON", h.getMaHoaDon(), label(cu), "Đã hủy",
                        "Tự hủy đơn thiếu hàng, khách không chọn trong " + hanChonThieuHangGio + " giờ: " + h.getMaHoaDon());
            }
            n++;
        }
        return n;
    }

    @Override
    @Transactional
    public int donDoiHangDaVe() {
        // Chia tồn hiện có cho các đơn đợi, đơn đợi lâu trước: đơn nào đủ hết các dòng thì quay về Chờ xác nhận.
        Map<Integer, Integer> con = new HashMap<>();
        int n = 0;
        for (HoaDon h : hoaDonRepository.findDoiHangVe()) {
            List<HoaDonChiTiet> lines = activeLines(h.getId());
            Map<Integer, Integer> can = new HashMap<>();
            for (HoaDonChiTiet l : lines) can.merge(l.getIdSanPhamChiTiet().getId(), l.getSoLuong(), Integer::sum);
            boolean du = !can.isEmpty();
            for (Map.Entry<Integer, Integer> e : can.entrySet()) {
                int ton = con.computeIfAbsent(e.getKey(), id -> sanPhamChiTietRepository.findById(id)
                        .map(v -> v.getSoLuongTon() == null ? 0 : v.getSoLuongTon()).orElse(0));
                if (ton < e.getValue()) { du = false; break; }
            }
            if (!du) continue;
            can.forEach((id, sl) -> con.merge(id, -sl, Integer::sum));
            int cu = h.getTrangThai();
            h.setTrangThai(CHO_XAC_NHAN);
            h.setNgayCapNhat(Instant.now());
            h.setNguoiCapNhat(HE_THONG);
            h = hoaDonRepository.save(h);
            ghiLichSu(h, cu, null, "Hàng đã về đủ, chờ cửa hàng xác nhận lại - " + h.getMaHoaDon(), HE_THONG);
            n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ helpers

    /** "Nike Air Force 1 White (Trắng, size 40)" — dùng trong thông báo cho khách. */
    private static String moTaBienThe(SanPhamChiTiet v) {
        String ten = v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : v.getSku();
        String mau = v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null;
        String size = v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null;
        String chiTiet = java.util.stream.Stream.of(mau, size != null ? "size " + size : null)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.joining(", "));
        return chiTiet.isEmpty() ? ten : ten + " (" + chiTiet + ")";
    }

    private HoaDon requireHoaDon(int idHoaDon) {
        return hoaDonRepository.findById(idHoaDon)
                .orElseThrow(() -> new IllegalArgumentException("Hoá đơn không tồn tại."));
    }

    /** Hóa đơn chờ ở quầy: trang_thai 0 + POS. Đơn online chờ xác nhận không sửa giỏ được. */
    private HoaDon requirePending(int idHoaDon) {
        HoaDon h = requireHoaDon(idHoaDon);
        if (!Integer.valueOf(CHO_XAC_NHAN).equals(h.getTrangThai()) || Boolean.TRUE.equals(h.getLoaiHoaDon())) {
            throw new IllegalStateException("Hoá đơn đã được xử lý (không còn ở trạng thái chờ).");
        }
        return h;
    }

    private HoaDon newHoaDon(boolean loai) {
        HoaDon h = new HoaDon();
        h.setTrangThai(CHO_XAC_NHAN);
        h.setLoaiHoaDon(loai);
        h.setTongTienBanDau(BigDecimal.ZERO);
        h.setTienGiamGia(BigDecimal.ZERO);
        h.setTongTienPhaiTra(BigDecimal.ZERO);
        h.setTongTienDaThanhToan(BigDecimal.ZERO);
        h.setTienConThieu(BigDecimal.ZERO);
        Instant now = Instant.now();
        h.setNgayTao(now);
        h.setNgayCapNhat(now);
        return h;
    }

    /**
     * ma_hoa_don là NOT NULL + UNIQUE. Lưu bằng mã tạm duy nhất (≤ 20 ký tự) rồi đổi sang mã
     * thật HD + ngày tháng năm - giờ phút (MaHoaDon); trùng phút thì thêm -2, -3…
     */
    private HoaDon saveWithMa(HoaDon h) {
        h.setMaHoaDon("T" + UUID.randomUUID().toString().replace("-", "").substring(0, 19));
        h = hoaDonRepository.save(h);
        String goc = MaHoaDon.goc(h.getNgayTao() != null ? h.getNgayTao() : Instant.now());
        int n = 1;
        while (hoaDonRepository.existsByMaHoaDon(MaHoaDon.thuTu(goc, n))) n++;
        h.setMaHoaDon(MaHoaDon.thuTu(goc, n));
        return hoaDonRepository.save(h);
    }

    /** Dòng hàng mới, chụp snapshot sku / tên / đơn giá của biến thể tại thời điểm bán. */
    private HoaDonChiTiet newLine(HoaDon h, SanPhamChiTiet spct, int qty) {
        HoaDonChiTiet line = new HoaDonChiTiet();
        line.setIdHoaDon(h);
        line.setIdSanPhamChiTiet(spct);
        line.setSku(spct.getSku());
        line.setTenSanPham(spct.getIdSanPham() != null ? spct.getIdSanPham().getTenSanPham() : spct.getSku());
        BigDecimal giaThuong = spct.getDonGia() != null ? spct.getDonGia() : BigDecimal.ZERO;
        // Chương trình giảm giá đang chạy và còn suất thì bán giá sau giảm (UC-AD-25).
        GiaBanService.GiaApDung g = giaBanService.giaChoBan(spct.getId(), qty);
        if (g != null && g.giaSauGiam().compareTo(giaThuong) < 0) {
            line.setDonGia(g.giaSauGiam());
            line.setTienGiam(giaThuong.subtract(g.giaSauGiam()).multiply(BigDecimal.valueOf(qty)));
        } else {
            line.setDonGia(giaThuong);
            line.setTienGiam(BigDecimal.ZERO);
        }
        line.setSoLuong(qty);
        line.setThanhTien(lineThanhTien(line.getDonGia(), qty));
        line.setNgayTao(Instant.now());
        return line;
    }

    /**
     * Dòng thanh toán của request. Không gửi thanhToans (client cũ) thì coi như trả đủ
     * bằng một phương thức theo nhãn phuongThucThanhToan (mặc định Tiền mặt).
     */
    private List<ThanhToanDong> dongThanhToan(ThanhToanRequest req, BigDecimal phaiTra) {
        List<ThanhToanDong> in = req.getThanhToans();
        if (in == null || in.isEmpty()) {
            if (phaiTra.signum() == 0) return List.of();
            String nhan = req.getPhuongThucThanhToan() != null ? req.getPhuongThucThanhToan() : "Tiền mặt";
            return List.of(new ThanhToanDong(MA_THEO_NHAN.getOrDefault(nhan, "CASH"), phaiTra, null));
        }
        List<ThanhToanDong> out = new ArrayList<>();
        for (ThanhToanDong d : in) {
            if (d.getSoTien() == null || d.getSoTien().signum() < 0) {
                throw new IllegalArgumentException("Số tiền thanh toán không hợp lệ.");
            }
            if (d.getSoTien().signum() == 0) continue;   // dòng 0đ (vd. kết hợp nhưng trả hết tiền mặt) bỏ qua
            if (d.getMaPhuongThuc() == null || d.getMaPhuongThuc().isBlank()) {
                throw new IllegalArgumentException("Thiếu phương thức thanh toán.");
            }
            out.add(d);
        }
        return out;
    }

    private void ghiThanhToan(HoaDon h, ThanhToanDong d, int trangThai, String nguoiTao, String ghiChu) {
        PhuongThucThanhToan pt = phuongThucThanhToanRepository.findByMaPhuongThuc(d.getMaPhuongThuc().trim().toUpperCase())
                .filter(p -> Boolean.TRUE.equals(p.getTrangThai()) && !Boolean.TRUE.equals(p.getTrangThaiXoa()))
                .orElseThrow(() -> new IllegalArgumentException("Phương thức thanh toán không hợp lệ: " + d.getMaPhuongThuc()));
        ThanhToanHoaDon t = new ThanhToanHoaDon();
        t.setIdHoaDon(h);
        t.setIdPhuongThucThanhToan(pt);
        t.setSoTien(d.getSoTien());
        t.setMaGiaoDich(d.getMaGiaoDich());
        t.setTrangThai(trangThai);
        t.setGhiChu(ghiChu);
        t.setNguoiTao(nguoiTao);
        Instant now = Instant.now();
        t.setThoiGianThanhToan(now);
        t.setNgayTao(now);
        thanhToanHoaDonRepository.save(t);
    }

    /** Trả hàng / hủy đơn đã thu tiền: các dòng đã thu chuyển Hoàn tiền (3). */
    private void hoanTien(HoaDon h) {
        for (ThanhToanHoaDon t : thanhToanHoaDonRepository.findByHoaDon(h.getId())) {
            if (Integer.valueOf(ThanhToanHoaDon.THANH_CONG).equals(t.getTrangThai())) {
                t.setTrangThai(ThanhToanHoaDon.HOAN_TIEN);
                thanhToanHoaDonRepository.save(t);
            }
        }
    }

    /** Phí ship một chiều cửa hàng trả hãng — đơn được miễn phí ship (đủ ngưỡng / mã freeship) vẫn lấy phí gốc theo vùng nhận. */
    private BigDecimal phiShipGoc(HoaDon h) {
        BigDecimal phiGoc = nz(h.getPhiShip()).add(nz(h.getTienGiamPhiShip()));
        if (phiShipService != null && h.getDiaChi() != null) {
            BigDecimal theoVung = phiShipService.baoGia(h.getDiaChi(), nz(h.getTongTienBanDau())).phiShipGoc();
            if (theoVung != null) phiGoc = phiGoc.max(theoVung);
        }
        return phiGoc;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    /** Đổi số lượng dòng: thành tiền theo đơn giá đã chụp, tiền giảm giữ nguyên mức / đơn vị. */
    private void datSoLuong(HoaDonChiTiet line, int soLuong) {
        int cu = line.getSoLuong() == null || line.getSoLuong() == 0 ? 1 : line.getSoLuong();
        BigDecimal giamMoiDonVi = nz(line.getTienGiam()).divide(BigDecimal.valueOf(cu), 2, java.math.RoundingMode.HALF_UP);
        line.setSoLuong(soLuong);
        line.setTienGiam(giamMoiDonVi.multiply(BigDecimal.valueOf(soLuong)));
        line.setThanhTien(lineThanhTien(line.getDonGia(), soLuong));
    }

    private void giuSuatKhuyenMai(List<HoaDonChiTiet> lines) {
        for (HoaDonChiTiet l : lines) {
            if (nz(l.getTienGiam()).signum() > 0 && l.getIdSanPhamChiTiet() != null) {
                giaBanService.giuSuat(l.getIdSanPhamChiTiet().getId(), l.getDonGia(), l.getSoLuong());
            }
        }
    }

    private void traSuatKhuyenMai(List<HoaDonChiTiet> lines) {
        for (HoaDonChiTiet l : lines) {
            if (nz(l.getTienGiam()).signum() > 0 && l.getIdSanPhamChiTiet() != null) {
                giaBanService.traSuat(l.getIdSanPhamChiTiet().getId(), l.getDonGia(), l.getSoLuong());
            }
        }
    }

    /**
     * #179: đơn bị hủy / hoàn trả lại lượt cho phiếu giảm giá và phiếu freeship đã dùng (phiếu không giới hạn lượt —
     * so_luong NULL — bỏ qua trong câu UPDATE). Dùng chung cho mọi kiểu hủy. Lưu ý: traLuot clearAutomatically nên h bị
     * tách khỏi phiên — sau đó lưu h phải qua save() (merge).
     */
    private void traLuotPhieu(HoaDon h) {
        if (phieuCaNhan != null && h.getId() != null) phieuCaNhan.traLai(h.getId());   // #186: khách được dùng lại phiếu cá nhân
        if (h.getIdPhieuGiamGia() != null) phieuGiamGiaRepository.traLuot(h.getIdPhieuGiamGia().getId());
        if (h.getIdPhieuFreeship() != null) phieuGiamGiaRepository.traLuot(h.getIdPhieuFreeship().getId());
    }

    private void hoanKho(int idHoaDon) {
        // #196: đơn COD chưa trừ kho (chưa xác nhận / thiếu hàng / đợi hàng) — không có gì để cộng trả
        if (hoaDonRepository.findById(idHoaDon).map(h -> Boolean.TRUE.equals(h.getChuaTruKho())).orElse(false)) return;
        for (HoaDonChiTiet line : activeLines(idHoaDon)) {
            int qty = line.getSoLuong() == null ? 0 : line.getSoLuong();
            sanPhamChiTietRepository.incrementStock(line.getIdSanPhamChiTiet().getId(), qty);
        }
    }

    private HoaDonDto chuyenTrangThai(HoaDon h, int moi, Integer idNhanVien, String ghiChu) {
        // Hủy / trả hàng trả suất khuyến mãi và lượt voucher bằng UPDATE clearAutomatically: h đã bị tách
        // khỏi phiên, đọc khách / nhân viên qua proxy sẽ LazyInitializationException. save() (merge) trả
        // về bản đang được quản lý.
        h = hoaDonRepository.save(h);
        int cu = h.getTrangThai();
        h.setTrangThai(moi);
        h.setNgayCapNhat(Instant.now());
        NhanVien nv = idNhanVien != null ? nhanVienRepository.findById(idNhanVien).orElse(null) : null;
        h.setNguoiCapNhat(staffName(nv != null ? nv : h.getIdNhanVien()));
        hoaDonRepository.save(h);
        writeHistory(h, cu, nv, ghiChu);
        return toDto(h);
    }

    private List<HoaDonChiTiet> activeLines(int idHoaDon) {
        return hoaDonChiTietRepository.findByHoaDon(idHoaDon);
    }

    private BigDecimal lineThanhTien(BigDecimal donGia, int soLuong) {
        if (donGia == null) return BigDecimal.ZERO;
        return donGia.multiply(BigDecimal.valueOf(soLuong));
    }

    private BigDecimal sumLines(List<HoaDonChiTiet> lines) {
        return lines.stream()
                .map(l -> l.getThanhTien() != null ? l.getThanhTien() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Recompute pre-voucher and payable totals from the current lines (voucher applied at payment). */
    private void recomputeTotals(HoaDon h) {
        BigDecimal banDau = sumLines(activeLines(h.getId()));
        BigDecimal giam = h.getTienGiamGia() != null ? h.getTienGiamGia() : BigDecimal.ZERO;
        h.setTongTienBanDau(banDau);
        h.setTongTienPhaiTra(banDau.subtract(giam).subtract(giamDiem(h)).max(BigDecimal.ZERO).add(phiShip(h)));
        h.setNgayCapNhat(Instant.now());
        hoaDonRepository.save(h);
    }

    /** UC-AD-39: phí ship + ngày giao dự kiến cho đơn giao; đơn tại quầy không có. */
    private void datPhiShip(HoaDon h, boolean giao) {
        if (!giao || phiShipService == null) {
            h.setPhiShip(BigDecimal.ZERO);
            h.setTienGiamPhiShip(BigDecimal.ZERO);
            h.setNgayGiaoDuKien(null);
            return;
        }
        com.vn.test.bshoes.service.PhiShipService.BaoGia bg = phiShipService.baoGia(h.getDiaChi(), h.getTongTienBanDau());
        // UC-AD-54: phi_ship lưu phí khách trả sau mã freeship; tính lại mỗi lần phí gốc đổi.
        PhieuGiamGia fs = h.getIdPhieuFreeship();
        BigDecimal giamShip = fs == null ? BigDecimal.ZERO
                : VoucherRules.tinhGiamShip(fs.getGiaTriGiam(), fs.getDonToiThieu(), h.getTongTienBanDau(), bg.phiShip());
        h.setTienGiamPhiShip(giamShip);
        h.setPhiShip(bg.phiShip().subtract(giamShip).max(BigDecimal.ZERO));
        h.setNgayGiaoDuKien(bg.ngayGiaoDuKien());
    }

    /**
     * UC-AD-91: phí ship theo hãng vận chuyển thu ngân chọn — server báo giá lại theo tỉnh / phường,
     * số đôi và giá trị đơn, không nhận số tiền ship từ trình duyệt. Hãng không giao được → lỗi.
     */
    private void datPhiShipHang(HoaDon h, ThanhToanRequest req, List<HoaDonChiTiet> lines) {
        int soDoi = lines.stream().mapToInt(l -> l.getSoLuong() == null ? 0 : l.getSoLuong()).sum();
        com.vn.test.bshoes.service.VanChuyenService.BaoGia bg = vanChuyenService.chon(req.getHangVanChuyen(),
                req.getMaTinh(), req.getMaPhuong(), h.getTongTienBanDau(), soDoi);
        h.setPhiShip(bg.phi());
        h.setTienGiamPhiShip(BigDecimal.ZERO);
        h.setNgayGiaoDuKien(bg.ngayGiaoDuKien());
        h.setDonViVanChuyen(bg.ma());
    }

    private static BigDecimal phiShip(HoaDon h) {
        return h.getPhiShip() == null ? BigDecimal.ZERO : h.getPhiShip();
    }

    private String staffName(NhanVien nv) {
        return nv != null ? nv.getTenNhanVien() : "admin";
    }

    /**
     * Ghi một dòng trang_thai_cu → trang_thai_moi. lich_su_hoa_don.id_nhan_vien là NOT NULL:
     * thao tác không có nhân viên (khách tự đặt / tự xác nhận nhận hàng) thì không ghi được
     * lịch sử, chỉ log lại.
     */
    private void writeHistory(HoaDon h, Integer trangThaiCu, NhanVien nguoiThaoTac, String ghiChu) {
        NhanVien nv = nguoiThaoTac != null ? nguoiThaoTac : h.getIdNhanVien();
        ghiLichSu(h, trangThaiCu, nv, ghiChu, KHACH_HANG);
    }

    /**
     * Ghi một dòng trang_thai_cu → trang_thai_moi. Không có nhân viên (khách tự thao tác, tác vụ
     * tự động) thì id_nhan_vien để trống và nguoi_tao = {@code tenKhongPhaiNhanVien}.
     */
    private void ghiLichSu(HoaDon h, Integer trangThaiCu, NhanVien nv, String ghiChu, String tenKhongPhaiNhanVien) {
        LichSuHoaDon ls = new LichSuHoaDon();
        ls.setIdHoaDon(h);
        ls.setIdNhanVien(nv);
        ls.setTrangThaiCu(trangThaiCu);
        ls.setTrangThaiMoi(h.getTrangThai());
        ls.setGhiChu(ghiChu);
        Instant now = Instant.now();
        ls.setThoiGianThayDoi(now);
        ls.setNgayTao(now);
        ls.setNguoiTao(nv != null ? nv.getTenNhanVien() : tenKhongPhaiNhanVien);
        lichSuHoaDonRepository.save(ls);
        // Mọi lần đổi trạng thái đều đi qua đây: mỗi dòng lịch sử = đúng một thông báo (UC-AD-45).
        thongBao(tb -> tb.doiTrangThai(h, trangThaiCu, ghiChu));
        if (diemThuongService != null) diemThuongService.doiTrangThai(h, trangThaiCu);
    }
}
