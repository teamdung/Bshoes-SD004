package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** DTO của nghiệp vụ kho (UC-AD-58): phiếu nhập, sắp hết hàng, biến động tồn. */
public final class KhoDto {

    private KhoDto() {
    }

    /** Tạo phiếu nhập: ghi chú + các dòng (biến thể, số lượng, giá nhập tùy chọn). */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PhieuNhapRequest {
        private String ghiChu;
        private List<DongNhap> dong;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DongNhap {
        private Integer idSanPhamChiTiet;
        private Integer soLuong;
        private BigDecimal giaNhap;
        // chỉ có khi đọc phiếu
        private String sku;
        private String tenSanPham;
        private String mau;
        private String size;

        public DongNhap(Integer idSanPhamChiTiet, Integer soLuong, BigDecimal giaNhap) {
            this.idSanPhamChiTiet = idSanPhamChiTiet;
            this.soLuong = soLuong;
            this.giaNhap = giaNhap;
        }
    }

    @Data
    @NoArgsConstructor
    public static class PhieuNhap {
        private Integer id;
        private String ma;
        private Instant ngayNhap;
        private String nguoiTao;
        private String ghiChu;
        private Integer tongSoLuong;
        private BigDecimal tongTien;
        private List<DongNhap> dong;
    }

    /** Biến thể có tồn <= tồn tối thiểu của nó. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SapHet {
        private Integer idSanPhamChiTiet;
        private Integer idSanPham;
        private String sku;
        private String tenSanPham;
        private String mau;
        private String size;
        private Integer ton;
        private Integer tonToiThieu;
        private BigDecimal giaNhap;
        private Integer trangThai;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BienDong {
        private Instant thoiGian;
        private String loai;
        private String nhan;            // nhãn tiếng Việt của loại
        private Integer soLuongThayDoi;
        private Integer tonTruoc;
        private Integer tonSau;
        private String thamChieu;
        private String nguoi;
    }

    /** Lịch sử tồn của một biến thể + tổng theo loại; khop = tổng biến động bằng tồn hiện tại. */
    @Data
    @NoArgsConstructor
    public static class LichSuTon {
        private Integer idSanPhamChiTiet;
        private String sku;
        private Integer tonHienTai;
        private int tongKhoiTao;
        private int tongNhap;
        private int tongXuat;        // số dương: tổng đã xuất
        private int tongHoan;
        private int tongDieuChinh;   // có thể âm
        private boolean khop;
        private List<BienDong> dong;
    }
}
