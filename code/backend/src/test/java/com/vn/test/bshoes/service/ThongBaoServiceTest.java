package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.ThongBao;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.ThongBaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** UC-AD-45: thông báo trạng thái đơn trong ứng dụng + email. */
class ThongBaoServiceTest {

    private final List<ThongBao> daLuu = new ArrayList<>();
    private ThongBaoRepository repo;
    private HoaDonRepository hoaDonRepo;
    private EmailService email;
    private ThongBaoService service;

    @BeforeEach
    void setUp() {
        repo = mock(ThongBaoRepository.class);
        hoaDonRepo = mock(HoaDonRepository.class);
        email = mock(EmailService.class);
        when(repo.save(any(ThongBao.class))).thenAnswer(i -> { daLuu.add(i.getArgument(0)); return i.getArgument(0); });
        KhachHangRepository khRepo = mock(KhachHangRepository.class);
        when(khRepo.findById(anyInt())).thenAnswer(i -> Optional.ofNullable(khachDangCo));
        service = new ThongBaoService(repo, hoaDonRepo, email, khRepo, "http://shop");
    }

    private static HoaDon don(KhachHang k, int trangThai) {
        HoaDon h = new HoaDon();
        h.setId(7);
        h.setMaHoaDon("HD7");
        h.setLoaiHoaDon(true);
        h.setTrangThai(trangThai);
        h.setTongTienPhaiTra(new BigDecimal("1250000"));
        h.setIdKhachHang(k);
        return h;
    }

    private KhachHang khachDangCo;   // "CSDL" giả: khách tải lại theo id trả về đúng khách này

    private KhachHang khach(String email) {
        KhachHang k = new KhachHang();
        k.setId(3);
        k.setTenKhachHang("An");
        k.setEmail(email);
        khachDangCo = k;
        return k;
    }

    @Test
    @DisplayName("Mỗi lần đổi trạng thái đơn tạo đúng một thông báo, đúng nội dung")
    void moiLanDoiMotThongBao() {
        HoaDon h = don(khach("an@gmail.com"), DA_XAC_NHAN);
        service.doiTrangThai(h, CHO_XAC_NHAN);
        h.setTrangThai(DANG_GIAO);
        service.doiTrangThai(h, DA_XAC_NHAN);
        h.setTrangThai(HOAN_THANH);
        service.doiTrangThai(h, DANG_GIAO);

        assertThat(daLuu).extracting(ThongBao::getTieuDe).containsExactly(
                "Đơn HD7 đã được xác nhận", "Đơn HD7 đang được giao", "Đơn HD7 đã giao thành công");
        assertThat(daLuu).allSatisfy(t -> {
            assertThat(t.getDaDoc()).isFalse();
            assertThat(t.getIdKhachHang().getId()).isEqualTo(3);
            assertThat(t.getIdHoaDon().getId()).isEqualTo(7);
        });
        verify(email, times(3)).gui(eq("an@gmail.com"), anyString(), anyString());
    }

    @Test
    @DisplayName("Trạng thái không đổi (cũ = mới) thì không tạo thông báo")
    void khongDoiKhongBao() {
        service.doiTrangThai(don(khach("an@gmail.com"), DANG_GIAO), DANG_GIAO);
        assertThat(daLuu).isEmpty();
        verifyNoInteractions(email);
    }

    @Test
    @DisplayName("Đơn của khách vãng lai (không có tài khoản): không thông báo, không lỗi")
    void khachVangLai() {
        service.datDon(don(null, CHO_XAC_NHAN));
        service.doiTrangThai(don(null, DA_HUY), CHO_XAC_NHAN);
        assertThat(daLuu).isEmpty();
        verifyNoInteractions(email);
    }

