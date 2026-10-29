package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SanPhamDto {
    private Integer id;
    private String ma;
    private String ten;
    private Integer idLoaiSanPham;   // category id
    private String loaiSP;           // category name
    private String thuongHieu;       // brand (hãng giày)
    private String kieuDang;         // style (kiểu dáng)
    private String chatLieu;
    private String coGiay;           // kiểu cổ giày (kieu_co_giay.ten_co_giay)
    private String dayGiay;          // kiểu dây giày (kieu_day_giay.ten_day_giay)
    private String xuatXu;           // xuất xứ (xuat_su.ten_xuat_su)
    private Integer thoiHanBaoHanh;  // số THÁNG bảo hành (san_pham.thoi_han_bao_hanh)
    private String moTa;
    private String imageUrl;      // ảnh đại diện = ảnh đầu tiên trong `anh`, không có thì ảnh của biến thể
    /** Thư viện ảnh (UC-AD-47), theo thứ tự hiển thị. Gửi lên khi lưu: null = giữ nguyên, [] = xóa hết. */
    private List<AnhSanPhamDto> anh;

    /*
     * Giá, tồn và trạng thái là thuộc tính của BIẾN THỂ. Trước đây DTO này có một
     * trường `gia` lấy từ bienThe.get(0) — sản phẩm nhiều biến thể vì thế hiển thị sai
     * giá, và sản phẩm chưa có biến thể nào thì hiển thị giá rỗng. Các trường dưới đây
     * là số liệu TỔNG HỢP chỉ đọc, tính từ danh sách biến thể; không bao giờ ghi ngược
     * xuống sản phẩm cha.
     */
    private BigDecimal giaTu;     // giá bán thấp nhất trong các biến thể
    private BigDecimal giaDen;    // giá bán cao nhất
    private Integer tongTon;      // tổng số lượng tồn
    private Integer soBienThe;    // số biến thể còn hiệu lực
    private Boolean dangBan;      // có ít nhất một biến thể đang bán

    private List<BienTheDto> bienThe;
}
