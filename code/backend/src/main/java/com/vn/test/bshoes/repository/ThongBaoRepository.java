package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.ThongBao;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ThongBaoRepository extends JpaRepository<ThongBao, Integer> {

    /** 50 thông báo mới nhất của khách (fetch đơn để lấy mã đơn, vì open-in-view = false). */
    @Query("select t from ThongBao t left join fetch t.idHoaDon where t.idKhachHang.id = :idKhach order by t.ngayTao desc, t.id desc")
    List<ThongBao> moiNhat(@Param("idKhach") int idKhachHang, Pageable page);

    @Query("select count(t) from ThongBao t where t.idKhachHang.id = :idKhach and t.daDoc = false")
    long demChuaDoc(@Param("idKhach") int idKhachHang);

    /** Chỉ đánh dấu thông báo của chính khách này; trả số dòng đã đổi. */
    @Modifying
    @Query("update ThongBao t set t.daDoc = true where t.idKhachHang.id = :idKhach and t.id = :id")
    int docMot(@Param("idKhach") int idKhachHang, @Param("id") int idThongBao);

    @Modifying
    @Query("update ThongBao t set t.daDoc = true where t.idKhachHang.id = :idKhach and t.daDoc = false")
    int docHet(@Param("idKhach") int idKhachHang);
}
