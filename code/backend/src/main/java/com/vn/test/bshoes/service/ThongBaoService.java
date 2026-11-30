package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.ThongBaoDto;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.ThongBao;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.ThongBaoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;

/**
 * UC-AD-45: thông báo trạng thái đơn cho khách — một dòng thong_bao (chuông trên storefront)
 * và một email nếu khách có email.
 *
 * Gọi từ HoaDonServiceImpl (mỗi lần ghi lich_su_hoa_don = mỗi lần đơn đổi trạng thái, đặt đơn
 * online, xác nhận chuyển khoản) và PhieuTraHangServiceImpl (kết quả đổi trả). Đơn không gắn
 * khách (khách vãng lai) thì không làm gì: không có tài khoản để hiện thông báo.
 *
 * Email chỉ gửi SAU KHI giao dịch commit, trên luồng nền: đơn bị rollback thì không có mail sai,
 * SMTP lỗi thì đơn vẫn lưu bình thường.
 */
@Service
public class ThongBaoService {

    private static final int SO_HIEN_THI = 50;

    private final ThongBaoRepository repo;
    private final HoaDonRepository hoaDonRepository;
    private final EmailService emailService;
    private final KhachHangRepository khachHangRepository;
    private final String frontendUrl;

    public ThongBaoService(ThongBaoRepository repo, HoaDonRepository hoaDonRepository, EmailService emailService,
                           KhachHangRepository khachHangRepository,
                           @Value("${app.frontend.url:http://localhost:5173}") String frontendUrl) {
        this.repo = repo;
        this.hoaDonRepository = hoaDonRepository;
        this.emailService = emailService;
        this.khachHangRepository = khachHangRepository;
        this.frontendUrl = frontendUrl;
    }

    // ---------------------------------------------------------------- sự kiện của đơn

    /** Đơn vừa đổi từ {@code trangThaiCu} sang trạng thái hiện tại. Không đổi gì thì bỏ qua. */
    public void doiTrangThai(HoaDon h, Integer trangThaiCu) {
        doiTrangThai(h, trangThaiCu, null);
    }

