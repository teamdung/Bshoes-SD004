package com.vn.test.bshoes.service.impl;

import java.util.stream.Collectors;
import java.util.Set;
import java.util.Objects;
import java.util.Map;
import com.vn.test.bshoes.repository.SanPhamAnhRepository;
import com.vn.test.bshoes.entity.SanPhamAnh;
import com.vn.test.bshoes.dto.BienTheDto;
import com.vn.test.bshoes.dto.PosSanPhamDto;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.entity.TrangThaiBienThe;
import com.vn.test.bshoes.repository.KichCoRepository;
import com.vn.test.bshoes.repository.MauSacRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import com.vn.test.bshoes.repository.SanPhamRepository;
import com.vn.test.bshoes.service.SanPhamChiTietService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SanPhamChiTietServiceImpl implements SanPhamChiTietService {

    private final SanPhamAnhRepository sanPhamAnhRepository;
    private final NguCanhTonKho nguCanh;
    private final SanPhamChiTietRepository repo;
    private final SanPhamRepository sanPhamRepository;
    private final MauSacRepository mauSacRepository;
    private final KichCoRepository kichCoRepository;

    private com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setNhatKyThaoTacService(com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService) {
        this.nhatKyThaoTacService = nhatKyThaoTacService;
    }

    public SanPhamChiTietServiceImpl(SanPhamChiTietRepository repo, SanPhamRepository sanPhamRepository,
                                     MauSacRepository mauSacRepository, KichCoRepository kichCoRepository,
                                     SanPhamAnhRepository sanPhamAnhRepository,
                                     NguCanhTonKho nguCanh) {
        this.repo = repo;
        this.nguCanh = nguCanh;
        this.sanPhamAnhRepository = sanPhamAnhRepository;
        this.sanPhamRepository = sanPhamRepository;
        this.mauSacRepository = mauSacRepository;
        this.kichCoRepository = kichCoRepository;
    }

    static BienTheDto toDto(SanPhamChiTiet v) {
        BienTheDto dto = new BienTheDto();
        dto.setId(v.getId());
        dto.setMa(v.getSku());
        dto.setMau(v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null);
        dto.setSize(v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null);
        dto.setTon(v.getSoLuongTon());
        dto.setTonToiThieu(v.getTonToiThieu());
        dto.setGia(v.getDonGia());
        dto.setGiaNhap(v.getGiaNhap());
        dto.setImageUrl(v.getImageUrl());
        dto.setTrangThai(v.getTrangThai());
        dto.setNgayDuKienRaMat(toDate(v.getNgayDuKienRaMat()));
        dto.setNgayDuKienCoHang(toDate(v.getNgayDuKienCoHang()));
        return dto;
    }

    private static LocalDate toDate(LocalDateTime t) {
        return t == null ? null : t.toLocalDate();
    }

    /**
     * #275: validate hàng Đặt trước. Khi biến thể CHUYỂN SANG Đặt trước hoặc đổi ngày dự kiến ra mắt: bắt buộc có ngày ra mắt
     * và ngày đó phải SAU hôm nay (giờ VN) — tới ngày ra mắt sản phẩm tự rời khối "Đặt trước – sắp ra mắt" của cửa hàng (#274).
     * Biến thể Đặt trước cũ đã quá ngày vẫn sửa giá / tồn được (không đổi trạng thái / ngày thì không kiểm).
     * Luôn kiểm: ngày dự kiến có hàng không trước ngày dự kiến ra mắt.
     */
    static void kiemTraDatTruoc(SanPhamChiTiet v, Integer trangThaiCu, LocalDateTime raMatCu, LocalDate homNay) {
        LocalDateTime raMat = v.getNgayDuKienRaMat(), coHang = v.getNgayDuKienCoHang();
        if (raMat != null && coHang != null && coHang.toLocalDate().isBefore(raMat.toLocalDate())) {
            throw new IllegalArgumentException("Ngày dự kiến có hàng không được trước ngày dự kiến ra mắt.");
        }
        Integer tt = v.getTrangThai();
        if (tt == null || tt != TrangThaiBienThe.DAT_TRUOC) return;
        boolean doi = trangThaiCu == null || trangThaiCu != TrangThaiBienThe.DAT_TRUOC
                || !Objects.equals(raMatCu == null ? null : raMatCu.toLocalDate(), raMat == null ? null : raMat.toLocalDate());
        if (!doi) return;
        if (raMat == null) throw new IllegalArgumentException("Hàng Đặt trước phải có ngày dự kiến ra mắt.");
        if (!raMat.toLocalDate().isAfter(homNay)) {
            throw new IllegalArgumentException("Ngày dự kiến ra mắt của hàng Đặt trước phải sau hôm nay ("
                    + homNay.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + ") — tới ngày ra mắt sản phẩm tự rời khối Đặt trước của cửa hàng.");
        }
    }

    private static LocalDate homNayVN() {
        return LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    private static LocalDateTime toDateTime(LocalDate d) {
        return d == null ? null : d.atStartOfDay();
    }

    private static Integer trangThaiHopLe(Integer t) {
        if (t != null && !TrangThaiBienThe.hopLe(t)) {
            throw new IllegalArgumentException("Trạng thái biến thể không hợp lệ: " + t
                    + " (0 Ngừng bán, 1 Đang bán, 2 Hết hàng, 3 Đặt trước)");
        }
        return t;
    }

    /** CSDL mới có UQ_san_pham_size_mau: một sản phẩm không có hai biến thể cùng màu + cỡ. */
    private void kiemTraTrung(SanPhamChiTiet v) {
        if (v.getIdSanPham() == null || v.getIdKichCo() == null || v.getIdMauSac() == null) return;
        int boQua = v.getId() == null ? -1 : v.getId();
        if (repo.countTrungBienThe(v.getIdSanPham().getId(), v.getIdKichCo().getId(),
                v.getIdMauSac().getId(), boQua) > 0) {
            throw new IllegalArgumentException("Sản phẩm đã có biến thể màu "
                    + v.getIdMauSac().getTenMauSac() + " cỡ " + v.getIdKichCo().getTenKichCo());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<BienTheDto> findActive() {
        return repo.findActive().stream().map(SanPhamChiTietServiceImpl::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BienTheDto> findByProduct(int idSanPham) {
        return repo.findActiveByProduct(idSanPham).stream().map(SanPhamChiTietServiceImpl::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BienTheDto> findAvailable() {
        return repo.findAvailable().stream().map(SanPhamChiTietServiceImpl::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BienTheDto findById(int id) {
        return repo.findById(id).map(SanPhamChiTietServiceImpl::toDto).orElse(null);
    }

    @Override
    @Transactional
    public BienTheDto create(int idSanPham, BienTheDto dto) {
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setIdSanPham(sanPhamRepository.getReferenceById(idSanPham));
        v.setSoLuongTon(dto.getTon());
        v.setDonGia(dto.getGia());
        v.setGiaNhap(dto.getGiaNhap());
        v.setTonToiThieu(tonToiThieuHopLe(dto.getTonToiThieu(), 5));
        if (StringUtils.hasText(dto.getMau())) v.setIdMauSac(mauSacRepository.findByTenMauSac(dto.getMau()));
        if (StringUtils.hasText(dto.getSize())) v.setIdKichCo(kichCoRepository.findByTenKichCo(dto.getSize()));
        if (StringUtils.hasText(dto.getImageUrl())) v.setImageUrl(dto.getImageUrl());
        v.setNgayDuKienRaMat(toDateTime(dto.getNgayDuKienRaMat()));
        v.setNgayDuKienCoHang(toDateTime(dto.getNgayDuKienCoHang()));
        // null = để @PrePersist tự chọn Đang bán / Hết hàng theo tồn.
        v.setTrangThai(trangThaiHopLe(dto.getTrangThai()));
        v.setTrangThaiXoa(false);
        kiemTraDatTruoc(v, null, null, homNayVN());   // #275
        kiemTraTrung(v);
        // Lưu lần đầu để lấy id, rồi mới sinh SKU — SKU luôn do server đặt, không nhận
        // từ client (xem sinhMa). Cột sku NOT NULL + UNIQUE nên lần lưu đầu cần một SKU
        // tạm duy nhất.
        v.setSku("TMP-" + UUID.randomUUID());
        v = repo.save(v);
        v.setSku(sinhMa(v));
        return toDto(repo.save(v));
    }

    /** Số biến thể tối đa trong một lần thêm hàng loạt (vd 10 màu × 10 size). */
    public static final int HANG_LOAT_TOI_DA = 100;

    /**
     * UC-AD-93: thêm nhiều biến thể một lúc (ma trận màu × size). Cùng ràng buộc như {@link #create};
     * một dòng lỗi (trùng màu + size, giá ≤ 0, …) thì cả lô rollback — báo rõ dòng nào lỗi.
     */
    @Override
    @Transactional
    public List<BienTheDto> createMany(int idSanPham, List<BienTheDto> ds) {
        if (ds == null || ds.isEmpty()) throw new IllegalArgumentException("Chưa chọn biến thể nào để thêm.");
        if (ds.size() > HANG_LOAT_TOI_DA) {
            throw new IllegalArgumentException("Mỗi lần thêm tối đa " + HANG_LOAT_TOI_DA + " biến thể.");
        }
        java.util.Set<String> da = new java.util.HashSet<>();
        for (BienTheDto d : ds) {
            if (!da.add((d.getMau() + "|" + d.getSize()).toLowerCase())) {
                throw new IllegalArgumentException("Danh sách có 2 dòng trùng màu " + d.getMau() + " cỡ " + d.getSize() + ".");
            }
        }
        List<BienTheDto> kq = new java.util.ArrayList<>();
        for (BienTheDto d : ds) {
            try {
                kq.add(create(idSanPham, d));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Biến thể " + d.getMau() + " / " + d.getSize() + ": " + e.getMessage(), e);
            }
        }
        return kq;
    }

    /**
     * Mã biến thể: {@code SPCT<id 3 chữ số>-<mã màu>-<mã kích cỡ>}, ví dụ SPCT079-BK-M.
     *
     * Phần id đảm bảo DUY NHẤT, phần màu/kích cỡ để người dùng đọc được ngay trên nhãn.
     * Trước đây mã là {@code "SPCT" + mã sản phẩm cha}, nên MỌI biến thể của cùng một
     * sản phẩm mang đúng một mã: quét QR theo mã (findBySku) trả về một
     * biến thể bất kỳ trong số đó.
     *
     * Là hàm thuần theo (id, màu, kích cỡ): id không đổi nên mã chỉ đổi khi màu hoặc
     * kích cỡ đổi — đúng lúc mã cũ đã sai. Nhãn/QR đã in của biến thể đó cần in lại.
     */
    private String sinhMa(SanPhamChiTiet v) {
        String mau = v.getIdMauSac() != null && StringUtils.hasText(v.getIdMauSac().getMaMauSac())
                ? v.getIdMauSac().getMaMauSac() : "NA";
        String size = v.getIdKichCo() != null && StringUtils.hasText(v.getIdKichCo().getMaKichCo())
                ? v.getIdKichCo().getMaKichCo() : "NA";
        return String.format("SPCT%03d-%s-%s", v.getId(), mau, size);
    }

    @Override
    @Transactional
    public BienTheDto update(int id, BienTheDto dto) {
        return update(id, dto, null);
    }

    /** Tồn tối thiểu phải ≥ 0; null thì giữ mặc định / giá trị cũ. */
    static int tonToiThieuHopLe(Integer moi, int macDinh) {
        if (moi == null) return macDinh;
        if (moi < 0) throw new IllegalArgumentException("Tồn tối thiểu không được âm");
        return moi;
    }

    @Override
    @Transactional
    public BienTheDto update(int id, BienTheDto dto, String nguoi) {
        SanPhamChiTiet v = repo.findById(id).orElseThrow();
        // Sửa tồn trực tiếp: báo cho trigger đây là "Điều chỉnh", không phải bán / hoàn
        // (UC-AD-58). Đặt TRƯỚC khi sửa entity, xem NguCanhTonKho.
        boolean doiTon = dto.getTon() != null && !dto.getTon().equals(v.getSoLuongTon());
        if (doiTon) nguCanh.dat("DIEU_CHINH", v.getSku(), nguoi);
        try {
            BienTheDto kq = capNhat(v, dto);
            if (doiTon) nguCanh.xoa();
            return kq;
        } catch (RuntimeException e) {
            if (doiTon) nguCanh.huy();
            throw e;
        }
    }

    private BienTheDto capNhat(SanPhamChiTiet v, BienTheDto dto) {
        Integer trangThaiCu = v.getTrangThai();          // #275: so với trước khi sửa
        LocalDateTime raMatCu = v.getNgayDuKienRaMat();
        if (dto.getTon() != null) {
            if (dto.getTon() < 0) throw new IllegalArgumentException("Tồn kho không được âm");
            v.setSoLuongTon(dto.getTon());
        }
        v.setTonToiThieu(tonToiThieuHopLe(dto.getTonToiThieu(), v.getTonToiThieu() == null ? 5 : v.getTonToiThieu()));
        if (dto.getGia() != null) {
            if (v.getDonGia() == null || v.getDonGia().compareTo(dto.getGia()) != 0) {
                if (nhatKyThaoTacService != null) {
                    String cu = v.getDonGia() != null ? v.getDonGia().toPlainString() + " đ" : "(chưa có)";
                    String moi = dto.getGia().toPlainString() + " đ";
                    nhatKyThaoTacService.ghiLog(null, "SUA_GIA", "SAN_PHAM_CHI_TIET", v.getSku(), cu, moi, "Sửa giá biến thể " + (v.getSku() != null ? v.getSku() : "ID " + v.getId()));
                }
            }
            v.setDonGia(dto.getGia());
        }
        if (dto.getTrangThai() != null) v.setTrangThai(trangThaiHopLe(dto.getTrangThai()));
        // Giá nhập không bắt buộc: form gửi null khi bỏ trống = xóa giá nhập.
        v.setGiaNhap(dto.getGiaNhap());
        if (StringUtils.hasText(dto.getMau())) v.setIdMauSac(mauSacRepository.findByTenMauSac(dto.getMau()));
        if (StringUtils.hasText(dto.getSize())) v.setIdKichCo(kichCoRepository.findByTenKichCo(dto.getSize()));
        if (StringUtils.hasText(dto.getImageUrl())) v.setImageUrl(dto.getImageUrl());
        // Ngày dự kiến gửi null nghĩa là xóa ngày (form có thể bỏ trống).
        v.setNgayDuKienRaMat(toDateTime(dto.getNgayDuKienRaMat()));
        v.setNgayDuKienCoHang(toDateTime(dto.getNgayDuKienCoHang()));
        kiemTraDatTruoc(v, trangThaiCu, raMatCu, homNayVN());   // #275
        kiemTraTrung(v);
        // Mã do server sở hữu, dto.getMa() bị bỏ qua có chủ ý: sinh lại sau khi màu /
        // kích cỡ đã cập nhật để mã không bao giờ mô tả sai biến thể.
        v.setSku(sinhMa(v));
        return toDto(repo.save(v));
    }

    @Override
    @Transactional
    public BienTheDto nhapKho(int id, int soLuong) {
        SanPhamChiTiet v = repo.findById(id).orElseThrow();
        int cur = v.getSoLuongTon() == null ? 0 : v.getSoLuongTon();
        v.setSoLuongTon(cur + Math.max(0, soLuong));
        // Hàng về: Hết hàng / Đặt trước chuyển sang Đang bán. Ngừng bán là quyết định
        // của người quản lý nên giữ nguyên.
        Integer t = v.getTrangThai();
        if (v.getSoLuongTon() > 0 && (t == null || t == TrangThaiBienThe.HET_HANG || t == TrangThaiBienThe.DAT_TRUOC)) {
            v.setTrangThai(TrangThaiBienThe.DANG_BAN);
        }
        return toDto(repo.save(v));
    }

    @Override
    @Transactional
    public void softDelete(int id) {
        if (repo.softDeleteById(id) == 0) {
            throw new IllegalArgumentException("Không tìm thấy biến thể để ẩn");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<BienTheDto> findRecycle() {
        return repo.findRecycle().stream().map(v -> {
            BienTheDto dto = toDto(v);
            dto.setTenSanPham(v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : null);
            return dto;
        }).toList();
    }

    @Override
    @Transactional
    public void restore(int id) {
        if (repo.restoreById(id) == 0) {
            throw new IllegalArgumentException("Không tìm thấy biến thể để khôi phục");
        }
    }

    private PosSanPhamDto toPos(SanPhamChiTiet v) {
        PosSanPhamDto dto = new PosSanPhamDto();
        dto.setId(v.getId());
        dto.setMa(v.getSku());
        dto.setIdSanPham(v.getIdSanPham() != null ? v.getIdSanPham().getId() : null);
        dto.setMaSanPham(v.getIdSanPham() != null ? v.getIdSanPham().getMaSanPham() : null);
        dto.setTen(v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : null);
        dto.setMau(v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null);
        dto.setSize(v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null);
        dto.setTon(v.getSoLuongTon());
        dto.setGia(v.getDonGia());
        dto.setImageUrl(v.getImageUrl());
        dto.setTrangThai(v.getTrangThai());
        dto.setNgayDuKienRaMat(toDate(v.getNgayDuKienRaMat()));
        dto.setNgayDuKienCoHang(toDate(v.getNgayDuKienCoHang()));
        if (v.getIdSanPham() != null && v.getIdSanPham().getIdThuongHieu() != null) {
            dto.setThuongHieu(v.getIdSanPham().getIdThuongHieu().getTenThuongHieu());
        }
        if (v.getIdSanPham() != null && v.getIdSanPham().getIdLoaiSanPham() != null) {
            dto.setIdLoaiSanPham(v.getIdSanPham().getIdLoaiSanPham().getId());
            dto.setLoaiSP(v.getIdSanPham().getIdLoaiSanPham().getTenLoaiSanPham());
        }
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PosSanPhamDto> storeProducts() {
        List<SanPhamChiTiet> ds = repo.findForStore();
        List<PosSanPhamDto> kq = ds.stream().map(this::toPos).toList();
        // Biến thể chưa có ảnh riêng: lấy ảnh đúng màu trong thư viện sản phẩm, không có thì
        // ảnh đầu tiên (UC-AD-47). Nạp ảnh của mọi sản phẩm một lần, không truy vấn từng dòng.
        Set<Integer> canAnh = kq.stream().filter(d -> !StringUtils.hasText(d.getImageUrl()))
                .map(PosSanPhamDto::getIdSanPham).filter(Objects::nonNull).collect(Collectors.toSet());
        if (!canAnh.isEmpty()) {
            Map<Integer, List<SanPhamAnh>> theoSp = sanPhamAnhRepository.findByProducts(canAnh).stream()
                    .collect(Collectors.groupingBy(a -> a.getIdSanPham().getId()));
            for (PosSanPhamDto d : kq) {
                if (StringUtils.hasText(d.getImageUrl())) continue;
                List<SanPhamAnh> anh = theoSp.getOrDefault(d.getIdSanPham(), List.of());
                d.setImageUrl(anh.stream()
                        .filter(a -> a.getIdMauSac() != null && Objects.equals(a.getIdMauSac().getTenMauSac(), d.getMau()))
                        .findFirst().or(() -> anh.stream().findFirst())
                        .map(SanPhamAnh::getDuongDan).orElse(null));
            }
        }
        return kq;
    }

    @Override
    @Transactional(readOnly = true)
    public PosSanPhamDto findPosByMa(String ma) {
        SanPhamChiTiet v = repo.findBySku(ma);
        return v == null ? null : toPos(v);
    }
}
