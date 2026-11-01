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
        e.setMaPhieuGiam("TMP" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 17));
        // ngay_tao / ngay_cap_nhat NOT NULL: Hibernate ghi NULL tường minh nên DEFAULT GETDATE() không áp dụng.
        java.time.Instant now = java.time.Instant.now();
        e.setNgayTao(now);
        e.setNgayCapNhat(now);
        e = repo.save(e);
        e.setMaPhieuGiam("PGG" + e.getId());
        return toDto(repo.save(e));
    }

    @Override
    @Transactional
    public PhieuGiamGiaDto update(PhieuGiamGiaDto dto) {
        PhieuGiamGia e = repo.findById(dto.getId()).orElseThrow();
        apply(dto, e);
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
