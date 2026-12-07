package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.NhatKyThaoTacDto;
import com.vn.test.bshoes.entity.NhatKyThaoTac;
import com.vn.test.bshoes.repository.NhatKyThaoTacRepository;
import com.vn.test.bshoes.security.SecurityContextUtil;
import com.vn.test.bshoes.service.NhatKyThaoTacService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class NhatKyThaoTacServiceImpl implements NhatKyThaoTacService {

    private static final Logger log = LoggerFactory.getLogger(NhatKyThaoTacServiceImpl.class);

    private static final Map<String, String> NHAN_HANH_DONG = new LinkedHashMap<>();
    static {
        NHAN_HANH_DONG.put("SUA_GIA", "Sửa giá");
        NHAN_HANH_DONG.put("NHAP_KHO", "Nhập kho");
        NHAN_HANH_DONG.put("HUY_DON", "Hủy đơn");
        NHAN_HANH_DONG.put("XAC_NHAN_THANH_TOAN", "Xác nhận thanh toán");
        NHAN_HANH_DONG.put("HOAN_TIEN", "Hoàn tiền");
        NHAN_HANH_DONG.put("DOI_QUYEN", "Đổi quyền");
        NHAN_HANH_DONG.put("KHOA_TAI_KHOAN", "Khóa tài khoản");
    }

    private static final Pattern SENSITIVE_PATTERN = Pattern.compile("(\\$2[aby]\\$\\d{2}\\$[./0-9A-Za-z]{53}|(?i)(password|token|secret|mat_khau|matkhau|bearer\\s+[a-z0-9]+))");

    private final NhatKyThaoTacRepository repo;

    public NhatKyThaoTacServiceImpl(NhatKyThaoTacRepository repo) {
        this.repo = repo;
    }

    static String sanitize(String val) {
        if (val == null) return null;
        String s = val.trim();
        if (s.isEmpty()) return null;
        if (SENSITIVE_PATTERN.matcher(s).find()) {
            s = SENSITIVE_PATTERN.matcher(s).replaceAll("[BẢO MẬT]");
        }
        if (s.length() > 500) {
            s = s.substring(0, 497) + "...";
        }
        return s;
    }

    static String cat(String val, int max) {
        if (val == null) return null;
        String s = val.trim();
        return s.length() > max ? s.substring(0, max) : s;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void ghiLog(String nguoiThaoTac, String hanhDong, String doiTuong, String doiTuongId,
                       String giaTriCu, String giaTriMoi, String moTa) {
        try {
            String actor = StringUtils.hasText(nguoiThaoTac) ? nguoiThaoTac.trim() : SecurityContextUtil.getActorName();
            if (!StringUtils.hasText(actor)) actor = "Hệ thống";

            NhatKyThaoTac entity = new NhatKyThaoTac();
            entity.setNguoiThaoTac(cat(actor, 100));
            entity.setHanhDong(cat(hanhDong != null ? hanhDong : "KHAC", 50));
            entity.setDoiTuong(cat(doiTuong != null ? doiTuong : "HE_THONG", 50));
            entity.setDoiTuongId(cat(doiTuongId, 50));
            entity.setGiaTriCu(sanitize(giaTriCu));
            entity.setGiaTriMoi(sanitize(giaTriMoi));
            entity.setMoTa(sanitize(moTa));
            entity.setThoiGian(Instant.now());

            repo.save(entity);
            log.info("Audit [{}]: {} trên {}/{} (cũ='{}' -> mới='{}')",
                    actor, hanhDong, doiTuong, doiTuongId, entity.getGiaTriCu(), entity.getGiaTriMoi());
        } catch (Exception e) {
            log.warn("Không ghi được nhật ký thao tác: {}", e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NhatKyThaoTacDto> timKiem(String hanhDong, String nguoiThaoTac, String tuKhoa, int page, int size) {
        int p = Math.max(0, page);
        int s = Math.min(100, Math.max(1, size));
        Pageable pageable = PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "thoiGian"));

        String hd = StringUtils.hasText(hanhDong) ? hanhDong.trim() : null;
        String ng = StringUtils.hasText(nguoiThaoTac) ? nguoiThaoTac.trim() : null;
        String tk = StringUtils.hasText(tuKhoa) ? tuKhoa.trim() : null;

        return repo.timKiem(hd, ng, tk, pageable).map(this::toDto);
    }

    @Override
    public List<Map<String, String>> danhSachHanhDong() {
        List<Map<String, String>> list = new ArrayList<>();
        NHAN_HANH_DONG.forEach((k, v) -> list.add(Map.of("ma", k, "ten", v)));
        return list;
    }

    private NhatKyThaoTacDto toDto(NhatKyThaoTac e) {
        String hienThi = NHAN_HANH_DONG.getOrDefault(e.getHanhDong(), e.getHanhDong());
        return NhatKyThaoTacDto.builder()
                .id(e.getId())
                .nguoiThaoTac(e.getNguoiThaoTac())
                .hanhDong(e.getHanhDong())
                .hanhDongHienThi(hienThi)
                .doiTuong(e.getDoiTuong())
                .doiTuongId(e.getDoiTuongId())
                .giaTriCu(e.getGiaTriCu())
                .giaTriMoi(e.getGiaTriMoi())
                .moTa(e.getMoTa())
                .thoiGian(e.getThoiGian())
                .build();
    }
}
