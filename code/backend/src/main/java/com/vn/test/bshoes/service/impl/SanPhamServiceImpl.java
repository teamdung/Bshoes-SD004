package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.AnhSanPhamDto;
import com.vn.test.bshoes.dto.BienTheDto;
import com.vn.test.bshoes.dto.SanPhamDto;
import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.SanPhamAnh;
import com.vn.test.bshoes.entity.TrangThaiBienThe;
import com.vn.test.bshoes.repository.ChatLieuRepository;
import com.vn.test.bshoes.repository.KieuCoGiayRepository;
import com.vn.test.bshoes.repository.KieuDangRepository;
import com.vn.test.bshoes.repository.KieuDayGiayRepository;
import com.vn.test.bshoes.repository.XuatSuRepository;
import com.vn.test.bshoes.repository.LoaiSanPhamRepository;
import com.vn.test.bshoes.repository.MauSacRepository;
import com.vn.test.bshoes.repository.SanPhamAnhRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import com.vn.test.bshoes.repository.SanPhamRepository;
import com.vn.test.bshoes.repository.ThuongHieuRepository;
import com.vn.test.bshoes.service.SanPhamService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class SanPhamServiceImpl implements SanPhamService {

    /** Mặc định của CSDL mới (san_pham.thoi_han_bao_hanh DEFAULT 12). */
    static final int BAO_HANH_MAC_DINH = 12;

    private final SanPhamRepository repo;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final ThuongHieuRepository thuongHieuRepository;
    private final ChatLieuRepository chatLieuRepository;
    private final LoaiSanPhamRepository loaiSanPhamRepository;
    private final KieuDangRepository kieuDangRepository;
    private final KieuCoGiayRepository kieuCoGiayRepository;
    private final KieuDayGiayRepository kieuDayGiayRepository;
    private final XuatSuRepository xuatSuRepository;
    private final SanPhamAnhRepository sanPhamAnhRepository;
    private final MauSacRepository mauSacRepository;

    /** Giới hạn ảnh / sản phẩm và độ dài đường dẫn (cột duong_dan VARCHAR(500)). */
    static final int TOI_DA_ANH = 12;
    static final int DO_DAI_URL = 500;

    public SanPhamServiceImpl(SanPhamRepository repo,
                               SanPhamChiTietRepository sanPhamChiTietRepository,
                               ThuongHieuRepository thuongHieuRepository,
                               ChatLieuRepository chatLieuRepository,
                               LoaiSanPhamRepository loaiSanPhamRepository,
                               KieuDangRepository kieuDangRepository,
                               KieuCoGiayRepository kieuCoGiayRepository,
                               KieuDayGiayRepository kieuDayGiayRepository,
                               XuatSuRepository xuatSuRepository,
                               SanPhamAnhRepository sanPhamAnhRepository,
                               MauSacRepository mauSacRepository) {
        this.repo = repo;
        this.sanPhamChiTietRepository = sanPhamChiTietRepository;
        this.thuongHieuRepository = thuongHieuRepository;
        this.chatLieuRepository = chatLieuRepository;
        this.loaiSanPhamRepository = loaiSanPhamRepository;
        this.kieuDangRepository = kieuDangRepository;
        this.kieuCoGiayRepository = kieuCoGiayRepository;
        this.kieuDayGiayRepository = kieuDayGiayRepository;
        this.xuatSuRepository = xuatSuRepository;
        this.sanPhamAnhRepository = sanPhamAnhRepository;
        this.mauSacRepository = mauSacRepository;
    }

    private SanPhamDto toDto(SanPham s) {
        List<BienTheDto> bienThe = sanPhamChiTietRepository.findActiveByProduct(s.getId()).stream()
                .map(SanPhamChiTietServiceImpl::toDto)
                .toList();

        SanPhamDto dto = new SanPhamDto();
        dto.setId(s.getId());
        dto.setMa(s.getMaSanPham());
        dto.setTen(s.getTenSanPham());
        dto.setIdLoaiSanPham(s.getIdLoaiSanPham() != null ? s.getIdLoaiSanPham().getId() : null);
        dto.setLoaiSP(s.getIdLoaiSanPham() != null ? s.getIdLoaiSanPham().getTenLoaiSanPham() : null);
        dto.setThuongHieu(s.getIdThuongHieu() != null ? s.getIdThuongHieu().getTenThuongHieu() : null);
        dto.setKieuDang(s.getIdKieuDang() != null ? s.getIdKieuDang().getTenKieuDang() : null);
        dto.setChatLieu(s.getIdChatLieu() != null ? s.getIdChatLieu().getTenChatLieu() : null);
        dto.setCoGiay(s.getIdKieuCoGiay() != null ? s.getIdKieuCoGiay().getTenCoGiay() : null);
        dto.setDayGiay(s.getIdKieuDayGiay() != null ? s.getIdKieuDayGiay().getTenDayGiay() : null);
        dto.setXuatXu(s.getIdXuatSu() != null ? s.getIdXuatSu().getTenXuatSu() : null);
        dto.setThoiHanBaoHanh(s.getThoiHanBaoHanh());
        List<AnhSanPhamDto> anh = sanPhamAnhRepository.findByProduct(s.getId()).stream()
                .map(SanPhamServiceImpl::toAnhDto).toList();
        dto.setAnh(anh);
        // Ảnh đại diện: ảnh đầu của thư viện; sản phẩm cũ chưa có thư viện thì lấy ảnh biến thể.
        dto.setImageUrl(anh.isEmpty()
                ? bienThe.stream().map(BienTheDto::getImageUrl).filter(StringUtils::hasText).findFirst().orElse(null)
                : anh.get(0).getUrl());
        dto.setMoTa(s.getMoTa());

        // Số liệu tổng hợp từ biến thể — sản phẩm cha không tự có giá / tồn / màu / size.
        dto.setSoBienThe(bienThe.size());
        dto.setGiaTu(bienThe.stream().map(BienTheDto::getGia).filter(Objects::nonNull)
                .min(BigDecimal::compareTo).orElse(null));
        dto.setGiaDen(bienThe.stream().map(BienTheDto::getGia).filter(Objects::nonNull)
                .max(BigDecimal::compareTo).orElse(null));
        dto.setTongTon(bienThe.stream().map(BienTheDto::getTon).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).sum());
        dto.setDangBan(bienThe.stream().anyMatch(v -> TrangThaiBienThe.conBayBan(v.getTrangThai())));

        dto.setBienThe(bienThe);
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SanPhamDto> findAllActive() {
        return repo.findActive().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SanPhamDto> findActiveByIds(java.util.Collection<Integer> ids) {
        return ids == null || ids.isEmpty() ? List.of() : repo.findActiveByIds(ids).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SanPhamDto> findRecycle() {
        return repo.findRecycle().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SanPhamDto findById(int id) {
        return repo.findById(id).map(this::toDto).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public SanPhamDto findByMa(String ma) {
        if (!StringUtils.hasText(ma)) return null;
        SanPham s = repo.findByMaSanPham(ma.trim().toUpperCase());
        return s == null || Boolean.TRUE.equals(s.getTrangThaiXoa()) ? null : toDto(s);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SanPhamDto> search(String keyword) {
        return repo.search(keyword).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public SanPhamDto create(SanPhamDto dto) {
        SanPham s = new SanPham();
        s.setTrangThai(true);
        s.setTrangThaiXoa(false);
        ganThongTin(s, dto);
        kiemTraBatBuoc(s);
        // ma_san_pham NOT NULL + UNIQUE: lưu lần đầu với mã tạm duy nhất để lấy id,
        // rồi mới đặt mã thật SP<id>.
        s.setMaSanPham(("T" + UUID.randomUUID().toString().replace("-", "")).substring(0, 20));
        s = repo.save(s);
        s.setMaSanPham("SP" + s.getId());
        s = repo.save(s);
        luuAnh(s, dto.getAnh());
        return toDto(s);
    }

    @Override
    @Transactional
    public SanPhamDto update(SanPhamDto dto) {
        SanPham s = repo.findById(dto.getId()).orElseThrow();
        ganThongTin(s, dto);
        kiemTraBatBuoc(s);
        s = repo.save(s);
        luuAnh(s, dto.getAnh());
        return toDto(s);
    }

    static AnhSanPhamDto toAnhDto(SanPhamAnh a) {
        return new AnhSanPhamDto(a.getId(), a.getDuongDan(),
                a.getIdMauSac() != null ? a.getIdMauSac().getTenMauSac() : null, a.getThuTu());
    }

    /**
     * Thay toàn bộ thư viện ảnh theo danh sách gửi lên (UC-AD-47). null = không đụng tới
     * (form cũ / import JSON không gửi ảnh). Thứ tự lưu đúng thứ tự trong danh sách.
     */
    private void luuAnh(SanPham s, List<AnhSanPhamDto> anh) {
        if (anh == null) return;
        kiemTraAnh(anh);
        sanPhamAnhRepository.deleteByProduct(s.getId());
        Instant now = Instant.now();
        int thuTu = 0;
        for (AnhSanPhamDto a : anh) {
            SanPhamAnh e = new SanPhamAnh();
            e.setIdSanPham(s);
            e.setIdMauSac(StringUtils.hasText(a.getMau())
                    ? tim(mauSacRepository.findByTenMauSac(a.getMau().trim()), "Màu sắc", a.getMau())
                    : null);
            e.setDuongDan(a.getUrl().trim());
            e.setThuTu(thuTu++);
            e.setNgayTao(now);
            sanPhamAnhRepository.save(e);
        }
    }

    /** Tối đa 12 ảnh; đường dẫn không rỗng, ≤ 500 ký tự, là đường dẫn nội bộ hoặc http(s). */
    public static void kiemTraAnh(List<AnhSanPhamDto> anh) {
        if (anh.size() > TOI_DA_ANH) {
            throw new IllegalArgumentException("Tối đa " + TOI_DA_ANH + " ảnh cho một sản phẩm");
        }
        for (AnhSanPhamDto a : anh) {
            String url = a == null || a.getUrl() == null ? "" : a.getUrl().trim();
            if (url.isEmpty()) throw new IllegalArgumentException("Ảnh thiếu đường dẫn");
            if (url.length() > DO_DAI_URL) throw new IllegalArgumentException("Đường dẫn ảnh quá dài (tối đa " + DO_DAI_URL + " ký tự)");
            if (!(url.startsWith("/") || url.startsWith("http://") || url.startsWith("https://"))) {
                throw new IllegalArgumentException("Đường dẫn ảnh không hợp lệ: " + url);
            }
        }
    }

    /**
     * Gán các trường từ form. Thuộc tính gửi theo TÊN (form dùng select theo tên); ô bỏ
     * trống thì giữ giá trị cũ. Tên không tồn tại thì báo lỗi, không âm thầm gán null.
     */
    private void ganThongTin(SanPham s, SanPhamDto dto) {
        s.setTenSanPham(dto.getTen());
        s.setMoTa(dto.getMoTa());
        if (dto.getThoiHanBaoHanh() != null) {
            if (dto.getThoiHanBaoHanh() < 0) {
                throw new IllegalArgumentException("Thời hạn bảo hành không được âm");
            }
            s.setThoiHanBaoHanh(dto.getThoiHanBaoHanh());
        } else if (s.getThoiHanBaoHanh() == null) {
            s.setThoiHanBaoHanh(BAO_HANH_MAC_DINH);
        }
        // Ưu tiên tên: form chọn loại theo tên, còn idLoaiSanPham có thể là giá trị cũ
        // của bản ghi đang sửa.
        if (StringUtils.hasText(dto.getLoaiSP())) {
            s.setIdLoaiSanPham(tim(loaiSanPhamRepository.findByTen(dto.getLoaiSP()), "Loại sản phẩm", dto.getLoaiSP()));
        } else if (dto.getIdLoaiSanPham() != null) {
            s.setIdLoaiSanPham(tim(loaiSanPhamRepository.findById(dto.getIdLoaiSanPham()).orElse(null),
                    "Loại sản phẩm", String.valueOf(dto.getIdLoaiSanPham())));
        }
        if (StringUtils.hasText(dto.getThuongHieu())) {
            s.setIdThuongHieu(tim(thuongHieuRepository.findByTenThuongHieu(dto.getThuongHieu()), "Thương hiệu", dto.getThuongHieu()));
        }
        if (StringUtils.hasText(dto.getChatLieu())) {
            s.setIdChatLieu(tim(chatLieuRepository.findByTenChatLieu(dto.getChatLieu()), "Chất liệu", dto.getChatLieu()));
        }
        if (StringUtils.hasText(dto.getKieuDang())) {
            s.setIdKieuDang(tim(kieuDangRepository.findByTen(dto.getKieuDang()), "Kiểu dáng", dto.getKieuDang()));
        }
        if (StringUtils.hasText(dto.getCoGiay())) {
            s.setIdKieuCoGiay(tim(kieuCoGiayRepository.findFirstByTenCoGiay(dto.getCoGiay()), "Kiểu cổ giày", dto.getCoGiay()));
        }
        if (StringUtils.hasText(dto.getDayGiay())) {
            s.setIdKieuDayGiay(tim(kieuDayGiayRepository.findByTen(dto.getDayGiay()), "Kiểu dây giày", dto.getDayGiay()));
        }
        if (StringUtils.hasText(dto.getXuatXu())) {
            s.setIdXuatSu(tim(xuatSuRepository.findFirstByTenXuatSu(dto.getXuatXu()), "Xuất xứ", dto.getXuatXu()));
        }
    }

    private static <T> T tim(T giaTri, String nhan, String ten) {
        if (giaTri == null) throw new IllegalArgumentException(nhan + " không tồn tại: " + ten);
        return giaTri;
    }

    /** CSDL mới: cả 7 khóa ngoại của san_pham đều NOT NULL. */
    static void kiemTraBatBuoc(SanPham s) {
        List<String> thieu = new ArrayList<>();
        if (!StringUtils.hasText(s.getTenSanPham())) thieu.add("tên sản phẩm");
        if (s.getIdLoaiSanPham() == null) thieu.add("loại sản phẩm");
        if (s.getIdChatLieu() == null) thieu.add("chất liệu");
        if (s.getIdKieuDang() == null) thieu.add("kiểu dáng");
        if (s.getIdKieuCoGiay() == null) thieu.add("kiểu cổ giày");
        if (s.getIdKieuDayGiay() == null) thieu.add("kiểu dây giày");
        if (s.getIdThuongHieu() == null) thieu.add("thương hiệu");
        if (s.getIdXuatSu() == null) thieu.add("xuất xứ");
        if (!thieu.isEmpty()) {
            throw new IllegalArgumentException("Thiếu " + String.join(", ", thieu));
        }
    }

    @Override
    @Transactional
    public SanPhamDto setDanhMuc(int idSanPham, Integer idLoai) {
        SanPham s = repo.findById(idSanPham).orElseThrow();
        s.setIdLoaiSanPham(idLoai != null ? loaiSanPhamRepository.findById(idLoai).orElse(null) : null);
        return toDto(repo.save(s));
    }

    @Override
    @Transactional
    public void softDelete(String ma) {
        SanPham s = repo.findByMaSanPham(ma);
        if (s != null) {
            s.setTrangThaiXoa(true);
            repo.save(s);
        }
    }

    @Override
    @Transactional
    public void restore(String ma) {
        SanPham s = repo.findByMaSanPham(ma);
        if (s != null) {
            s.setTrangThaiXoa(false);
            repo.save(s);
        }
    }
}
