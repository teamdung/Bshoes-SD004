package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhatKyThaoTacDto;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Map;

/**
 * UC-AD-66: Dịch vụ ghi và tra cứu nhật ký thao tác nhân viên.
 */
public interface NhatKyThaoTacService {

    /**
     * Ghi nhật ký thao tác quan trọng: sửa giá, nhập kho, hủy đơn, xác nhận thanh toán, hoàn tiền, đổi quyền.
     * Tự động kiểm duyệt: không lưu mật khẩu, mã OTP hay token vào nhật ký.
     */
    void ghiLog(String nguoiThaoTac, String hanhDong, String doiTuong, String doiTuongId,
                String giaTriCu, String giaTriMoi, String moTa);

    Page<NhatKyThaoTacDto> timKiem(String hanhDong, String nguoiThaoTac, String tuKhoa, int page, int size);

    List<Map<String, String>> danhSachHanhDong();
}
