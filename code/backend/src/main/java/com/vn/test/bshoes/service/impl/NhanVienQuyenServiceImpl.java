package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.NhanVienQuyenDto;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.entity.VaiTro;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.security.HardcodedPermissions;
import com.vn.test.bshoes.service.NhanVienQuyenService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NhanVienQuyenServiceImpl implements NhanVienQuyenService {

    private final NhanVienRepository nhanVienRepository;

    public NhanVienQuyenServiceImpl(NhanVienRepository nhanVienRepository) {
        this.nhanVienRepository = nhanVienRepository;
    }

    private NhanVien require(int id) {
        NhanVien n = nhanVienRepository.findWithVaiTro(id);
        if (n == null) throw new IllegalArgumentException("Nhân viên không tồn tại.");
        return n;
    }

    private NhanVienQuyenDto toDto(NhanVien n) {
        NhanVienQuyenDto d = new NhanVienQuyenDto();
        d.setIdNhanVien(n.getId());
        d.setMa(n.getMaNhanVien());
        d.setTen(n.getTenNhanVien());
        VaiTro vt = n.getIdVaiTro();
        d.setVaiTro(vt != null ? vt.getTenVaiTro() : null);
        d.setIdVaiTro(vt != null ? vt.getId() : null);
        String maVaiTro = vt != null ? vt.getMaVaiTro() : null;
        boolean full = HardcodedPermissions.isFullAccess(maVaiTro);
        d.setToanQuyen(full);
        d.setQuyen(full ? List.of() : HardcodedPermissions.getPermissionsList(maVaiTro));
        return d;
    }

    @Override
    @Transactional(readOnly = true)
    public String quyenCsv(int idNhanVien) {
        VaiTro vt = require(idNhanVien).getIdVaiTro();
        return vt == null ? "" : HardcodedPermissions.getPermissionsCsv(vt.getMaVaiTro());
    }

    @Override
    @Transactional(readOnly = true)
    public List<NhanVienQuyenDto> bangQuyen() {
        return nhanVienRepository.findActive().stream().map(this::toDto).toList();
    }
}
