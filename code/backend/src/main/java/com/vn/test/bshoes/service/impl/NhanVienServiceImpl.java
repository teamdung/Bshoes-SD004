package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.VaiTroRepository;
import com.vn.test.bshoes.service.NhanVienQuyenService;
import com.vn.test.bshoes.service.NhanVienService;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

@Service
public class NhanVienServiceImpl implements NhanVienService {

    private final NhanVienRepository repo;
    private final VaiTroRepository vaiTroRepository;
    private final PasswordEncoder passwordEncoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
    private final NhanVienQuyenService quyenService;

    public NhanVienServiceImpl(NhanVienRepository repo, VaiTroRepository vaiTroRepository,
                               NhanVienQuyenService quyenService) {
        this.repo = repo;
        this.vaiTroRepository = vaiTroRepository;
        this.quyenService = quyenService;
    }

    private NhanVienDto toDto(NhanVien e) {
        return new NhanVienDto(
                e.getId(),
                e.getMaNhanVien(),
                e.getTenNhanVien(),
                e.getTaiKhoan(),
                e.getEmail(),
                e.getSoDienThoai(),
                e.getCccd(),
                e.getChucVu(),
                e.getGioiTinh(),
                e.getIdVaiTro() != null ? e.getIdVaiTro().getTenVaiTro() : null,
                e.getTrangThai(),
                e.getIdVaiTro() != null ? e.getIdVaiTro().getId() : null,
                null
        );
    }

    /**
     * Vai trÃƒÂ² lÃƒÂ  nguÃ¡Â»â€œn sÃ¡Â»Â± thÃ¡ÂºÂ­t duy nhÃ¡ÂºÂ¥t cho chÃ¡Â»Â©c vÃ¡Â»Â¥. Form nhÃƒÂ¢n viÃƒÂªn trÃ†Â°Ã¡Â»â€ºc Ã„â€˜ÃƒÂ¢y cÃƒÂ³ thÃƒÂªm
     * mÃ¡Â»â„¢t ÃƒÂ´ text "ChÃ¡Â»Â©c vÃ¡Â»Â¥" tÃ¡Â»Â± do bÃƒÂªn cÃ¡ÂºÂ¡nh dropdown vai trÃƒÂ², nÃƒÂªn hai trÃ†Â°Ã¡Â»Âng cÃƒÂ¹ng nghÃ„Â©a
     * dÃ¡Â»â€¦ lÃ¡Â»â€¡ch nhau. Nay chÃ¡Â»â€° cÃƒÂ²n dropdown, vÃƒÂ  chuc_vu Ã„â€˜Ã†Â°Ã¡Â»Â£c suy ra tÃ¡Â»Â« tÃƒÂªn vai trÃƒÂ² Ã„â€˜Ã¡Â»Æ’ cÃ¡Â»â„¢t
     * cÃ…Â© trong DB vÃ¡ÂºÂ«n nhÃ¡ÂºÂ¥t quÃƒÂ¡n.
     */
    private void applyVaiTro(NhanVienDto dto, NhanVien e) {
        if (dto.getIdVaiTro() != null) {
            e.setIdVaiTro(vaiTroRepository.findById(dto.getIdVaiTro()).orElse(null));
        } else {
            e.setIdVaiTro(null);
        }
        e.setChucVu(e.getIdVaiTro() != null ? e.getIdVaiTro().getTenVaiTro() : null);
    }

