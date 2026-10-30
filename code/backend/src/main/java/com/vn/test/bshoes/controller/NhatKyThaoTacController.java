package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.NhatKyThaoTacDto;
import com.vn.test.bshoes.service.NhatKyThaoTacService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * UC-AD-66: API tra cứu nhật ký thao tác nhân viên.
 * Được bảo vệ bởi quyền màn "he-thong" trong {@link com.vn.test.bshoes.security.ScreenPermissions}.
 */
@RestController
@RequestMapping("/api/nhat-ky-thao-tac")
public class NhatKyThaoTacController {

    private final NhatKyThaoTacService service;

    public NhatKyThaoTacController(NhatKyThaoTacService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Page<NhatKyThaoTacDto>> timKiem(
            @RequestParam(value = "hanhDong", required = false) String hanhDong,
            @RequestParam(value = "nguoiThaoTac", required = false) String nguoiThaoTac,
            @RequestParam(value = "tuKhoa", required = false) String tuKhoa,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        return ResponseEntity.ok(service.timKiem(hanhDong, nguoiThaoTac, tuKhoa, page, size));
    }

    @GetMapping("/hanh-dong")
    public ResponseEntity<List<Map<String, String>>> danhSachHanhDong() {
        return ResponseEntity.ok(service.danhSachHanhDong());
    }
}
