package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.LichSuDiem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LichSuDiemRepository extends JpaRepository<LichSuDiem, Integer> {

    @Query("select l from LichSuDiem l left join fetch l.idHoaDon where l.idKhachHang.id = :idKhach order by l.ngayTao desc, l.id desc")
    List<LichSuDiem> moiNhat(@Param("idKhach") int idKhachHang, Pageable page);

    /** Tổng điểm (có dấu) của một loại cho một đơn — để không cộng / trả hai lần. */
    @Query("select coalesce(sum(l.soDiem), 0) from LichSuDiem l where l.idHoaDon.id = :idHoaDon and l.loai = :loai")
    long tongTheoDon(@Param("idHoaDon") int idHoaDon, @Param("loai") String loai);
}
