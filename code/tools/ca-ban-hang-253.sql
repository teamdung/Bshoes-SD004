/*
   #253: tách CA BÁN HÀNG và CA LÀM VIỆC (review giáo viên).
     ca_ban_hang       ca bán hàng toàn cửa hàng — Admin / Quản lý mở (tiền đầu ca) và chốt (đếm tiền, đối chiếu);
                       tại 1 thời điểm chỉ 1 ca đang mở (chỉ mục UX_ca_ban_hang_dang_mo)
     loai_thu_chi      loại phiếu thu / chi (sửa được ở màn Ca bán hàng)
     phieu_thu_chi     phiếu thu / chi trong ca bán hàng (tiền mặt / chuyển khoản), hủy được khi ca còn mở
     cham_cong         chấm công theo lịch làm việc: nhân viên bấm Vào ca / Tan ca; QL / Admin sửa giờ (bắt buộc lý do)
     hoa_don.id_ca_ban_hang  hóa đơn tại quầy thanh toán trong ca bán hàng nào
   Bỏ mô hình cũ #226 (mỗi nhân viên tự mở / chốt phiên_ca): phiên cũ chuyển thành chấm công + ca bán hàng đã chốt,
   hóa đơn chuyển sang id_ca_ban_hang, rồi xóa hoa_don.id_phien_ca và bảng phien_ca.
   Giờ (DATETIME) lưu UTC như các bảng khác. Chạy lại không sao; máy dựng mới từ sqlBshoes.sql đã có (mục 25d3).
   Từ #255 backend tự tạo các bảng này khi khởi động (CaBanHangKhoiTao, không xóa phien_ca); chạy tay script này để dọn hẳn bảng cũ.
   sqlcmd -S localhost -U sa -P <mk> -d BShoes -C -I -f 65001 -i code/tools/ca-ban-hang-253.sql
*/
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
    -- số liệu chụp lại lúc chốt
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
    trang_thai TINYINT NOT NULL CONSTRAINT DF_cbh_trang_thai DEFAULT 0,   -- 0 đang mở, 1 đã chốt
    CONSTRAINT PK_ca_ban_hang PRIMARY KEY (id_ca_ban_hang),
    CONSTRAINT UQ_ca_ban_hang_ma UNIQUE (ma_ca),
    CONSTRAINT FK_cbh_nv_mo FOREIGN KEY (id_nv_mo) REFERENCES nhan_vien(id_nhan_vien),
    CONSTRAINT FK_cbh_nv_chot FOREIGN KEY (id_nv_chot) REFERENCES nhan_vien(id_nhan_vien),
    CONSTRAINT CK_cbh_trang_thai CHECK (trang_thai IN (0, 1))
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ca_ban_hang_dang_mo')
    CREATE UNIQUE INDEX UX_ca_ban_hang_dang_mo ON ca_ban_hang (trang_thai) WHERE trang_thai = 0;   -- toàn cửa hàng tối đa 1 ca đang mở
GO
IF OBJECT_ID('loai_thu_chi') IS NULL
CREATE TABLE loai_thu_chi
(
    id_loai INT IDENTITY(1,1) NOT NULL,
    ten_loai NVARCHAR(100) NOT NULL,
    loai VARCHAR(3) NOT NULL,                       -- THU | CHI
    trang_thai BIT NOT NULL CONSTRAINT DF_ltc_trang_thai DEFAULT 1,
    nguoi_tao NVARCHAR(100) NULL,
    ngay_tao DATETIME NOT NULL CONSTRAINT DF_ltc_ngay_tao DEFAULT SYSUTCDATETIME(),
    CONSTRAINT PK_loai_thu_chi PRIMARY KEY (id_loai),
    CONSTRAINT CK_ltc_loai CHECK (loai IN ('THU', 'CHI'))
);
GO
IF OBJECT_ID('phieu_thu_chi') IS NULL
CREATE TABLE phieu_thu_chi
(
    id_phieu INT IDENTITY(1,1) NOT NULL,
    ma_phieu VARCHAR(30) NOT NULL,
    id_ca_ban_hang INT NOT NULL,
    id_loai INT NOT NULL,
    loai VARCHAR(3) NOT NULL,                       -- THU | CHI (chép từ loại lúc lập)
    so_tien DECIMAL(19,2) NOT NULL,
    hinh_thuc VARCHAR(15) NOT NULL,                 -- TIEN_MAT | CHUYEN_KHOAN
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
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ptc_ca')
    CREATE INDEX IX_ptc_ca ON phieu_thu_chi (id_ca_ban_hang);
GO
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
);
GO
IF COL_LENGTH('hoa_don', 'id_ca_ban_hang') IS NULL
    ALTER TABLE hoa_don ADD id_ca_ban_hang INT NULL CONSTRAINT FK_hoa_don_ca_ban_hang REFERENCES ca_ban_hang(id_ca_ban_hang);