    // The three reads below are @Transactional(readOnly = true) AND use the
    // fetch-join queries: toDto() dereferences the LAZY idVaiTro proxy, and with
    // spring.jpa.open-in-view=false that blew up outside a session
    // (LazyInitializationException -> 500 on GET /api/nhan-vien).
    @Override
    @Transactional(readOnly = true)
    public List<NhanVienDto> findAll() {
        return repo.findActive().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public NhanVienDto findById(int id) {
        NhanVien e = repo.findWithVaiTro(id);
        return e != null ? toDto(e) : null;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NhanVienDto> search(String ten, String gioiTinh) {
        String gt = StringUtils.hasText(gioiTinh) ? gioiTinh : "all";
        return repo.search(ten, gt).stream().map(this::toDto).toList();
    }

    /**
     * TÃƒÂ i khoÃ¡ÂºÂ£n phÃ¡ÂºÂ£i lÃƒÂ  duy nhÃ¡ÂºÂ¥t Ã¢â‚¬â€ cÃ¡Â»â„¢t tai_khoan KHÃƒâ€NG cÃƒÂ³ rÃƒÂ ng buÃ¡Â»â„¢c unique trong DDL,
     * vÃƒÂ  findByTaiKhoanAndMatKhau() sÃ¡ÂºÂ½ trÃ¡ÂºÂ£ vÃ¡Â»Â mÃ¡Â»â„¢t bÃ¡ÂºÂ£n ghi bÃ¡ÂºÂ¥t kÃ¡Â»Â³ nÃ¡ÂºÂ¿u cÃƒÂ³ trÃƒÂ¹ng, tÃ¡Â»Â©c lÃƒÂ 
     * Ã„â€˜Ã„Æ’ng nhÃ¡ÂºÂ­p vÃƒÂ o nhÃ¡ÂºÂ§m ngÃ†Â°Ã¡Â»Âi. ChÃ¡Â»â€° chÃ¡ÂºÂ·n Ã„â€˜Ã†Â°Ã¡Â»Â£c Ã¡Â»Å¸ Ã„â€˜ÃƒÂ¢y.
     *
     * TrÃ†Â°Ã¡Â»â€ºc Ã„â€˜ÃƒÂ¢y existsByTaiKhoan() cÃƒÂ³ trong repository nhÃ†Â°ng khÃƒÂ´ng nÃ†Â¡i nÃƒÂ o gÃ¡Â»Âi. ViÃ¡Â»â€¡c
     * inspector cho phÃƒÂ©p "TÃ¡ÂºÂ¡o mÃ¡Â»â€ºi" tÃ¡Â»Â« mÃ¡Â»â„¢t nhÃƒÂ¢n viÃƒÂªn Ã„â€˜ang chÃ¡Â»Ân khiÃ¡ÂºÂ¿n trÃƒÂ¹ng tÃƒÂ i khoÃ¡ÂºÂ£n
     * trÃ¡Â»Å¸ thÃƒÂ nh thao tÃƒÂ¡c mÃ¡Â»â„¢t-cÃƒÂº-nhÃ¡ÂºÂ¥p, nÃƒÂªn bÃ¡Â»Â trÃ¡Â»â€˜ng chÃ¡Â»â€” nÃƒÂ y khÃƒÂ´ng cÃƒÂ²n chÃ¡ÂºÂ¥p nhÃ¡ÂºÂ­n Ã„â€˜Ã†Â°Ã¡Â»Â£c.
     */
    private void kiemTraTaiKhoanTrung(String taiKhoan, Integer idHienTai) {
        if (!StringUtils.hasText(taiKhoan)) return;
        NhanVien trung = repo.findByTaiKhoan(taiKhoan);
        if (trung != null && !Objects.equals(trung.getId(), idHienTai)) {
            throw new IllegalArgumentException("TÃƒÂ i khoÃ¡ÂºÂ£n \"" + taiKhoan + "\" Ã„â€˜ÃƒÂ£ tÃ¡Â»â€œn tÃ¡ÂºÂ¡i, chÃ¡Â»Ân tÃƒÂªn khÃƒÂ¡c");
        }
    }

    @Override
    @Transactional
    public NhanVienDto create(NhanVienDto dto) {
        kiemTraTaiKhoanTrung(dto.getTaiKhoan(), null);
        NhanVien e = new NhanVien();
        e.setTenNhanVien(dto.getTen());
        e.setTaiKhoan(dto.getTaiKhoan());
        e.setEmail(dto.getEmail());
        e.setSoDienThoai(dto.getSdt());
        e.setCccd(dto.getCccd());
        e.setGioiTinh(dto.getGioiTinh());
        e.setMatKhau(passwordEncoder.encode(dto.getMatKhau()));
        e.setTrangThai(dto.getTrangThai() == null ? Boolean.TRUE : dto.getTrangThai());
        e.setTrangThaiXoa(false);
        applyVaiTro(dto, e);
        e = repo.save(e);
        e.setMaNhanVien("NV" + e.getId());
        e = repo.save(e);
        // KhÃƒÂ´ng cÃƒÂ³ bÃ†Â°Ã¡Â»â€ºc nÃƒÂ y thÃƒÂ¬ NV mÃ¡Â»â€ºi cÃƒÂ³ 0 dÃƒÂ²ng trong nhan_vien_quyen -> Ã„â€˜Ã„Æ’ng nhÃ¡ÂºÂ­p vÃƒÂ o
        // khÃƒÂ´ng thÃ¡ÂºÂ¥y mÃƒÂ n nÃƒÂ o. VÃ¡ÂºÂ­t chÃ¡ÂºÂ¥t hÃƒÂ³a bÃ¡Â»â„¢ quyÃ¡Â»Ân mÃ¡ÂºÂ·c Ã„â€˜Ã¡Â»â€¹nh cÃ¡Â»Â§a vai trÃƒÂ² ngay khi tÃ¡ÂºÂ¡o.
        quyenService.apTemplate(e.getId());
        return toDto(e);
    }

    @Override
    @Transactional
    public NhanVienDto update(NhanVienDto dto) {
        kiemTraTaiKhoanTrung(dto.getTaiKhoan(), dto.getId());
        NhanVien e = repo.findById(dto.getId()).orElseThrow();
        Integer vaiTroCu = e.getIdVaiTro() != null ? e.getIdVaiTro().getId() : null;
        e.setTenNhanVien(dto.getTen());
        e.setTaiKhoan(dto.getTaiKhoan());
        e.setEmail(dto.getEmail());
        e.setSoDienThoai(dto.getSdt());
        e.setCccd(dto.getCccd());
        e.setGioiTinh(dto.getGioiTinh());
        if (org.springframework.util.StringUtils.hasText(dto.getMatKhau())) e.setMatKhau(passwordEncoder.encode(dto.getMatKhau()));
        if (dto.getTrangThai() != null) e.setTrangThai(dto.getTrangThai());
        applyVaiTro(dto, e);
        e = repo.save(e);
        // Ã„ÂÃ¡Â»â€¢i vai trÃƒÂ² = Ã„â€˜Ã¡Â»â€¢i hÃ¡ÂºÂ³n bÃ¡Â»â„¢ quyÃ¡Â»Ân: xÃƒÂ³a rows cÃ…Â©, chÃƒÂ©p template vai trÃƒÂ² mÃ¡Â»â€ºi.
        // PhÃ¡ÂºÂ§n mÃ¡Â»Å¸ rÃ¡Â»â„¢ng riÃƒÂªng cÃ¡Â»Â§a vai trÃƒÂ² cÃ…Â© mÃ¡ÂºÂ¥t, cÃƒÂ³ chÃ¡Â»Â§ ÃƒÂ½ (xem spec 2026-07-17).
        Integer vaiTroMoi = e.getIdVaiTro() != null ? e.getIdVaiTro().getId() : null;
        if (!Objects.equals(vaiTroCu, vaiTroMoi)) {
            quyenService.apTemplate(e.getId());
        }
        return toDto(e);
    }

    @Override
    @Transactional
    public void delete(int id) {
        NhanVien e = repo.findById(id).orElseThrow();
        e.setTrangThaiXoa(true);
        repo.save(e);
    }
}


