package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.SanPhamAnh;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface SanPhamAnhRepository extends JpaRepository<SanPhamAnh, Integer> {

    /** Ảnh của một sản phẩm theo thứ tự hiển thị; fetch màu để khỏi N+1 khi đổi sang DTO. */
    @Query("select a from SanPhamAnh a left join fetch a.idMauSac where a.idSanPham.id = ?1 order by a.thuTu, a.id")
    List<SanPhamAnh> findByProduct(int idSanPham);

    /** Ảnh của nhiều sản phẩm một lần — dùng cho danh sách storefront. */
    @Query("select a from SanPhamAnh a left join fetch a.idMauSac where a.idSanPham.id in ?1 order by a.idSanPham.id, a.thuTu, a.id")
    List<SanPhamAnh> findByProducts(Collection<Integer> idSanPhams);

    @Modifying
    @Query("delete from SanPhamAnh a where a.idSanPham.id = ?1")
    void deleteByProduct(int idSanPham);
}
