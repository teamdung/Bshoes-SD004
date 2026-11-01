package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.DanhGiaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;

/**
 * Đánh giá sản phẩm (UC-AD-44).
 * <ul>
 *   <li>/api/khach/danh-gia/** — khách (công khai ở ApiAuthFilter nên tự đòi token khách; id khách lấy từ phiên).</li>
 *   <li>GET /api/san-pham/{id}/danh-gia, /api/san-pham/danh-gia/tong-hop — công khai cho storefront.</li>
 *   <li>/api/danh-gia/** — quản trị (quyền màn Sản Phẩm, xem ScreenPermissions).</li>
 * </ul>
 */
@RestController
public class DanhGiaController {

    /** Ảnh đánh giá: JPG / PNG / WebP dưới 1MB (giao diện đã thu nhỏ ảnh trước khi gửi). */
    static final long TOI_DA_BYTE = 1_048_576L;
    private static final String SESSION = "bshoes.session";

    private final DanhGiaService service;
    private final SessionRegistry sessions;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public DanhGiaController(DanhGiaService service, SessionRegistry sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    private ResponseEntity<?> asKhach(String token, IntFunction<Object> action) {
        SessionRegistry.KhachSession s = sessions.getKhach(token);
        if (s == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "message", "Bạn cần đăng nhập để đánh giá sản phẩm"));
        }
        return ResponseEntity.ok(action.apply(s.idKhachHang()));
    }

    // ---- khách ----

    /** Các dòng hàng của đơn Hoàn thành kèm đánh giá đã gửi (null = chưa đánh giá). */
    @GetMapping("/api/khach/danh-gia/cua-toi")
    public ResponseEntity<?> cuaToi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        return asKhach(token, service::dongCuaToi);
    }

    @PostMapping("/api/khach/danh-gia")
    public ResponseEntity<?> gui(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                 @RequestBody DanhGiaService.GuiRequest req) {
        return asKhach(token, id -> service.gui(id, req));
    }

    @PostMapping(value = "/api/khach/danh-gia/anh", consumes = "multipart/form-data")
    public ResponseEntity<?> anh(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                 @RequestParam("file") MultipartFile file) {
        return asKhach(token, id -> Map.of("url", luuAnh(file)));
    }

    // ---- công khai ----

    @GetMapping("/api/san-pham/{idSanPham}/danh-gia")
    public DanhGiaService.TomTat theoSanPham(@PathVariable int idSanPham,
                                             @RequestParam(required = false) Integer soSao,
                                             @RequestParam(defaultValue = "false") boolean coAnh) {
        return service.theoSanPham(idSanPham, soSao, coAnh);
    }

    @GetMapping("/api/san-pham/danh-gia/tong-hop")
    public List<DanhGiaService.TongHop> tongHop() {
        return service.tongHop();
    }

    // ---- quản trị ----

    public record AnRequest(Boolean an, String lyDo) {
    }

    public record TraLoiRequest(String noiDung) {
    }

    @GetMapping("/api/danh-gia")
    public List<DanhGiaService.DanhGiaQl> tatCa() {
        return service.tatCa();
    }

    @PutMapping("/api/danh-gia/{id}/an")
    public DanhGiaService.DanhGiaQl an(@PathVariable int id, @RequestBody AnRequest req) {
        return service.an(id, Boolean.TRUE.equals(req.an()), req.lyDo());
    }

    @PutMapping("/api/danh-gia/{id}/tra-loi")
    public DanhGiaService.DanhGiaQl traLoi(@PathVariable int id, @RequestBody TraLoiRequest req,
                                           @RequestAttribute(name = SESSION, required = false) SessionRegistry.Session s) {
        return service.traLoi(id, req.noiDung(), s != null && s.ten() != null ? s.ten() : "BShoes");
    }

    // ---- ảnh ----

    /** Kiểu ảnh theo chữ ký đầu tệp (không tin Content-Type do trình duyệt gửi); null = không phải ảnh hợp lệ. */
    public static String duoiAnh(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return ".jpg";
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return ".png";
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return ".webp";
        return null;
    }

    private String luuAnh(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Chưa chọn ảnh.");
        if (file.getSize() >= TOI_DA_BYTE) throw new IllegalArgumentException("Ảnh đánh giá phải nhỏ hơn 1MB.");
        try {
            byte[] b = file.getBytes();
            String duoi = duoiAnh(b);
            if (duoi == null) throw new IllegalArgumentException("Chỉ nhận ảnh JPG, PNG hoặc WebP.");
            Path dir = Path.of(uploadDir);
            Files.createDirectories(dir);
            String ten = "dg-" + UUID.randomUUID() + duoi;
            Files.write(dir.resolve(ten), b);
            return "/api/uploads/" + ten;
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được ảnh", e);
        }
    }
}
