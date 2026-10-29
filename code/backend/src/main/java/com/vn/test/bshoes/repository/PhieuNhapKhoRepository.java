package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.PhieuNhapKho;
import com.vn.test.bshoes.entity.PhieuNhapKhoChiTiet;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface PhieuNhapKhoRepository extends JpaRepository<PhieuNhapKho, Integer> {

    @Query("select p from PhieuNhapKho p order by p.ngayNhap desc, p.id desc")
    List<PhieuNhapKho> findMoiNhat(Pageable page);

    /** Dòng của nhiều phiếu một lần, kèm biến thể / sản phẩm / màu / size để khỏi N+1. */
    @Query("select c from PhieuNhapKhoChiTiet c join fetch c.idSanPhamChiTiet v join fetch v.idSanPham " +
           "left join fetch v.idMauSac left join fetch v.idKichCo " +
           "where c.idPhieuNhapKho.id in ?1 order by c.id")
    List<PhieuNhapKhoChiTiet> findDong(Collection<Integer> idPhieus);
}
