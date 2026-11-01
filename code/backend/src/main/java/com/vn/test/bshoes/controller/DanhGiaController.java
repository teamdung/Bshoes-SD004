package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.DanhGiaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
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

    private static final String SESSION = "bshoes.session";

    private final DanhGiaService service;
    private final SessionRegistry sessions;
    private final com.vn.test.bshoes.service.TepTaiLenService tep;

    public DanhGiaController(DanhGiaService service, SessionRegistry sessions, com.vn.test.bshoes.service.TepTaiLenService tep) {
        this.service = service;
        this.sessions = sessions;
        this.tep = tep;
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
        // Ảnh JPG / PNG / WebP dưới 1MB (giao diện đã thu nhỏ trước khi gửi), xét theo chữ ký tệp.
        return asKhach(token, id -> Map.of("url", tep.luuAnh(file, "dg")));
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
}
