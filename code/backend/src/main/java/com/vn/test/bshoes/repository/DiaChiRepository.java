package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.DiaChi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiaChiRepository extends JpaRepository<DiaChi, Integer> {

    /** Địa chỉ chưa xóa mềm của một khách, mặc định lên đầu. */
    @Query("select d from DiaChi d where d.idKhachHang.id = ?1 " +
            "and (d.trangThaiXoa = false or d.trangThaiXoa is null) " +
            "order by d.diaChiMacDinh desc, d.id asc")
    List<DiaChi> findByKhachHang(int idKhachHang);

    @Query("select d from DiaChi d where d.trangThaiXoa = false or d.trangThaiXoa is null")
    List<DiaChi> findActive();
}
