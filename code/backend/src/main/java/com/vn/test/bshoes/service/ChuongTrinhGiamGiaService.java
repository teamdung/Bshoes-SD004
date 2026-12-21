package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.ChuongTrinhGiamGiaDto;
import com.vn.test.bshoes.entity.ChuongTrinhGiamGia;
import com.vn.test.bshoes.entity.ChuongTrinhGiamGiaSpct;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.repository.ChuongTrinhGiamGiaRepository;
import com.vn.test.bshoes.repository.ChuongTrinhGiamGiaSpctRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;

/** CRUD chương trình giảm giá theo sản phẩm và gán biến thể (UC-AD-25, màn M-14). */
@Service
public class ChuongTrinhGiamGiaService {

    private final ChuongTrinhGiamGiaRepository repo;
    private final ChuongTrinhGiamGiaSpctRepository spctRepo;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;

    public ChuongTrinhGiamGiaService(ChuongTrinhGiamGiaRepository repo, ChuongTrinhGiamGiaSpctRepository spctRepo,
                                     SanPhamChiTietRepository sanPhamChiTietRepository) {
        this.repo = repo;
        this.spctRepo = spctRepo;
        this.sanPhamChiTietRepository = sanPhamChiTietRepository;
    }

    @Transactional(readOnly = true)
    public List<ChuongTrinhGiamGiaDto> findAll() {
        return repo.findChuaXoa().stream().map(c -> toDto(c, false)).toList();
    }

    @Transactional(readOnly = true)
    public ChuongTrinhGiamGiaDto findById(int id) {
        return toDto(require(id), true);
    }

    @Transactional
    public ChuongTrinhGiamGiaDto create(ChuongTrinhGiamGiaDto in, String nguoiTao) {
        ChuongTrinhGiamGia c = new ChuongTrinhGiamGia();
        String ma = in.getMa() == null ? null : in.getMa().trim().toUpperCase();
        if (ma != null && repo.existsByMaChuongTrinh(ma)) {
            throw new IllegalArgumentException("Mã chương trình " + ma + " đã tồn tại.");
        }
        apDung(c, in);
        c.setMaChuongTrinh(ma);
        c.setTrangThaiXoa(false);
        c.setNguoiTao(nguoiTao);
        c.setNgayTao(Instant.now());
        return toDto(repo.save(c), true);
    }

    /** Sửa chương trình; đổi mức giảm thì tính lại giá sau giảm cho các biến thể đã gán. */
    @Transactional
    public ChuongTrinhGiamGiaDto update(int id, ChuongTrinhGiamGiaDto in, String nguoiCapNhat) {
        ChuongTrinhGiamGia c = require(id);
        String maMoi = in.getMa() == null ? null : in.getMa().trim().toUpperCase();
        if (maMoi != null && !maMoi.equals(c.getMaChuongTrinh()) && repo.existsByMaChuongTrinh(maMoi)) {
            throw new IllegalArgumentException("Mã chương trình " + maMoi + " đã tồn tại.");
        }
        apDung(c, in);
        c.setMaChuongTrinh(maMoi);
        c.setNguoiCapNhat(nguoiCapNhat);
        repo.save(c);
        for (ChuongTrinhGiamGiaSpct l : spctRepo.findByChuongTrinh(id)) {
            l.setGiaSauGiam(ChuongTrinhRules.giaSauGiam(c.getLoaiGiamGia(), c.getGiaTriGiam(), c.getGiamToiDa(), l.getGiaGoc()));
            l.setNgayCapNhat(Instant.now());
            spctRepo.save(l);
        }
        return toDto(c, true);
    }

    /** Xóa mềm: chương trình không còn áp dụng, hóa đơn cũ giữ nguyên giá đã chụp. */
    @Transactional
    public void delete(int id) {
        ChuongTrinhGiamGia c = require(id);
        c.setTrangThaiXoa(true);
        c.setNgayCapNhat(Instant.now());
        repo.save(c);
    }

