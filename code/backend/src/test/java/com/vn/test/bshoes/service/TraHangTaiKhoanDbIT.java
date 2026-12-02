package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #241: trả hàng từ tài khoản khách — đơn phải đúng của tài khoản (không cần SĐT), danh sách phiếu của tài khoản,
 * khách tự hủy khi còn Chờ kiểm tra / Chờ duyệt (phiếu hủy không tính vào số lượng đã yêu cầu).
 * Chạy: ./mvnw test -Dtest=TraHangTaiKhoanDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class TraHangTaiKhoanDbIT {

    @Autowired PhieuTraHangService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager em;

    int khachA, khachB, idDong;
    static final String MA = "T241HD1";

    private int khach(String ma, String sdt) {
        jdbc.update("INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, so_dien_thoai, email) VALUES (?, N'Khách trả hàng', ?, ?)", ma, sdt, ma + "@example.invalid");
        return jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WHERE ma_khach_hang = ?", Integer.class, ma);
    }

    @BeforeEach
    void chuanBi() {
        khachA = khach("T241A", "0924100001");
        khachB = khach("T241B", "0924100002");
        int spct = jdbc.queryForObject("SELECT TOP 1 id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE trang_thai_xoa = 0 ORDER BY id_san_pham_chi_tiet", Integer.class);
        // đơn hoàn thành của khách A, KHÔNG có SĐT trên đơn (tài khoản vẫn trả được)
        jdbc.update("INSERT INTO hoa_don (id_khach_hang, ma_hoa_don, tong_tien_ban_dau, tong_tien_phai_tra, trang_thai, loai_hoa_don, ngay_tao) "
                + "VALUES (?, ?, 1000000, 1000000, 3, 1, SYSUTCDATETIME())", khachA, MA);
        int hd = jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don WHERE ma_hoa_don = ?", Integer.class, MA);
        jdbc.update("INSERT INTO hoa_don_chi_tiet (id_hoa_don, id_san_pham_chi_tiet, sku, ten_san_pham, don_gia, so_luong, thanh_tien) "
                + "VALUES (?, ?, 'T241SKU', N'Giày thử', 500000, 2, 1000000)", hd, spct);
        idDong = jdbc.queryForObject("SELECT id_hoa_don_chi_tiet FROM hoa_don_chi_tiet WHERE id_hoa_don = ?", Integer.class, hd);
    }

    private TaoPhieuTraRequest yeuCau(int soLuong) {
        TaoPhieuTraRequest r = new TaoPhieuTraRequest();
        r.setMaHoaDon(MA);
        TaoPhieuTraRequest.Dong d = new TaoPhieuTraRequest.Dong();
        d.setIdHoaDonChiTiet(idDong);
        d.setSoLuong(soLuong);
        d.setLyDo("Sai size");
        r.setDong(List.of(d));
        r.setAnh(List.of("/api/uploads/th-123e4567-e89b-12d3-a456-426614174000.jpg"));
        return r;
    }

    @Test
    @DisplayName("Đơn phải thuộc tài khoản: khách khác không tra / không tạo được; chủ đơn tra được dù đơn không có SĐT")
    void dungChuDon() {
        assertThat(service.traCuuHoaDonCuaTaiKhoan(MA, khachA).getDong()).singleElement()
                .satisfies(d -> assertThat(d.getConLai()).isEqualTo(2));
        assertThatThrownBy(() -> service.traCuuHoaDonCuaTaiKhoan(MA, khachB)).hasMessageContaining("tài khoản của bạn");
        assertThatThrownBy(() -> service.taoPhieuCuaTaiKhoan(yeuCau(1), khachB, "KH B")).hasMessageContaining("tài khoản của bạn");
    }

    @Test
    @DisplayName("Tạo từ tài khoản → có trong tab Trả hàng; khách hủy khi chờ kiểm tra → Khách đã hủy, số lượng được trả lại; đã duyệt thì không hủy được")
    void taoVaHuy() {
        PhieuTraHangDto p = service.taoPhieuCuaTaiKhoan(yeuCau(2), khachA, "KH A");
        assertThat(p.getTrangThai()).isEqualTo(TraHangCodes.TT_CHO_KIEM_TRA);
        assertThat(service.danhSachCuaTaiKhoan(khachA)).extracting(PhieuTraHangDto::getMa).containsExactly(p.getMa());
        assertThat(service.danhSachCuaTaiKhoan(khachB)).isEmpty();
        assertThat(service.traCuuHoaDonCuaTaiKhoan(MA, khachA).getDong().get(0).getConLai()).isZero();

        assertThatThrownBy(() -> service.huyCuaTaiKhoan(p.getMa(), khachB, "KH B")).hasMessageContaining("tài khoản của bạn");
        PhieuTraHangDto huy = service.huyCuaTaiKhoan(p.getMa(), khachA, "KH A");
        assertThat(huy.getTrangThai()).isEqualTo(TraHangCodes.TT_KHACH_HUY);
        assertThat(huy.getTrangThaiText()).isEqualTo("Khách đã hủy");
        assertThat(service.traCuuHoaDonCuaTaiKhoan(MA, khachA).getDong().get(0).getConLai()).isEqualTo(2);   // phiếu hủy không tính
        assertThatThrownBy(() -> service.huyCuaTaiKhoan(p.getMa(), khachA, "KH A")).hasMessageContaining("không hủy được");

        PhieuTraHangDto p2 = service.taoPhieuCuaTaiKhoan(yeuCau(1), khachA, "KH A");
        em.flush();
        jdbc.update("UPDATE phieu_tra_hang SET trang_thai = 2 WHERE ma_phieu_tra = ?", p2.getMa());   // shop đã duyệt
        em.clear();
        assertThatThrownBy(() -> service.huyCuaTaiKhoan(p2.getMa(), khachA, "KH A")).hasMessageContaining("không hủy được");
        assertThat(service.danhSachCuaTaiKhoan(khachA)).hasSize(2);
    }
}
