package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.KhoDto;
import com.vn.test.bshoes.entity.*;
import com.vn.test.bshoes.repository.*;
import com.vn.test.bshoes.service.KhoService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/** UC-AD-58: phiếu nhập kho, cảnh báo sắp hết theo tồn tối thiểu, lịch sử biến động tồn. */
@Service
public class KhoServiceImpl implements KhoService {

    static final int TOI_DA_DONG = 100;
    static final int TOI_DA_SO_LUONG = 100_000;
    static final int DO_DAI_GHI_CHU = 255;

    static final Map<String, String> NHAN_LOAI = Map.of(
            "KHOI_TAO", "Tồn ban đầu",
            "NHAP", "Nhập kho",
            "DIEU_CHINH", "Điều chỉnh tồn",
            "XUAT", "Xuất (bán / giữ hàng)",
            "HOAN", "Hoàn kho (hủy / trả hàng)");

    private final PhieuNhapKhoRepository phieuRepo;
    private final PhieuNhapKhoChiTietRepository dongRepo;
    private final SanPhamChiTietRepository spctRepo;
    private final BienDongTonKhoRepository bienDongRepo;
    private final NhanVienRepository nhanVienRepo;
    private final NguCanhTonKho nguCanh;

    private com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setNhatKyThaoTacService(com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService) {
        this.nhatKyThaoTacService = nhatKyThaoTacService;
    }

    public KhoServiceImpl(PhieuNhapKhoRepository phieuRepo, PhieuNhapKhoChiTietRepository dongRepo,
                          SanPhamChiTietRepository spctRepo, BienDongTonKhoRepository bienDongRepo,
                          NhanVienRepository nhanVienRepo, NguCanhTonKho nguCanh) {
        this.phieuRepo = phieuRepo;
        this.dongRepo = dongRepo;
        this.spctRepo = spctRepo;
        this.bienDongRepo = bienDongRepo;
        this.nhanVienRepo = nhanVienRepo;
        this.nguCanh = nguCanh;
    }

    /** Mã phiếu theo id: PN00001. */
    static String maPhieu(int id) {
        return String.format("PN%05d", id);
    }

    /**
     * Kiểm tra và gộp các dòng: cùng biến thể thì cộng số lượng (giá nhập lấy dòng sau có
     * giá). Ít nhất 1, tối đa 100 dòng; số lượng 1..100000; giá nhập ≥ 0 hoặc bỏ trống.
     */
    static List<KhoDto.DongNhap> gopDong(KhoDto.PhieuNhapRequest req) {
        List<KhoDto.DongNhap> vao = req == null || req.getDong() == null ? List.of() : req.getDong();
        if (vao.isEmpty()) throw new IllegalArgumentException("Phiếu nhập phải có ít nhất một dòng");
        if (vao.size() > TOI_DA_DONG) throw new IllegalArgumentException("Tối đa " + TOI_DA_DONG + " dòng mỗi phiếu");
        Map<Integer, KhoDto.DongNhap> gop = new LinkedHashMap<>();
        for (KhoDto.DongNhap d : vao) {
            if (d == null || d.getIdSanPhamChiTiet() == null) throw new IllegalArgumentException("Dòng thiếu biến thể");
            int sl = d.getSoLuong() == null ? 0 : d.getSoLuong();
            if (sl <= 0) throw new IllegalArgumentException("Số lượng nhập phải lớn hơn 0");
            if (d.getGiaNhap() != null && d.getGiaNhap().signum() < 0) throw new IllegalArgumentException("Giá nhập không được âm");
            KhoDto.DongNhap cu = gop.get(d.getIdSanPhamChiTiet());
            if (cu == null) {
                gop.put(d.getIdSanPhamChiTiet(), new KhoDto.DongNhap(d.getIdSanPhamChiTiet(), sl, d.getGiaNhap()));
            } else {
                cu.setSoLuong(cu.getSoLuong() + sl);
                if (d.getGiaNhap() != null) cu.setGiaNhap(d.getGiaNhap());
            }
        }
        for (KhoDto.DongNhap d : gop.values()) {
            if (d.getSoLuong() > TOI_DA_SO_LUONG) throw new IllegalArgumentException("Số lượng nhập tối đa " + TOI_DA_SO_LUONG + " mỗi biến thể");
        }
        return new ArrayList<>(gop.values());
    }

