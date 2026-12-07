package com.vn.test.bshoes.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dữ liệu trang chủ cửa hàng (UC-AD-78): server lọc, gom biến thể thành mẫu, sắp xếp và cắt trang,
 * trình duyệt chỉ nhận đúng các thẻ đang xem thay vì toàn bộ biến thể.
 */
public final class CuaHangDto {

    private CuaHangDto() {
    }

    /**
     * Một thẻ mẫu (sản phẩm cha) trên lưới. Giá / % giảm / ảnh lấy theo biến thể đại diện — biến thể
     * khớp bộ lọc, mua được, rẻ nhất; mẫu không còn biến thể mua được thì xét mọi biến thể khớp.
     * {@code giaDen}: giá cao nhất trong cùng nhóm biến thể với {@code giaTu}.
     * {@code maus} / {@code sizes}: mọi màu / size đang bày của mẫu (không chỉ phần khớp bộ lọc).
     */
    public record TheMau(Integer idSanPham, String maSanPham, String ten, String thuongHieu,
                         Integer idLoaiSanPham, String loaiSanPham, String anh,
                         BigDecimal giaTu, BigDecimal giaDen, BigDecimal giaGoc, boolean nhieuGia,
                         int phanTramGiam, int phanTramGiamToiDa, String tenChuongTrinh,
                         boolean coTheMua, boolean datTruoc, LocalDate ngayDuKienCoHang,
                         int daBan, List<String> maus, List<String> sizes,
                         BigDecimal diemDanhGia, int soDanhGia) {
    }

    /** Một trang kết quả. {@code tong}: số mẫu khớp trên mọi trang. */
    public record Trang<T>(List<T> noiDung, long tong, int trang, int moiTrang) {
    }

    /** Một danh mục trên thanh danh mục / dải danh mục nhanh. */
    public record DanhMuc(Integer id, int soMau, String anh) {
    }

    /** Lựa chọn cho bộ lọc (thương hiệu / màu / size) và loại giày có hàng. */
    public record LuaChon(List<Integer> danhMuc, List<String> thuongHieu, List<String> mau, List<String> size) {
    }

    /**
     * Tổng quan cho phần đầu trang chủ: số mẫu theo danh mục, lựa chọn bộ lọc cho lưới (mọi hàng bày)
     * và cho khối hàng đặt trước, số mẫu sắp ra mắt.
     */
    public record TongQuan(List<DanhMuc> danhMuc, LuaChon locLuoi, LuaChon locDatTruoc, int soMauDatTruoc) {
    }

    /** Gợi ý khi gõ ô tìm kiếm (UC-AD-81): mẫu khớp, thương hiệu và loại giày có tên khớp từ khóa. */
    public record GoiY(List<TheMau> sanPham, List<GoiYNhom> thuongHieu, List<GoiYNhom> danhMuc) {
    }

    /** Một thương hiệu / loại giày được gợi ý; {@code id} null với thương hiệu (lọc theo tên). */
    public record GoiYNhom(Integer id, String ten, int soMau) {
    }
}
