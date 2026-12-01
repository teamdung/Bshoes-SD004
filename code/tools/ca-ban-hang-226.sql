/*
   #226: ca bán hàng (mô hình CHỐT CA — ai mở ca thì người đó chốt ca):
     ca_lam_viec          ca mẫu (giờ bắt đầu / kết thúc trong ngày)
     lich_lam_viec        xếp ca cho nhân viên theo ngày (hủy = da_huy, không xóa)
     phien_ca             phiên bán hàng: mở ca (tiền đầu ca) → chốt ca (đếm tiền mặt, đối chiếu, lệch thì chờ QL xác nhận)
     hoa_don.id_phien_ca  hóa đơn tại quầy thanh toán trong phiên nào
     thong_bao_nhan_vien  chuông thông báo cho nhân viên (được xếp / đổi / hủy ca, ca lệch tiền chờ xác nhận)
   Giờ (DATETIME) lưu theo UTC như các bảng khác; ngay_lam / gio_* là giờ Việt Nam.
   Máy đang dùng CSDL cũ chạy 1 lần (chạy lại không sao); máy dựng mới từ sqlBshoes.sql đã có (mục 25d3).
   sqlcmd -S localhost -U sa -P <mk> -d BShoes -C -I -f 65001 -i code/tools/ca-ban-hang-226.sql   (-f 65001: đọc file UTF-8, không thì chữ có dấu bị lỗi)
*/
IF OBJECT_ID('ca_lam_viec') IS NULL
CREATE TABLE ca_lam_viec
(
    id_ca INT IDENTITY(1,1) NOT NULL,
    ten_ca NVARCHAR(100) NOT NULL,
    gio_bat_dau TIME(0) NOT NULL,
    gio_ket_thuc TIME(0) NOT NULL,
    mo_ta NVARCHAR(255) NULL,
    trang_thai BIT NOT NULL CONSTRAINT DF_ca_lam_viec_trang_thai DEFAULT 1,      -- 1 hoạt động, 0 ngừng
    trang_thai_xoa BIT NOT NULL CONSTRAINT DF_ca_lam_viec_xoa DEFAULT 0,
    nguoi_tao NVARCHAR(100) NULL,
    ngay_tao DATETIME NOT NULL CONSTRAINT DF_ca_lam_viec_ngay_tao DEFAULT SYSUTCDATETIME(),
    nguoi_cap_nhat NVARCHAR(100) NULL,
    ngay_cap_nhat DATETIME NULL,
    CONSTRAINT PK_ca_lam_viec PRIMARY KEY (id_ca),
    CONSTRAINT CK_ca_lam_viec_gio CHECK (gio_ket_thuc > gio_bat_dau)
);
GO
IF OBJECT_ID('lich_lam_viec') IS NULL
CREATE TABLE lich_lam_viec
(
    id_lich INT IDENTITY(1,1) NOT NULL,
    id_nhan_vien INT NOT NULL,
    id_ca INT NOT NULL,
    ngay_lam DATE NOT NULL,
    ghi_chu NVARCHAR(255) NULL,
    da_huy BIT NOT NULL CONSTRAINT DF_lich_lam_viec_huy DEFAULT 0,
    nguoi_tao NVARCHAR(100) NULL,
    ngay_tao DATETIME NOT NULL CONSTRAINT DF_lich_lam_viec_ngay_tao DEFAULT SYSUTCDATETIME(),
    nguoi_cap_nhat NVARCHAR(100) NULL,
    ngay_cap_nhat DATETIME NULL,
    CONSTRAINT PK_lich_lam_viec PRIMARY KEY (id_lich),
    CONSTRAINT FK_lich_lam_viec_nhan_vien FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id_nhan_vien),
    CONSTRAINT FK_lich_lam_viec_ca FOREIGN KEY (id_ca) REFERENCES ca_lam_viec(id_ca)
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_lich_lam_viec_nv_ca_ngay')
    CREATE UNIQUE INDEX UX_lich_lam_viec_nv_ca_ngay ON lich_lam_viec (id_nhan_vien, id_ca, ngay_lam) WHERE da_huy = 0;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_lich_lam_viec_ngay')
    CREATE INDEX IX_lich_lam_viec_ngay ON lich_lam_viec (ngay_lam, id_nhan_vien);