    @Override
    @Transactional
    public KhoDto.PhieuNhap taoPhieuNhap(KhoDto.PhieuNhapRequest req, Integer idNhanVien, String nguoi) {
        List<KhoDto.DongNhap> dong = gopDong(req);
        String ghiChu = req.getGhiChu() == null ? null : req.getGhiChu().trim();
        if (ghiChu != null && ghiChu.length() > DO_DAI_GHI_CHU) {
            throw new IllegalArgumentException("Ghi chú tối đa " + DO_DAI_GHI_CHU + " ký tự");
        }

        PhieuNhapKho p = new PhieuNhapKho();
        p.setMaPhieuNhap(("T" + UUID.randomUUID().toString().replace("-", "")).substring(0, 20));
        p.setNgayNhap(Instant.now());
        p.setGhiChu(StringUtils.hasText(ghiChu) ? ghiChu : null);
        p.setNguoiTao(nguoi);
        if (idNhanVien != null) nhanVienRepo.findById(idNhanVien).ifPresent(p::setIdNhanVien);
        p.setTongSoLuong(0);
        p.setTongTien(BigDecimal.ZERO);
        p = phieuRepo.save(p);
        p.setMaPhieuNhap(maPhieu(p.getId()));

        int tongSl = 0;
        BigDecimal tongTien = BigDecimal.ZERO;
        List<PhieuNhapKhoChiTiet> daLuu = new ArrayList<>();
        nguCanh.dat("NHAP", p.getMaPhieuNhap(), nguoi);
        try {
            for (KhoDto.DongNhap d : dong) {
                SanPhamChiTiet v = spctRepo.findById(d.getIdSanPhamChiTiet())
                        .orElseThrow(() -> new IllegalArgumentException("Biến thể không tồn tại: " + d.getIdSanPhamChiTiet()));
                if (Boolean.TRUE.equals(v.getTrangThaiXoa())) {
                    throw new IllegalArgumentException("Biến thể " + v.getSku() + " đã bị ẩn, khôi phục trước khi nhập");
                }
                // Cộng tồn bằng UPDATE có sẵn (nguyên tử) để không đè lên lượt bán đang diễn ra.
                spctRepo.incrementStock(v.getId(), d.getSoLuong());
                if (d.getGiaNhap() != null) spctRepo.datGiaNhap(v.getId(), d.getGiaNhap());
                spctRepo.moBanKhiCoHang(v.getId());

                PhieuNhapKhoChiTiet c = new PhieuNhapKhoChiTiet();
                c.setIdPhieuNhapKho(p);
                c.setIdSanPhamChiTiet(v);
                c.setSoLuong(d.getSoLuong());
                c.setGiaNhap(d.getGiaNhap());
                daLuu.add(dongRepo.save(c));

                tongSl += d.getSoLuong();
                if (d.getGiaNhap() != null) tongTien = tongTien.add(d.getGiaNhap().multiply(BigDecimal.valueOf(d.getSoLuong())));
            }
            p.setTongSoLuong(tongSl);
            p.setTongTien(tongTien);
            p = phieuRepo.save(p);
            if (nhatKyThaoTacService != null) {
                nhatKyThaoTacService.ghiLog(nguoi, "NHAP_KHO", "PHIEU_NHAP_KHO", p.getMaPhieuNhap(), null, tongSl + " sản phẩm (" + tongTien + " đ)", "Tạo phiếu nhập kho " + p.getMaPhieuNhap());
            }
            nguCanh.xoa();
        } catch (RuntimeException e) {
            nguCanh.huy();
            throw e;
        }
        return toDto(p, daLuu);
    }

