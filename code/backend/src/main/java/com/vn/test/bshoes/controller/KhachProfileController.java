package com.vn.test.bshoes.controller;

import com.vn.test.bshoes.dto.DiaChiDto;
import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.security.ApiAuthFilter;
import com.vn.test.bshoes.security.SessionRegistry;
import com.vn.test.bshoes.service.DiaChiService;
import com.vn.test.bshoes.service.KhachHangService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/khach")
public class KhachProfileController {

    private final KhachHangService khachService;
    private final DiaChiService diaChiService;
    private final SessionRegistry sessions;

    public KhachProfileController(KhachHangService khachService, DiaChiService diaChiService, SessionRegistry sessions) {
        this.khachService = khachService;
        this.diaChiService = diaChiService;
        this.sessions = sessions;
    }

    private SessionRegistry.KhachSession getSession(String token) {
        return sessions.getKhach(token);
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                           @RequestBody KhachHangDto dto) {
        SessionRegistry.KhachSession s = getSession(token);
        if (s == null) return ResponseEntity.status(401).build();
        dto.setId(s.idKhachHang());
        return ResponseEntity.ok(khachService.update(dto));
    }

    @GetMapping("/dia-chi")
    public ResponseEntity<?> getDiaChi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token) {
        SessionRegistry.KhachSession s = getSession(token);
        if (s == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(diaChiService.findByKhachHang(s.idKhachHang()));
    }

    @PostMapping("/dia-chi")
    public ResponseEntity<?> addDiaChi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                       @RequestBody DiaChiDto dto) {
        SessionRegistry.KhachSession s = getSession(token);
        if (s == null) return ResponseEntity.status(401).build();
        dto.setIdKhachHang(s.idKhachHang());
        return ResponseEntity.ok(diaChiService.create(dto));
    }

    @PutMapping("/dia-chi/{id}")
    public ResponseEntity<?> updateDiaChi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                          @PathVariable int id, @RequestBody DiaChiDto dto) {
        SessionRegistry.KhachSession s = getSession(token);
        if (s == null) return ResponseEntity.status(401).build();
        dto.setId(id);
        dto.setIdKhachHang(s.idKhachHang());
        return ResponseEntity.ok(diaChiService.update(id, dto));
    }
    
    @DeleteMapping("/dia-chi/{id}")
    public ResponseEntity<?> deleteDiaChi(@RequestHeader(value = ApiAuthFilter.TOKEN_HEADER, required = false) String token,
                                          @PathVariable int id) {
        SessionRegistry.KhachSession s = getSession(token);
        if (s == null) return ResponseEntity.status(401).build();
        diaChiService.delete(id);
        return ResponseEntity.ok().build();
    }
}
