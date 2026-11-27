package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.chat.ChatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * #203: box chat khách ↔ cửa hàng.
 * /api/chat/khach/** công khai (khách vãng lai xác định bằng khóa trình duyệt giữ; khách đăng nhập gửi kèm token).
 * /api/chat/nv/** cần đăng nhập nhân viên, quyền màn "chat" (ScreenPermissions).
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chat;
    private final SessionRegistry sessions;

    public ChatController(ChatService chat, SessionRegistry sessions) {
        this.chat = chat;
        this.sessions = sessions;
    }

    public record MoRequest(String khoa) {
    }

    public record GuiRequest(String khoa, String noiDung) {
    }

    // ------------------------------------------------------------------ khách

    @PostMapping("/khach/mo")
    public ChatService.ChoKhach mo(@RequestBody(required = false) MoRequest req,
                                   @RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = token == null ? null : sessions.getKhach(token);
        return chat.mo(req == null ? null : req.khoa(), s == null ? null : s.idKhachHang(), s == null ? null : s.ten());
    }

    @GetMapping("/khach/tin")
    public ChatService.ChoKhach tinKhach(@RequestParam String khoa, @RequestParam(defaultValue = "0") int sau) {
        return chat.tinChoKhach(khoa, sau);
    }

    @PostMapping("/khach/gui")
    public ChatService.TinNhan khachGui(@RequestBody GuiRequest req) {
        return chat.khachGui(req.khoa(), req.noiDung());
    }

    @PostMapping("/khach/goi-nhan-vien")
    public ChatService.ChoKhach goiNhanVien(@RequestBody MoRequest req) {
        return chat.goiNhanVien(req.khoa());
    }

    // ------------------------------------------------------------------ nhân viên

    private static int nv(SessionRegistry.Session s) {
        if (s == null || s.idNhanVien() == null) throw new IllegalStateException("Vui lòng đăng nhập.");
        return s.idNhanVien();
    }

    @GetMapping("/nv/cuoc")
    public List<ChatService.DongCuocChat> danhSach(@RequestParam(defaultValue = "false") boolean caDaDong,
                                                   @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return chat.danhSach(nv(s), caDaDong);
    }

    /** Chấm đỏ ở menu Chat — không tính là nhân viên đang mở màn Chat. */
    @GetMapping("/nv/dem")
    public Map<String, Object> dem() {
        return Map.of("canXuLy", chat.demCanXuLy());
    }

    @GetMapping("/nv/cuoc/{id}/tin")
    public ChatService.ChoNhanVien tinNv(@PathVariable int id, @RequestParam(defaultValue = "0") int sau,
                                         @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return chat.tinChoNhanVien(id, sau, nv(s));
    }

    @PostMapping("/nv/cuoc/{id}/nhan")
    public ChatService.CuocChat nhan(@PathVariable int id,
                                     @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return chat.nhan(id, nv(s));
    }

    @PostMapping("/nv/cuoc/{id}/gui")
    public ChatService.TinNhan nvGui(@PathVariable int id, @RequestBody GuiRequest req,
                                     @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return chat.nvGui(id, nv(s), req.noiDung());
    }

    @PostMapping("/nv/cuoc/{id}/tra-ai")
    public ChatService.CuocChat traAi(@PathVariable int id,
                                      @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return chat.traAi(id, nv(s));
    }

    @PostMapping("/nv/cuoc/{id}/dong")
    public ChatService.CuocChat dong(@PathVariable int id,
                                     @RequestAttribute(name = "bshoes.session", required = false) SessionRegistry.Session s) {
        return chat.dong(id, nv(s));
    }
}