    @Test
    @DisplayName("Khách không có email: vẫn có thông báo trong ứng dụng, không gửi mail")
    void khongCoEmail() {
        service.datDon(don(khach(null), CHO_XAC_NHAN));
        assertThat(daLuu).hasSize(1);
        assertThat(daLuu.get(0).getTieuDe()).isEqualTo("Đặt hàng thành công — HD7");
        assertThat(daLuu.get(0).getNoiDung()).contains("1.250.000 ₫");
        verifyNoInteractions(email);
    }

    @Test
    @DisplayName("Email chỉ gửi sau khi giao dịch commit; rollback thì không gửi")
    void guiSauCommit() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.daNhanChuyenKhoan(don(khach("an@gmail.com"), DA_XAC_NHAN), new BigDecimal("500000"));
            assertThat(daLuu).hasSize(1);
            verifyNoInteractions(email);   // chưa commit

            List<TransactionSynchronization> syncs = TransactionSynchronizationManager.getSynchronizations();
            syncs.forEach(TransactionSynchronization::afterCommit);
            verify(email).gui(eq("an@gmail.com"), eq("[BShoes] Đặt hàng thành công — HD7"), contains("500.000 ₫"));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    @DisplayName("Kết quả đổi trả báo cho khách của đơn gốc")
    void ketQuaDoiTra() {
        when(hoaDonRepo.findById(7)).thenReturn(Optional.of(don(khach(null), HOAN_THANH)));
        service.ketQuaDoiTra(7, "PT3", "đã được chấp nhận");
        assertThat(daLuu).extracting(ThongBao::getTieuDe).containsExactly("Phiếu đổi trả PT3: đã được chấp nhận");
    }

    @Test
    @DisplayName("SMTP lỗi: EmailService nuốt lỗi, trả false, không ném ra ngoài")
    @SuppressWarnings("unchecked")
    void smtpLoi() {
        JavaMailSender sender = mock(JavaMailSender.class);
        doThrow(new MailSendException("Connection refused")).when(sender).send(any(SimpleMailMessage.class));
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        when(provider.getObject()).thenReturn(sender);
        EmailService that = new EmailService(provider, "smtp.example.com", "BShoes <a@b.c>");

        assertThat(that.guiNgay("an@gmail.com", "x", "y")).isFalse();
        assertThat(new EmailService(provider, "", "a@b.c").guiNgay("an@gmail.com", "x", "y")).isFalse();
        verify(sender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("UC-AD-68: đơn chuyển khoản chưa trả → báo chờ thanh toán kèm hạn; tiền về → Đặt hàng thành công; quá hạn → Đơn hàng đã hủy")
    void chuyenKhoan60Phut() {
        service.datDon(don(khach(null), CHO_XAC_NHAN), 60L);
        assertThat(daLuu.get(0).getTieuDe()).isEqualTo("Đơn HD7 đang chờ thanh toán");
        assertThat(daLuu.get(0).getNoiDung()).contains("trong 60 phút").contains("mã QR").contains("tự hủy");
        service.daNhanChuyenKhoan(don(khach(null), CHO_XAC_NHAN), new BigDecimal("1250000"));
        assertThat(daLuu.get(1).getTieuDe()).isEqualTo("Đặt hàng thành công — HD7");
        assertThat(daLuu.get(1).getNoiDung()).contains("đã được đặt thành công");
        service.doiTrangThai(don(khach(null), DA_HUY), CHO_XAC_NHAN, com.vn.test.bshoes.service.impl.HoaDonServiceImpl.TU_HUY_QUA_HAN + "HD7");
        assertThat(daLuu.get(2).getTieuDe()).isEqualTo("Đơn hàng HD7 đã hủy");
        assertThat(daLuu.get(2).getNoiDung()).contains("quá thời hạn thanh toán");
        service.doiTrangThai(don(khach(null), DA_HUY), CHO_XAC_NHAN, "Khách tự hủy");
        assertThat(daLuu.get(3).getTieuDe()).isEqualTo("Đơn HD7 đã bị hủy");
    }
}
