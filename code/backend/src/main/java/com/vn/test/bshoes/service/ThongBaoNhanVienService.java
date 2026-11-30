package com.vn.test.bshoes.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * #226: chuông thông báo cho nhân viên (bảng thong_bao_nhan_vien) — được xếp / đổi / hủy ca, ca lệch tiền chờ xác nhận...
 * Giờ lưu UTC như các bảng khác.
 */
@Service
public class ThongBaoNhanVienService {

    public record ThongBaoNv(int id, String tieuDe, String noiDung, String duongDan, boolean daDoc, Instant ngayTao) {
    }

    private final JdbcTemplate jdbc;

    public ThongBaoNhanVienService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void ghi(int idNhanVien, String tieuDe, String noiDung, String duongDan) {
        jdbc.update("INSERT INTO thong_bao_nhan_vien (id_nhan_vien, tieu_de, noi_dung, duong_dan) VALUES (?, ?, ?, ?)",
                idNhanVien, cat(tieuDe, 200), cat(noiDung, 500), cat(duongDan, 200));
    }

    /** Gửi cho mọi quản lý / admin đang làm. */
    public void ghiQuanLy(String tieuDe, String noiDung, String duongDan) {
        for (Integer id : jdbc.queryForList("SELECT n.id_nhan_vien FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro "
                + "WHERE v.ma_vai_tro IN ('ADMIN', 'MANAGER') AND n.trang_thai = 1 AND n.trang_thai_xoa = 0", Integer.class)) {
            ghi(id, tieuDe, noiDung, duongDan);
        }
    }

    public List<ThongBaoNv> danhSach(int idNhanVien) {
        return jdbc.query("SELECT TOP 30 id_thong_bao, tieu_de, noi_dung, duong_dan, da_doc, ngay_tao FROM thong_bao_nhan_vien "
                        + "WHERE id_nhan_vien = ? ORDER BY id_thong_bao DESC",
                (rs, i) -> new ThongBaoNv(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getBoolean(5),
                        rs.getObject(6, LocalDateTime.class).toInstant(ZoneOffset.UTC)), idNhanVien);
    }

    public int demChuaDoc(int idNhanVien) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM thong_bao_nhan_vien WHERE id_nhan_vien = ? AND da_doc = 0", Integer.class, idNhanVien);
        return n == null ? 0 : n;
    }

    public void docMot(int idNhanVien, int idThongBao) {
        jdbc.update("UPDATE thong_bao_nhan_vien SET da_doc = 1 WHERE id_thong_bao = ? AND id_nhan_vien = ?", idThongBao, idNhanVien);
    }

    public void docHet(int idNhanVien) {
        jdbc.update("UPDATE thong_bao_nhan_vien SET da_doc = 1 WHERE id_nhan_vien = ? AND da_doc = 0", idNhanVien);
    }

    private static String cat(String s, int n) {
        return s == null || s.length() <= n ? s : s.substring(0, n - 1) + "…";
    }
}
