package com.vn.test.bshoes.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Báo cáo kinh doanh (UC-AD-65) trong khoảng [tuNgay, denNgay].
 *
 * <p>Doanh thu theo cùng quy ước dashboard: tiền hóa đơn Hoàn thành ({@code trang_thai = 3}).
 * Đơn trả cả đơn đã chuyển Đã hủy nên không có trong đó; tiền hoàn của phiếu trả hàng hoàn tất
 * được trừ vào kênh của hóa đơn gốc, nên {@code taiQuay + online = doanhThu - hoanTra}.
 */
public record BaoCaoKinhDoanhDto(
        LocalDate tuNgay,
        LocalDate denNgay,
        String nhom,
        List<Ky> theoKy,
        Ky tong,
        List<TiLeHuy> huy,
        List<TraSanPham> traTheoSanPham,
        List<TraLyDo> traTheoLyDo,
        List<BanCham> banCham,
        TonKho tonKho,
        GiaoThatBai giaoThatBai) {

    /** UC-AD-99: đơn COD giao thất bại đã hoàn về trong kỳ và chi phí ship 2 chiều cửa hàng chịu. */
    public record GiaoThatBai(int soDon, BigDecimal chiPhi) {}

    /** Một kỳ (ngày yyyy-MM-dd hoặc tháng yyyy-MM). taiQuay / online là doanh thu thuần của kênh. */
    public record Ky(String ky, BigDecimal taiQuay, BigDecimal online, BigDecimal doanhThu,
                     BigDecimal hoanTra, BigDecimal thuan, int soDonTaiQuay, int soDonOnline) {}

    /** Tỉ lệ hủy theo kênh; "Tất cả" là dòng cuối. Không tính giỏ chờ ở quầy. */
    public record TiLeHuy(String kenh, int soDon, int soHuy, double tiLe) {}

    /** daTra: số lượng trên phiếu trả hàng Hợp lệ / Hoàn tất của các đơn Hoàn thành trong kỳ. */
    public record TraSanPham(String tenSanPham, int daBan, int daTra, double tiLe) {}

    public record TraLyDo(String lyDo, int soLuong, int soPhieu) {}

    /** Biến thể còn tồn bán ít / không bán trong kỳ, lâu chưa bán lên đầu. */
    public record BanCham(Integer idSanPhamChiTiet, String sku, String tenSanPham, String mauSac, String kichCo,
                          int soLuongTon, int daBan, LocalDate ngayBanCuoi, long soNgayChuaBan, BigDecimal giaTriTon) {}

    /** giaTriGiaNhap chỉ cộng biến thể có giá nhập; soThieuGiaNhap biến thể còn tồn mà thiếu giá nhập. */
    public record TonKho(int soLuong, BigDecimal giaTriGiaBan, BigDecimal giaTriGiaNhap, int soThieuGiaNhap) {}
}
