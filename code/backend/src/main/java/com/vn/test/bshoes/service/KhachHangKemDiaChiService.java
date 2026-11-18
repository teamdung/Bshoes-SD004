package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.DiaChiDto;
import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.service.impl.DiaChiServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * #184: nhân viên thêm khách hàng ở trang "Quản lý khách hàng / Thêm mới" — khách + các địa chỉ nhập trong hộp
 * "Thêm địa chỉ" lưu trong MỘT giao dịch (địa chỉ lỗi thì không tạo khách). Email bắt buộc ở màn này (như mẫu).
 */
@Service
public class KhachHangKemDiaChiService {

    private final KhachHangService khachHang;
    private final DiaChiService diaChi;

    public KhachHangKemDiaChiService(KhachHangService khachHang, DiaChiService diaChi) {
        this.khachHang = khachHang;
        this.diaChi = diaChi;
    }

    @Transactional
    public KhachHangDto tao(KhachHangDto kh, List<DiaChiDto> dsDiaChi, String nguoiThucHien) {
        if (!StringUtils.hasText(kh.getEmail())) throw new IllegalArgumentException("Nhập email khách hàng");
        List<DiaChiDto> ds = dsDiaChi == null ? List.of() : dsDiaChi;
        if (ds.size() > DiaChiServiceImpl.TOI_DA_DIA_CHI) {
            throw new IllegalArgumentException("Mỗi khách hàng tối đa " + DiaChiServiceImpl.TOI_DA_DIA_CHI + " địa chỉ.");
        }
        KhachHangDto moi = khachHang.create(kh, nguoiThucHien);
        for (DiaChiDto d : ds) {
            d.setId(null);
            d.setIdKhachHang(moi.getId());
            diaChi.create(d, nguoiThucHien);
        }
        return moi;
    }
}
