package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.LoginResponse;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.service.AuthService;
import com.vn.test.bshoes.service.NhanVienQuyenService;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final NhanVienRepository nhanVienRepository;
    private final NhanVienQuyenService quyenService;
    private final PasswordEncoder passwordEncoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();

    public AuthServiceImpl(NhanVienRepository nhanVienRepository, NhanVienQuyenService quyenService) {
        this.nhanVienRepository = nhanVienRepository;
        this.quyenService = quyenService;
    }

    @Override
    @Transactional(readOnly = true)
        public LoginResponse login(String taiKhoan, String matKhau) {
        NhanVien n = nhanVienRepository.findByTaiKhoan(taiKhoan);
        if (n == null || !passwordEncoder.matches(matKhau, n.getMatKhau())) return null;
        var vt = n.getIdVaiTro();
        return new LoginResponse(
                n.getId(),
                n.getMaNhanVien(),
                n.getTenNhanVien(),
                vt != null ? vt.getTenVaiTro() : null,
                vt != null ? vt.getId() : null,
                // QuyÃ¡Â»Ân hiÃ¡Â»â€¡u lÃ¡Â»Â±c cÃ¡Â»Â§a CHÃƒÂNH nhÃƒÂ¢n viÃƒÂªn nÃƒÂ y (rows nhan_vien_quyen), khÃƒÂ´ng phÃ¡ÂºÂ£i
                // template cÃ¡Â»Â§a vai trÃƒÂ². ADMIN -> "*", useAuth tÃ¡Â»Â± giÃƒÂ£n theo SCREENS.
                quyenService.quyenCsv(n.getId())
        );
    }
}


