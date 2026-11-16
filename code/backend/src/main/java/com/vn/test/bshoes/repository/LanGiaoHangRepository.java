package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.LanGiaoHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface LanGiaoHangRepository extends JpaRepository<LanGiaoHang, Integer> {

    /** Các lần giao của một đơn, theo thứ tự lần. */
    @Query("select l from LanGiaoHang l where l.idHoaDon.id = ?1 order by l.lanThu, l.id")
    List<LanGiaoHang> findByHoaDon(int idHoaDon);
}
