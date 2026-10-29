package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.FlashSaleDto;
import com.vn.test.bshoes.entity.ChuongTrinhGiamGia;
import com.vn.test.bshoes.entity.ChuongTrinhGiamGiaSpct;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.repository.FlashSaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Flash Sale trang chủ (UC-AD-55): chương trình giảm giá đang chạy hoặc sắp chạy trong 7 ngày,
 * mỗi chương trình kèm hàng, giá gốc / giá sau giảm và số suất. Giá thực khi đặt hàng vẫn do
 * GiaBanService tính — ở đây chỉ để hiển thị.
 */
@Service
public class FlashSaleService {

    static final Duration SAP_CHAY = Duration.ofDays(7);
    static final int TOI_DA_HANG = 20;

    private final FlashSaleRepository repo;

    public FlashSaleService(FlashSaleRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public FlashSaleDto lay() {
        Instant now = Instant.now();
        return tongHop(repo.findChoTrangChu(now, now.plus(SAP_CHAY)), now);
    }

    /** Gom dòng theo chương trình; đang chạy trước, kết thúc sớm trước; bỏ chương trình không còn hàng. */
    static FlashSaleDto tongHop(List<ChuongTrinhGiamGiaSpct> dong, Instant now) {
        Map<Integer, FlashSaleDto.ChuongTrinh> theoCt = new LinkedHashMap<>();
        for (ChuongTrinhGiamGiaSpct l : dong) {
            ChuongTrinhGiamGia c = l.getIdChuongTrinh();
            FlashSaleDto.ChuongTrinh ct = theoCt.computeIfAbsent(c.getId(), k -> {
                FlashSaleDto.ChuongTrinh x = new FlashSaleDto.ChuongTrinh();
                x.setId(c.getId());
                x.setMa(c.getMaChuongTrinh());
                x.setTen(c.getTenChuongTrinh());
                x.setBatDau(c.getThoiGianBatDau());
                x.setKetThuc(c.getThoiGianKetThuc());
                x.setDangChay(!c.getThoiGianBatDau().isAfter(now));
                x.setHang(new ArrayList<>());
                return x;
            });
            if (ct.getHang().size() >= TOI_DA_HANG) continue;
            ct.getHang().add(toHang(l));
        }
        List<FlashSaleDto.ChuongTrinh> ds = new ArrayList<>(theoCt.values());
        ds.removeIf(ct -> ct.getHang().isEmpty());
        for (FlashSaleDto.ChuongTrinh ct : ds) {
            ct.setPhanTramToiDa(ct.getHang().stream().map(FlashSaleDto.Hang::getPhanTram).filter(Objects::nonNull)
                    .max(Integer::compare).orElse(0));
            // Còn suất trước, hết suất xuống cuối.
            ct.getHang().sort(Comparator.comparing((FlashSaleDto.Hang h) -> h.getConLai() != null && h.getConLai() <= 0));
        }
        ds.sort(Comparator.comparing((FlashSaleDto.ChuongTrinh ct) -> !ct.isDangChay())
                .thenComparing(ct -> ct.isDangChay() ? ct.getKetThuc() : ct.getBatDau()));
        return new FlashSaleDto(now, ds);
    }

    static FlashSaleDto.Hang toHang(ChuongTrinhGiamGiaSpct l) {
        SanPhamChiTiet v = l.getIdSanPhamChiTiet();
        int daBan = l.getSoLuongDaBan() == null ? 0 : l.getSoLuongDaBan();
        Integer conLai = l.getGioiHanSoLuong() == null ? null : Math.max(0, l.getGioiHanSoLuong() - daBan);
        return new FlashSaleDto.Hang(
                v.getId(),
                v.getIdSanPham() != null ? v.getIdSanPham().getId() : null,
                v.getIdSanPham() != null ? v.getIdSanPham().getMaSanPham() : null,
                v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : null,
                v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null,
                v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null,
                StringUtils.hasText(v.getImageUrl()) ? v.getImageUrl() : null,
                l.getGiaGoc(), l.getGiaSauGiam(), phanTram(l.getGiaGoc(), l.getGiaSauGiam()),
                l.getGioiHanSoLuong(), daBan, conLai, v.getSoLuongTon());
    }

    /** % giảm làm tròn, tối thiểu 1 khi có giảm; không giảm / dữ liệu sai thì 0. */
    static int phanTram(BigDecimal goc, BigDecimal sau) {
        if (goc == null || sau == null || goc.signum() <= 0 || sau.compareTo(goc) >= 0 || sau.signum() < 0) return 0;
        int p = BigDecimal.ONE.subtract(sau.divide(goc, 6, RoundingMode.HALF_UP))
                .multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
        return Math.max(1, p);
    }
}
