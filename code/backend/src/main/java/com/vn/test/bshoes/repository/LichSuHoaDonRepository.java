package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.LichSuHoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LichSuHoaDonRepository extends JpaRepository<LichSuHoaDon, Integer> {

    /** Lịch sử trạng thái của một hóa đơn theo thứ tự thời gian (dòng thời gian cho khách — UC-AD-50). */
    @Query("select l from LichSuHoaDon l where l.idHoaDon.id = ?1 order by l.thoiGianThayDoi, l.id")
    List<LichSuHoaDon> findByHoaDon(int idHoaDon);
}
