package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.ChuongTrinhGiamGia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChuongTrinhGiamGiaRepository extends JpaRepository<ChuongTrinhGiamGia, Integer> {

    @Query("select c from ChuongTrinhGiamGia c where c.trangThaiXoa = false order by c.thoiGianKetThuc desc")
    List<ChuongTrinhGiamGia> findChuaXoa();

    boolean existsByMaChuongTrinh(String ma);
}
