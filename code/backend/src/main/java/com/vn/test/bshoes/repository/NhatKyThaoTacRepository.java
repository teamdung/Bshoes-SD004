package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.NhatKyThaoTac;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NhatKyThaoTacRepository extends JpaRepository<NhatKyThaoTac, Integer> {

    @Query("SELECT n FROM NhatKyThaoTac n WHERE " +
           "(:hanhDong IS NULL OR :hanhDong = '' OR n.hanhDong = :hanhDong) AND " +
           "(:nguoiThaoTac IS NULL OR :nguoiThaoTac = '' OR LOWER(n.nguoiThaoTac) LIKE LOWER(CONCAT('%', :nguoiThaoTac, '%'))) AND " +
           "(:tuKhoa IS NULL OR :tuKhoa = '' OR " +
           " LOWER(n.doiTuongId) LIKE LOWER(CONCAT('%', :tuKhoa, '%')) OR " +
           " LOWER(n.moTa) LIKE LOWER(CONCAT('%', :tuKhoa, '%')) OR " +
           " LOWER(n.nguoiThaoTac) LIKE LOWER(CONCAT('%', :tuKhoa, '%')) OR " +
           " LOWER(n.doiTuong) LIKE LOWER(CONCAT('%', :tuKhoa, '%')))")
    Page<NhatKyThaoTac> timKiem(
            @Param("hanhDong") String hanhDong,
            @Param("nguoiThaoTac") String nguoiThaoTac,
            @Param("tuKhoa") String tuKhoa,
            Pageable pageable);

    @Query("SELECT DISTINCT n.hanhDong FROM NhatKyThaoTac n ORDER BY n.hanhDong")
    List<String> findDistinctHanhDong();
}
