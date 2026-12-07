package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.ViVoucher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ViVoucherRepository extends JpaRepository<ViVoucher, Integer> {

    /** Ví của một khách kèm phiếu, mới lưu đứng đầu. */
    @Query("select v from ViVoucher v join fetch v.idPhieuGiamGia where v.idKhachHang = ?1 order by v.ngayLuu desc, v.id desc")
    List<ViVoucher> findByKhach(int idKhachHang);

    @Query("select count(v) > 0 from ViVoucher v where v.idKhachHang = ?1 and v.idPhieuGiamGia.id = ?2")
    boolean daLuu(int idKhachHang, int idPhieu);

    @Modifying
    @Query("delete from ViVoucher v where v.idKhachHang = ?1 and v.idPhieuGiamGia.id = ?2")
    int xoa(int idKhachHang, int idPhieu);
}
