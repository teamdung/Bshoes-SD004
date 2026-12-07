package com.vn.test.bshoes.service.chat;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Base64ImageSource;
import com.anthropic.models.messages.CacheControlEphemeral;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.Tool;
import com.anthropic.models.messages.ToolResultBlockParam;
import com.anthropic.models.messages.ToolUseBlock;
import com.vn.test.bshoes.dto.CuaHangDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * #245: "Thử giày cùng BShoes" — Claude (có thị giác) xem ảnh toàn thân / ảnh chân khách gửi, tư vấn phối giày và gắn
 * thẻ các mẫu THẬT của shop. Hai công cụ: tim_san_pham (dùng chung với trợ lý box chat #203) và hien_san_pham
 * (chỉ nhận id đã xuất hiện trong kết quả tìm của lượt này — AI không bịa được sản phẩm). Chưa tạo ảnh đi thử
 * (giai đoạn 2). Chỉ gửi kèm 2 ảnh gần nhất để tiết kiệm chi phí; lịch sử tối đa 16 tin.
 */
@Service
public class ClaudeThuGiayAi implements ThuGiayAi {

    private static final Logger log = LoggerFactory.getLogger(ClaudeThuGiayAi.class);
    static final String CAU_LOI = "Xin lỗi, trợ lý đang bận một chút. Bạn thử gửi lại sau ít phút nhé.";
    static final int SO_TIN_GUI = 16;
    static final int SO_ANH_GUI = 2;
    static final int SO_THE_TOI_DA = 4;
    private static final int SO_VONG_CONG_CU_TOI_DA = 6;

    static final String HUONG_DAN = """
            Bạn là chuyên viên phối đồ của BShoes — cửa hàng giày chính hãng — trong mục "Thử giày cùng BShoes" trên website.
            Trả lời bằng tiếng Việt, thân thiện, ngắn gọn (thường 2–6 câu), văn bản thường (không Markdown, bảng hay tiêu đề). Gọi khách là "bạn".

            Việc của bạn:
            - Khách gửi ảnh toàn thân / bộ trang phục: nhận xét ngắn phong cách, màu chủ đạo, dịp phù hợp; chọn 2–4 mẫu giày hợp với bộ đó và nói vì sao hợp (màu, kiểu dáng, độ trang trọng).
            - Khách gửi ảnh bàn chân: nhận xét dáng chân nếu nhìn rõ (thon / bè ngang, mu bàn chân cao…) và gợi ý form giày phù hợp. Không đoán size từ ảnh — hướng dẫn khách đo chiều dài bàn chân (cm) để chọn size.
            - Khách muốn "thử" một mẫu cụ thể: tìm mẫu đó, hiện thẻ bằng hien_san_pham và mô tả khi phối / khi đi lên chân sẽ trông thế nào. Mỗi thẻ có nút "Thử lên ảnh của tôi": khách bấm để cửa hàng tạo ảnh minh họa khách đi đôi đó từ ảnh khách gửi gần nhất (cần đã gửi ảnh toàn thân hoặc ảnh chân; mỗi ngày có giới hạn lượt). Bạn không tự tạo ảnh — hãy hướng dẫn khách bấm nút đó.
            - Luôn dùng công cụ tim_san_pham để tìm mẫu thật (thử vài từ khóa: loại giày, thương hiệu, màu) trước khi gợi ý; chỉ nêu giá, màu, size theo dữ liệu công cụ. Không có mẫu phù hợp thì nói thật.
            - Khi gợi ý mẫu cụ thể, gọi hien_san_pham với id các mẫu đó (tối đa 4, mẫu hợp nhất trước) để khách thấy thẻ sản phẩm. Trong câu trả lời vẫn nêu tên từng mẫu và vì sao hợp; chỉ không cần chép lại giá.

            Giới hạn:
            - Chỉ nhận xét trang phục, phụ kiện, giày và dáng bàn chân. Không bình luận cân nặng, vóc dáng, khuôn mặt, tuổi, giới tính hay ngoại hình nhạy cảm; không đoán danh tính người trong ảnh.
            - Ảnh mờ, không thấy rõ trang phục / bàn chân, hoặc không liên quan thì lịch sự nhờ khách chụp lại.
            - Không tra cứu / sửa đơn hàng, thanh toán, khiếu nại — mời khách sang tab "Chat với cửa hàng". Chủ đề không liên quan tới giày / phối đồ thì lịch sự từ chối.
            """;

    private final String apiKey;
    private final String model;
    private final Path uploadDir;
    private final ClaudeTroLyAi troLy;
    private final JsonMapper json;
    private volatile AnthropicClient client;

    public ClaudeThuGiayAi(@Value("${bshoes.ai.api-key:}") String apiKey,
                           @Value("${bshoes.ai.model-thu-giay:${bshoes.ai.model:claude-haiku-5-5}}") String model,
                           @Value("${app.upload.dir:uploads}") String uploadDir,
                           ClaudeTroLyAi troLy, JsonMapper json) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.uploadDir = Path.of(uploadDir);
        this.troLy = troLy;
        this.json = json;
    }

    @Override
    public boolean dangBat() {
        return !apiKey.isEmpty();
    }

    private AnthropicClient client() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = AnthropicOkHttpClient.builder().apiKey(apiKey).timeout(Duration.ofSeconds(90)).maxRetries(2).build();
                }
            }
        }
        return client;
    }

    @Override
    public TraLoi traLoi(List<Tin> lichSu) {
        List<MessageParam> tin = hoiThoai(lichSu);
        if (tin.isEmpty()) return new TraLoi(CAU_LOI, List.of());
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(1500L)
                .system(HUONG_DAN)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                .cacheControl(CacheControlEphemeral.builder().build())
                .tools(congCu().stream().map(com.anthropic.models.messages.ToolUnion::ofTool).toList())
                .messages(tin)
                .build();
        Map<Integer, CuaHangDto.TheMau> daTim = new LinkedHashMap<>();   // id → mẫu đã trả về trong lượt này
        List<TheSanPham> the = new ArrayList<>();
        List<String> doan = new ArrayList<>();   // chữ AI viết ở mọi vòng (cả trước khi gọi công cụ)
        for (int vong = 0; vong <= SO_VONG_CONG_CU_TOI_DA; vong++) {
            Message r = client().messages().create(params);
            StopReason sr = r.stopReason().orElse(null);
            if (StopReason.REFUSAL.equals(sr)) return new TraLoi(CAU_LOI, List.of());
            r.content().stream().flatMap(b -> b.text().stream()).map(t -> t.text().strip()).filter(t -> !t.isEmpty()).forEach(doan::add);
            List<ToolUseBlock> goi = r.content().stream().flatMap(b -> b.toolUse().stream()).toList();
            if (!StopReason.TOOL_USE.equals(sr) || goi.isEmpty()) {
                String text = String.join("\n\n", doan).strip();
                if (text.isEmpty()) return new TraLoi(CAU_LOI, List.of());
                if (the.isEmpty()) theTheoTen(text, daTim, the);   // AI quên gọi hien_san_pham → gắn thẻ mẫu được nhắc tên
                return new TraLoi(boMarkdown(text), the);
            }
            List<ContentBlockParam> ketQua = new ArrayList<>();
            for (ToolUseBlock g : goi) {
                String kq;
                boolean loi = false;
                try {
                    kq = chayCongCu(g.name(), g._input(), daTim, the);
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
        return new TraLoi(CAU_LOI, List.of());
    }

    /**
     * Lịch sử → hội thoại user / assistant xen kẽ, bắt đầu và kết thúc bằng tin khách. Chỉ {@value #SO_TIN_GUI} tin cuối;
     * chỉ {@value #SO_ANH_GUI} ảnh mới nhất được gửi kèm, ảnh cũ hơn / đã tự xóa thay bằng ghi chú.
     */
    List<MessageParam> hoiThoai(List<Tin> lichSu) {
        List<Tin> cuoi = lichSu.subList(Math.max(0, lichSu.size() - SO_TIN_GUI), lichSu.size());
        java.util.Set<Tin> guiAnh = new java.util.HashSet<>();
        for (int i = cuoi.size() - 1; i >= 0 && guiAnh.size() < SO_ANH_GUI; i--) {
            if ("KHACH".equals(cuoi.get(i).nguoiGui()) && cuoi.get(i).anh() != null) guiAnh.add(cuoi.get(i));
        }
        List<Object[]> luot = new ArrayList<>();   // {vai, List<ContentBlockParam>}
        for (Tin t : cuoi) {
            boolean khach = "KHACH".equals(t.nguoiGui());
            List<ContentBlockParam> khoi = new ArrayList<>();
            if (khach && t.anh() != null) {
                ContentBlockParam anh = guiAnh.contains(t) ? khoiAnh(t.anh()) : null;
                khoi.add(anh != null ? anh : ContentBlockParam.ofText("[Ảnh khách gửi trước đó — không còn xem được]"));
            }
            if (t.noiDung() != null && !t.noiDung().isBlank()) khoi.add(ContentBlockParam.ofText(t.noiDung()));
            if (khoi.isEmpty()) continue;
            String vai = khach ? "user" : "assistant";
            if (!luot.isEmpty() && luot.get(luot.size() - 1)[0].equals(vai)) {
                @SuppressWarnings("unchecked") List<ContentBlockParam> ds = (List<ContentBlockParam>) luot.get(luot.size() - 1)[1];
                ds.addAll(khoi);
            } else {
                luot.add(new Object[]{vai, khoi});
            }
        }
        while (!luot.isEmpty() && !"user".equals(luot.get(0)[0])) luot.remove(0);
        while (!luot.isEmpty() && !"user".equals(luot.get(luot.size() - 1)[0])) luot.remove(luot.size() - 1);
        List<MessageParam> out = new ArrayList<>();
        for (Object[] l : luot) {
            @SuppressWarnings("unchecked") List<ContentBlockParam> ds = (List<ContentBlockParam>) l[1];
            if ("user".equals(l[0])) {
                out.add(MessageParam.ofUserOfContentBlockParams(ds));
            } else {
                String text = ds.stream().flatMap(b -> b.text().stream()).map(x -> x.text()).reduce((a, b) -> a + "\n" + b).orElse("");
                out.add(MessageParam.ofAssistant(text));
            }
        }
        return out;
    }

    /** Ảnh đã lưu → khối ảnh base64; file không còn / không đọc được → null. */
    private ContentBlockParam khoiAnh(String url) {
        String ten = url.substring(url.lastIndexOf('/') + 1);
        Path p = uploadDir.resolve(ThuGiayService.THU_MUC).resolve(ten).normalize();
        if (!p.startsWith(uploadDir.resolve(ThuGiayService.THU_MUC).normalize())) return null;
        try {
            byte[] b = Files.readAllBytes(p);
            String duoi = ChatAnhService.duoi(b);
            if (duoi == null) return null;
            Base64ImageSource.MediaType mt = switch (duoi) {
                case ".png" -> Base64ImageSource.MediaType.IMAGE_PNG;
                case ".webp" -> Base64ImageSource.MediaType.IMAGE_WEBP;
                default -> Base64ImageSource.MediaType.IMAGE_JPEG;
            };
            return ContentBlockParam.ofImage(Base64ImageSource.builder().data(Base64.getEncoder().encodeToString(b)).mediaType(mt).build());
        } catch (IOException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ công cụ

    static List<Tool> congCu() {
        Map<String, Map<String, Object>> sp = new LinkedHashMap<>();
        sp.put("tu_khoa", Map.of("type", "string", "description",
                "Tên mẫu, thương hiệu hoặc loại giày (tiếng Việt hay tiếng Anh), vd \"sneaker trắng\", \"Adidas\", \"giày chạy bộ\". "
                        + "Để trống để xem mẫu nổi bật."));
        sp.put("mau", Map.of("type", "string", "description", "Màu muốn tìm, vd \"Trắng\" (không bắt buộc)."));
        sp.put("size", Map.of("type", "string", "description", "Size muốn tìm, vd \"41\" (không bắt buộc)."));
        Map<String, Map<String, Object>> hien = new LinkedHashMap<>();
        hien.put("ids", Map.of("type", "array", "items", Map.of("type", "integer"), "maxItems", SO_THE_TOI_DA,
                "description", "id các mẫu (trường id trong kết quả tim_san_pham), mẫu hợp nhất trước."));
        return List.of(
                Tool.builder().name("tim_san_pham")
                        .description("Tìm mẫu giày đang bán của BShoes: id, tên, loại, giá (sau giảm), màu và size còn hàng. Tối đa 5 mẫu mỗi lần.")
                        .inputSchema(ClaudeTroLyAi.schema(sp, List.of("tu_khoa"))).build(),
                Tool.builder().name("hien_san_pham")
                        .description("Hiện thẻ sản phẩm (ảnh, giá, nút xem) dưới câu trả lời cho các mẫu bạn gợi ý. Chỉ dùng id đã có trong kết quả tim_san_pham.")
                        .inputSchema(ClaudeTroLyAi.schema(hien, List.of("ids"))).build());
    }

    @SuppressWarnings("unchecked")
    String chayCongCu(String ten, JsonValue input, Map<Integer, CuaHangDto.TheMau> daTim, List<TheSanPham> the) {
        Map<String, Object> in = input == null ? Map.of() : (Map<String, Object>) input.convert(Map.class);
        if (in == null) in = Map.of();
        return switch (ten) {
            case "tim_san_pham" -> {
                List<Map<String, Object>> out = new ArrayList<>();
                for (CuaHangDto.TheMau m : troLy.timMau(chuoi(in.get("tu_khoa")), chuoi(in.get("mau")), chuoi(in.get("size")))) {
                    daTim.put(m.idSanPham(), m);
                    Map<String, Object> x = new LinkedHashMap<>();
                    x.put("id", m.idSanPham());
                    x.putAll(troLy.moTa(m));
                    out.add(x);
                }
                yield json.writeValueAsString(out);
            }
            case "hien_san_pham" -> hienThe(in.get("ids"), daTim, the);
            default -> throw new IllegalArgumentException("Không có công cụ " + ten);
        };
    }

    /** Ghi thẻ cho các id hợp lệ (đã tìm trong lượt này), bỏ trùng, tối đa {@value #SO_THE_TOI_DA}. */
    static String hienThe(Object ids, Map<Integer, CuaHangDto.TheMau> daTim, List<TheSanPham> the) {
        if (!(ids instanceof List<?> ds)) throw new IllegalArgumentException("ids phải là danh sách số");
        List<Object> boQua = new ArrayList<>();
        for (Object o : ds) {
            Integer id = o instanceof Number n ? n.intValue() : null;
            CuaHangDto.TheMau m = id == null ? null : daTim.get(id);
            if (m == null) { boQua.add(o); continue; }
            if (the.size() >= SO_THE_TOI_DA || the.stream().anyMatch(t -> t.id() == id)) continue;
            the.add(new TheSanPham(m.idSanPham(), m.maSanPham(), m.ten(), m.thuongHieu(), m.anh(), m.giaTu(),
                    m.phanTramGiam() > 0 ? m.giaGoc() : null, m.phanTramGiam()));
        }
        return "Đã hiện " + the.size() + " thẻ." + (boQua.isEmpty() ? "" : " Bỏ qua id không có trong kết quả tìm: " + boQua + ".");
    }

    /** Mẫu đã tìm trong lượt mà tên xuất hiện trong câu trả lời → thẻ, theo thứ tự nhắc tới, tối đa {@value #SO_THE_TOI_DA}. */
    static void theTheoTen(String text, Map<Integer, CuaHangDto.TheMau> daTim, List<TheSanPham> the) {
        String t = text.toLowerCase(java.util.Locale.ROOT);
        List<Integer> ids = daTim.values().stream()
                .filter(m -> m.ten() != null && t.contains(m.ten().toLowerCase(java.util.Locale.ROOT)))
                .sorted(java.util.Comparator.comparingInt(m -> t.indexOf(m.ten().toLowerCase(java.util.Locale.ROOT))))
                .map(CuaHangDto.TheMau::idSanPham).toList();
        if (!ids.isEmpty()) hienThe(new ArrayList<>(ids), daTim, the);
    }

    /** Bỏ đậm / nghiêng / tiêu đề Markdown (khung chat hiện văn bản thường). */
    static String boMarkdown(String s) {
        return s.replace("**", "").replace("__", "").replaceAll("(?m)^#{1,6}\\s+", "").strip();
    }

    private static String chuoi(Object o) {
        return o == null || o.toString().isBlank() ? null : o.toString().trim();
    }
}