    @Override
    @Transactional(readOnly = true)
    public List<KhoDto.PhieuNhap> danhSachPhieuNhap(int gioiHan) {
        List<PhieuNhapKho> ds = phieuRepo.findMoiNhat(PageRequest.of(0, Math.max(1, Math.min(gioiHan, 200))));
        if (ds.isEmpty()) return List.of();
        Map<Integer, List<PhieuNhapKhoChiTiet>> theoPhieu = phieuRepo.findDong(ds.stream().map(PhieuNhapKho::getId).toList())
                .stream().collect(Collectors.groupingBy(c -> c.getIdPhieuNhapKho().getId()));
        return ds.stream().map(p -> toDto(p, theoPhieu.getOrDefault(p.getId(), List.of()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<KhoDto.SapHet> sapHet() {
        return spctRepo.findSapHet().stream().map(v -> new KhoDto.SapHet(
                v.getId(),
                v.getIdSanPham() != null ? v.getIdSanPham().getId() : null,
                v.getSku(),
                v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : null,
                v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null,
                v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null,
                v.getSoLuongTon(), v.getTonToiThieu(), v.getGiaNhap(), v.getTrangThai())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public KhoDto.LichSuTon lichSuTon(int idSanPhamChiTiet) {
        SanPhamChiTiet v = spctRepo.findById(idSanPhamChiTiet)
                .orElseThrow(() -> new IllegalArgumentException("Biến thể không tồn tại: " + idSanPhamChiTiet));
        // Đọc tồn thẳng từ CSDL: entity có thể đã nằm trong persistence context từ trước một
        // câu UPDATE hàng loạt (cộng / trừ tồn) nên giá trị trong bộ nhớ bị cũ.
        return tongHop(v.getId(), v.getSku(), spctRepo.tonHienTai(v.getId()), bienDongRepo.findByBienThe(v.getId()));
    }

    /** Gom lịch sử theo loại; khop = tổng mọi biến động bằng tồn hiện tại. */
    static KhoDto.LichSuTon tongHop(Integer id, String sku, Integer tonHienTai, List<BienDongTonKho> ds) {
        KhoDto.LichSuTon kq = new KhoDto.LichSuTon();
        kq.setIdSanPhamChiTiet(id);
        kq.setSku(sku);
        int ton = tonHienTai == null ? 0 : tonHienTai;
        kq.setTonHienTai(ton);
        int tong = 0;
        for (BienDongTonKho b : ds) {
            int x = b.getSoLuongThayDoi() == null ? 0 : b.getSoLuongThayDoi();
            tong += x;
            switch (b.getLoai()) {
                case "KHOI_TAO" -> kq.setTongKhoiTao(kq.getTongKhoiTao() + x);
                case "NHAP" -> kq.setTongNhap(kq.getTongNhap() + x);
                case "XUAT" -> kq.setTongXuat(kq.getTongXuat() - x);
                case "HOAN" -> kq.setTongHoan(kq.getTongHoan() + x);
                default -> kq.setTongDieuChinh(kq.getTongDieuChinh() + x);
            }
        }
        kq.setKhop(tong == ton);
        kq.setDong(ds.stream().map(b -> new KhoDto.BienDong(b.getThoiGian(), b.getLoai(),
                NHAN_LOAI.getOrDefault(b.getLoai(), b.getLoai()), b.getSoLuongThayDoi(), b.getTonTruoc(), b.getTonSau(),
                b.getThamChieu(), b.getNguoiThucHien())).toList());
        return kq;
    }

    private KhoDto.PhieuNhap toDto(PhieuNhapKho p, List<PhieuNhapKhoChiTiet> dong) {
        KhoDto.PhieuNhap d = new KhoDto.PhieuNhap();
        d.setId(p.getId());
        d.setMa(p.getMaPhieuNhap());
        d.setNgayNhap(p.getNgayNhap());
        d.setNguoiTao(p.getNguoiTao());
        d.setGhiChu(p.getGhiChu());
        d.setTongSoLuong(p.getTongSoLuong());
        d.setTongTien(p.getTongTien());
        d.setDong(dong.stream().map(c -> {
            SanPhamChiTiet v = c.getIdSanPhamChiTiet();
            KhoDto.DongNhap x = new KhoDto.DongNhap(v.getId(), c.getSoLuong(), c.getGiaNhap());
            x.setSku(v.getSku());
            x.setTenSanPham(v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : null);
            x.setMau(v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null);
            x.setSize(v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null);
            return x;
        }).toList());
        return d;
    }
}