    /** Như trên, kèm ghi chú lịch sử để báo đúng lý do (vd. tự hủy vì quá hạn chuyển khoản — UC-AD-68). */
    public void doiTrangThai(HoaDon h, Integer trangThaiCu, String ghiChu) {
        Integer moi = h.getTrangThai();
        if (moi == null || Objects.equals(trangThaiCu, moi)) return;
        String ma = h.getMaHoaDon();
        boolean online = Boolean.TRUE.equals(h.getLoaiHoaDon());
        switch (moi) {
            case DA_XAC_NHAN -> ghi(h, "Đơn " + ma + " đã được xác nhận",
                    "Cửa hàng đã xác nhận đơn " + ma + " và đang chuẩn bị hàng.");
            case DANG_XU_LY -> ghi(h, "Đơn " + ma + " đang được xử lý",
                    "Cửa hàng đang đóng gói đơn " + ma + ", sắp giao cho đơn vị vận chuyển.");
            case DANG_GIAO -> ghi(h, "Đơn " + ma + " đang được giao",
                    "Đơn " + ma + " đã giao cho đơn vị vận chuyển, bạn để ý điện thoại nhé.");
            case DA_GIAO -> ghi(h, "Đơn " + ma + " đã giao thành công",
                    "Đơn " + ma + " đã giao tới bạn. Cảm ơn bạn đã mua hàng tại BShoes!");
            case HOAN_THANH -> {
                // #188: đơn giao đã báo "giao thành công" ở bước Đã giao — Hoàn thành không báo lại
                if (Integer.valueOf(DA_GIAO).equals(trangThaiCu)) return;
                ghi(h, online ? "Đơn " + ma + " đã giao thành công" : "Hóa đơn " + ma + " đã thanh toán",
                    online ? "Đơn " + ma + " đã giao tới bạn. Cảm ơn bạn đã mua hàng tại BShoes!"
                           : "Cảm ơn bạn đã mua hàng tại cửa hàng BShoes. Tổng tiền: " + vnd(h.getTongTienPhaiTra()) + ".");
            }
            case DA_HUY -> {
                if (ghiChu != null && ghiChu.startsWith(com.vn.test.bshoes.service.impl.HoaDonServiceImpl.TU_HUY_THIEU_HANG)) {
                    ghi(h, "Đơn hàng " + ma + " đã hủy", "Đơn " + ma + " đã tự hủy vì quá 48 giờ bạn chưa chọn Hủy đơn / Đợi hàng về khi đơn thiếu hàng.");
                } else if (ghiChu != null && ghiChu.startsWith(com.vn.test.bshoes.service.impl.HoaDonServiceImpl.TU_HUY_QUA_HAN)) {
                    ghi(h, "Đơn hàng " + ma + " đã hủy",
                            "Đơn " + ma + " đã tự hủy vì quá thời hạn thanh toán mà cửa hàng chưa nhận được tiền chuyển khoản. "
                                    + "Nếu bạn đã chuyển khoản, cửa hàng sẽ liên hệ hoàn tiền; bạn có thể đặt lại đơn mới.");
                } else {
                    ghi(h, "Đơn " + ma + " đã bị hủy",
                            "Đơn " + ma + " đã bị hủy. Nếu bạn đã chuyển khoản, cửa hàng sẽ liên hệ hoàn tiền.");
                }
            }
            // #196: thiếu hàng lúc xác nhận — mời khách chọn; hàng về đủ — báo khách
            case CHO_KHACH_CHON -> {
                // #212: đơn đã thanh toán mà kho vừa hết → hủy thì hoàn tiền
                boolean daTra = h.getTongTienDaThanhToan() != null && h.getTongTienDaThanhToan().signum() > 0;
                ghi(h, "Đơn " + ma + " tạm thiếu hàng — bạn chọn Hủy đơn hoặc Đợi hàng về",
                        (daTra ? "Cửa hàng đã nhận tiền đơn " + ma + " nhưng kho vừa hết hàng" : "Khi cửa hàng xác nhận đơn " + ma + " thì kho không còn đủ hàng")
                                + (ghiChu != null && ghiChu.startsWith("Không đủ tồn kho: ")
                                ? " (" + ghiChu.substring("Không đủ tồn kho: ".length()).split(" — ")[0] + ")" : "")
                                + ". Trong 48 giờ, bạn vào Đơn hàng của tôi chọn Hủy đơn hoặc Đợi hàng về. Quá hạn chưa chọn, đơn sẽ tự hủy."
                                + (daTra ? " Hủy đơn (kể cả tự hủy) thì cửa hàng hoàn lại tiền bạn đã thanh toán." : ""));
            }
            case DOI_HANG_VE -> ghi(h, "Đơn " + ma + " đang đợi hàng về",
                    "Bạn đã chọn đợi hàng về cho đơn " + ma + ". Khi hàng về đủ, cửa hàng sẽ xác nhận lại và báo cho bạn.");
            case CHO_XAC_NHAN -> {
                if (Integer.valueOf(DOI_HANG_VE).equals(trangThaiCu)) {
                    ghi(h, "Hàng của đơn " + ma + " đã về", "Hàng của đơn " + ma + " đã về đủ, cửa hàng sẽ xác nhận lại đơn sớm.");
                }
            }
            // Đơn mới (Chờ xác nhận) báo riêng bằng datDon() lúc đặt, không qua lịch sử.
            default -> { }
        }
    }

    /**
     * UC-AD-97: shipper vừa báo giao thất bại — nêu lý do, số lần giao còn lại và hạn 48 giờ để khách cập nhật
     * SĐT / địa chỉ / ngày hẹn; hoặc báo đơn được hoàn về cửa hàng (lần thứ 3 / từ chối nhận).
     */
    public void giaoThatBai(HoaDon h, int lanThatBai, String lyDo, int conLai, boolean hoanHang) {
        String ma = h.getMaHoaDon();
        if (hoanHang) {
            ghi(h, "Đơn " + ma + " không giao được, đang hoàn về cửa hàng",
                    "Đơn " + ma + " giao không thành công lần " + lanThatBai + " (" + lyDo + ") nên được hoàn về cửa hàng. "
                            + "Nếu đã thanh toán trước, cửa hàng sẽ liên hệ hoàn tiền cho bạn.");
        } else {
            ghi(h, "Đơn " + ma + " giao không thành công (lần " + lanThatBai + ")",
                    "Đơn vị vận chuyển chưa giao được đơn " + ma + ": " + lyDo + ". Cửa hàng sẽ giao lại (còn " + conLai
                            + " lần). Trong 48 giờ, bạn có thể cập nhật số điện thoại, địa chỉ nhận hoặc hẹn ngày giao lại "
                            + "trong mục Đơn hàng của tôi.");
        }
    }

