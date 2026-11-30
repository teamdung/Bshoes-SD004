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

    /** #221: lần gần nhất khách có giao dịch điểm loại {@code loai} (vd HET_HAN). */
    @Query("select max(l.ngayTao) from LichSuDiem l where l.idKhachHang.id = :idKhach and l.loai = :loai")
    java.time.Instant lanCuoiTheoLoai(@Param("idKhach") int idKhachHang, @Param("loai") String loai);

    /** #221: lần đầu khách được cộng điểm (số dương) sau mốc {@code sau}. */
    @Query("select min(l.ngayTao) from LichSuDiem l where l.idKhachHang.id = :idKhach and l.soDiem > 0 and l.ngayTao > :sau")
    java.time.Instant lanCongDauSau(@Param("idKhach") int idKhachHang, @Param("sau") java.time.Instant sau);
}
