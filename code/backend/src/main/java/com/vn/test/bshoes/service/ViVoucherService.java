package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import com.vn.test.bshoes.entity.PhieuGiamGia;
import com.vn.test.bshoes.entity.ViVoucher;
import com.vn.test.bshoes.repository.PhieuGiamGiaRepository;
import com.vn.test.bshoes.repository.ViVoucherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Ví voucher của khách (UC-AD-54): lưu mã ở trang chủ / chi tiết, xem ở tab "Ví voucher".
 * Mã hết hạn / hết lượt / bị tắt vẫn nằm trong ví nhưng trả về {@code conHieuLuc = false} kèm lý do
 * để giao diện xếp vào mục "Đã hết hạn".
 */
@Service
public class ViVoucherService {

    private final ViVoucherRepository repo;
    private final PhieuGiamGiaRepository phieuRepo;
    private final Clock clock;

    public ViVoucherService(ViVoucherRepository repo, PhieuGiamGiaRepository phieuRepo, Clock clock) {
        this.repo = repo;
        this.phieuRepo = phieuRepo;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PhieuGiamGiaDto> lay(int idKhachHang) {
        Instant now = Instant.now(clock);
        return repo.findByKhach(idKhachHang).stream()
                .map(v -> toDto(v.getIdPhieuGiamGia(), now))
                // còn dùng được trước; trong mỗi nhóm giữ thứ tự mới lưu
                .sorted(Comparator.comparing((PhieuGiamGiaDto d) -> !d.getConHieuLuc()))
                .toList();
    }

    /** Lưu mã vào ví; đã lưu thì thôi. Mã đã xóa / tắt / hết hạn / hết lượt thì không lưu được. */
    @Transactional
    public List<PhieuGiamGiaDto> luu(int idKhachHang, int idPhieu) {
        PhieuGiamGia p = phieuRepo.findById(idPhieu)
                .orElseThrow(() -> new IllegalArgumentException("Mã giảm giá không tồn tại."));
        String loi = loiKhiLuu(p, Instant.now(clock));
        if (loi != null) throw new IllegalStateException(loi);
        // #186: phiếu cá nhân đã tự vào ví của khách được tặng; người khác không lưu được
        if (PhieuCaNhanService.laCaNhan(p) && !repo.daLuu(idKhachHang, idPhieu)) throw new IllegalArgumentException("Mã giảm giá không tồn tại.");
        if (!repo.daLuu(idKhachHang, idPhieu)) {
            ViVoucher v = new ViVoucher();
            v.setIdKhachHang(idKhachHang);
            v.setIdPhieuGiamGia(p);
            v.setNgayLuu(Instant.now(clock));
            repo.save(v);
        }
        return lay(idKhachHang);
    }

    @Transactional
    public List<PhieuGiamGiaDto> xoa(int idKhachHang, int idPhieu) {
        repo.xoa(idKhachHang, idPhieu);
        return lay(idKhachHang);
    }

    /** Lý do không lưu được; mã chưa tới ngày bắt đầu vẫn lưu trước được. */
    static String loiKhiLuu(PhieuGiamGia p, Instant now) {
        return VoucherRules.validate(p.getTrangThai(), p.getTrangThaiXoa(), null, p.getThoiGianKetThuc(), p.getSoLuong(), now);
    }

    static PhieuGiamGiaDto toDto(PhieuGiamGia p, Instant now) {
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
        String loi = VoucherRules.validate(p.getTrangThai(), p.getTrangThaiXoa(),
                p.getThoiGianBatDau(), p.getThoiGianKetThuc(), p.getSoLuong(), now);
        dto.setConHieuLuc(loi == null);
        dto.setLyDo(loi);
        return dto;
    }
}
