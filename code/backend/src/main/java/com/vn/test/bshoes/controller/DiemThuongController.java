package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.DiemThuongDto;
import com.vn.test.bshoes.service.DiemThuongService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * UC-AD-60: nhân viên bán tại quầy xem điểm / hạng của khách đã chọn để cho khách dùng điểm.
 * Nằm dưới /api/hoa-don nên ApiAuthFilter canh bằng quyền màn "hoa-don" (Bán tại quầy).
 * Khách tự xem điểm của mình ở GET /api/khach/diem (KhachProfileController).
 */
@RestController
@RequestMapping("/api/hoa-don/diem-khach")
public class DiemThuongController {

    private final DiemThuongService service;

    public DiemThuongController(DiemThuongService service) {
        this.service = service;
    }

    @GetMapping("/{idKhachHang}")
    public DiemThuongDto cuaKhach(@PathVariable int idKhachHang) {
        return service.tongQuan(idKhachHang);
    }
}