GO
IF OBJECT_ID('phien_ca') IS NULL
CREATE TABLE phien_ca
(
    id_phien INT IDENTITY(1,1) NOT NULL,
    id_lich INT NOT NULL,
    id_nhan_vien INT NOT NULL,
    gio_mo DATETIME NOT NULL,
    tien_dau_ca DECIMAL(19,2) NOT NULL,
    phut_muon INT NOT NULL CONSTRAINT DF_phien_ca_muon DEFAULT 0,
    gio_chot DATETIME NULL,
    -- số liệu chốt (chụp lại lúc chốt ca)
    so_don INT NULL,
    tien_mat DECIMAL(19,2) NULL,
    chuyen_khoan DECIMAL(19,2) NULL,
    khac DECIMAL(19,2) NULL,
    doanh_thu DECIMAL(19,2) NULL,
    tien_mat_du_kien DECIMAL(19,2) NULL,
    tien_mat_thuc_te DECIMAL(19,2) NULL,
    chenh_lech DECIMAL(19,2) NULL,
    ly_do_lech NVARCHAR(255) NULL,
    /* 0 = đang mở, 1 = đã chốt (khớp), 2 = đã chốt — lệch, chờ quản lý xác nhận, 3 = lệch — quản lý đã xác nhận */
    trang_thai TINYINT NOT NULL CONSTRAINT DF_phien_ca_trang_thai DEFAULT 0,
    nguoi_xac_nhan NVARCHAR(100) NULL,
    ngay_xac_nhan DATETIME NULL,
    ghi_chu_xac_nhan NVARCHAR(255) NULL,
    CONSTRAINT PK_phien_ca PRIMARY KEY (id_phien),
    CONSTRAINT UQ_phien_ca_lich UNIQUE (id_lich),
    CONSTRAINT FK_phien_ca_lich FOREIGN KEY (id_lich) REFERENCES lich_lam_viec(id_lich),
    CONSTRAINT FK_phien_ca_nhan_vien FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id_nhan_vien),
    CONSTRAINT CK_phien_ca_trang_thai CHECK (trang_thai IN (0, 1, 2, 3))
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_phien_ca_dang_mo')
    CREATE UNIQUE INDEX UX_phien_ca_dang_mo ON phien_ca (id_nhan_vien) WHERE trang_thai = 0;   -- mỗi NV tối đa 1 ca đang mở
GO
IF COL_LENGTH('hoa_don', 'id_phien_ca') IS NULL
    ALTER TABLE hoa_don ADD id_phien_ca INT NULL CONSTRAINT FK_hoa_don_phien_ca REFERENCES phien_ca(id_phien);
GO
IF OBJECT_ID('thong_bao_nhan_vien') IS NULL
CREATE TABLE thong_bao_nhan_vien
(
    id_thong_bao INT IDENTITY(1,1) NOT NULL,
    id_nhan_vien INT NOT NULL,
    tieu_de NVARCHAR(200) NOT NULL,
    noi_dung NVARCHAR(500) NULL,
    duong_dan NVARCHAR(200) NULL,
    da_doc BIT NOT NULL CONSTRAINT DF_tbnv_da_doc DEFAULT 0,
    ngay_tao DATETIME NOT NULL CONSTRAINT DF_tbnv_ngay_tao DEFAULT SYSUTCDATETIME(),
    CONSTRAINT PK_thong_bao_nhan_vien PRIMARY KEY (id_thong_bao),
    CONSTRAINT FK_tbnv_nhan_vien FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id_nhan_vien)
);
GO
/* Dữ liệu mẫu: 4 ca + lịch tuần này và tuần sau (theo ngày chạy script) cho nhân viên đang làm, trừ Admin. */
IF NOT EXISTS (SELECT 1 FROM ca_lam_viec)
    INSERT INTO ca_lam_viec (ten_ca, gio_bat_dau, gio_ket_thuc, mo_ta, nguoi_tao) VALUES
    (N'Ca sáng', '08:00', '12:00', N'Bán hàng buổi sáng', N'Hệ thống'),
    (N'Ca chiều', '13:00', '17:00', N'Bán hàng buổi chiều', N'Hệ thống'),
    (N'Ca tối', '17:00', '22:00', N'Bán hàng buổi tối', N'Hệ thống'),
    (N'Ca hành chính', '08:00', '17:00', N'Quản lý / kho', N'Hệ thống');
GO
IF NOT EXISTS (SELECT 1 FROM lich_lam_viec)
BEGIN
    DECLARE @homNay DATE = CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE);
    DECLARE @thu2 DATE = DATEADD(DAY, -((DATEDIFF(DAY, '19000101', @homNay)) % 7), @homNay);   -- 1900-01-01 là thứ 2
    ;WITH ngay AS (
        SELECT 0 AS i UNION ALL SELECT i + 1 FROM ngay WHERE i < 13
    ), nv AS (
        SELECT n.id_nhan_vien, v.ma_vai_tro, ROW_NUMBER() OVER (ORDER BY n.id_nhan_vien) AS stt
        FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro
        WHERE v.ma_vai_tro <> 'ADMIN' AND n.trang_thai = 1 AND n.trang_thai_xoa = 0
    )
    INSERT INTO lich_lam_viec (id_nhan_vien, id_ca, ngay_lam, ghi_chu, nguoi_tao)
    SELECT nv.id_nhan_vien,
           (SELECT id_ca FROM ca_lam_viec WHERE ten_ca = CASE
                WHEN nv.ma_vai_tro = 'MANAGER' THEN N'Ca hành chính'
                WHEN (nv.stt + ngay.i) % 3 = 0 THEN N'Ca sáng'
                WHEN (nv.stt + ngay.i) % 3 = 1 THEN N'Ca chiều'
                ELSE N'Ca tối' END),
           DATEADD(DAY, ngay.i, @thu2), NULL, N'Hệ thống'
    FROM nv CROSS JOIN ngay
    WHERE NOT (nv.ma_vai_tro = 'MANAGER' AND ngay.i % 7 = 6);   -- quản lý nghỉ chủ nhật
END
GO
