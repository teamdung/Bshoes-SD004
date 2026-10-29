package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.VaiTroRepository;
import com.vn.test.bshoes.service.NhanVienService;
import com.vn.test.bshoes.service.PasswordHasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class NhanVienServiceImpl implements NhanVienService {

    private final NhanVienRepository repo;
    private final VaiTroRepository vaiTroRepository;

    private com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setNhatKyThaoTacService(com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService) {
        this.nhatKyThaoTacService = nhatKyThaoTacService;
    }

    public NhanVienServiceImpl(NhanVienRepository repo, VaiTroRepository vaiTroRepository) {
        this.repo = repo;
        this.vaiTroRepository = vaiTroRepository;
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
     * Vai trò là nguồn sự thật duy nhất cho chức vụ. Form nhân viên trước đây có thêm
     * một ô text "Chức vụ" tự do bên cạnh dropdown vai trò, nên hai trường cùng nghĩa
     * dễ lệch nhau. Nay chỉ còn dropdown, và chuc_vu được suy ra từ tên vai trò để cột
     * cũ trong DB vẫn nhất quán.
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
     * Tài khoản phải là duy nhất: đăng nhập tìm nhân viên theo tai_khoan, nên hai người
     * trùng tài khoản thì một trong hai không bao giờ đăng nhập được. CSDL có
     * UQ_nhan_vien_tai_khoan, nhưng chặn ở đây để trả thông báo dễ hiểu thay vì lỗi SQL.
     *
     * Inspector cho phép "Tạo mới" từ một nhân viên đang chọn, khiến trùng tài khoản
     * trở thành thao tác một-cú-nhấp, nên bỏ trống chỗ này không còn chấp nhận được.
     */
    private void kiemTraTaiKhoanTrung(String taiKhoan, Integer idHienTai) {
        if (!StringUtils.hasText(taiKhoan)) return;
        NhanVien trung = repo.findByTaiKhoan(taiKhoan);
        if (trung != null && !Objects.equals(trung.getId(), idHienTai)) {
            throw new IllegalArgumentException("Tài khoản \"" + taiKhoan + "\" đã tồn tại, chọn tên khác");
        }
    }

    @Override
    @Transactional
    public NhanVienDto create(NhanVienDto dto) {
        if (!StringUtils.hasText(dto.getMatKhau())) {
            throw new IllegalArgumentException("Nhập mật khẩu cho nhân viên mới");
        }
        kiemTraTaiKhoanTrung(dto.getTaiKhoan(), null);
        NhanVien e = new NhanVien();
        e.setTenNhanVien(dto.getTen());
        e.setTaiKhoan(dto.getTaiKhoan());
        e.setEmail(dto.getEmail());
        e.setSoDienThoai(dto.getSdt());
        e.setCccd(dto.getCccd());
        e.setGioiTinh(dto.getGioiTinh());
        e.setMatKhau(PasswordHasher.hash(dto.getMatKhau()));
        e.setTrangThai(dto.getTrangThai() == null ? Boolean.TRUE : dto.getTrangThai());
        e.setTrangThaiXoa(false);
        applyVaiTro(dto, e);
        // ma_nhan_vien và ngay_tao_ma / ngay_cap_nhat NOT NULL: Hibernate gửi NULL tường minh
        // nên DEFAULT của CSDL không áp dụng. Mã tạm duy nhất, đổi thành NV<id> khi có id.
        Instant now = Instant.now();
        e.setNgayTaoMa(now);
        e.setNgayCapNhat(now);
        e.setMaNhanVien(("T" + UUID.randomUUID().toString().replace("-", "")).substring(0, 20));
        e = repo.save(e);
        e.setMaNhanVien("NV" + e.getId());
        return toDto(repo.save(e));
    }

    @Override
    @Transactional
    public NhanVienDto update(NhanVienDto dto) {
        kiemTraTaiKhoanTrung(dto.getTaiKhoan(), dto.getId());
        NhanVien e = repo.findById(dto.getId()).orElseThrow();
        e.setTenNhanVien(dto.getTen());
        e.setTaiKhoan(dto.getTaiKhoan());
        e.setEmail(dto.getEmail());
        e.setSoDienThoai(dto.getSdt());
        e.setCccd(dto.getCccd());
        e.setGioiTinh(dto.getGioiTinh());
        // Để trống = giữ nguyên mật khẩu hiện tại.
        if (StringUtils.hasText(dto.getMatKhau())) e.setMatKhau(PasswordHasher.hash(dto.getMatKhau()));
        if (dto.getTrangThai() != null) e.setTrangThai(dto.getTrangThai());
        e.setNgayCapNhat(Instant.now());
        Integer oldVtId = e.getIdVaiTro() != null ? e.getIdVaiTro().getId() : null;
        String oldVtTen = e.getIdVaiTro() != null ? e.getIdVaiTro().getTenVaiTro() : "(chưa có)";
        applyVaiTro(dto, e);
        Integer newVtId = e.getIdVaiTro() != null ? e.getIdVaiTro().getId() : null;
        String newVtTen = e.getIdVaiTro() != null ? e.getIdVaiTro().getTenVaiTro() : "(không có)";
        if (!java.util.Objects.equals(oldVtId, newVtId)) {
            if (nhatKyThaoTacService != null) {
                nhatKyThaoTacService.ghiLog(null, "DOI_QUYEN", "NHAN_VIEN", e.getMaNhanVien(), oldVtTen, newVtTen, "Đổi vai trò nhân viên " + e.getTenNhanVien() + " (" + e.getMaNhanVien() + ")");
            }
        }
        // Quyền suy ra từ vai trò (HardcodedPermissions), nên đổi vai trò là đổi quyền luôn.
        return toDto(repo.save(e));
    }

    @Override
    @Transactional
    public void delete(int id) {
        NhanVien e = repo.findById(id).orElseThrow();
        e.setTrangThaiXoa(true);
        repo.save(e);
    }
}
