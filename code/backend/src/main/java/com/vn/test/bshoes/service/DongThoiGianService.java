package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.MocThoiGianDto;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.LichSuHoaDon;
import com.vn.test.bshoes.entity.PhieuTraHang;
import com.vn.test.bshoes.entity.ThanhToanHoaDon;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.LichSuHoaDonRepository;
import com.vn.test.bshoes.repository.PhieuTraHangRepository;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;

/**
 * UC-AD-50: dòng thời gian trạng thái đơn cho khách, ghép từ hóa đơn (lúc đặt), lich_su_hoa_don
 * (đổi trạng thái), thanh_toan_hoa_don (cọc / chuyển khoản / VNPay / thu COD / hoàn tiền) và
 * phieu_tra_hang (đổi trả). Chỉ trả nhãn cho khách — KHÔNG có tên nhân viên, ghi chú nội bộ.
 */
@Service
public class DongThoiGianService {

    private final HoaDonRepository hoaDonRepo;
    private final LichSuHoaDonRepository lichSuRepo;
    private final ThanhToanHoaDonRepository thanhToanRepo;
    private final PhieuTraHangRepository phieuTraRepo;

    public DongThoiGianService(HoaDonRepository hoaDonRepo, LichSuHoaDonRepository lichSuRepo,
                               ThanhToanHoaDonRepository thanhToanRepo, PhieuTraHangRepository phieuTraRepo) {
        this.hoaDonRepo = hoaDonRepo;
        this.lichSuRepo = lichSuRepo;
        this.thanhToanRepo = thanhToanRepo;
        this.phieuTraRepo = phieuTraRepo;
    }

