package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.LoginResponse;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.service.AuthService;
import com.vn.test.bshoes.service.NhanVienQuyenService;
import com.vn.test.bshoes.service.PasswordHasher;
import com.vn.test.bshoes.service.TrangThaiTaiKhoan;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final NhanVienRepository nhanVienRepository;
    private final NhanVienQuyenService quyenService;

    public AuthServiceImpl(NhanVienRepository nhanVienRepository, NhanVienQuyenService quyenService) {
        this.nhanVienRepository = nhanVienRepository;
        this.quyenService = quyenService;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(String taiKhoan, String matKhau) {
        if (taiKhoan == null || matKhau == null) return null;
        NhanVien n = nhanVienRepository.findWithVaiTroByTaiKhoan(taiKhoan.trim());
        if (n == null || !PasswordHasher.matches(matKhau, n.getMatKhau())) return null;
        // Nhân viên đã xóa hoặc bị khóa không được đăng nhập.
        if (Boolean.TRUE.equals(n.getTrangThaiXoa()) || Boolean.FALSE.equals(n.getTrangThai())) return null;
        var vt = n.getIdVaiTro();
        return new LoginResponse(
                n.getId(),
                n.getMaNhanVien(),
                n.getTenNhanVien(),
                vt != null ? vt.getTenVaiTro() : null,
                vt != null ? vt.getId() : null,
                // Quyền suy ra từ ma_vai_tro (HardcodedPermissions). ADMIN -> "*",
                // useAuth tự giãn theo SCREENS.
                quyenService.quyenCsv(n.getId())
        );
    }

    @Override
    @Transactional(readOnly = true)
    public TrangThaiTaiKhoan trangThaiTaiKhoan(String taiKhoan) {
        NhanVien n = taiKhoan == null ? null : nhanVienRepository.findWithVaiTroByTaiKhoan(taiKhoan.trim());
        if (n == null || Boolean.TRUE.equals(n.getTrangThaiXoa())) return TrangThaiTaiKhoan.KHONG_TON_TAI;
        return Boolean.FALSE.equals(n.getTrangThai()) ? TrangThaiTaiKhoan.DA_TAT : TrangThaiTaiKhoan.HOAT_DONG;
    }
}
