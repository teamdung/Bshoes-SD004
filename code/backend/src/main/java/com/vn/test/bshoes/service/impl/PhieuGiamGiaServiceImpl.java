package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import com.vn.test.bshoes.entity.PhieuGiamGia;
import com.vn.test.bshoes.repository.PhieuGiamGiaRepository;
import com.vn.test.bshoes.service.PhieuGiamGiaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PhieuGiamGiaServiceImpl implements PhieuGiamGiaService {

    private final PhieuGiamGiaRepository repo;

    public PhieuGiamGiaServiceImpl(PhieuGiamGiaRepository repo) {
        this.repo = repo;
    }

    /** #186: phiếu cá nhân (setter để test dựng bằng constructor không phải đổi). */
    private com.vn.test.bshoes.service.PhieuCaNhanService caNhan;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCaNhan(com.vn.test.bshoes.service.PhieuCaNhanService caNhan) { this.caNhan = caNhan; }

    private static final java.util.regex.Pattern MA = java.util.regex.Pattern.compile("^[A-Z0-9][A-Z0-9_-]{2,19}$");

    /** #186: mã nhập tay (in hoa, 3–20 ký tự chữ / số / - _) phải chưa có; bỏ trống thì sinh VC-XXXXXX. */
    private String maMoi(String nhap, Integer idHienTai) {
        String m = nhap == null ? "" : nhap.trim().toUpperCase();
        if (m.isEmpty()) {
            String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
            java.security.SecureRandom r = new java.security.SecureRandom();
            for (int lan = 0; lan < 20; lan++) {
                StringBuilder sb = new StringBuilder("VC-");
                for (int i = 0; i < 6; i++) sb.append(abc.charAt(r.nextInt(abc.length())));
                if (repo.findByMaPhieuGiam(sb.toString()).isEmpty()) return sb.toString();
            }
            throw new IllegalStateException("Không sinh được mã giảm giá, thử lại.");
        }
        if (!MA.matcher(m).matches()) throw new IllegalArgumentException("Mã giảm giá 3–20 ký tự, chỉ gồm chữ không dấu, số, - và _.");
        repo.findByMaPhieuGiam(m).filter(x -> !x.getId().equals(idHienTai))
                .ifPresent(x -> { throw new IllegalArgumentException("Mã giảm giá " + m + " đã tồn tại."); });
        return m;
    }

    private PhieuGiamGiaDto toDto(PhieuGiamGia e) {
        PhieuGiamGiaDto dto = new PhieuGiamGiaDto();
        dto.setId(e.getId());
        dto.setMa(e.getMaPhieuGiam());
        dto.setTen(e.getTenPhieuGiam());
        dto.setLoai(e.getLoaiGiamGia());
        dto.setGiaTri(e.getGiaTriGiam());
        dto.setDonToiThieu(e.getDonToiThieu());
        dto.setGiamToiDa(e.getGiamToiDa());
        dto.setSoLuong(e.getSoLuong());
        dto.setBatDau(e.getThoiGianBatDau() != null ? e.getThoiGianBatDau().toString() : null);
        dto.setKetThuc(e.getThoiGianKetThuc() != null ? e.getThoiGianKetThuc().toString() : null);
        dto.setTrangThai(e.getTrangThai());
        dto.setLoaiPhieu(e.getLoaiPhieu());
        dto.setMoTa(e.getMoTa());
        if (caNhan != null && com.vn.test.bshoes.service.PhieuCaNhanService.laCaNhan(e) && e.getId() != null) {
            dto.setIdKhachHangs(caNhan.khachNhan(e.getId()));
            dto.setSoDaDung(caNhan.soDaDung(e.getId()));
        }
        return dto;
    }

    private java.time.Instant parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return java.time.Instant.parse(s);
        } catch (Exception ex) {
            return java.time.LocalDate.parse(s).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        }
    }

    /**
     * Kiểm tra theo ràng buộc của phieu_giam_gia ở CSDL mới (tên, loại, giá trị, thời gian
     * NOT NULL; CK_pgg_thoi_gian kết thúc > bắt đầu) để trả 400 có lý do thay vì để SQL
     * Server ném lỗi thành 500.
     */
    static void validate(PhieuGiamGiaDto dto, java.time.Instant batDau, java.time.Instant ketThuc) {
        if (dto.getTen() == null || dto.getTen().isBlank()) {
            throw new IllegalArgumentException("Nhập tên phiếu giảm giá.");
        }
        if (dto.getLoai() == null || (dto.getLoai() != 0 && dto.getLoai() != 1 && dto.getLoai() != 2)) {
            throw new IllegalArgumentException("Loại giảm giá phải là phần trăm, số tiền hoặc miễn phí vận chuyển.");
        }
        if (dto.getGiaTri() == null || dto.getGiaTri().signum() <= 0) {
            throw new IllegalArgumentException("Giá trị giảm phải lớn hơn 0.");
        }
        if (dto.getLoai() == 0 && dto.getGiaTri().compareTo(java.math.BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Giảm theo phần trăm không được quá 100%.");
        }
        if (batDau == null || ketThuc == null) {
            throw new IllegalArgumentException("Nhập đủ ngày bắt đầu và ngày kết thúc.");
        }
        if (!ketThuc.isAfter(batDau)) {
            throw new IllegalArgumentException("Ngày kết thúc phải sau ngày bắt đầu.");
        }
        if (dto.getSoLuong() != null && dto.getSoLuong() < 0) {
            throw new IllegalArgumentException("Số lượng không được âm.");
        }
    }

    private void apply(PhieuGiamGiaDto dto, PhieuGiamGia e) {
        validate(dto, parseDate(dto.getBatDau()), parseDate(dto.getKetThuc()));
        e.setTenPhieuGiam(dto.getTen());
        e.setLoaiGiamGia(dto.getLoai());
        e.setGiaTriGiam(dto.getGiaTri());
        e.setDonToiThieu(dto.getDonToiThieu());
        e.setGiamToiDa(dto.getGiamToiDa());
        e.setSoLuong(dto.getSoLuong());
        e.setThoiGianBatDau(parseDate(dto.getBatDau()));
        e.setThoiGianKetThuc(parseDate(dto.getKetThuc()));
        e.setTrangThai(dto.getTrangThai());
        String moTa = dto.getMoTa() == null ? null : dto.getMoTa().trim();
        if (moTa != null && moTa.length() > 500) throw new IllegalArgumentException("Mô tả tối đa 500 ký tự.");
        e.setMoTa(moTa == null || moTa.isEmpty() ? null : moTa);
    }

    @Override
    public List<PhieuGiamGiaDto> findAll() {
        return repo.findActive().stream().map(this::toDto).toList();
    }

    @Override
    public PhieuGiamGiaDto findById(int id) {
        return repo.findById(id).map(this::toDto).orElse(null);
    }

    @Override
    public List<PhieuGiamGiaDto> search(String kw) {
        return repo.search(kw).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public PhieuGiamGiaDto create(PhieuGiamGiaDto dto) {
        PhieuGiamGia e = new PhieuGiamGia();
        apply(dto, e);
        e.setTrangThaiXoa(false);
        if (dto.getTrangThai() == null) e.setTrangThai(true);
        // ma_phieu_giam NOT NULL + UNIQUE ở CSDL mới: giữ chỗ bằng mã tạm duy nhất, có id rồi
        // mới đổi sang PGG<id> (trước đây lưu với mã NULL → 500).
        // #186: mã nhập tay hoặc tự sinh VC-XXXXXX; loại phiếu công khai / cá nhân
        e.setMaPhieuGiam(maMoi(dto.getMa(), null));
        e.setLoaiPhieu(Integer.valueOf(1).equals(dto.getLoaiPhieu()) ? 1 : 0);
        // ngay_tao / ngay_cap_nhat NOT NULL: Hibernate ghi NULL tường minh nên DEFAULT GETDATE() không áp dụng.
        java.time.Instant now = java.time.Instant.now();
        e.setNgayTao(now);
        e.setNgayCapNhat(now);
        e = repo.save(e);
        if (e.getLoaiPhieu() == 1) {
            if (caNhan == null) throw new IllegalStateException("Chưa hỗ trợ phiếu cá nhân.");
            e.setSoLuong(caNhan.gan(e, dto.getIdKhachHangs()));   // số lượng = số khách nhận phiếu
            e = repo.save(e);
        }
        return toDto(e);
    }

    @Override
    @Transactional
    public PhieuGiamGiaDto update(PhieuGiamGiaDto dto) {
        PhieuGiamGia e = repo.findById(dto.getId()).orElseThrow();
        apply(dto, e);
        if (dto.getMa() != null && !dto.getMa().trim().equalsIgnoreCase(e.getMaPhieuGiam())) e.setMaPhieuGiam(maMoi(dto.getMa(), e.getId()));
        // loại phiếu không đổi sau khi tạo; phiếu cá nhân: cập nhật danh sách khách, số lượng = số khách chưa dùng
        if (e.getLoaiPhieu() != null && e.getLoaiPhieu() == 1 && caNhan != null) e.setSoLuong(caNhan.gan(e, dto.getIdKhachHangs()));
        e.setNgayCapNhat(java.time.Instant.now());
        return toDto(repo.save(e));
    }

    /** #186: công tắc bật / tắt ở danh sách. */
    @Override
    @Transactional
    public PhieuGiamGiaDto doiTrangThai(int id, boolean bat) {
        PhieuGiamGia e = repo.findById(id).filter(x -> !Boolean.TRUE.equals(x.getTrangThaiXoa()))
                .orElseThrow(() -> new IllegalArgumentException("Phiếu giảm giá không tồn tại."));
        e.setTrangThai(bat);
        e.setNgayCapNhat(java.time.Instant.now());
        return toDto(repo.save(e));
    }

    @Override
    @Transactional
    public void delete(int id) {
        PhieuGiamGia e = repo.findById(id).orElseThrow();
        e.setTrangThaiXoa(true);
        repo.save(e);
    }
}