    /** Gán biến thể: chụp giá gốc hiện tại, tính giá sau giảm. Gán lại biến thể đã có thì cập nhật. */
    @Transactional
    public ChuongTrinhGiamGiaDto ganBienThe(int id, Integer idSanPhamChiTiet, Integer gioiHanSoLuong) {
        ChuongTrinhGiamGia c = require(id);
        if (idSanPhamChiTiet == null) throw new IllegalArgumentException("Chọn biến thể cần gán.");
        if (gioiHanSoLuong != null && gioiHanSoLuong < 0) throw new IllegalArgumentException("Giới hạn số lượng không được âm.");
        SanPhamChiTiet spct = sanPhamChiTietRepository.findById(idSanPhamChiTiet)
                .orElseThrow(() -> new IllegalArgumentException("Biến thể không tồn tại."));
        ganMot(c, spct, gioiHanSoLuong, spctRepo.findByChuongTrinh(id));
        return toDto(c, true);
    }

    /** #284: số biến thể tối đa trong 1 lần gán nhiều. */
    public static final int GAN_TOI_DA = 500;

    /**
     * #284: gán nhiều biến thể cùng lúc, 1 giới hạn suất chung cho từng biến thể (null = không giới hạn).
     * Kiểm tra hết trước khi lưu: có 1 biến thể không tồn tại thì không gán biến thể nào. Trùng id thì gán 1 lần;
     * biến thể đã có trong chương trình thì cập nhật giá + giới hạn như gán lại từng cái.
     */
    @Transactional
    public ChuongTrinhGiamGiaDto ganNhieu(int id, List<Integer> idSanPhamChiTiets, Integer gioiHanSoLuong) {
        ChuongTrinhGiamGia c = require(id);
        List<Integer> ids = idSanPhamChiTiets == null ? List.of()
                : idSanPhamChiTiets.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) throw new IllegalArgumentException("Chọn ít nhất 1 biến thể để gán.");
        if (ids.size() > GAN_TOI_DA) throw new IllegalArgumentException("Mỗi lần gán tối đa " + GAN_TOI_DA + " biến thể.");
        if (gioiHanSoLuong != null && gioiHanSoLuong < 0) throw new IllegalArgumentException("Giới hạn số lượng không được âm.");
        java.util.Map<Integer, SanPhamChiTiet> theoId = new java.util.HashMap<>();
        sanPhamChiTietRepository.findAllById(ids).forEach(s -> theoId.put(s.getId(), s));
        List<Integer> thieu = ids.stream().filter(x -> !theoId.containsKey(x)).toList();
        if (!thieu.isEmpty()) throw new IllegalArgumentException("Biến thể không tồn tại: " + thieu + ". Chưa gán biến thể nào.");
        List<ChuongTrinhGiamGiaSpct> hienCo = spctRepo.findByChuongTrinh(id);
        for (Integer x : ids) ganMot(c, theoId.get(x), gioiHanSoLuong, hienCo);
        return toDto(c, true);
    }

    private void ganMot(ChuongTrinhGiamGia c, SanPhamChiTiet spct, Integer gioiHanSoLuong, List<ChuongTrinhGiamGiaSpct> hienCo) {
        Integer idSanPhamChiTiet = spct.getId();
        ChuongTrinhGiamGiaSpct l = hienCo.stream()
                .filter(x -> x.getIdSanPhamChiTiet().getId().equals(idSanPhamChiTiet)).findFirst()
                .orElseGet(() -> {
                    ChuongTrinhGiamGiaSpct n = new ChuongTrinhGiamGiaSpct();
                    n.setIdChuongTrinh(c);
                    n.setIdSanPhamChiTiet(spct);
                    n.setSoLuongDaBan(0);
                    n.setTrangThaiXoa(false);
                    n.setNgayTao(Instant.now());
                    return n;
                });
        BigDecimal goc = spct.getDonGia() == null ? BigDecimal.ZERO : spct.getDonGia();
        l.setGiaGoc(goc);
        l.setGiaSauGiam(ChuongTrinhRules.giaSauGiam(c.getLoaiGiamGia(), c.getGiaTriGiam(), c.getGiamToiDa(), goc));
        l.setGioiHanSoLuong(gioiHanSoLuong);
        l.setTrangThai(true);
        l.setNgayCapNhat(Instant.now());
        spctRepo.save(l);
    }

    @Transactional
    public ChuongTrinhGiamGiaDto boBienThe(int idChuongTrinhSpct) {
        ChuongTrinhGiamGiaSpct l = spctRepo.findById(idChuongTrinhSpct)
                .orElseThrow(() -> new IllegalArgumentException("Biến thể chưa được gán vào chương trình."));
        l.setTrangThaiXoa(true);
        l.setNgayCapNhat(Instant.now());
        spctRepo.save(l);
        return toDto(l.getIdChuongTrinh(), true);
    }

    // ------------------------------------------------------------------ helpers

    private ChuongTrinhGiamGia require(int id) {
        return repo.findById(id).filter(c -> !Boolean.TRUE.equals(c.getTrangThaiXoa()))
                .orElseThrow(() -> new IllegalArgumentException("Chương trình giảm giá không tồn tại."));
    }

    private void apDung(ChuongTrinhGiamGia c, ChuongTrinhGiamGiaDto in) {
        Instant batDau = thoiGian(in.getBatDau());
        Instant ketThuc = thoiGian(in.getKetThuc());
        String loi = ChuongTrinhRules.kiemTra(in.getMa(), in.getTen(), in.getLoai(), in.getGiaTri(), batDau, ketThuc);
        if (loi != null) throw new IllegalArgumentException(loi);
        c.setTenChuongTrinh(in.getTen().trim());
        c.setLoaiGiamGia(in.getLoai());
        c.setGiaTriGiam(in.getGiaTri());
        c.setGiamToiDa(duong(in.getGiamToiDa()));
        c.setDonToiThieu(duong(in.getDonToiThieu()));
        c.setSoLuong(in.getSoLuong() != null && in.getSoLuong() > 0 ? in.getSoLuong() : null);
        c.setThoiGianBatDau(batDau);
        c.setThoiGianKetThuc(ketThuc);
        c.setTrangThai(in.getTrangThai() == null || in.getTrangThai());
        c.setNgayCapNhat(Instant.now());
    }

    /** 0 hoặc âm = không đặt (NULL). */
    private static BigDecimal duong(BigDecimal v) {
        return v != null && v.signum() > 0 ? v : null;
    }

    /** Nhận Instant ISO ("2026-10-01T00:00:00Z") hoặc giá trị ô datetime-local ("2026-10-01T08:00"). */
    static Instant thoiGian(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return Instant.parse(s.trim());
        } catch (DateTimeParseException e) {
            try {
                return LocalDateTime.parse(s.trim()).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant();
            } catch (DateTimeParseException e2) {
                throw new IllegalArgumentException("Thời gian không hợp lệ: " + s);
            }
        }
    }

    private ChuongTrinhGiamGiaDto toDto(ChuongTrinhGiamGia c, boolean chiTiet) {
        List<ChuongTrinhGiamGiaSpct> links = spctRepo.findByChuongTrinh(c.getId());
        ChuongTrinhGiamGiaDto d = new ChuongTrinhGiamGiaDto();
        d.setId(c.getId());
        d.setMa(c.getMaChuongTrinh());
        d.setTen(c.getTenChuongTrinh());
        d.setLoai(c.getLoaiGiamGia());
        d.setGiaTri(c.getGiaTriGiam());
        d.setGiamToiDa(c.getGiamToiDa());
        d.setDonToiThieu(c.getDonToiThieu());
        d.setSoLuong(c.getSoLuong());
        d.setBatDau(c.getThoiGianBatDau() != null ? c.getThoiGianBatDau().toString() : null);
        d.setKetThuc(c.getThoiGianKetThuc() != null ? c.getThoiGianKetThuc().toString() : null);
        d.setTrangThai(c.getTrangThai());
        d.setDangHieuLuc(ChuongTrinhRules.conHieuLuc(c.getTrangThai(), c.getTrangThaiXoa(),
                c.getThoiGianBatDau(), c.getThoiGianKetThuc(), Instant.now()));
        d.setSoBienThe(links.size());
        if (chiTiet) {
            d.setBienThes(links.stream().map(l -> {
                SanPhamChiTiet s = l.getIdSanPhamChiTiet();
                String ten = s.getIdSanPham() != null ? s.getIdSanPham().getTenSanPham() : null;
                return new ChuongTrinhGiamGiaDto.BienThe(l.getId(), s.getId(), s.getSku(), ten,
                        l.getGiaGoc(), l.getGiaSauGiam(), l.getGioiHanSoLuong(), l.getSoLuongDaBan(), l.getTrangThai());
            }).toList());
        }
        return d;
    }
}
