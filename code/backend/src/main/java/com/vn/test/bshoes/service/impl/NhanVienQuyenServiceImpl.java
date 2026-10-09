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
        return nhanVienRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nhân viên không tồn tại."));
    }

    private NhanVienQuyenDto toDto(NhanVien n) {
        NhanVienQuyenDto d = new NhanVienQuyenDto();
        d.setIdNhanVien(n.getId());
        d.setMa(n.getMaNhanVien());
        d.setTen(n.getTenNhanVien());
        VaiTro vt = n.getIdVaiTro();
        d.setVaiTro(vt != null ? vt.getTenVaiTro() : null);
        d.setIdVaiTro(vt != null ? vt.getId() : null);
        String maVaiTro = vt != null ? vt.getMaVaiTro() : "";
        boolean full = "ADMIN".equals(maVaiTro);
        d.setToanQuyen(full);
        d.setQuyen(full ? List.of() : HardcodedPermissions.getPermissionsList(maVaiTro));
        return d;
    }

    @Override
    @Transactional(readOnly = true)
    public String quyenCsv(int idNhanVien) {
        NhanVien n = require(idNhanVien);
        VaiTro vt = n.getIdVaiTro();
        return vt == null ? "" : HardcodedPermissions.getPermissionsCsv(vt.getMaVaiTro());
    }

    @Override
    @Transactional(readOnly = true)
    public List<NhanVienQuyenDto> bangQuyen() {
        return nhanVienRepository.findAll().stream()
                .filter(n -> n.getTrangThaiXoa() == null || !n.getTrangThaiXoa())
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public NhanVienQuyenDto luuQuyen(int idNhanVien, List<String> manHinhs) {
        // Option B: hardcoded, cannot edit! Just return the hardcoded.
        return toDto(require(idNhanVien));
    }

    @Override
    @Transactional
    public NhanVienQuyenDto apTemplate(int idNhanVien) {
        // Option B: hardcoded, cannot edit! Just return the hardcoded.
        return toDto(require(idNhanVien));
    }
}
