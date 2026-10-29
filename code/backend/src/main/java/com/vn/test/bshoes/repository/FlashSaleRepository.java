package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.ChuongTrinhGiamGiaSpct;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.time.Instant;
import java.util.List;

/**
 * Đọc chương trình giảm giá cho khối Flash Sale ở trang chủ (UC-AD-55). Chỉ đọc, tách khỏi
 * ChuongTrinhGiamGiaSpctRepository (phần quản lý chương trình) để không đụng code UC-AD-25.
 */
public interface FlashSaleRepository extends Repository<ChuongTrinhGiamGiaSpct, Integer> {

    /**
     * Dòng của các chương trình đang bật, chưa kết thúc và bắt đầu trước {@code denTruoc}
     * (đang chạy hoặc sắp chạy), kèm biến thể / sản phẩm / màu / size để khỏi N+1.
     * Biến thể hoặc sản phẩm đã ẩn, biến thể Ngừng bán không được bày.
     */
    @Query("select l from ChuongTrinhGiamGiaSpct l join fetch l.idChuongTrinh c "
            + "join fetch l.idSanPhamChiTiet v join fetch v.idSanPham p "
            + "left join fetch v.idMauSac left join fetch v.idKichCo "
            + "where l.trangThai = true and l.trangThaiXoa = false "
            + "and c.trangThai = true and c.trangThaiXoa = false "
            + "and c.thoiGianKetThuc > ?1 and c.thoiGianBatDau <= ?2 "
            + "and (v.trangThaiXoa = false or v.trangThaiXoa is null) and v.trangThai <> 0 "
            + "and (p.trangThaiXoa = false or p.trangThaiXoa is null) "
            + "order by c.thoiGianKetThuc, c.id, l.giaSauGiam")
    List<ChuongTrinhGiamGiaSpct> findChoTrangChu(Instant now, Instant denTruoc);
}
