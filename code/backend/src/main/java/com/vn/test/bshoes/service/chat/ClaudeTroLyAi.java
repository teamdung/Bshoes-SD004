package com.vn.test.bshoes.service.chat;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.CacheControlEphemeral;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.Tool;
import com.anthropic.models.messages.ToolResultBlockParam;
import com.anthropic.models.messages.ToolUseBlock;
import com.vn.test.bshoes.controller.ChinhSachController;
import com.vn.test.bshoes.dto.CuaHangDto;
import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import com.vn.test.bshoes.service.CuaHangService;
import com.vn.test.bshoes.service.HoTroService;
import com.vn.test.bshoes.service.HoaDonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * #203: trợ lý AI của box chat — Claude (mặc định Haiku 5.5) qua Anthropic Java SDK. Chỉ tư vấn: sản phẩm / giá /
 * màu, size còn hàng, mã giảm giá, chính sách; không tra hay sửa đơn hàng. Ba công cụ đọc dữ liệu thật của cửa hàng:
 * tim_san_pham, chinh_sach, khuyen_mai. Key lấy từ biến môi trường ANTHROPIC_API_KEY (bshoes.ai.api-key);
 * không có key thì trả câu cố định mời khách gặp nhân viên.
 */
@Service
public class ClaudeTroLyAi implements TroLyAi {

    private static final Logger log = LoggerFactory.getLogger(ClaudeTroLyAi.class);
    // #207: chưa có key AI — báo khách chờ cửa hàng trả lời (chỉ gửi một lần mỗi cuộc chat)
    static final String CAU_CHUA_BAT = "Quý khách vui lòng đợi trong giây lát, cửa hàng sẽ trả lời trong thời gian sớm nhất !!!";
    static final String CAU_LOI = "Xin lỗi, trợ lý AI đang gặp sự cố. Bạn bấm \"Gặp nhân viên\" để cửa hàng hỗ trợ nhé.";
    private static final int SO_VONG_CONG_CU_TOI_DA = 4;

    private static final String HUONG_DAN = """
            Bạn là trợ lý tư vấn của BShoes — cửa hàng giày trực tuyến — đang chat với khách trên website.
            Trả lời bằng tiếng Việt, thân thiện, ngắn gọn (thường 1–5 câu), văn bản thường (không dùng Markdown, bảng hay tiêu đề). Gọi khách là "bạn".

            Phạm vi của bạn: tư vấn sản phẩm (mẫu, thương hiệu, giá, màu và size còn hàng), chương trình giảm giá và mã giảm giá đang có, chính sách (phí và thời gian giao hàng, thanh toán, COD và đặt cọc, đổi trả).
            - Luôn dùng công cụ để lấy dữ liệu trước khi nêu giá, tồn kho, mã giảm giá hay chính sách. Không tự đoán hay bịa số liệu. Công cụ không có thông tin thì nói rõ là bạn chưa có thông tin đó.
            - Bạn không tra cứu, sửa, hủy đơn hàng và không xử lý thanh toán, hoàn tiền, khiếu nại, bảo mật tài khoản. Với các yêu cầu đó, mời khách bấm nút "Gặp nhân viên" (tra cứu đơn có ở mục Tra cứu đơn hàng trên trang Giỏ hàng).
            - Không hỏi hay ghi nhận mật khẩu, mã OTP, số thẻ.
            - Chủ đề không liên quan tới mua giày tại BShoes thì lịch sự từ chối và quay lại việc tư vấn.
            - Tin nhắn bắt đầu bằng "[Nhân viên]" là do nhân viên cửa hàng nói trước đó trong cuộc trò chuyện.
            """;

    private final String apiKey;
    private final String model;
    private final CuaHangService cuaHang;
    private final ChinhSachController chinhSach;
    private final HoaDonService hoaDon;
    private final HoTroService hoTro;
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private volatile AnthropicClient client;

