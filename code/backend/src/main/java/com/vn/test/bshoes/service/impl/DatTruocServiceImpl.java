package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.DatTruocDto;
import com.vn.test.bshoes.dto.DatTruocRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.entity.DatTruoc;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.entity.TrangThaiBienThe;
import com.vn.test.bshoes.entity.TrangThaiDatTruoc;
import com.vn.test.bshoes.repository.DatTruocRepository;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import com.vn.test.bshoes.service.DatCocRules;
import com.vn.test.bshoes.service.DatTruocService;
import com.vn.test.bshoes.service.HoaDonService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class DatTruocServiceImpl implements DatTruocService {

    private final DatTruocRepository repo;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final KhachHangRepository khachHangRepository;
    private final HoaDonRepository hoaDonRepository;
    private final HoaDonService hoaDonService;

    public DatTruocServiceImpl(DatTruocRepository repo,
                               SanPhamChiTietRepository sanPhamChiTietRepository,
                               KhachHangRepository khachHangRepository,
                               HoaDonRepository hoaDonRepository,
                               HoaDonService hoaDonService) {
        this.repo = repo;
        this.sanPhamChiTietRepository = sanPhamChiTietRepository;
        this.khachHangRepository = khachHangRepository;
        this.hoaDonRepository = hoaDonRepository;
        this.hoaDonService = hoaDonService;
    }

    private String ds(Instant i) { return i != null ? i.toString() : null; }

    private DatTruocDto toDto(DatTruoc d) {
        DatTruocDto x = new DatTruocDto();
        x.setId(d.getId());
        x.setMa(d.getMa());
        SanPhamChiTiet v = d.getIdSanPhamChiTiet();
        if (v != null) {
            x.setIdSanPhamChiTiet(v.getId());
            x.setTenSanPham(v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : null);
            String mau = v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : "";
            String size = v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : "";
            x.setMauSize((mau + " / " + size).trim());
            x.setImageUrl(v.getImageUrl());
            x.setGia(v.getDonGia());
            x.setTon(v.getSoLuongTon());
        }
        if (d.getIdKhachHang() != null) x.setIdKhachHang(d.getIdKhachHang().getId());
        x.setTenKhachHang(d.getTenKhachHang());
        x.setSoDienThoai(d.getSoDienThoai());
        x.setEmail(d.getEmail());
        x.setSoLuong(d.getSoLuong());
        x.setNgayDangKy(ds(d.getNgayDangKy()));
        x.setNgayDuKien(ds(d.getNgayDuKien()));
        x.setTrangThai(d.getTrangThai());
        x.setTenTrangThai(TrangThaiDatTruoc.ten(d.getTrangThai()));
        x.setGhiChu(d.getGhiChu());
        x.setDiaChi(d.getDiaChi());
        BigDecimal tong = DatCocRules.tongTien(v != null ? v.getDonGia() : null, d.getSoLuong() == null ? 1 : d.getSoLuong());
        x.setTongTien(tong);
        x.setTienCocToiThieu(DatCocRules.toiThieu(tong));
        x.setTienCoc(d.getTienCoc());
        x.setTrangThaiCoc(d.getTrangThaiCoc());
        x.setTenTrangThaiCoc(DatCocRules.ten(d.getTrangThaiCoc()));
        return x;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DatTruocDto> findAll() {
        return repo.findAllMoiNhat().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DatTruocDto findById(int id) {
        return repo.findById(id).map(this::toDto).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public long demChoHang(int idSanPhamChiTiet) {
        return repo.countChoHang(idSanPhamChiTiet);
    }

    @Override
    @Transactional
    public DatTruocDto dangKy(DatTruocRequest req) {
        if (req.getIdSanPhamChiTiet() == null) throw new IllegalArgumentException("Thiếu sản phẩm cần đặt trước.");
        if (!StringUtils.hasText(req.getTenKhachHang())) throw new IllegalArgumentException("Nhập tên khách hàng.");
        if (!StringUtils.hasText(req.getSoDienThoai())) throw new IllegalArgumentException("Nhập số điện thoại.");

        SanPhamChiTiet v = sanPhamChiTietRepository.findById(req.getIdSanPhamChiTiet())
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại."));
        kiemTraDuocDatTruoc(v);
        int soLuong = req.getSoLuong() == null || req.getSoLuong() < 1 ? 1 : req.getSoLuong();
        // Cọc tối thiểu 15% (UC-AD-31), kiểm tra trước khi tạo hồ sơ khách. Không nhập = mức tối thiểu.
        BigDecimal tong = DatCocRules.tongTien(v.getDonGia(), soLuong);
        BigDecimal toiThieu = DatCocRules.toiThieu(tong);
        BigDecimal coc = req.getTienCoc() == null ? toiThieu : req.getTienCoc();
        if (coc.compareTo(toiThieu) < 0) {
            throw new IllegalArgumentException("Tiền cọc tối thiểu là " + toiThieu.toBigInteger() + "đ (15% giá trị).");
        }
        if (coc.compareTo(tong) > 0) {
            throw new IllegalArgumentException("Tiền cọc không được lớn hơn giá trị phiếu (" + tong.toBigInteger() + "đ).");
        }

        String sdt = req.getSoDienThoai().trim();
        DatTruoc d = new DatTruoc();
        d.setIdSanPhamChiTiet(v);
        d.setIdKhachHang(timHoacTaoKhach(req.getIdKhachHang(), req.getTenKhachHang().trim(), sdt, req.getEmail()));
        // Snapshot: giữ đúng thông tin khách nhập lúc đăng ký, kể cả khi hồ sơ khách đổi sau này.
        d.setTenKhachHang(req.getTenKhachHang().trim());
        d.setSoDienThoai(sdt);
        d.setEmail(StringUtils.hasText(req.getEmail()) ? req.getEmail().trim() : null);
        d.setSoLuong(soLuong);
        d.setTienCoc(coc);
        d.setTrangThaiCoc(DatCocRules.CHUA_NHAN);
        d.setDiaChi(StringUtils.hasText(req.getDiaChi()) ? req.getDiaChi().trim() : null);
        Instant now = Instant.now();
        d.setNgayDangKy(now);
        // Khách không chọn ngày thì lấy ngày dự kiến có hàng của biến thể, chưa có thì +30 ngày.
        Instant macDinh = v.getNgayDuKienCoHang() != null
                ? v.getNgayDuKienCoHang().toInstant(ZoneOffset.UTC)
                : now.plusSeconds(60L * 60 * 24 * 30);
        d.setNgayDuKien(parseDate(req.getNgayDuKien(), macDinh));
        d.setTrangThai(TrangThaiDatTruoc.DANG_CHO);
        d.setGhiChu(req.getGhiChu());
        return toDto(repo.save(d));
    }

    /**
     * UC-SP-06: chỉ cho đặt trước khi biến thể ở trạng thái Đặt trước (3) hoặc hết tồn.
     * Ngừng bán (0) thì không nhận đặt trước.
     */
    static void kiemTraDuocDatTruoc(SanPhamChiTiet v) {
        Integer tt = v.getTrangThai();
        if (tt != null && tt == TrangThaiBienThe.NGUNG_BAN) {
            throw new IllegalStateException("Sản phẩm đã ngừng bán, không nhận đặt trước.");
        }
        int ton = v.getSoLuongTon() == null ? 0 : v.getSoLuongTon();
        boolean datTruoc = tt != null && tt == TrangThaiBienThe.DAT_TRUOC;
        if (!datTruoc && ton > 0) {
            throw new IllegalStateException("Sản phẩm vẫn còn hàng — khách có thể mua trực tiếp, không cần đặt trước.");
        }
    }

    /**
     * dat_truoc.id_khach_hang là bắt buộc trong CSDL mới. Ưu tiên id khách đã đăng nhập;
     * nếu không có thì tìm theo số điện thoại, chưa có thì tạo khách mới tối thiểu.
     */
    private KhachHang timHoacTaoKhach(Integer idKhachHang, String ten, String sdt, String email) {
        if (idKhachHang != null) {
            return khachHangRepository.findById(idKhachHang)
                    .orElseThrow(() -> new IllegalArgumentException("Khách hàng không tồn tại."));
        }
        KhachHang k = khachHangRepository.findFirstBySoDienThoaiOrderByIdAsc(sdt);
        if (k != null) return k;

        k = new KhachHang();
        k.setTenKhachHang(ten);
        k.setSoDienThoai(sdt);
        if (StringUtils.hasText(email) && !khachHangRepository.existsByEmail(email.trim())) {
            k.setEmail(email.trim());
        }
        Instant now = Instant.now();
        // ngay_tao_ma / ngay_cap_nhat / trang_thai / trang_thai_xoa NOT NULL: Hibernate ghi
        // NULL tường minh nên DEFAULT của cột không được áp — phải tự đặt.
        k.setNgayTaoMa(now);
        k.setNgayCapNhat(now);
        k.setTrangThai(true);
        k.setTrangThaiXoa(false);
        // ma_khach_hang NOT NULL + UNIQUE: mã tạm duy nhất rồi đổi thành KH<id>.
        k.setMaKhachHang(("T" + UUID.randomUUID().toString().replace("-", "")).substring(0, 20));
        k = khachHangRepository.save(k);
        k.setMaKhachHang("KH" + k.getId());
        return khachHangRepository.save(k);
    }

    private Instant parseDate(String s, Instant fallback) {
        if (!StringUtils.hasText(s)) return fallback;
        try {
            return LocalDate.parse(s.substring(0, 10)).atStartOfDay().toInstant(ZoneOffset.UTC);
        } catch (Exception e) {
            return fallback;
        }
    }

    @Override
    @Transactional
    public DatTruocDto capNhatTrangThai(int id, Integer trangThai) {
        if (!TrangThaiDatTruoc.hopLe(trangThai)) {
            throw new IllegalArgumentException("Trạng thái không hợp lệ (0 Đang chờ, 1 Đã thông báo, 2 Đã chuyển đơn, 3 Hủy).");
        }
        if (trangThai == TrangThaiDatTruoc.DA_CHUYEN_DON) {
            throw new IllegalArgumentException("Dùng chức năng Chuyển đơn để tạo hóa đơn cho phiếu.");
        }
        DatTruoc d = require(id);
        if (d.getTrangThai() != null && d.getTrangThai() == TrangThaiDatTruoc.DA_CHUYEN_DON) {
            throw new IllegalStateException("Phiếu đã tạo đơn hàng, không đổi trạng thái được.");
        }
        if (trangThai == TrangThaiDatTruoc.HUY) danhDauHoanCoc(d);
        d.setTrangThai(trangThai);
        return toDto(repo.save(d));
    }

    @Override
    @Transactional
    public DatTruocDto xacNhanCoc(int id) {
        DatTruoc d = require(id);
        Integer tt = d.getTrangThai();
        if (tt != null && (tt == TrangThaiDatTruoc.HUY || tt == TrangThaiDatTruoc.DA_CHUYEN_DON)) {
            throw new IllegalStateException("Phiếu đã đóng, không xác nhận cọc được.");
        }
        if (d.getTrangThaiCoc() != null && d.getTrangThaiCoc() == DatCocRules.DA_NHAN) {
            throw new IllegalStateException("Phiếu này đã xác nhận nhận cọc rồi.");
        }
        d.setTrangThaiCoc(DatCocRules.DA_NHAN);
        return toDto(repo.save(d));
    }

    /** Hủy phiếu đã nhận cọc thì đánh dấu Đã hoàn cọc — nhân viên hoàn tiền cho khách. */
    private static void danhDauHoanCoc(DatTruoc d) {
        if (d.getTrangThaiCoc() != null && d.getTrangThaiCoc() == DatCocRules.DA_NHAN) {
            d.setTrangThaiCoc(DatCocRules.DA_HOAN);
        }
    }

    @Override
    @Transactional
    public DatTruocDto chuyenDon(int id, Integer idNhanVien) {
        DatTruoc d = require(id);
        Integer tt = d.getTrangThai();
        if (tt != null && tt == TrangThaiDatTruoc.DA_CHUYEN_DON) {
            throw new IllegalStateException("Phiếu này đã tạo đơn hàng rồi.");
        }
        if (tt != null && tt == TrangThaiDatTruoc.HUY) {
            throw new IllegalStateException("Phiếu đã hủy, không tạo đơn được.");
        }
        BigDecimal coc = d.getTienCoc() == null ? BigDecimal.ZERO : d.getTienCoc();
        if (coc.signum() > 0 && (d.getTrangThaiCoc() == null || d.getTrangThaiCoc() != DatCocRules.DA_NHAN)) {
            throw new IllegalStateException("Chưa nhận tiền cọc — bấm \"Xác nhận đã nhận cọc\" trước khi tạo đơn.");
        }
        SanPhamChiTiet v = d.getIdSanPhamChiTiet();
        if (v == null) throw new IllegalStateException("Phiếu không gắn sản phẩm.");
        int can = d.getSoLuong() == null ? 1 : d.getSoLuong();
        int ton = v.getSoLuongTon() == null ? 0 : v.getSoLuongTon();
        if (ton < can) {
            throw new IllegalStateException("Chưa đủ hàng để tạo đơn (cần " + can + ", còn " + ton + ").");
        }

        // Đơn online (UC-AD-31): hiện ở màn Đơn hàng như đơn khách tự đặt, trừ kho ngay.
        // Tiền cọc ghi thành dòng thanh toán, phần còn thiếu thu khi giao / khi khách nhận.
        AddItemRequest item = new AddItemRequest();
        item.setIdSanPhamChiTiet(v.getId());
        item.setSoLuong(can);
        CheckoutRequest req = new CheckoutRequest();
        req.setIdKhachHang(d.getIdKhachHang() != null ? d.getIdKhachHang().getId() : null);
        req.setTenNguoiNhan(d.getTenKhachHang());
        req.setSoDienThoai(d.getSoDienThoai());
        req.setDiaChi(StringUtils.hasText(d.getDiaChi()) ? d.getDiaChi() : "Nhận tại cửa hàng");
        // CSDL mới bỏ dat_truoc.id_hoa_don: dấu vết liên kết nằm ở ghi chú hóa đơn.
        req.setGhiChu("Từ phiếu đặt trước " + d.getMa());
        req.setHinhThucThanhToan("COD");
        req.setItems(List.of(item));
        HoaDonDto inv = hoaDonService.datHangOnline(req);
        if (coc.signum() > 0) {
            inv = hoaDonService.ghiTienCoc(inv.getId(), coc, "Tiền cọc phiếu đặt trước " + d.getMa());
        }
        d.setTrangThai(TrangThaiDatTruoc.DA_CHUYEN_DON);
        DatTruocDto kq = toDto(repo.save(d));
        kq.setIdHoaDon(inv.getId());
        kq.setMaHoaDon(inv.getMa());
        return kq;
    }

    /** CSDL mới không còn trang_thai_xoa: "xóa" phiếu = chuyển sang Hủy, giữ lại lịch sử. */
    @Override
    @Transactional
    public void softDelete(int id) {
        DatTruoc d = require(id);
        if (d.getTrangThai() != null && d.getTrangThai() == TrangThaiDatTruoc.DA_CHUYEN_DON) {
            throw new IllegalStateException("Phiếu đã tạo đơn hàng, không hủy được.");
        }
        danhDauHoanCoc(d);
        d.setTrangThai(TrangThaiDatTruoc.HUY);
        repo.save(d);
    }

    private DatTruoc require(int id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Phiếu đặt trước không tồn tại."));
    }
}
