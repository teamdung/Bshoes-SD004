package com.vn.test.bshoes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * #255: khi backend khởi động, tự tạo phần CSDL ca bán hàng / chấm công (#253) nếu máy chưa có — giống
 * code/tools/ca-ban-hang-253.sql: ca_ban_hang (+ chỉ mục 1 ca mở), loai_thu_chi (+ loại mẫu), phieu_thu_chi,
 * cham_cong, cột hoa_don.id_ca_ban_hang, rồi chuyển dữ liệu phien_ca cũ (#226) sang. Không xóa bảng / cột cũ
 * (chạy tay script 253 nếu muốn dọn). Máy mới tạo bảng chấm công lần đầu thì thêm chấm công mẫu cho các lịch đã qua.
 * Có rồi thì bỏ qua. Lỗi chỉ ghi log, backend vẫn chạy.
 */
@Component
@org.springframework.core.annotation.Order(10)   // sau NangCapCsdl (#262)
public class CaBanHangKhoiTao implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CaBanHangKhoiTao.class);

    static final List<String> LENH = List.of(
            """
            IF OBJECT_ID('ca_ban_hang') IS NULL
            CREATE TABLE ca_ban_hang
            (
                id_ca_ban_hang INT IDENTITY(1,1) NOT NULL,
                ma_ca VARCHAR(30) NOT NULL,
                id_nv_mo INT NOT NULL,
                gio_mo DATETIME NOT NULL,
                tien_dau_ca DECIMAL(19,2) NOT NULL,
                ghi_chu_mo NVARCHAR(255) NULL,
                id_nv_chot INT NULL,
                gio_chot DATETIME NULL,
                so_don INT NULL,
                tien_mat DECIMAL(19,2) NULL,
                chuyen_khoan DECIMAL(19,2) NULL,
                khac DECIMAL(19,2) NULL,
                doanh_thu DECIMAL(19,2) NULL,
                thu_tien_mat DECIMAL(19,2) NULL,
                chi_tien_mat DECIMAL(19,2) NULL,
                tong_thu DECIMAL(19,2) NULL,
                tong_chi DECIMAL(19,2) NULL,
                tien_mat_du_kien DECIMAL(19,2) NULL,
                tien_mat_thuc_te DECIMAL(19,2) NULL,
                chenh_lech DECIMAL(19,2) NULL,
                ly_do_lech NVARCHAR(255) NULL,
                trang_thai TINYINT NOT NULL CONSTRAINT DF_cbh_trang_thai DEFAULT 0,
                CONSTRAINT PK_ca_ban_hang PRIMARY KEY (id_ca_ban_hang),
                CONSTRAINT UQ_ca_ban_hang_ma UNIQUE (ma_ca),
                CONSTRAINT FK_cbh_nv_mo FOREIGN KEY (id_nv_mo) REFERENCES nhan_vien(id_nhan_vien),
                CONSTRAINT FK_cbh_nv_chot FOREIGN KEY (id_nv_chot) REFERENCES nhan_vien(id_nhan_vien),
                CONSTRAINT CK_cbh_trang_thai CHECK (trang_thai IN (0, 1))
            )""",
            "IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ca_ban_hang_dang_mo') "
                    + "CREATE UNIQUE INDEX UX_ca_ban_hang_dang_mo ON ca_ban_hang (trang_thai) WHERE trang_thai = 0",
            """
            IF OBJECT_ID('loai_thu_chi') IS NULL
            CREATE TABLE loai_thu_chi
            (
                id_loai INT IDENTITY(1,1) NOT NULL,
                ten_loai NVARCHAR(100) NOT NULL,
                loai VARCHAR(3) NOT NULL,
                trang_thai BIT NOT NULL CONSTRAINT DF_ltc_trang_thai DEFAULT 1,
                nguoi_tao NVARCHAR(100) NULL,
                ngay_tao DATETIME NOT NULL CONSTRAINT DF_ltc_ngay_tao DEFAULT SYSUTCDATETIME(),
                CONSTRAINT PK_loai_thu_chi PRIMARY KEY (id_loai),
                CONSTRAINT CK_ltc_loai CHECK (loai IN ('THU', 'CHI'))
            )""",
            """
            IF OBJECT_ID('phieu_thu_chi') IS NULL
            CREATE TABLE phieu_thu_chi
            (
                id_phieu INT IDENTITY(1,1) NOT NULL,
                ma_phieu VARCHAR(30) NOT NULL,
                id_ca_ban_hang INT NOT NULL,
                id_loai INT NOT NULL,
                loai VARCHAR(3) NOT NULL,
                so_tien DECIMAL(19,2) NOT NULL,
                hinh_thuc VARCHAR(15) NOT NULL,
                ghi_chu NVARCHAR(255) NULL,
                id_nv_lap INT NOT NULL,
                thoi_gian DATETIME NOT NULL,
                da_huy BIT NOT NULL CONSTRAINT DF_ptc_huy DEFAULT 0,
                id_nv_huy INT NULL,
                thoi_gian_huy DATETIME NULL,
                ly_do_huy NVARCHAR(255) NULL,
                CONSTRAINT PK_phieu_thu_chi PRIMARY KEY (id_phieu),
                CONSTRAINT UQ_phieu_thu_chi_ma UNIQUE (ma_phieu),
                CONSTRAINT FK_ptc_ca FOREIGN KEY (id_ca_ban_hang) REFERENCES ca_ban_hang(id_ca_ban_hang),
                CONSTRAINT FK_ptc_loai FOREIGN KEY (id_loai) REFERENCES loai_thu_chi(id_loai),
                CONSTRAINT FK_ptc_nv_lap FOREIGN KEY (id_nv_lap) REFERENCES nhan_vien(id_nhan_vien),
                CONSTRAINT FK_ptc_nv_huy FOREIGN KEY (id_nv_huy) REFERENCES nhan_vien(id_nhan_vien),
                CONSTRAINT CK_ptc_loai CHECK (loai IN ('THU', 'CHI')),
                CONSTRAINT CK_ptc_hinh_thuc CHECK (hinh_thuc IN ('TIEN_MAT', 'CHUYEN_KHOAN')),
                CONSTRAINT CK_ptc_so_tien CHECK (so_tien > 0)
            )""",
            "IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ptc_ca') CREATE INDEX IX_ptc_ca ON phieu_thu_chi (id_ca_ban_hang)",
            """
            IF OBJECT_ID('cham_cong') IS NULL
            CREATE TABLE cham_cong
            (
                id_cham_cong INT IDENTITY(1,1) NOT NULL,
                id_lich INT NOT NULL,
                gio_vao DATETIME NOT NULL,
                gio_ra DATETIME NULL,
                nguoi_sua NVARCHAR(100) NULL,
                ly_do_sua NVARCHAR(255) NULL,
                ngay_sua DATETIME NULL,
                CONSTRAINT PK_cham_cong PRIMARY KEY (id_cham_cong),
                CONSTRAINT UQ_cham_cong_lich UNIQUE (id_lich),
                CONSTRAINT FK_cham_cong_lich FOREIGN KEY (id_lich) REFERENCES lich_lam_viec(id_lich),
                CONSTRAINT CK_cham_cong_gio CHECK (gio_ra IS NULL OR gio_ra > gio_vao)
            )""",
            "IF COL_LENGTH('hoa_don', 'id_ca_ban_hang') IS NULL "
                    + "ALTER TABLE hoa_don ADD id_ca_ban_hang INT NULL CONSTRAINT FK_hoa_don_ca_ban_hang REFERENCES ca_ban_hang(id_ca_ban_hang)",
            """
            IF NOT EXISTS (SELECT 1 FROM loai_thu_chi)
            INSERT INTO loai_thu_chi (ten_loai, loai, nguoi_tao) VALUES
            (N'Nạp thêm tiền lẻ vào két', 'THU', N'Hệ thống'),
            (N'Thu khác', 'THU', N'Hệ thống'),
            (N'Mua vật dụng, văn phòng phẩm', 'CHI', N'Hệ thống'),
            (N'Trả lại tiền khách', 'CHI', N'Hệ thống'),
            (N'Nộp tiền về công ty', 'CHI', N'Hệ thống'),
            (N'Chi khác', 'CHI', N'Hệ thống')""",
            // phiên ca cũ (#226): giờ mở / chốt = giờ vào / ra; phiên = ca bán hàng đã chốt; hóa đơn gắn theo
            """
            IF OBJECT_ID('phien_ca') IS NOT NULL
            EXEC('INSERT INTO cham_cong (id_lich, gio_vao, gio_ra, nguoi_sua, ly_do_sua, ngay_sua)
                  SELECT p.id_lich, p.gio_mo, CASE WHEN p.gio_chot > p.gio_mo THEN p.gio_chot END, N''Hệ thống'', N''Chuyển từ phiên ca cũ (#253)'', SYSUTCDATETIME()
                  FROM phien_ca p WHERE NOT EXISTS (SELECT 1 FROM cham_cong c WHERE c.id_lich = p.id_lich)')""",
            """
            IF OBJECT_ID('phien_ca') IS NOT NULL
            EXEC('INSERT INTO ca_ban_hang (ma_ca, id_nv_mo, gio_mo, tien_dau_ca, id_nv_chot, gio_chot, so_don, tien_mat, chuyen_khoan, khac, doanh_thu,
                      thu_tien_mat, chi_tien_mat, tong_thu, tong_chi, tien_mat_du_kien, tien_mat_thuc_te, chenh_lech, ly_do_lech, ghi_chu_mo, trang_thai)
                  SELECT ''CBH-CU-'' + CAST(p.id_phien AS VARCHAR(10)), p.id_nhan_vien, p.gio_mo, p.tien_dau_ca, p.id_nhan_vien, ISNULL(p.gio_chot, p.gio_mo),
                      ISNULL(p.so_don, 0), ISNULL(p.tien_mat, 0), ISNULL(p.chuyen_khoan, 0), ISNULL(p.khac, 0), ISNULL(p.doanh_thu, 0), 0, 0, 0, 0,
                      p.tien_mat_du_kien, p.tien_mat_thuc_te, p.chenh_lech, p.ly_do_lech, N''Chuyển từ phiên ca cũ (#253)'', 1
                  FROM phien_ca p WHERE NOT EXISTS (SELECT 1 FROM ca_ban_hang c WHERE c.ma_ca = ''CBH-CU-'' + CAST(p.id_phien AS VARCHAR(10)))')""",
            """
            IF COL_LENGTH('hoa_don', 'id_phien_ca') IS NOT NULL
            EXEC('UPDATE h SET id_ca_ban_hang = c.id_ca_ban_hang FROM hoa_don h
                  JOIN ca_ban_hang c ON c.ma_ca = ''CBH-CU-'' + CAST(h.id_phien_ca AS VARCHAR(10))
                  WHERE h.id_phien_ca IS NOT NULL AND h.id_ca_ban_hang IS NULL')""");

    /**
     * Chấm công mẫu cho lịch đã qua chưa chấm (giống tools/cham-cong-mau-255.sql): theo id_lich % 10 —
     * 0 vắng, 1–2 đi muộn 6–19′, 3 về sớm 10–30′, còn lại đúng giờ (vào sớm 0–10′, ra muộn 0–8′). Giờ lưu UTC.
     */
    static final String CHAM_CONG_MAU = """
            INSERT INTO cham_cong (id_lich, gio_vao, gio_ra)
            SELECT l.id_lich,
                   DATEADD(MINUTE, CASE WHEN l.id_lich % 10 IN (1, 2) THEN 6 + l.id_lich % 14 ELSE -(l.id_lich % 11) END, x.bd),
                   DATEADD(MINUTE, CASE WHEN l.id_lich % 10 = 3 THEN -(10 + l.id_lich % 21) ELSE l.id_lich % 9 END, x.kt)
            FROM lich_lam_viec l
            JOIN ca_lam_viec c ON c.id_ca = l.id_ca
            CROSS APPLY (SELECT DATEADD(HOUR, -7, CAST(l.ngay_lam AS DATETIME) + CAST(c.gio_bat_dau AS DATETIME)) AS bd,
                                DATEADD(HOUR, -7, CAST(l.ngay_lam AS DATETIME) + CAST(c.gio_ket_thuc AS DATETIME)) AS kt) x
            WHERE l.da_huy = 0 AND l.id_lich % 10 <> 0
              AND l.ngay_lam < CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE)
              AND NOT EXISTS (SELECT 1 FROM cham_cong cc WHERE cc.id_lich = l.id_lich)""";

    private final JdbcTemplate jdbc;

    public CaBanHangKhoiTao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        khoiTao();
    }

    /** Chạy lần lượt các lệnh (mỗi lệnh tự kiểm tra đã có chưa); trả true nếu không lệnh nào lỗi. */
    public boolean khoiTao() {
        boolean chamCongMoi;
        try {
            chamCongMoi = jdbc.queryForObject("SELECT CASE WHEN OBJECT_ID('cham_cong') IS NULL THEN 1 ELSE 0 END", Integer.class) == 1;
        } catch (RuntimeException e) {
            log.warn("Ca bán hàng: không kiểm tra được CSDL ({}). Chạy tay code/tools/ca-ban-hang-253.sql.", e.getMessage());
            return false;
        }
        boolean ok = true;
        for (String l : LENH) {
            try {
                jdbc.execute(l);
            } catch (RuntimeException e) {
                ok = false;
                log.warn("Ca bán hàng: không tự tạo được phần CSDL ({}). Chạy tay code/tools/ca-ban-hang-253.sql.", e.getMessage());
            }
        }
        if (ok && chamCongMoi) {
            try {
                jdbc.execute(CHAM_CONG_MAU);
            } catch (RuntimeException e) {
                log.warn("Ca bán hàng: không thêm được chấm công mẫu ({}).", e.getMessage());
            }
        }
        return ok;
    }
}