    /** UC-AD-99: đơn quầy giao thất bại, hàng đã về cửa hàng — mời khách đến lấy trước hạn. */
    public void choKhachLay(HoaDon h, Instant han) {
        String ngay = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).format(han);
        ghi(h, "Đơn " + h.getMaHoaDon() + " đang chờ bạn đến lấy tại cửa hàng",
                "Đơn " + h.getMaHoaDon() + " giao không thành công nên cửa hàng giữ hàng cho bạn tới hết ngày " + ngay
                        + ". Quá hạn, đơn sẽ bị hủy và cửa hàng hoàn lại số tiền bạn đã trả.");
    }

    /** UC-AD-99: đơn trả trước giao thất bại đã về kho — báo số tiền sẽ được hoàn. */
    public void seHoanTien(HoaDon h, BigDecimal soTien) {
        ghi(h, "Đơn " + h.getMaHoaDon() + " sẽ được hoàn " + vnd(soTien),
                "Đơn " + h.getMaHoaDon() + " giao không thành công và đã hoàn về cửa hàng. Cửa hàng sẽ hoàn cho bạn " + vnd(soTien) + ".");
    }

    /** UC-AD-99: cửa hàng đã hoàn tiền cho đơn giao thất bại. */
    public void daHoanTien(HoaDon h, BigDecimal soTien) {
        ghi(h, "Đã hoàn " + vnd(soTien) + " cho đơn " + h.getMaHoaDon(),
                "Cửa hàng đã hoàn " + vnd(soTien) + " cho đơn " + h.getMaHoaDon() + " giao không thành công.");
    }

    /** Khách vừa đặt đơn online (đơn mới ở trạng thái Chờ xác nhận). */
    public void datDon(HoaDon h) {
        datDon(h, null);
    }

    /**
     * UC-AD-68: {@code hanPhut} khác null = đơn trả trước (chuyển khoản) chưa thanh toán — báo "chờ thanh
     * toán" kèm hạn; "Đặt hàng thành công" chỉ báo khi tiền về ({@link #daNhanChuyenKhoan}).
     */
    public void datDon(HoaDon h, Long hanPhut) {
        if (hanPhut != null) {
            ghi(h, "Đơn " + h.getMaHoaDon() + " đang chờ thanh toán",
                    "Vui lòng chuyển khoản " + vnd(h.getTongTienPhaiTra()) + " với nội dung " + h.getMaHoaDon()
                            + " trong " + hanPhut + " phút (mã QR có trong chi tiết đơn hàng). Quá hạn chưa thanh toán, đơn sẽ tự hủy.");
            return;
        }
        ghi(h, "Đặt hàng thành công — " + h.getMaHoaDon(),
                "Cửa hàng đã nhận đơn " + h.getMaHoaDon() + ", tổng " + vnd(h.getTongTienPhaiTra())
                        + ". Chúng tôi sẽ xác nhận đơn sớm.");
    }

    /** Cửa hàng đã nhận tiền chuyển khoản → đơn trả trước được đặt thành công (UC-AD-68). */
    public void daNhanChuyenKhoan(HoaDon h, BigDecimal soTien) {
        ghi(h, "Đặt hàng thành công — " + h.getMaHoaDon(),
                "Cửa hàng đã nhận " + vnd(soTien) + " chuyển khoản cho đơn " + h.getMaHoaDon()
                        + ". Đơn của bạn đã được đặt thành công, chúng tôi sẽ sớm giao hàng.");
    }

    /** Phiếu đổi trả của đơn {@code idHoaDon} có kết quả (duyệt / từ chối / xử lý xong). */
    public void ketQuaDoiTra(Integer idHoaDon, String maPhieu, String ketQua) {
        if (idHoaDon == null) return;
        hoaDonRepository.findById(idHoaDon).ifPresent(h ->
                ghi(h, "Phiếu đổi trả " + maPhieu + ": " + ketQua,
                        "Yêu cầu đổi trả " + maPhieu + " của đơn " + h.getMaHoaDon() + " — " + ketQua + "."));
    }

    private void ghi(HoaDon h, String tieuDe, String noiDung) {
        if (h.getIdKhachHang() == null) return;
        // Tải lại khách theo id: lúc hủy / trả hàng, câu UPDATE hoàn kho (clearAutomatically) đã tách
        // đơn khỏi phiên, đọc email qua proxy cũ sẽ LazyInitializationException.
        KhachHang k = khachHangRepository.findById(h.getIdKhachHang().getId()).orElse(null);
        if (k == null) return;
        ThongBao t = new ThongBao();
        t.setIdKhachHang(k);
        t.setIdHoaDon(h);
        t.setTieuDe(cat(tieuDe, 200));
        t.setNoiDung(cat(noiDung, 500));
        t.setDaDoc(false);
        t.setNgayTao(Instant.now());
        repo.save(t);

        String email = k.getEmail();
        if (StringUtils.hasText(email)) {
            String thu = "Xin chào " + (k.getTenKhachHang() != null ? k.getTenKhachHang() : "bạn") + ",\n\n"
                    + noiDung + "\n\nXem đơn của bạn: " + frontendUrl + "/tai-khoan?tab=don-hang\n\nBShoes";
            sauKhiCommit(() -> emailService.gui(email, "[BShoes] " + tieuDe, thu));
        }
    }

    /**
     * #221: thông báo cho khách không gắn đơn (điểm thưởng: tặng sinh nhật, sắp hết hạn, đã hết hạn).
     * Chuông luôn ghi; email chỉ khi {@code guiEmail} và khách có email.
     */
    public void ghiKhach(int idKhachHang, String tieuDe, String noiDung, boolean guiEmail) {
        KhachHang k = khachHangRepository.findById(idKhachHang).orElse(null);
        if (k == null) return;
        ThongBao t = new ThongBao();
        t.setIdKhachHang(k);
        t.setTieuDe(cat(tieuDe, 200));
        t.setNoiDung(cat(noiDung, 500));
        t.setDaDoc(false);
        t.setNgayTao(Instant.now());
        repo.save(t);
        String email = k.getEmail();
        if (guiEmail && StringUtils.hasText(email)) {
            String thu = "Xin chào " + (k.getTenKhachHang() != null ? k.getTenKhachHang() : "bạn") + ",\n\n"
                    + noiDung + "\n\nXem điểm thưởng của bạn: " + frontendUrl + "/tai-khoan?tab=diem\n\nBShoes";
            sauKhiCommit(() -> emailService.gui(email, "[BShoes] " + tieuDe, thu));
        }
    }

    /** Chạy sau khi giao dịch hiện tại commit; không có giao dịch thì chạy luôn. */
    static void sauKhiCommit(Runnable viec) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    viec.run();
                }
            });
        } else {
            viec.run();
        }
    }

    private static String cat(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }

    private static String vnd(BigDecimal so) {
        return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(so == null ? BigDecimal.ZERO : so) + " ₫";
    }

    // ---------------------------------------------------------------- khách xem thông báo

    @Transactional(readOnly = true)
    public List<ThongBaoDto> danhSach(int idKhachHang) {
        return repo.moiNhat(idKhachHang, PageRequest.of(0, SO_HIEN_THI)).stream()
                .map(t -> new ThongBaoDto(t.getId(), t.getTieuDe(), t.getNoiDung(), Boolean.TRUE.equals(t.getDaDoc()),
                        t.getNgayTao(), t.getIdHoaDon() != null ? t.getIdHoaDon().getId() : null,
                        t.getIdHoaDon() != null ? t.getIdHoaDon().getMaHoaDon() : null))
                .toList();
    }

    @Transactional(readOnly = true)
    public long demChuaDoc(int idKhachHang) {
        return repo.demChuaDoc(idKhachHang);
    }

    /** Chỉ đánh dấu được thông báo của chính khách; của người khác thì như không tồn tại. */
    @Transactional
    public void docMot(int idKhachHang, int idThongBao) {
        if (repo.docMot(idKhachHang, idThongBao) == 0) throw new IllegalArgumentException("Thông báo không tồn tại.");
    }

    @Transactional
    public void docHet(int idKhachHang) {
        repo.docHet(idKhachHang);
    }
}
