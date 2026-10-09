package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.DatTruoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DatTruocRepository extends JpaRepository<DatTruoc, Integer> {

    /** CSDL mới không còn trang_thai_xoa: phiếu hủy vẫn giữ lại (trạng thái 3) để tra cứu. */
    @Query("select d from DatTruoc d order by d.ngayDangKy desc, d.id desc")
    List<DatTruoc> findAllMoiNhat();

    /**
     * Số phiếu còn chờ hàng (Đang chờ / Đã thông báo) của một biến thể — dùng để hiện
     * "đang có N người đặt trước".
     */
    @Query("select count(d) from DatTruoc d where d.idSanPhamChiTiet.id = ?1 and d.trangThai in (0, 1)")
    long countChoHang(int idSanPhamChiTiet);
}
