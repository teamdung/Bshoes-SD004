package com.vn.test.bshoes.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Phiếu trả hàng / bảo hành trả về SPA. Các trường *Text là nhãn tiếng Việt của mã int. */
@Data
public class PhieuTraHangDto {
    private Integer id;
    private String ma;
    private Integer idHoaDon;
    private String maHoaDon;
    private String tenKhach;
    private String soDienThoai;
    private Integer loaiPhieu;
    private String loaiPhieuText;
    private Integer trangThai;
    private String trangThaiText;
    private String ngayYeuCau;
    // kiểm tra
    private Boolean datDieuKien;
    private Boolean trongHan;
    private String ghiChuKiemTra;
    private Integer idNvKiemTra;
    private String ngayKiemTra;
    // duyệt
    private Boolean ketQuaDuyet;
    private String ghiChuDuyet;
    private Integer idNvDuyet;
    private String ngayDuyet;
    // xử lý
    private Integer hinhThucXuLy;
    private String hinhThucXuLyText;
    private BigDecimal soTienHoan;
    private String ngayXuLy;
    /** UC-AD-52: ngày cửa hàng nhận hàng trả; ảnh / video bằng chứng. */
    private String ngayNhanHangTra;
    private List<String> anh = new ArrayList<>();
    private List<String> video = new ArrayList<>();
    private List<Dong> dong = new ArrayList<>();

    @Data
    public static class Dong {
        private Integer id;
        private Integer idHoaDonChiTiet;
        private Integer idSanPhamChiTiet;
        private String sku;
        private String tenSanPham;
        private BigDecimal donGia;
        private Integer soLuong;
        private BigDecimal soTienHoan;
        private String lyDo;
        private String ghiChu;
    }
}
