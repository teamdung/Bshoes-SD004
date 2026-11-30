package com.vn.test.bshoes.service.chat;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.MessageParam;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #203: box chat khách ↔ cửa hàng — mở / gửi / gặp nhân viên / nhận / trả AI / đóng, nhân viên rời thì về AI,
 * lượt trả lời của AI và công cụ đọc dữ liệu của trợ lý (không gọi Claude).
 * Chạy: ./mvnw test -Dtest=ChatDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ChatDbIT {

    private static final int NV1 = 1, NV2 = 3;

    @Autowired JdbcTemplate jdbc;
    @Autowired ClaudeTroLyAi claude;

    /** Đồng hồ chỉnh tay được. */
    static class DongHo extends Clock {
        Instant t = Instant.parse("2026-11-27T03:00:00Z");
        @Override public ZoneId getZone() { return ZoneId.of("Asia/Ho_Chi_Minh"); }
        @Override public Clock withZone(ZoneId z) { return this; }
        @Override public Instant instant() { return t; }
        void tien(Duration d) { t = t.plus(d); }
    }

    /** Ghi lại các lần hẹn AI trả lời thay vì chạy luồng nền (luồng nền không thấy dữ liệu chưa commit của test). */
    static class AiGhiLai extends ChatAiService {
        final List<Integer> hen = new ArrayList<>();
        AiGhiLai() { super(null, null); }
        @Override public void henTraLoi(int idCuoc) { hen.add(idCuoc); }
        @Override public boolean dangTraLoi(int idCuoc) { return false; }
    }

    DongHo dongHo;
    AiGhiLai aiHen;
    ChatService chat;

    @BeforeEach
    void dung() {
        dongHo = new DongHo();
        aiHen = new AiGhiLai();
        chat = new ChatService(jdbc, aiHen, dongHo, Duration.ofSeconds(120), 10);
    }

    private static String khoa() {
        return UUID.randomUUID().toString();
    }

    private String trangThai(int id) {
        return jdbc.queryForObject("SELECT trang_thai FROM cuoc_tro_chuyen WHERE id_cuoc_tro_chuyen = ?", String.class, id);
    }

    private String tinCuoi(int id) {
        return jdbc.queryForObject("SELECT TOP 1 noi_dung FROM tin_nhan WHERE id_cuoc_tro_chuyen = ? ORDER BY id_tin_nhan DESC", String.class, id);
    }

    @Test
    @DisplayName("Mở chat: tạo cuộc mới kèm lời chào; mở lại cùng khóa ra cùng cuộc; khóa sai thì server sinh khóa")
    void mo() {
        String k = khoa();
        ChatService.ChoKhach a = chat.mo(k, null, null);
        assertThat(a.khoa()).isEqualTo(k);
        assertThat(a.trangThai()).isEqualTo("AI");
        assertThat(a.tin()).hasSize(1).first().satisfies(t -> assertThat(t.nguoiGui()).isEqualTo("AI"));
        assertThat(chat.mo(k, null, null).id()).isEqualTo(a.id());
        ChatService.ChoKhach b = chat.mo("ngắn", null, null);
        assertThat(b.khoa()).isNotEqualTo("ngắn").hasSize(36);
        assertThatThrownBy(() -> chat.tinChoKhach("khong-co-khoa-nay-0000", 0)).hasMessageContaining("Không tìm thấy");
    }

    @Test
    @DisplayName("Khách gửi tin: hẹn AI trả lời; quá 10 tin / phút thì chặn; tin rỗng / quá dài bị từ chối")
    void khachGui() {
        String k = khoa();
        int id = chat.mo(k, null, null).id();
        ChatService.TinNhan t = chat.khachGui(k, "  Có Air Force 1 size 41 không?  ");
        assertThat(t.noiDung()).isEqualTo("Có Air Force 1 size 41 không?");
        assertThat(aiHen.hen).containsExactly(id);
        for (int i = 0; i < 9; i++) chat.khachGui(k, "tin " + i);
        assertThatThrownBy(() -> chat.khachGui(k, "tin 11")).hasMessageContaining("quá nhanh");
        dongHo.tien(Duration.ofSeconds(61));
        chat.khachGui(k, "sau 1 phút");
        assertThatThrownBy(() -> chat.khachGui(k, "   ")).hasMessageContaining("Nhập nội dung");
        assertThatThrownBy(() -> chat.khachGui(k, "x".repeat(1001))).hasMessageContaining("tối đa");
        assertThat(chat.tinChoKhach(k, t.id()).tin()).hasSize(10);
    }

    @Test
    @DisplayName("Gặp nhân viên: báo chưa có ai / đã báo; lên đầu danh sách; nhân viên nhận thì AI dừng")
    void gapNhanVien() {
        String k = khoa();
        int id = chat.mo(k, null, null).id();
        chat.khachGui(k, "cho mình gặp nhân viên");
        ChatService.ChoKhach g = chat.goiNhanVien(k);
        assertThat(g.canNhanVien()).isTrue();
        assertThat(tinCuoi(id)).contains("chưa có nhân viên trực tuyến");

        List<ChatService.DongCuocChat> ds = chat.danhSach(NV1, false);
        assertThat(ds.get(0).id()).isEqualTo(id);
        assertThat(ds.get(0).canNhanVien()).isTrue();
        assertThat(ds.get(0).soChuaDoc()).isEqualTo(1);
        assertThat(chat.demCanXuLy()).isGreaterThanOrEqualTo(1);

        ChatService.CuocChat c = chat.nhan(id, NV1);
        assertThat(c.trangThai()).isEqualTo("NHAN_VIEN");
        assertThat(c.canNhanVien()).isFalse();
        assertThat(tinCuoi(id)).contains("đã tham gia");
        aiHen.hen.clear();
        chat.khachGui(k, "chào bạn");
        assertThat(aiHen.hen).isEmpty();   // nhân viên đang phụ trách → AI không trả lời

        assertThat(chat.tinChoNhanVien(id, 0, NV1).tin()).isNotEmpty();
        assertThat(chat.danhSach(NV1, false).stream().filter(x -> x.id() == id).findFirst().orElseThrow().soChuaDoc()).isZero();
    }

    @Test
    @DisplayName("Đang do nhân viên khác (online) phụ trách thì không nhận được; người đó vắng quá 2 phút thì nhận được")
    void tranhNhan() {
        String k = khoa();
        int id = chat.mo(k, null, null).id();
        chat.khachGui(k, "hỏi");
        chat.nhan(id, NV1);
        assertThatThrownBy(() -> chat.nvGui(id, NV2, "để mình")).hasMessageContaining("đang do");
        dongHo.tien(Duration.ofSeconds(150));
        ChatService.TinNhan t = chat.nvGui(id, NV2, "Mình hỗ trợ bạn nhé");   // gõ trả lời = tự nhận
        assertThat(t.nguoiGui()).isEqualTo("NHAN_VIEN");
        assertThat(chat.cuoc(id).idNhanVien()).isEqualTo(NV2);
    }

    @Test
    @DisplayName("Nhân viên rời màn Chat quá 2 phút → tự trả về AI; Trả lại AI / Đóng; khách nhắn sau khi đóng thì mở lại")
    void traVeAi() {
        String k = khoa();
        int id = chat.mo(k, null, null).id();
        chat.khachGui(k, "hỏi");
        dongHo.tien(Duration.ofSeconds(130));   // qua thời gian chờ lúc khởi động
        chat.nhan(id, NV1);
        dongHo.tien(Duration.ofSeconds(60));
        assertThat(chat.traVeAiKhiNvRoi()).isZero();
        assertThat(trangThai(id)).isEqualTo("NHAN_VIEN");
        dongHo.tien(Duration.ofSeconds(70));
        assertThat(chat.traVeAiKhiNvRoi()).isGreaterThanOrEqualTo(1);
        assertThat(trangThai(id)).isEqualTo("AI");
        assertThat(tinCuoi(id)).contains("tạm vắng");

        chat.nhan(id, NV1);
        chat.traAi(id, NV1);
        assertThat(trangThai(id)).isEqualTo("AI");
        assertThat(tinCuoi(id)).contains("rời cuộc trò chuyện");
        chat.dong(id, NV1);
        assertThat(trangThai(id)).isEqualTo("DONG");
        chat.khachGui(k, "mình hỏi thêm");
        assertThat(trangThai(id)).isEqualTo("AI");
    }

    @Test
    @DisplayName("Lượt trả lời của AI: ghi câu trả lời; nhân viên đang phụ trách hoặc tin cuối không phải của khách thì bỏ qua")
    void luotAi() {
        String k = khoa();
        int id = chat.mo(k, null, null).id();
        List<Integer> soLanGoi = new ArrayList<>();
        ChatAiService ai = new ChatAiService(chat, lich -> { soLanGoi.add(lich.size()); return "Chào bạn, BShoes đây!"; });
        ai.xuLy(id);
        assertThat(soLanGoi).isEmpty();   // chỉ có lời chào, chưa có tin khách
        chat.khachGui(k, "xin chào");
        ai.xuLy(id);
        assertThat(tinCuoi(id)).isEqualTo("Chào bạn, BShoes đây!");
        ai.xuLy(id);
        assertThat(soLanGoi).hasSize(1);  // tin cuối là của AI → không trả lời lại
        chat.khachGui(k, "còn size 42?");
        chat.nhan(id, NV1);
        ai.xuLy(id);
        assertThat(soLanGoi).hasSize(1);
        assertThat(tinCuoi(id)).contains("đã tham gia");
    }

    @Test
    @DisplayName("Trợ lý chưa có key: báo một lần trong cuộc chat; hội thoại gửi Claude xen kẽ, bắt đầu/kết thúc bằng khách")
    void troLyKhongKey() {
        ClaudeTroLyAi tl = new ClaudeTroLyAi("", "claude-haiku-5-5", null, null, null, null, null, null);
        LocalDateTime t = LocalDateTime.now();
        List<ChatService.TinNhan> l = new ArrayList<>(List.of(new ChatService.TinNhan(1, "AI", null, "Chào bạn", null, t),
                new ChatService.TinNhan(2, "KHACH", null, "hi", null, t)));
        assertThat(tl.traLoi(l)).isEqualTo(ClaudeTroLyAi.CAU_CHUA_BAT);
        l.add(new ChatService.TinNhan(3, "AI", null, ClaudeTroLyAi.CAU_CHUA_BAT, null, t));
        l.add(new ChatService.TinNhan(4, "KHACH", null, "alo", null, t));
        assertThat(tl.traLoi(l)).isNull();

        List<MessageParam> h = ClaudeTroLyAi.hoiThoai(List.of(
                new ChatService.TinNhan(1, "AI", null, "Chào bạn", null, t),
                new ChatService.TinNhan(2, "KHACH", null, "a", null, t),
                new ChatService.TinNhan(3, "KHACH", null, "b", null, t),
                new ChatService.TinNhan(4, "HE_THONG", null, "Nhân viên X đã tham gia", null, t),
                new ChatService.TinNhan(5, "NHAN_VIEN", 'X' + "", "dạ", null, t),
                new ChatService.TinNhan(6, "KHACH", null, "c", null, t)));
        assertThat(h).hasSize(3);
        assertThat(h.get(0).isUser()).isTrue();
        assertThat(h.get(0).asUser().content().string().orElse("")).isEqualTo("a\nb");
        assertThat(h.get(1).asAssistant().content().string().orElse("")).isEqualTo("[Nhân viên] dạ");
        assertThat(h.get(2).isUser()).isTrue();
    }

    @Test
    @DisplayName("Công cụ của trợ lý đọc dữ liệu thật: tìm sản phẩm (màu → size còn hàng), chính sách, mã giảm giá")
    void congCu() {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sp = claude.timSanPham("Air Force", null, null);
        assertThat(sp).isNotEmpty();
        assertThat(sp.get(0)).containsKeys("ten", "giaTu", "conHang");
        assertThat(claude.chayCongCu("tim_san_pham", JsonValue.from(Map.of("tu_khoa", "Nike")))).contains("\"ten\"");
        assertThat(claude.chayCongCu("chinh_sach", JsonValue.from(Map.of()))).contains("phiShip");
        assertThat(claude.chayCongCu("khuyen_mai", JsonValue.from(Map.of()))).startsWith("[");
        assertThat(ClaudeTroLyAi.congCu()).extracting(x -> x.name()).containsExactly("tim_san_pham", "chinh_sach", "khuyen_mai");
    }

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};

    @Test
    @DisplayName("#211 Ảnh: chỉ nhận JPG / PNG / WEBP ≤ 5 MB theo chữ ký file; lưu vào thư mục chat")
    void luuAnh(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tmp) throws Exception {
        ChatAnhService a = new ChatAnhService(tmp.toString());
        String url = a.luu(PNG);
        assertThat(url).startsWith("/api/uploads/chat/").endsWith(".png");
        assertThat(java.nio.file.Files.exists(tmp.resolve("chat").resolve(url.substring(url.lastIndexOf('/') + 1)))).isTrue();
        byte[] jpg = new byte[20]; jpg[0] = (byte) 0xFF; jpg[1] = (byte) 0xD8; jpg[2] = (byte) 0xFF;
        assertThat(a.luu(jpg)).endsWith(".jpg");
        byte[] webp = "RIFF0000WEBPVP8 ".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        assertThat(a.luu(webp)).endsWith(".webp");
        assertThatThrownBy(() -> a.luu("<script>alert(1)</script>".getBytes())).hasMessageContaining("JPG, PNG hoặc WEBP");
        byte[] to = new byte[(int) ChatAnhService.TOI_DA_BYTE + 1]; System.arraycopy(PNG, 0, to, 0, PNG.length);
        assertThatThrownBy(() -> a.luu(to)).hasMessageContaining("5 MB");
    }

    @Test
    @DisplayName("#211 Khách / nhân viên gửi ảnh: tin có ảnh, danh sách hiện [Ảnh]; thông tin khách cho cột bên phải")
    void guiAnh() {
        String k = khoa();
        int id = chat.mo(k, null, null).id();
        ChatService.TinNhan t = chat.khachGuiAnh(k, "/api/uploads/chat/a.png");
        assertThat(t.anh()).isEqualTo("/api/uploads/chat/a.png");
        assertThat(t.noiDung()).isEmpty();
        assertThat(aiHen.hen).containsExactly(id);
        assertThat(chat.danhSach(NV1, false).stream().filter(x -> x.id() == id).findFirst().orElseThrow().tinCuoi()).isEqualTo("[Ảnh]");
        ChatService.TinNhan n = chat.nvGuiAnh(id, NV1, "/api/uploads/chat/b.jpg");
        assertThat(n.nguoiGui()).isEqualTo("NHAN_VIEN");
        assertThat(chat.cuoc(id).trangThai()).isEqualTo("NHAN_VIEN");   // gửi ảnh = tự nhận

        ChatService.ChoNhanVien v = chat.tinChoNhanVien(id, 0, NV1);
        assertThat(v.khach().coTaiKhoan()).isFalse();
        assertThat(v.khach().ten()).isEqualTo("Khách #" + id);
        assertThat(chat.tinChoNhanVien(id, v.tin().get(v.tin().size() - 1).id(), NV1).khach()).isNull();   // hỏi tin mới thì không gửi lại

        int idKh = jdbc.queryForObject("SELECT TOP 1 id_khach_hang FROM khach_hang WHERE trang_thai_xoa = 0 AND so_dien_thoai IS NOT NULL ORDER BY id_khach_hang", Integer.class);
        int id2 = chat.mo(khoa(), idKh, "Tên phiên").id();
        ChatService.ThongTinKhach tk = chat.tinChoNhanVien(id2, 0, NV1).khach();
        assertThat(tk.coTaiKhoan()).isTrue();
        assertThat(tk.soDienThoai()).isNotBlank();
        assertThat(tk.maKhachHang()).startsWith("KH");
    }

    @Test
    @DisplayName("#211 Trợ lý AI biết khách gửi ảnh (không xem được ảnh)")
    void aiBietAnh() {
        LocalDateTime t = LocalDateTime.now();
        List<MessageParam> h = ClaudeTroLyAi.hoiThoai(List.of(new ChatService.TinNhan(1, "KHACH", null, "", "/api/uploads/chat/a.png", t)));
        assertThat(h.get(0).asUser().content().string().orElse("")).contains("gửi kèm một ảnh");
    }
}