    /** Dòng thời gian của đơn, chỉ khi {@code laChuDon} xác nhận người hỏi là chủ đơn. */
    @Transactional(readOnly = true)
    public List<MocThoiGianDto> choKhach(int idHoaDon, java.util.function.Predicate<HoaDon> laChuDon) {
        HoaDon h = hoaDonRepo.findById(idHoaDon).orElse(null);
        if (h == null || !laChuDon.test(h)) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
        }
        return dung(h, lichSuRepo.findByHoaDon(idHoaDon), thanhToanRepo.findByHoaDon(idHoaDon),
                phieuTraRepo.findByHoaDon(idHoaDon), ZoneId.systemDefault());
    }

    // ------------------------------------------------------------------ dựng (thuần, test được)

    /**
     * @param vungPhieu múi giờ của các cột LocalDateTime ở phieu_tra_hang (ghi bằng LocalDateTime.now()).
     */
    static List<MocThoiGianDto> dung(HoaDon h, List<LichSuHoaDon> lichSu, List<ThanhToanHoaDon> thanhToan,
                                     List<PhieuTraHang> phieuTra, ZoneId vungPhieu) {
        List<Moc> moc = new ArrayList<>();
        boolean online = Boolean.TRUE.equals(h.getLoaiHoaDon());
        if (h.getNgayTao() != null) {
            moc.add(new Moc(h.getNgayTao(), 0, "trang-thai", online ? "Đặt hàng" : "Tạo hóa đơn tại quầy", null));
        }

        BigDecimal hoan = thanhToan.stream().filter(t -> Integer.valueOf(ThanhToanHoaDon.HOAN_TIEN).equals(t.getTrangThai()))
                .map(ThanhToanHoaDon::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        for (LichSuHoaDon l : lichSu) {
            Integer moi = l.getTrangThaiMoi();
            if (moi == null || l.getThoiGianThayDoi() == null) continue;
            // #196: Chờ xác nhận chỉ hiện khi hàng đợi đã về (lần đặt hiện ở bước đầu riêng)
            if (moi == CHO_XAC_NHAN && !Integer.valueOf(DOI_HANG_VE).equals(l.getTrangThaiCu())) continue;
            boolean tuDong = "Hệ thống".equals(l.getNguoiTao());
            String tieuDe = switch (moi) {
                case DA_XAC_NHAN -> "Đã xác nhận";
                case DANG_XU_LY -> "Đang xử lý";
                case DANG_GIAO -> "Đang giao";
                case DA_GIAO -> "Đã giao";
                case CHO_KHACH_CHON -> "Tạm thiếu hàng";
                case DOI_HANG_VE -> "Đợi hàng về";
                case CHO_XAC_NHAN -> "Hàng đã về";
                // #188: trước khi có bước Đã giao, đơn online Hoàn thành = đã giao
                case HOAN_THANH -> online && !Integer.valueOf(DA_GIAO).equals(l.getTrangThaiCu()) ? "Đã giao" : "Hoàn thành";
                case DA_HUY -> Integer.valueOf(HOAN_THANH).equals(l.getTrangThaiCu()) ? "Đã trả hàng" : "Đã hủy";
                default -> null;
            };
            if (tieuDe == null) continue;
            String moTa = null;
            if (moi == DA_HUY) {
                List<String> ct = new ArrayList<>();
                if (tuDong) ct.add("hệ thống tự hủy do quá hạn thanh toán");
                if (hoan.signum() > 0) ct.add("đã hoàn " + tien(hoan));
                moTa = ct.isEmpty() ? null : String.join(", ", ct);
            } else if (tuDong) {
                moTa = "hệ thống tự cập nhật";
            }
            moc.add(new Moc(l.getThoiGianThayDoi(), 1, "trang-thai", tieuDe, moTa));
        }

        for (ThanhToanHoaDon t : thanhToan) {
            if (!Integer.valueOf(ThanhToanHoaDon.THANH_CONG).equals(t.getTrangThai()) && !Integer.valueOf(ThanhToanHoaDon.HOAN_TIEN).equals(t.getTrangThai())) continue;
            Instant luc = t.getThoiGianThanhToan() != null ? t.getThoiGianThanhToan() : t.getNgayTao();
            if (luc == null) continue;
            String ma = t.getIdPhuongThucThanhToan() != null ? t.getIdPhuongThucThanhToan().getMaPhuongThuc() : "";
            String ghi = t.getGhiChu() == null ? "" : t.getGhiChu().toLowerCase(Locale.ROOT);
            String tieuDe;
            if (ghi.contains("cọc")) tieuDe = "Đã nhận cọc";
            else if (online && h.getTienCoc() != null && h.getTienCoc().signum() > 0 && ("BANK".equals(ma) || "VNPAY".equals(ma))) tieuDe = "Đã nhận cọc";   // #190
            else if ("VNPAY".equals(ma)) tieuDe = "Đã thanh toán VNPay";
            else if ("BANK".equals(ma)) tieuDe = "Đã nhận chuyển khoản";
            else if (online && "CASH".equals(ma)) tieuDe = "Đã thu tiền khi giao (COD)";
            else tieuDe = "Đã thanh toán" + (t.getIdPhuongThucThanhToan() != null ? " (" + t.getIdPhuongThucThanhToan().getTenPhuongThuc() + ")" : "");
            moc.add(new Moc(luc, 2, "thanh-toan", tieuDe, tien(t.getSoTien())));
        }

        for (PhieuTraHang p : phieuTra) {
            String loai = Integer.valueOf(1).equals(p.getLoaiPhieu()) ? "bảo hành" : "trả hàng";
            if (p.getNgayYeuCau() != null) {
                moc.add(new Moc(inst(p.getNgayYeuCau(), vungPhieu), 3, "doi-tra", "Gửi yêu cầu " + loai, p.getMaPhieuTra()));
            }
            if (p.getNgayDuyet() != null && p.getKetQuaDuyet() != null) {
                moc.add(new Moc(inst(p.getNgayDuyet(), vungPhieu), 3, "doi-tra",
                        Boolean.TRUE.equals(p.getKetQuaDuyet()) ? "Yêu cầu " + loai + " được chấp nhận" : "Yêu cầu " + loai + " bị từ chối", p.getMaPhieuTra()));
            }
            if (p.getNgayXuLy() != null && Integer.valueOf(4).equals(p.getTrangThai())) {
                String cach = p.getHinhThucXuLy() == null ? "" : switch (p.getHinhThucXuLy()) {
                    case 0 -> " — trả lại khách";
                    case 1 -> " — đổi sản phẩm mới";
                    case 2 -> " — hoàn " + tien(p.getSoTienHoan());
                    default -> "";
                };
                moc.add(new Moc(inst(p.getNgayXuLy(), vungPhieu), 3, "doi-tra", "Đã xử lý yêu cầu " + loai + cach, p.getMaPhieuTra()));
            }
        }

        // Cùng một thao tác (vd. giao xong + thu COD) ghi cách nhau vài mili-giây: so theo giây,
        // trùng giây thì mốc trạng thái đứng trước mốc thanh toán / đổi trả.
        return moc.stream().sorted(Comparator.comparing((Moc m) -> m.luc().getEpochSecond()).thenComparingInt(Moc::thuTu))
                .map(m -> new MocThoiGianDto(m.luc().toString(), m.loai(), m.tieuDe(), m.moTa())).toList();
    }

    private record Moc(Instant luc, int thuTu, String loai, String tieuDe, String moTa) {}

    private static Instant inst(LocalDateTime t, ZoneId vung) {
        return t.atZone(vung).toInstant();
    }

    private static String tien(BigDecimal v) {
        return NumberFormat.getInstance(new Locale("vi", "VN")).format(v == null ? BigDecimal.ZERO : v) + " ₫";
    }
}
