package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.DiaChiDto;
import com.vn.test.bshoes.entity.DiaChi;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.repository.DiaChiRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.service.DiaChiService;
import com.vn.test.bshoes.service.DonViHanhChinhService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class DiaChiServiceImpl implements DiaChiService {

    private static final int DIA_CHI_THEM_TOI_DA = 255;   // dia_chi_them NVARCHAR(255)

    private final DiaChiRepository repo;
    private final KhachHangRepository khachHangRepository;
    private final DonViHanhChinhService dvhc;

    public DiaChiServiceImpl(DiaChiRepository repo, KhachHangRepository khachHangRepository,
                             DonViHanhChinhService dvhc) {
        this.repo = repo;
        this.khachHangRepository = khachHangRepository;
        this.dvhc = dvhc;
    }

    private DiaChiDto toDto(DiaChi e) {
        return new DiaChiDto(
                e.getId(),
                e.getIdKhachHang() != null ? e.getIdKhachHang().getId() : null,
                e.getDiaChiMacDinh(),
                e.getThanhPho(),
                e.getPhuong(),
                e.getDiaChiThem(),
                e.getTrangThai(),
                e.getNguoiTao(),
                e.getNgayTao(),
                e.getNguoiCapNhat(),
                e.getNgayCapNhat(),
                e.getMaTinh(),
                e.getMaPhuong(),
                e.getTenNguoiNhan(),
                e.getSdtNguoiNhan()
        );
    }

    /** #184: mỗi khách tối đa bấy nhiêu địa chỉ (khách cũ đang quá vẫn giữ, chỉ không thêm mới được). */
    public static final int TOI_DA_DIA_CHI = 5;
    private static final java.util.regex.Pattern SDT_NN = java.util.regex.Pattern.compile("^0\\d{9,10}$");
    private static final java.util.regex.Pattern TEN_NN = java.util.regex.Pattern.compile("^[\\p{L}\\p{M}][\\p{L}\\p{M} .'-]*$");

    private static String clean(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }

    private static boolean daXoa(DiaChi e) {
        return Boolean.TRUE.equals(e.getTrangThaiXoa());
    }

    private DiaChi require(int id) {
        DiaChi e = repo.findById(id).orElse(null);
        if (e == null || daXoa(e)) throw new IllegalArgumentException("Địa chỉ không tồn tại.");
        return e;
    }

    /** Địa chỉ của chính khách này. Của khách khác -> báo "không tồn tại", không lộ là có. */
    private DiaChi requireOwned(int idKhachHang, int id) {
        DiaChi e = require(id);
        Integer chuSoHuu = e.getIdKhachHang() != null ? e.getIdKhachHang().getId() : null;
        if (!Objects.equals(chuSoHuu, idKhachHang)) throw new IllegalArgumentException("Địa chỉ không tồn tại.");
        return e;
    }

    /**
     * Copy các trường người dùng nhập; null = giữ nguyên khi sửa. Tên tỉnh / phường không lấy
     * từ client: kiemTraDayDu() điền theo mã từ danh mục (UC-AD-40).
     */
    private static void apply(DiaChiDto dto, DiaChi e) {
        if (dto.getMaTinh() != null) e.setMaTinh(dto.getMaTinh());
        if (dto.getMaPhuong() != null) e.setMaPhuong(dto.getMaPhuong());
        if (dto.getDiaChiThem() != null) e.setDiaChiThem(clean(dto.getDiaChiThem()));
        if (dto.getTrangThai() != null) e.setTrangThai(dto.getTrangThai());
        // #184: người nhận / SĐT người nhận — gửi lên (kể cả rỗng) thì ghi đè; không gửi (null) thì giữ
        if (dto.getTenNguoiNhan() != null) {
            String t = clean(dto.getTenNguoiNhan());
            if (t != null && (t.length() > 100 || !TEN_NN.matcher(t).matches())) throw new IllegalArgumentException("Tên người nhận chỉ gồm chữ cái, tối đa 100 ký tự");
            e.setTenNguoiNhan(t);
        }
        if (dto.getSdtNguoiNhan() != null) {
            String s = clean(dto.getSdtNguoiNhan());
            if (s != null && !SDT_NN.matcher(s).matches()) throw new IllegalArgumentException("SĐT người nhận không hợp lệ (bắt đầu bằng 0, 10–11 số)");
            e.setSdtNguoiNhan(s);
        }
    }

    /**
     * UC-AD-40: bắt buộc chọn tỉnh và phường / xã có trong danh mục, phường phải thuộc tỉnh.
     * Địa chỉ cũ (chưa có mã) khi sửa cũng phải chọn lại từ danh sách.
     */
    private void kiemTraDayDu(DiaChi e) {
        if (e.getDiaChiThem() == null) throw new IllegalArgumentException("Nhập số nhà, tên đường");
        if (e.getDiaChiThem().length() > DIA_CHI_THEM_TOI_DA) {
            throw new IllegalArgumentException("Số nhà, tên đường tối đa " + DIA_CHI_THEM_TOI_DA + " ký tự");
        }
        if (e.getMaTinh() == null) throw new IllegalArgumentException("Chọn tỉnh / thành phố");
        DonViHanhChinhService.Tinh tinh = dvhc.tinh(e.getMaTinh());
        if (tinh == null) throw new IllegalArgumentException("Tỉnh / thành phố không có trong danh mục");
        if (e.getMaPhuong() == null) throw new IllegalArgumentException("Chọn phường / xã");
        DonViHanhChinhService.PhuongXa px = dvhc.phuong(e.getMaTinh(), e.getMaPhuong());
        if (px == null) throw new IllegalArgumentException("Phường / xã không thuộc " + tinh.ten());
        e.setThanhPho(tinh.ten());
        e.setPhuong(px.ten());
    }

    /** Bỏ cờ mặc định ở các địa chỉ khác của cùng khách, để mỗi khách chỉ có 1 mặc định. */
    private void boMacDinhKhac(DiaChi giuLai) {
        Integer idKhach = giuLai.getIdKhachHang().getId();
        for (DiaChi d : repo.findByKhachHang(idKhach)) {
            if (!Objects.equals(d.getId(), giuLai.getId()) && Boolean.TRUE.equals(d.getDiaChiMacDinh())) {
                d.setDiaChiMacDinh(false);
                d.setNgayCapNhat(Instant.now());
                repo.save(d);
            }
        }
    }

    private DiaChi taoMoi(int idKhachHang, DiaChiDto dto, String nguoiTao) {
        KhachHang kh = khachHangRepository.findById(idKhachHang)
                .filter(k -> !Boolean.TRUE.equals(k.getTrangThaiXoa()))
                .orElseThrow(() -> new IllegalArgumentException("Khách hàng không tồn tại."));
        if (repo.findByKhachHang(idKhachHang).size() >= TOI_DA_DIA_CHI) {
            throw new IllegalArgumentException("Mỗi khách hàng tối đa " + TOI_DA_DIA_CHI + " địa chỉ — xóa bớt địa chỉ cũ trước khi thêm.");
        }
        DiaChi e = new DiaChi();
        e.setIdKhachHang(kh);
        apply(dto, e);
        kiemTraDayDu(e);
        if (e.getTrangThai() == null) e.setTrangThai(Boolean.TRUE);
        // Địa chỉ đầu tiên luôn là mặc định; các lần sau theo lựa chọn của người dùng.
        boolean dauTien = repo.findByKhachHang(idKhachHang).isEmpty();
        e.setDiaChiMacDinh(dauTien || Boolean.TRUE.equals(dto.getDiaChiMacDinh()));
        Instant now = Instant.now();
        e.setNgayTao(now);
        e.setNgayCapNhat(now);
        e.setNguoiTao(nguoiTao);
        e.setTrangThaiXoa(false);
        e = repo.save(e);
        if (e.getDiaChiMacDinh()) boMacDinhKhac(e);
        return e;
    }

    private DiaChi sua(DiaChi e, DiaChiDto dto, String nguoiCapNhat) {
        apply(dto, e);
        kiemTraDayDu(e);
        // Chỉ cho BẬT mặc định từ form; tắt bằng cách chọn địa chỉ khác làm mặc định,
        // để khách không bao giờ rơi vào trạng thái có địa chỉ mà không có mặc định.
        if (Boolean.TRUE.equals(dto.getDiaChiMacDinh())) e.setDiaChiMacDinh(true);
        e.setNguoiCapNhat(nguoiCapNhat);
        e.setNgayCapNhat(Instant.now());
        e = repo.save(e);
        if (e.getDiaChiMacDinh()) boMacDinhKhac(e);
        return e;
    }

    private void xoa(DiaChi e) {
        boolean laMacDinh = Boolean.TRUE.equals(e.getDiaChiMacDinh());
        e.setTrangThaiXoa(true);
        e.setDiaChiMacDinh(false);
        e.setNgayCapNhat(Instant.now());
        repo.save(e);
        if (laMacDinh) {
            // Xóa địa chỉ mặc định: địa chỉ còn lại đầu tiên lên làm mặc định.
            repo.findByKhachHang(e.getIdKhachHang().getId()).stream().findFirst().ifPresent(d -> {
                d.setDiaChiMacDinh(true);
                d.setNgayCapNhat(Instant.now());
                repo.save(d);
            });
        }
    }

    // ---------------------------------------------------------------- nhân viên (M-11)

    @Override
    @Transactional(readOnly = true)
    public List<DiaChiDto> findAll() {
        return repo.findActive().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DiaChiDto findById(int id) {
        return repo.findById(id).filter(e -> !daXoa(e)).map(this::toDto).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiaChiDto> findByKhachHang(int idKhachHang) {
        return repo.findByKhachHang(idKhachHang).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public DiaChiDto create(DiaChiDto dto, String nguoiThucHien) {
        if (dto.getIdKhachHang() == null) throw new IllegalArgumentException("Chọn khách hàng");
        return toDto(taoMoi(dto.getIdKhachHang(), dto, nguoiThucHien));
    }

    @Override
    @Transactional
    public DiaChiDto update(int id, DiaChiDto dto, String nguoiThucHien) {
        return toDto(sua(require(id), dto, nguoiThucHien));
    }

    @Override
    @Transactional
    public void delete(int id) {
        xoa(require(id));
    }

    // ---------------------------------------------------------------- khách (UC-TK-04)

    private String maKhach(int idKhachHang) {
        return khachHangRepository.findById(idKhachHang).map(KhachHang::getMaKhachHang).orElse(null);
    }

    @Override
    @Transactional
    public DiaChiDto createOfKhach(int idKhachHang, DiaChiDto dto) {
        return toDto(taoMoi(idKhachHang, dto, maKhach(idKhachHang)));
    }

    @Override
    @Transactional
    public DiaChiDto updateOfKhach(int idKhachHang, int id, DiaChiDto dto) {
        return toDto(sua(requireOwned(idKhachHang, id), dto, maKhach(idKhachHang)));
    }

    @Override
    @Transactional
    public void deleteOfKhach(int idKhachHang, int id) {
        xoa(requireOwned(idKhachHang, id));
    }

    @Override
    @Transactional
    public DiaChiDto datMacDinh(int idKhachHang, int id) {
        DiaChi e = requireOwned(idKhachHang, id);
        e.setDiaChiMacDinh(true);
        e.setNgayCapNhat(Instant.now());
        e = repo.save(e);
        boMacDinhKhac(e);
        return toDto(e);
    }
}
