package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.SanPhamChiTiet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SanPhamChiTietRepository extends JpaRepository<SanPhamChiTiet, Integer> {

    @Query("select s from SanPhamChiTiet s where s.idSanPham.id = ?1 and (s.trangThaiXoa = false or s.trangThaiXoa is null)")
    List<SanPhamChiTiet> findActiveByProduct(int idSanPham);

    @Query("select s from SanPhamChiTiet s where s.trangThaiXoa = false or s.trangThaiXoa is null")
    List<SanPhamChiTiet> findActive();

    // Sản phẩm cha đã ẩn thì mọi biến thể của nó cũng không được bán / bày (UC-AD-59).
    @Query("select s from SanPhamChiTiet s where s.trangThai = 1 and s.soLuongTon > 0 " +
           "and (s.trangThaiXoa = false or s.trangThaiXoa is null) " +
           "and (s.idSanPham.trangThaiXoa = false or s.idSanPham.trangThaiXoa is null)")
    List<SanPhamChiTiet> findAvailable();

    /** Thùng rác biến thể — đối xứng với SanPhamRepository.findRecycle() cho sản phẩm. */
    @Query("select s from SanPhamChiTiet s where s.trangThaiXoa = true")
    List<SanPhamChiTiet> findRecycle();

    /**
     * Khôi phục biến thể đã ẩn. Bulk update cùng lý do với softDeleteById: dòng dữ liệu
     * cũ thiếu màu / kích cỡ / đơn giá vẫn phải khôi phục được để rồi sửa cho đúng.
     */
    @Modifying
    @Query("update SanPhamChiTiet s set s.trangThaiXoa = false, s.ngayCapNhat = CURRENT_TIMESTAMP where s.id = :id")
    int restoreById(@Param("id") int id);

    /**
     * Storefront listing: every variant on sale, including the ones with no stock —
     * those are what customers đặt trước (pre-order). Trạng thái 1 Đang bán, 2 Hết hàng,
     * 3 Đặt trước đều được bày; chỉ 0 Ngừng bán bị loại. Biến thể của sản phẩm cha đã ẩn
     * (xóa mềm) cũng bị loại — trước đây sản phẩm ẩn rồi vẫn hiện ở trang chủ.
     */
    @Query("select s from SanPhamChiTiet s where s.trangThai <> 0 and (s.trangThaiXoa = false or s.trangThaiXoa is null) " +
           "and (s.idSanPham.trangThaiXoa = false or s.idSanPham.trangThaiXoa is null)")
    List<SanPhamChiTiet> findForStore();

    /**
     * Scan/lookup by SKU (POS). Ignores Ngừng bán (trangThai=0) and
     * soft-deleted variants — but deliberately does NOT filter on soLuongTon, so a
     * sold-out variant is still FOUND (the caller reports "hết hàng" rather than the
     * misleading "không tìm thấy").
     */
    @Query("select s from SanPhamChiTiet s where s.sku = :sku and s.trangThai <> 0 " +
           "and (s.trangThaiXoa = false or s.trangThaiXoa is null)")
    SanPhamChiTiet findBySku(@Param("sku") String sku);

    /**
     * Đếm biến thể khác (id khác {@code boQuaId}) trùng bộ (sản phẩm, kích cỡ, màu) —
     * CSDL mới có UQ_san_pham_size_mau, kiểm trước để báo lỗi dễ hiểu thay vì lỗi SQL.
     * Tính cả biến thể đã ẩn vì ràng buộc UNIQUE của CSDL cũng tính chúng.
     */
    @Query("select count(s) from SanPhamChiTiet s where s.idSanPham.id = :idSanPham " +
           "and s.idKichCo.id = :idKichCo and s.idMauSac.id = :idMauSac and s.id <> :boQuaId")
    long countTrungBienThe(@Param("idSanPham") int idSanPham, @Param("idKichCo") int idKichCo,
                           @Param("idMauSac") int idMauSac, @Param("boQuaId") int boQuaId);

    /**
     * Atomically decrement stock. Returns rows affected: 1 = ok, 0 = not enough stock
     * (guarded by {@code so_luong_ton >= :n}). Prefer this over read-modify-write.
     */
    @Modifying
    @Query("update SanPhamChiTiet s set s.soLuongTon = s.soLuongTon - :n, s.ngayCapNhat = CURRENT_TIMESTAMP " +
           "where s.id = :id and s.soLuongTon >= :n")
    int decrementStock(@Param("id") int id, @Param("n") int n);

    /**
     * Ẩn (xóa mềm) một biến thể bằng bulk update, KHÔNG qua repo.save().
     *
     * Cố ý như vậy: entity giờ có Bean Validation (phải có màu, kích cỡ, đơn giá > 0),
     * mà validation chạy lúc flush nên nó áp cho cả những dòng cũ được tạo từ trước khi
     * có ràng buộc. Nếu ẩn cũng đi qua save() thì đúng những dòng dữ liệu hỏng — thứ
     * người dùng muốn dọn nhất — lại là thứ không thể ẩn. Dọn dẹp phải luôn thực hiện được.
     */
    @Modifying
    @Query("update SanPhamChiTiet s set s.trangThaiXoa = true, s.ngayCapNhat = CURRENT_TIMESTAMP where s.id = :id")
    int softDeleteById(@Param("id") int id);

    /** Atomically return {@code n} units to stock (invoice line removed / cancelled). */
    @Modifying
    @Query("update SanPhamChiTiet s set s.soLuongTon = s.soLuongTon + :n, s.ngayCapNhat = CURRENT_TIMESTAMP " +
           "where s.id = :id")
    int incrementStock(@Param("id") int id, @Param("n") int n);

    /** Tồn đọc thẳng từ CSDL (không lấy từ entity đang nằm trong persistence context). */
    @Query("select s.soLuongTon from SanPhamChiTiet s where s.id = :id")
    Integer tonHienTai(@Param("id") int id);

    /** Giá nhập mới theo phiếu nhập kho (UC-AD-58). */
    @Modifying
    @Query("update SanPhamChiTiet s set s.giaNhap = :gia, s.ngayCapNhat = CURRENT_TIMESTAMP where s.id = :id")
    int datGiaNhap(@Param("id") int id, @Param("gia") java.math.BigDecimal gia);

    /**
     * Hàng về: Hết hàng (2) / Đặt trước (3) chuyển sang Đang bán (1) khi tồn đã > 0.
     * Ngừng bán (0) là quyết định của người quản lý nên giữ nguyên.
     */
    @Modifying
    @Query("update SanPhamChiTiet s set s.trangThai = 1, s.ngayCapNhat = CURRENT_TIMESTAMP " +
           "where s.id = :id and s.soLuongTon > 0 and (s.trangThai is null or s.trangThai in (2, 3))")
    int moBanKhiCoHang(@Param("id") int id);

    /**
     * Sắp hết hàng (UC-AD-58): biến thể đang bán / hết hàng có tồn <= tồn tối thiểu của nó.
     * Bỏ Ngừng bán (0) và Đặt trước (3, tồn 0 có chủ ý). Thiếu nhiều nhất xếp trước.
     */
    @Query("select s from SanPhamChiTiet s join fetch s.idSanPham p left join fetch s.idMauSac left join fetch s.idKichCo " +
           "where (s.trangThaiXoa = false or s.trangThaiXoa is null) and (p.trangThaiXoa = false or p.trangThaiXoa is null) " +
           "and s.trangThai in (1, 2) and s.soLuongTon <= s.tonToiThieu " +
           "order by (s.soLuongTon - s.tonToiThieu), p.tenSanPham, s.sku")
    List<SanPhamChiTiet> findSapHet();
}