    public ClaudeTroLyAi(@Value("${bshoes.ai.api-key:}") String apiKey,
                         @Value("${bshoes.ai.model:claude-haiku-5-5}") String model,
                         CuaHangService cuaHang, ChinhSachController chinhSach, HoaDonService hoaDon, HoTroService hoTro,
                         JdbcTemplate jdbc, JsonMapper json) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.cuaHang = cuaHang;
        this.chinhSach = chinhSach;
        this.hoaDon = hoaDon;
        this.hoTro = hoTro;
        this.jdbc = jdbc;
        this.json = json;
    }

    public boolean dangBat() {
        return !apiKey.isEmpty();
    }

    private AnthropicClient client() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = AnthropicOkHttpClient.builder().apiKey(apiKey).timeout(Duration.ofSeconds(60)).maxRetries(2).build();
                }
            }
        }
        return client;
    }

    @Override
    public String traLoi(List<ChatService.TinNhan> lichSu) {
        if (!dangBat()) {
            // không lặp lại câu báo trong cùng cuộc chat
            return lichSu.stream().anyMatch(t -> CAU_CHUA_BAT.equals(t.noiDung())) ? null : CAU_CHUA_BAT;
        }
        List<MessageParam> tin = hoiThoai(lichSu);
        if (tin.isEmpty()) return null;
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(1024L)
                .system(huongDan())
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                .cacheControl(CacheControlEphemeral.builder().build())
                .tools(congCu().stream().map(com.anthropic.models.messages.ToolUnion::ofTool).toList())
                .messages(tin)
                .build();
        for (int vong = 0; vong <= SO_VONG_CONG_CU_TOI_DA; vong++) {
            Message r = client().messages().create(params);
            StopReason sr = r.stopReason().orElse(null);
            if (StopReason.REFUSAL.equals(sr)) return CAU_LOI;
            List<ToolUseBlock> goi = r.content().stream().flatMap(b -> b.toolUse().stream()).toList();
            if (!StopReason.TOOL_USE.equals(sr) || goi.isEmpty()) {
                String text = r.content().stream().flatMap(b -> b.text().stream()).map(t -> t.text())
                        .reduce("", (a, b) -> a.isEmpty() ? b : a + "\n" + b).strip();
                return text.isEmpty() ? CAU_LOI : text;
            }
            List<ContentBlockParam> ketQua = new ArrayList<>();
            for (ToolUseBlock g : goi) {
                String kq;
                boolean loi = false;
                try {
                    kq = chayCongCu(g.name(), g._input());
                } catch (RuntimeException e) {
                    log.warn("Công cụ {} lỗi: {}", g.name(), e.toString());
                    kq = "Lỗi khi lấy dữ liệu: " + e.getMessage();
                    loi = true;
                }
                ketQua.add(ContentBlockParam.ofToolResult(ToolResultBlockParam.builder()
                        .toolUseId(g.id()).content(kq).isError(loi).build()));
            }
            params = params.toBuilder().addMessage(r).addMessage(MessageParam.ofUserOfContentBlockParams(ketQua)).build();
        }
        return CAU_LOI;
    }

    private String huongDan() {
        HoTroService.HoTro h = hoTro.lay();
        String hotline = h != null && h.hotline() != null && !h.hotline().isBlank() ? "\nHotline cửa hàng: " + h.hotline() + "." : "";
        return HUONG_DAN + hotline;
    }

    /** Lịch sử chat → hội thoại user / assistant xen kẽ, bắt đầu và kết thúc bằng tin của khách. */
    static List<MessageParam> hoiThoai(List<ChatService.TinNhan> lichSu) {
        List<String[]> luot = new ArrayList<>();   // {vai, nội dung}
        for (ChatService.TinNhan t : lichSu) {
            String vai;
            String nd = t.anh() == null ? t.noiDung() : (t.noiDung().isBlank() ? "" : t.noiDung() + " ") + "[gửi kèm một ảnh — bạn không xem được ảnh]";   // #211
            switch (t.nguoiGui()) {
                case "KHACH" -> vai = "user";
                case "AI" -> vai = "assistant";
                case "NHAN_VIEN" -> { vai = "assistant"; nd = "[Nhân viên] " + nd; }
                default -> { continue; }
            }
            if (!luot.isEmpty() && luot.get(luot.size() - 1)[0].equals(vai)) {
                luot.get(luot.size() - 1)[1] += "\n" + nd;
            } else {
                luot.add(new String[]{vai, nd});
            }
        }
        while (!luot.isEmpty() && !"user".equals(luot.get(0)[0])) luot.remove(0);
        while (!luot.isEmpty() && !"user".equals(luot.get(luot.size() - 1)[0])) luot.remove(luot.size() - 1);
        List<MessageParam> out = new ArrayList<>();
        for (String[] l : luot) {
            out.add("user".equals(l[0]) ? MessageParam.ofUser(l[1]) : MessageParam.ofAssistant(l[1]));
        }
        return out;
    }

    // ------------------------------------------------------------------ công cụ

    static Tool.InputSchema schema(Map<String, Map<String, Object>> props, List<String> batBuoc) {
        Tool.InputSchema.Properties.Builder p = Tool.InputSchema.Properties.builder();
        props.forEach((k, v) -> p.putAdditionalProperty(k, JsonValue.from(v)));
        return Tool.InputSchema.builder().properties(p.build()).required(batBuoc).build();
    }

    static List<Tool> congCu() {
        Map<String, Map<String, Object>> sp = new LinkedHashMap<>();
        sp.put("tu_khoa", Map.of("type", "string", "description",
                "Tên mẫu, thương hiệu hoặc loại giày (tiếng Việt hay tiếng Anh đều được), vd \"Air Force 1\", \"Adidas\", "
                        + "\"giày chạy bộ\", \"giày bóng đá\", \"Adidas bóng đá\". Để trống để xem mẫu nổi bật."));
        sp.put("mau", Map.of("type", "string", "description", "Màu muốn tìm, vd \"Đen\" (không bắt buộc)."));
        sp.put("size", Map.of("type", "string", "description", "Size muốn tìm, vd \"41\" (không bắt buộc)."));
        return List.of(
                Tool.builder().name("tim_san_pham")
                        .description("Tìm mẫu giày đang bán: giá (sau giảm giá), % giảm, chương trình giảm giá, các màu và size còn hàng. "
                                + "Trả tối đa 5 mẫu.")
                        .inputSchema(schema(sp, List.of("tu_khoa"))).build(),
                Tool.builder().name("chinh_sach")
                        .description("Chính sách cửa hàng: phí ship và thời gian giao theo vùng, miễn phí ship, hình thức thanh toán, "
                                + "COD và đặt cọc, hạn đổi trả.")
                        .inputSchema(schema(Map.of(), List.of())).build(),
                Tool.builder().name("khuyen_mai")
                        .description("Các mã giảm giá công khai đang còn hiệu lực (mã, mức giảm, đơn tối thiểu, hạn dùng).")
                        .inputSchema(schema(Map.of(), List.of())).build());
    }

    @SuppressWarnings("unchecked")
    String chayCongCu(String ten, JsonValue input) {
        Map<String, Object> in = input == null ? Map.of() : (Map<String, Object>) input.convert(Map.class);
        if (in == null) in = Map.of();
        return switch (ten) {
            case "tim_san_pham" -> json.writeValueAsString(timSanPham(chuoi(in.get("tu_khoa")), chuoi(in.get("mau")), chuoi(in.get("size"))));
            case "chinh_sach" -> json.writeValueAsString(chinhSach.chinhSach());
            case "khuyen_mai" -> json.writeValueAsString(khuyenMai());
            default -> throw new IllegalArgumentException("Không có công cụ " + ten);
        };
    }

    private static String chuoi(Object o) {
        return o == null || o.toString().isBlank() ? null : o.toString().trim();
    }

    /** #243: một loại giày — tên (vd Football) và mô tả tiếng Việt (vd Giày bóng đá). */
    record LoaiGiay(int id, String ten, String moTa) {
    }

    /** #243: loại nhận ra từ từ khóa + phần từ khóa còn lại (null = không còn gì). */
    record KhopLoai(Integer idLoai, String tuKhoa) {
    }

    private static List<String> tu(String s) {
        if (s == null) return List.of();
        String t = java.text.Normalizer.normalize(s.toLowerCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').replaceAll("[^a-z0-9.]+", " ").trim();
        return t.isEmpty() ? List.of() : List.of(t.split(" "));
    }

    /** Chữ chung chung, bỏ khi so loại. */
    private static final java.util.Set<String> TU_CHUNG = java.util.Set.of("giay", "loai", "mau");

    /**
     * #243: từ khóa chứa đủ các từ (bỏ "giày") của tên loại hoặc mô tả loại → lọc theo loại đó, các từ còn lại vẫn là từ khóa.
     * Vd "giày bóng đá" / "đá bóng" / "giày adidas bóng đá" → loại "Giày bóng đá" (+ "adidas"). Không khớp loại nào → giữ nguyên.
     */
    static KhopLoai nhanLoai(String tuKhoa, List<LoaiGiay> loai) {
        List<String> k = tu(tuKhoa);
        LoaiGiay tot = null;
        java.util.Set<String> dung = java.util.Set.of();
        for (LoaiGiay l : loai) {
            for (String nguon : new String[] {l.ten(), l.moTa()}) {
                java.util.Set<String> can = new java.util.LinkedHashSet<>(tu(nguon));
                can.removeAll(TU_CHUNG);
                if (!can.isEmpty() && k.containsAll(can) && can.size() > dung.size()) { tot = l; dung = can; }
            }
        }
        java.util.Set<String> bo = dung;   // "giày adidas" → "adidas": tên mẫu không có chữ "giày"
        String conLai = String.join(" ", k.stream().filter(w -> !bo.contains(w) && !TU_CHUNG.contains(w)).toList());
        return new KhopLoai(tot == null ? null : tot.id(), conLai.isBlank() ? null : conLai);
    }

    private List<LoaiGiay> loaiGiay() {
        return jdbc.query("SELECT id_loai_san_pham, ten_loai_san_pham, mo_ta FROM loai_san_pham WHERE trang_thai = 1 AND trang_thai_xoa = 0",
                (rs, i) -> new LoaiGiay(rs.getInt(1), rs.getString(2), rs.getString(3)));
    }

    /** Tối đa 5 mẫu đang bán khớp từ khóa (nhận loại giày tiếng Việt, #243), màu, size. Dùng chung với #245. */
    public List<CuaHangDto.TheMau> timMau(String tuKhoa, String mau, String size) {
        KhopLoai kl = nhanLoai(tuKhoa, loaiGiay());
        return cuaHang.timMau(new CuaHangService.Loc(null, kl.idLoai(), kl.tuKhoa(), null, mau, size, null, null, null), 1, 5).noiDung();
    }

    List<Map<String, Object>> timSanPham(String tuKhoa, String mau, String size) {
        return timMau(tuKhoa, mau, size).stream().map(this::moTa).toList();
    }

    /** Thông tin một mẫu gửi cho AI: giá sau giảm, màu → size còn hàng, đặt trước, đánh giá. */
    public Map<String, Object> moTa(CuaHangDto.TheMau m) {
        Map<String, Object> x = new LinkedHashMap<>();
        x.put("ten", m.ten());
        x.put("thuongHieu", m.thuongHieu());
        x.put("loai", m.loaiSanPham());
        x.put("giaTu", m.giaTu());
        if (m.nhieuGia()) x.put("giaDen", m.giaDen());
        if (m.phanTramGiam() > 0) {
            x.put("giaGoc", m.giaGoc());
            x.put("phanTramGiam", m.phanTramGiam());
            x.put("chuongTrinh", m.tenChuongTrinh());
        }
        x.put("conHang", conHang(m.idSanPham()));
        if (m.datTruoc()) x.put("datTruoc", "Hết hàng, nhận đặt trước" + (m.ngayDuKienCoHang() != null ? " (dự kiến có " + m.ngayDuKienCoHang() + ")" : ""));
        if (m.soDanhGia() > 0) x.put("danhGia", m.diemDanhGia() + "/5 (" + m.soDanhGia() + " đánh giá)");
        return x;
    }

    /** Màu → các size còn hàng của một mẫu. */
    private Map<String, List<String>> conHang(Integer idSanPham) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        jdbc.query("SELECT ms.ten_mau_sac, kc.ten_kich_co FROM san_pham_chi_tiet s "
                + "JOIN mau_sac ms ON ms.id_mau_sac = s.id_mau_sac JOIN kich_co kc ON kc.id_kich_co = s.id_kich_co "
                + "WHERE s.id_san_pham = ? AND ISNULL(s.trang_thai_xoa, 0) = 0 AND s.so_luong_ton > 0 "
                + "ORDER BY ms.ten_mau_sac, kc.ten_kich_co", rs -> {
            out.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(rs.getString(2));
        }, idSanPham);
        return out;
    }

    List<Map<String, Object>> khuyenMai() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (PhieuGiamGiaDto p : hoaDon.phieuChoKhach()) {
            if (Boolean.FALSE.equals(p.getConHieuLuc())) continue;
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("ma", p.getMa());
            x.put("ten", p.getTen());
            Integer loai = p.getLoai();
            x.put("kieu", loai != null && loai == 0 ? "giảm theo %" : loai != null && loai == 2 ? "giảm phí ship" : "giảm số tiền");
            x.put("giaTri", p.getGiaTri());
            if (p.getGiamToiDa() != null) x.put("giamToiDa", p.getGiamToiDa());
            x.put("donToiThieu", p.getDonToiThieu());
            x.put("hetHan", p.getKetThuc());
            if (p.getMoTa() != null && !p.getMoTa().isBlank()) x.put("moTa", p.getMoTa());
            out.add(x);
        }
        return out;
    }
}