GO

/* Loại thu / chi mẫu */
IF NOT EXISTS (SELECT 1 FROM loai_thu_chi)
INSERT INTO loai_thu_chi (ten_loai, loai, nguoi_tao) VALUES
(N'Nạp thêm tiền lẻ vào két', 'THU', N'Hệ thống'),
(N'Thu khác', 'THU', N'Hệ thống'),
(N'Mua vật dụng, văn phòng phẩm', 'CHI', N'Hệ thống'),
(N'Trả lại tiền khách', 'CHI', N'Hệ thống'),
(N'Nộp tiền về công ty', 'CHI', N'Hệ thống'),
(N'Chi khác', 'CHI', N'Hệ thống');
GO

/* Chuyển dữ liệu mô hình cũ #226 (phien_ca) rồi bỏ */
IF OBJECT_ID('phien_ca') IS NOT NULL
BEGIN
    -- giờ mở / chốt của phiên cũ = giờ vào / ra ca làm việc
    EXEC('INSERT INTO cham_cong (id_lich, gio_vao, gio_ra, nguoi_sua, ly_do_sua, ngay_sua)
          SELECT p.id_lich, p.gio_mo, CASE WHEN p.gio_chot > p.gio_mo THEN p.gio_chot END, N''Hệ thống'', N''Chuyển từ phiên ca cũ (#253)'', SYSUTCDATETIME()
          FROM phien_ca p WHERE NOT EXISTS (SELECT 1 FROM cham_cong c WHERE c.id_lich = p.id_lich)');
    -- phiên cũ = ca bán hàng đã chốt (giữ số liệu), hóa đơn gắn theo
    EXEC('INSERT INTO ca_ban_hang (ma_ca, id_nv_mo, gio_mo, tien_dau_ca, id_nv_chot, gio_chot, so_don, tien_mat, chuyen_khoan, khac, doanh_thu,
              thu_tien_mat, chi_tien_mat, tong_thu, tong_chi, tien_mat_du_kien, tien_mat_thuc_te, chenh_lech, ly_do_lech, ghi_chu_mo, trang_thai)
          SELECT ''CBH-CU-'' + CAST(p.id_phien AS VARCHAR(10)), p.id_nhan_vien, p.gio_mo, p.tien_dau_ca, p.id_nhan_vien, ISNULL(p.gio_chot, p.gio_mo),
              ISNULL(p.so_don, 0), ISNULL(p.tien_mat, 0), ISNULL(p.chuyen_khoan, 0), ISNULL(p.khac, 0), ISNULL(p.doanh_thu, 0), 0, 0, 0, 0,
              p.tien_mat_du_kien, p.tien_mat_thuc_te, p.chenh_lech, p.ly_do_lech, N''Chuyển từ phiên ca cũ (#253)'', 1
          FROM phien_ca p WHERE NOT EXISTS (SELECT 1 FROM ca_ban_hang c WHERE c.ma_ca = ''CBH-CU-'' + CAST(p.id_phien AS VARCHAR(10)))');
    IF COL_LENGTH('hoa_don', 'id_phien_ca') IS NOT NULL
    BEGIN
        EXEC('UPDATE h SET id_ca_ban_hang = c.id_ca_ban_hang FROM hoa_don h
              JOIN ca_ban_hang c ON c.ma_ca = ''CBH-CU-'' + CAST(h.id_phien_ca AS VARCHAR(10)) WHERE h.id_phien_ca IS NOT NULL AND h.id_ca_ban_hang IS NULL');
        DECLARE @fk SYSNAME = (SELECT TOP 1 f.name FROM sys.foreign_keys f JOIN sys.foreign_key_columns fc ON fc.constraint_object_id = f.object_id
                               WHERE f.parent_object_id = OBJECT_ID('hoa_don') AND COL_NAME(fc.parent_object_id, fc.parent_column_id) = 'id_phien_ca');
        IF @fk IS NOT NULL EXEC('ALTER TABLE hoa_don DROP CONSTRAINT ' + @fk);
        ALTER TABLE hoa_don DROP COLUMN id_phien_ca;
    END
    DROP TABLE phien_ca;
END
GO
