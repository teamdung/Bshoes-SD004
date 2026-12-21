/*
   Nâng cấp CSDL cho máy đang dùng CSDL cũ (#262) — backend chạy file này MỖI LẦN KHỞI ĐỘNG (NangCapCsdl),
   từng khối tách bởi GO, mỗi khối tự kiểm tra đã có chưa (chạy lại không đổi gì, không xóa / sửa dữ liệu đang có).
   Nội dung = các mục 25c → 25d5 của code/sqlBshoes.sql (chat, ngân hàng liên kết, điểm thưởng, ca làm việc / lịch /
   chấm công / ca bán hàng / thu chi, vòng quay, thử giày) + trạng thái 5 của phiếu trả hàng (#241).
   SỬA Ở sqlBshoes.sql THÌ SỬA CẢ Ở ĐÂY (test NangCapCsdlDbIT so cấu trúc CSDL cũ sau nâng cấp với CSDL mới).
*/

/* #241: khách tự hủy yêu cầu trả hàng → phieu_tra_hang.trang_thai = 5 */
IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_pt_trang_thai' AND definition NOT LIKE '%5%')
BEGIN
    ALTER TABLE phieu_tra_hang DROP CONSTRAINT CK_pt_trang_thai;
    ALTER TABLE phieu_tra_hang ADD CONSTRAINT CK_pt_trang_thai CHECK (trang_thai IN (0, 1, 2, 3, 4, 5));
END
GO

/* ============================================================
   25c. BOX CHAT KHÁCH ↔ CỬA HÀNG (#203)
   ============================================================ */

/* #203: box chat khách ↔ cửa hàng. trang_thai: AI (trợ lý AI trả lời) | NHAN_VIEN (nhân viên đã nhận, AI dừng) | DONG.
   khoa = khóa bí mật trình duyệt khách giữ (khách vãng lai không có tài khoản). */
IF OBJECT_ID('cuoc_tro_chuyen') IS NULL
CREATE TABLE cuoc_tro_chuyen
(
    id_cuoc_tro_chuyen INT IDENTITY(1,1) NOT NULL,
    khoa VARCHAR(64) NOT NULL,
    id_khach_hang INT NULL,
    ten_khach NVARCHAR(100) NULL,
    trang_thai VARCHAR(20) NOT NULL CONSTRAINT DF_cuoc_tro_chuyen_tt DEFAULT 'AI',
    can_nhan_vien BIT NOT NULL CONSTRAINT DF_cuoc_tro_chuyen_cnv DEFAULT 0,
    id_nhan_vien INT NULL,
    ngay_tao DATETIME NOT NULL CONSTRAINT DF_cuoc_tro_chuyen_nt DEFAULT GETDATE(),
    tin_cuoi_luc DATETIME NOT NULL CONSTRAINT DF_cuoc_tro_chuyen_tcl DEFAULT GETDATE(),
    nv_da_doc_den INT NOT NULL CONSTRAINT DF_cuoc_tro_chuyen_dd DEFAULT 0,
    CONSTRAINT PK_cuoc_tro_chuyen PRIMARY KEY (id_cuoc_tro_chuyen),
    CONSTRAINT UQ_cuoc_tro_chuyen_khoa UNIQUE (khoa),
    CONSTRAINT FK_cuoc_tro_chuyen_kh FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id_khach_hang),
    CONSTRAINT FK_cuoc_tro_chuyen_nv FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id_nhan_vien),
    CONSTRAINT CK_cuoc_tro_chuyen_tt CHECK (trang_thai IN ('AI', 'NHAN_VIEN', 'DONG'))
);
GO
/* nguoi_gui: KHACH | AI | NHAN_VIEN | HE_THONG (thông báo trong khung chat) */
IF OBJECT_ID('tin_nhan') IS NULL
CREATE TABLE tin_nhan
(
    id_tin_nhan INT IDENTITY(1,1) NOT NULL,
    id_cuoc_tro_chuyen INT NOT NULL,
    nguoi_gui VARCHAR(10) NOT NULL,
    id_nhan_vien INT NULL,
    noi_dung NVARCHAR(2000) NOT NULL,
    anh VARCHAR(300) NULL,                 /* #211: ảnh đính kèm (/api/uploads/chat/...) — tin chỉ có ảnh thì noi_dung = '' */
    thoi_gian DATETIME NOT NULL CONSTRAINT DF_tin_nhan_tg DEFAULT GETDATE(),
    CONSTRAINT PK_tin_nhan PRIMARY KEY (id_tin_nhan),
    CONSTRAINT FK_tin_nhan_ctc FOREIGN KEY (id_cuoc_tro_chuyen) REFERENCES cuoc_tro_chuyen(id_cuoc_tro_chuyen),
    CONSTRAINT FK_tin_nhan_nv FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id_nhan_vien),
    CONSTRAINT CK_tin_nhan_nguoi_gui CHECK (nguoi_gui IN ('KHACH', 'AI', 'NHAN_VIEN', 'HE_THONG'))
);
GO
-- #211: DB tạo trước khi có cột ảnh
IF COL_LENGTH('tin_nhan', 'anh') IS NULL
    ALTER TABLE tin_nhan ADD anh VARCHAR(300) NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_tin_nhan_ctc')
    CREATE INDEX IX_tin_nhan_ctc ON tin_nhan (id_cuoc_tro_chuyen, id_tin_nhan);
GO


/* ============================================================
   25d. NGÂN HÀNG / THẺ LIÊN KẾT CỦA KHÁCH (#215)
   ============================================================ */

/* #215: ngân hàng / thẻ khách liên kết để thanh toán (mô phỏng). Chỉ lưu thông tin hiển thị — KHÔNG lưu số thẻ /
   số tài khoản đầy đủ, KHÔNG lưu CVV. loai: NGAN_HANG (tài khoản / thẻ ATM nội địa) | THE (Visa / Mastercard / JCB). */
IF OBJECT_ID('phuong_thuc_lien_ket') IS NULL
CREATE TABLE phuong_thuc_lien_ket
(
    id_lien_ket INT IDENTITY(1,1) NOT NULL,
    id_khach_hang INT NOT NULL,
    loai VARCHAR(10) NOT NULL,
    ma_ngan_hang VARCHAR(20) NOT NULL,          -- VCB, TCB… hoặc VISA / MASTERCARD / JCB
    ten_ngan_hang NVARCHAR(100) NOT NULL,
    chu_tai_khoan NVARCHAR(100) NOT NULL,
    so_cuoi CHAR(4) NOT NULL,
    het_han VARCHAR(5) NULL,                     -- MM/YY (thẻ)
    mac_dinh BIT NOT NULL CONSTRAINT DF_ptlk_mac_dinh DEFAULT 0,
    trang_thai_xoa BIT NOT NULL CONSTRAINT DF_ptlk_xoa DEFAULT 0,
    ngay_tao DATETIME NOT NULL CONSTRAINT DF_ptlk_ngay_tao DEFAULT GETDATE(),
    CONSTRAINT PK_phuong_thuc_lien_ket PRIMARY KEY (id_lien_ket),
    CONSTRAINT FK_ptlk_khach_hang FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id_khach_hang),
    CONSTRAINT CK_ptlk_loai CHECK (loai IN ('NGAN_HANG', 'THE'))
);
GO


/* ============================================================
   25d2. CẤU HÌNH ĐIỂM THƯỞNG, LOẠI GIAO DỊCH ĐIỂM MỚI (#221)
   ============================================================ */

/* #221: cấu hình chương trình điểm thưởng (1 dòng, id = 1) — quản lý sửa ở màn Điểm thưởng. */
IF OBJECT_ID('cau_hinh_diem') IS NULL
CREATE TABLE cau_hinh_diem
(
    id INT NOT NULL,
    phan_tram_tich INT NOT NULL,            -- % tiền hàng quy ra điểm
    gia_tri_diem INT NOT NULL,              -- 1 điểm = ? ₫
    toi_da_phan_tram_don INT NOT NULL,      -- dùng điểm tối đa % tiền hàng
    nguong_bac BIGINT NOT NULL,             -- chi tiêu 12 tháng để lên Bạc / Vàng
    nguong_vang BIGINT NOT NULL,
    he_so_dong DECIMAL(4, 2) NOT NULL,
    he_so_bac DECIMAL(4, 2) NOT NULL,
    he_so_vang DECIMAL(4, 2) NOT NULL,
    thang_het_han INT NOT NULL,             -- ví điểm hết hạn sau N tháng không có đơn Hoàn thành
    ngay_bao_truoc INT NOT NULL,            -- báo khách trước N ngày
    diem_sn_dong INT NOT NULL,              -- điểm tặng sinh nhật theo hạng
    diem_sn_bac INT NOT NULL,
    diem_sn_vang INT NOT NULL,
    gui_email BIT NOT NULL,                 -- gửi email khi tặng sinh nhật / báo hết hạn (chuông luôn có)
    nguoi_cap_nhat NVARCHAR(100) NULL,
    ngay_cap_nhat DATETIME NULL,
    CONSTRAINT PK_cau_hinh_diem PRIMARY KEY (id),
    CONSTRAINT CK_cau_hinh_diem_mot_dong CHECK (id = 1)
);
GO
IF NOT EXISTS (SELECT 1 FROM cau_hinh_diem)
    INSERT INTO cau_hinh_diem (id, phan_tram_tich, gia_tri_diem, toi_da_phan_tram_don, nguong_bac, nguong_vang,
                               he_so_dong, he_so_bac, he_so_vang, thang_het_han, ngay_bao_truoc,
                               diem_sn_dong, diem_sn_bac, diem_sn_vang, gui_email)
    VALUES (1, 1, 1000, 50, 5000000, 15000000, 1.0, 1.5, 2.0, 12, 30, 50, 100, 200, 0);
GO
/* #221: thêm loại giao dịch điểm: điều chỉnh thủ công, tặng sinh nhật, hết hạn */
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_lsd_loai' AND definition LIKE '%HET_HAN%')
BEGIN
    IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_lsd_loai') ALTER TABLE lich_su_diem DROP CONSTRAINT CK_lsd_loai;
    ALTER TABLE lich_su_diem ADD CONSTRAINT CK_lsd_loai
        CHECK (loai IN ('TICH', 'DUNG', 'HOAN_DUNG', 'TRU_TICH', 'DIEU_CHINH', 'SINH_NHAT', 'HET_HAN'));
END
GO
/* #221: mốc hoạt động đã báo "điểm sắp hết hạn" (không báo lặp cho cùng một mốc) */
IF COL_LENGTH('khach_hang', 'bao_het_han_diem_moc') IS NULL
    ALTER TABLE khach_hang ADD bao_het_han_diem_moc DATETIME NULL;
GO


/* ============================================================
   25d3. CA LÀM VIỆC, LỊCH NHÂN VIÊN, CHẤM CÔNG, CA BÁN HÀNG + THU CHI, THÔNG BÁO NHÂN VIÊN (#226, #253)
   ============================================================ */
IF OBJECT_ID('ca_lam_viec') IS NULL
CREATE TABLE ca_lam_viec
(
    id_ca INT IDENTITY(1,1) NOT NULL,
    ten_ca NVARCHAR(100) NOT NULL,
    gio_bat_dau TIME(0) NOT NULL,
    gio_ket_thuc TIME(0) NOT NULL,
    gio_bat_dau_2 TIME(0) NULL,                 -- #272: ca gãy — khoảng 2 (VD 17:00–21:00), NULL = ca 1 khoảng
    gio_ket_thuc_2 TIME(0) NULL,
    mo_ta NVARCHAR(255) NULL,
    trang_thai BIT NOT NULL CONSTRAINT DF_ca_lam_viec_trang_thai DEFAULT 1,      -- 1 hoạt động, 0 ngừng
    trang_thai_xoa BIT NOT NULL CONSTRAINT DF_ca_lam_viec_xoa DEFAULT 0,
    nguoi_tao NVARCHAR(100) NULL,
    ngay_tao DATETIME NOT NULL CONSTRAINT DF_ca_lam_viec_ngay_tao DEFAULT SYSUTCDATETIME(),
    nguoi_cap_nhat NVARCHAR(100) NULL,
    ngay_cap_nhat DATETIME NULL,
    CONSTRAINT PK_ca_lam_viec PRIMARY KEY (id_ca),
    CONSTRAINT CK_ca_lam_viec_gio CHECK (gio_ket_thuc > gio_bat_dau),
    CONSTRAINT CK_ca_lam_viec_khoang2 CHECK ((gio_bat_dau_2 IS NULL AND gio_ket_thuc_2 IS NULL)
        OR (gio_bat_dau_2 > gio_ket_thuc AND gio_ket_thuc_2 > gio_bat_dau_2))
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
/* #253: tách ca bán hàng (toàn cửa hàng, Admin / QL mở – chốt, thu chi) và ca làm việc (chấm công) — thay bảng phiên ca cũ của #226 */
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
    khoang TINYINT NOT NULL CONSTRAINT DF_cham_cong_khoang DEFAULT 1,   -- #272: khoảng 1 / 2 của ca gãy
    gio_vao DATETIME NOT NULL,
    gio_ra DATETIME NULL,
    nguoi_sua NVARCHAR(100) NULL,
    ly_do_sua NVARCHAR(255) NULL,
    ngay_sua DATETIME NULL,
    CONSTRAINT PK_cham_cong PRIMARY KEY (id_cham_cong),
    CONSTRAINT UQ_cham_cong_lich_khoang UNIQUE (id_lich, khoang),
    CONSTRAINT CK_cham_cong_khoang CHECK (khoang IN (1, 2)),
    CONSTRAINT FK_cham_cong_lich FOREIGN KEY (id_lich) REFERENCES lich_lam_viec(id_lich),
    CONSTRAINT CK_cham_cong_gio CHECK (gio_ra IS NULL OR gio_ra > gio_vao)
);
GO
/* #272: ca gãy (2 khoảng giờ) — nâng cấp CSDL đã có bảng cũ (chạy lại không sao) */
IF COL_LENGTH('ca_lam_viec', 'gio_bat_dau_2') IS NULL
    ALTER TABLE ca_lam_viec ADD gio_bat_dau_2 TIME(0) NULL, gio_ket_thuc_2 TIME(0) NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_ca_lam_viec_khoang2')
    ALTER TABLE ca_lam_viec ADD CONSTRAINT CK_ca_lam_viec_khoang2 CHECK ((gio_bat_dau_2 IS NULL AND gio_ket_thuc_2 IS NULL)
        OR (gio_bat_dau_2 > gio_ket_thuc AND gio_ket_thuc_2 > gio_bat_dau_2));
GO
IF COL_LENGTH('cham_cong', 'khoang') IS NULL
    ALTER TABLE cham_cong ADD khoang TINYINT NOT NULL CONSTRAINT DF_cham_cong_khoang DEFAULT 1;
GO
IF EXISTS (SELECT 1 FROM sys.key_constraints WHERE name = 'UQ_cham_cong_lich')
    ALTER TABLE cham_cong DROP CONSTRAINT UQ_cham_cong_lich;
GO
IF NOT EXISTS (SELECT 1 FROM sys.key_constraints WHERE name = 'UQ_cham_cong_lich_khoang')
    ALTER TABLE cham_cong ADD CONSTRAINT UQ_cham_cong_lich_khoang UNIQUE (id_lich, khoang);
GO
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_cham_cong_khoang')
    ALTER TABLE cham_cong ADD CONSTRAINT CK_cham_cong_khoang CHECK (khoang IN (1, 2));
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
/* Chấm công mẫu (#255) cho lịch đã qua: id_lich % 10 — 0 vắng, 1–2 đi muộn, 3 về sớm, còn lại đúng giờ (giống tools/cham-cong-mau-255.sql). */
IF NOT EXISTS (SELECT 1 FROM cham_cong)
INSERT INTO cham_cong (id_lich, gio_vao, gio_ra)
SELECT l.id_lich,
       DATEADD(MINUTE, CASE WHEN l.id_lich % 10 IN (1, 2) THEN 6 + l.id_lich % 14 ELSE -(l.id_lich % 11) END, x.bd),
       DATEADD(MINUTE, CASE WHEN l.id_lich % 10 = 3 THEN -(10 + l.id_lich % 21) ELSE l.id_lich % 9 END, x.kt)
FROM lich_lam_viec l
JOIN ca_lam_viec c ON c.id_ca = l.id_ca
CROSS APPLY (SELECT DATEADD(HOUR, -7, CAST(l.ngay_lam AS DATETIME) + CAST(c.gio_bat_dau AS DATETIME)) AS bd,
                    DATEADD(HOUR, -7, CAST(l.ngay_lam AS DATETIME) + CAST(c.gio_ket_thuc AS DATETIME)) AS kt) x
WHERE l.da_huy = 0 AND l.id_lich % 10 <> 0
  AND l.ngay_lam < CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE);
GO


/* ============================================================
   25d4. VÒNG QUAY MAY MẮN TẾT — CHƯƠNG TRÌNH, Ô QUÀ, LƯỢT QUAY (#230)
   ============================================================ */
IF OBJECT_ID('vong_quay') IS NULL
CREATE TABLE vong_quay
(
    id_vong_quay INT IDENTITY(1,1) NOT NULL,
    ten NVARCHAR(150) NOT NULL,
    mo_ta NVARCHAR(500) NULL,
    tu_ngay DATE NOT NULL,
    den_ngay DATE NOT NULL,
    nguong DECIMAL(19,2) NOT NULL,          -- mỗi `nguong` tiền mua = 1 lượt quay (cộng dồn)
    han_qua DATE NOT NULL,                  -- hạn dùng voucher / nhận quà hiện vật
    trang_thai BIT NOT NULL CONSTRAINT DF_vong_quay_trang_thai DEFAULT 1,
    nguoi_cap_nhat NVARCHAR(100) NULL,
    ngay_cap_nhat DATETIME NULL,
    CONSTRAINT PK_vong_quay PRIMARY KEY (id_vong_quay),
    CONSTRAINT CK_vong_quay_ngay CHECK (den_ngay >= tu_ngay),
    CONSTRAINT CK_vong_quay_nguong CHECK (nguong > 0)
);
GO
IF OBJECT_ID('vong_quay_qua') IS NULL
CREATE TABLE vong_quay_qua
(
    id_qua INT IDENTITY(1,1) NOT NULL,
    id_vong_quay INT NOT NULL,
    ten NVARCHAR(100) NOT NULL,
    /* VOUCHER_TIEN · VOUCHER_PHAN_TRAM · HIEN_VAT · KHONG_TRUNG */
    loai VARCHAR(20) NOT NULL,
    gia_tri DECIMAL(19,2) NULL,             -- voucher: số tiền / số %
    giam_toi_da DECIMAL(19,2) NULL,         -- voucher %: giảm tối đa
    don_toi_thieu DECIMAL(19,2) NULL,       -- voucher: đơn tối thiểu
    ti_le INT NOT NULL,                     -- #233: xác suất theo phần vạn (30% = 3000), tổng các ô đang bật = 10000
    so_luong INT NULL,                      -- NULL = không giới hạn
    da_trung INT NOT NULL CONSTRAINT DF_vqq_da_trung DEFAULT 0,
    mau VARCHAR(10) NULL,                   -- màu ô trên vòng quay
    thu_tu INT NOT NULL CONSTRAINT DF_vqq_thu_tu DEFAULT 0,
    trang_thai BIT NOT NULL CONSTRAINT DF_vqq_trang_thai DEFAULT 1,
    CONSTRAINT PK_vong_quay_qua PRIMARY KEY (id_qua),
    CONSTRAINT FK_vqq_vong_quay FOREIGN KEY (id_vong_quay) REFERENCES vong_quay(id_vong_quay),
    CONSTRAINT CK_vqq_loai CHECK (loai IN ('VOUCHER_TIEN', 'VOUCHER_PHAN_TRAM', 'HIEN_VAT', 'KHONG_TRUNG')),
    CONSTRAINT CK_vqq_ti_le CHECK (ti_le >= 0),
    CONSTRAINT CK_vqq_so_luong CHECK (so_luong IS NULL OR so_luong >= da_trung)
);
GO
IF OBJECT_ID('luot_quay') IS NULL
CREATE TABLE luot_quay
(
    id_luot INT IDENTITY(1,1) NOT NULL,
    id_vong_quay INT NOT NULL,
    id_khach_hang INT NOT NULL,             -- hồ sơ khách theo SĐT (khách vãng lai: hồ sơ không mật khẩu)
    so_dien_thoai VARCHAR(20) NOT NULL,
    id_qua INT NOT NULL,
    ten_qua NVARCHAR(100) NOT NULL,         -- chụp lại tên lúc trúng
    loai VARCHAR(20) NOT NULL,
    ma_nhan VARCHAR(20) NULL,               -- mã nhận quà (quà hiện vật / voucher)
    id_phieu_giam_gia INT NULL,             -- voucher sinh ra cho lượt này
    kenh VARCHAR(10) NOT NULL,              -- WEB · QUAY
    nguoi_quay NVARCHAR(100) NULL,          -- nhân viên bấm quay ở quầy
    /* Quà hiện vật: 0 = chưa chọn cách nhận, 1 = chờ lấy tại cửa hàng, 2 = gửi kèm đơn tiếp theo, 3 = shop gửi ship (khách trả phí),
       4 = đã gửi, 5 = đã nhận / đã trao. Voucher / không trúng: 5. */
    trang_thai_nhan TINYINT NOT NULL CONSTRAINT DF_luot_quay_tt DEFAULT 0,
    id_hoa_don_kem INT NULL,                -- đơn online đi kèm quà (cách 2)
    ten_nguoi_nhan NVARCHAR(100) NULL,      -- gửi ship (cách 3)
    sdt_nguoi_nhan VARCHAR(20) NULL,
    dia_chi NVARCHAR(255) NULL,
    phi_ship DECIMAL(19,2) NULL,
    ma_van_don VARCHAR(50) NULL,
    nguoi_trao NVARCHAR(100) NULL,
    ngay_trao DATETIME NULL,
    ngay_tao DATETIME NOT NULL CONSTRAINT DF_luot_quay_ngay_tao DEFAULT SYSUTCDATETIME(),
    CONSTRAINT PK_luot_quay PRIMARY KEY (id_luot),
    CONSTRAINT FK_luot_quay_vong FOREIGN KEY (id_vong_quay) REFERENCES vong_quay(id_vong_quay),
    CONSTRAINT FK_luot_quay_khach FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id_khach_hang),
    CONSTRAINT FK_luot_quay_qua FOREIGN KEY (id_qua) REFERENCES vong_quay_qua(id_qua),
    CONSTRAINT FK_luot_quay_phieu FOREIGN KEY (id_phieu_giam_gia) REFERENCES phieu_giam_gia(id_phieu_giam_gia),
    CONSTRAINT FK_luot_quay_hoa_don FOREIGN KEY (id_hoa_don_kem) REFERENCES hoa_don(id_hoa_don),
    CONSTRAINT CK_luot_quay_tt CHECK (trang_thai_nhan BETWEEN 0 AND 5)
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_luot_quay_ma_nhan')
    CREATE UNIQUE INDEX UX_luot_quay_ma_nhan ON luot_quay (ma_nhan) WHERE ma_nhan IS NOT NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_luot_quay_khach')
    CREATE INDEX IX_luot_quay_khach ON luot_quay (id_vong_quay, id_khach_hang);
GO
/* Chương trình Tết + bộ quà mẫu */
IF NOT EXISTS (SELECT 1 FROM vong_quay)
BEGIN
    INSERT INTO vong_quay (ten, mo_ta, tu_ngay, den_ngay, nguong, han_qua, nguoi_cap_nhat)
    VALUES (N'Tết rộn ràng, quà ngập tràn', N'Vòng quay may mắn Tết Đinh Mùi — mua sắm từ 01/12, mỗi 3.000.000đ được 1 lượt quay nhận voucher, giày và quà tặng.',
            '2026-12-01', '2027-02-20', 3000000, '2027-03-31', N'Hệ thống');
    DECLARE @vq INT = SCOPE_IDENTITY();
    INSERT INTO vong_quay_qua (id_vong_quay, ten, loai, gia_tri, giam_toi_da, don_toi_thieu, ti_le, so_luong, mau, thu_tu) VALUES
    (@vq, N'Voucher 50.000đ', 'VOUCHER_TIEN', 50000, NULL, 300000, 3000, NULL, '#E53935', 1),
    (@vq, N'Tất / vớ BShoes', 'HIEN_VAT', NULL, NULL, NULL, 1200, 100, '#FB8C00', 2),
    (@vq, N'Voucher 100.000đ', 'VOUCHER_TIEN', 100000, NULL, 500000, 1500, NULL, '#FDD835', 3),
    (@vq, N'Chúc may mắn lần sau', 'KHONG_TRUNG', NULL, NULL, NULL, 1700, NULL, '#90A4AE', 4),
    (@vq, N'Voucher giảm 10%', 'VOUCHER_PHAN_TRAM', 10, 200000, NULL, 1500, NULL, '#43A047', 5),
    (@vq, N'Móc khóa giày', 'HIEN_VAT', NULL, NULL, NULL, 1000, 100, '#1E88E5', 6),
    (@vq, N'Đôi giày bất kỳ ≤ 2 triệu', 'HIEN_VAT', NULL, NULL, NULL, 100, 5, '#8E24AA', 7);
END
GO
/* #232: tên sự kiện "Tết rộn ràng, quà ngập tràn" (CSDL đã chạy bản cũ) */
UPDATE vong_quay SET ten = N'Tết rộn ràng, quà ngập tràn',
    mo_ta = N'Vòng quay may mắn Tết Đinh Mùi — mua sắm từ 01/12, mỗi 3.000.000đ được 1 lượt quay nhận voucher, giày và quà tặng.'
WHERE ten = N'Vòng quay may mắn Tết Đinh Mùi';
GO
/* #233: tỉ lệ quà = xác suất theo PHẦN VẠN (30% = 3000; tổng các ô đang bật = 10000). CSDL đã chạy bản cũ (trọng số, tổng ≤ 1000)
   → quy đổi sang phần vạn giữ nguyên xác suất; phần dư làm tròn cộng vào ô lớn nhất. */
DECLARE @vq INT, @s INT;
DECLARE c_vq CURSOR LOCAL FOR
    SELECT id_vong_quay, SUM(ti_le) FROM vong_quay_qua WHERE trang_thai = 1 GROUP BY id_vong_quay HAVING SUM(ti_le) BETWEEN 1 AND 1000;
OPEN c_vq; FETCH NEXT FROM c_vq INTO @vq, @s;
WHILE @@FETCH_STATUS = 0
BEGIN
    UPDATE vong_quay_qua SET ti_le = ROUND(ti_le * 10000.0 / @s, 0) WHERE id_vong_quay = @vq;
    UPDATE vong_quay_qua SET ti_le = ti_le + (10000 - (SELECT SUM(ti_le) FROM vong_quay_qua WHERE id_vong_quay = @vq AND trang_thai = 1))
    WHERE id_qua = (SELECT TOP 1 id_qua FROM vong_quay_qua WHERE id_vong_quay = @vq AND trang_thai = 1 ORDER BY ti_le DESC, id_qua);
    FETCH NEXT FROM c_vq INTO @vq, @s;
END
CLOSE c_vq; DEALLOCATE c_vq;
GO
/* #239: thu hồi lượt quay khi đơn hủy / hoàn làm thiếu tiền (lượt mới nhất trước); quà đã dùng / đã trao không thu hồi được → can_xu_ly */
IF COL_LENGTH('luot_quay', 'da_thu_hoi') IS NULL
    ALTER TABLE luot_quay ADD da_thu_hoi BIT NOT NULL CONSTRAINT DF_luot_quay_thu_hoi DEFAULT 0,
        ngay_thu_hoi DATETIME NULL, ghi_chu_thu_hoi NVARCHAR(255) NULL,
        can_xu_ly BIT NOT NULL CONSTRAINT DF_luot_quay_can_xu_ly DEFAULT 0;
GO


/* ============================================================
   25d5. THỬ GIÀY CÙNG BSHOES — CHAT AI TƯ VẤN PHỐI GIÀY (#245)
   ============================================================ */
IF OBJECT_ID('thu_giay_tin') IS NULL
CREATE TABLE thu_giay_tin
(
    id_tin INT IDENTITY(1,1) NOT NULL,
    id_khach_hang INT NOT NULL,
    nguoi_gui VARCHAR(10) NOT NULL,             /* KHACH | AI */
    noi_dung NVARCHAR(4000) NOT NULL CONSTRAINT DF_tgt_nd DEFAULT N'',
    anh VARCHAR(300) NULL,                      /* /api/uploads/thu-giay/... — tự xóa sau 30 ngày (để NULL) */
    san_pham NVARCHAR(MAX) NULL,                /* JSON các thẻ sản phẩm AI gợi ý */
    thoi_gian DATETIME2(0) NOT NULL,            /* giờ VN */
    da_xoa BIT NOT NULL CONSTRAINT DF_tgt_xoa DEFAULT 0,   /* khách xóa cuộc trò chuyện: tin khách gửi hôm nay ẩn đi nhưng vẫn tính lượt */
    CONSTRAINT PK_thu_giay_tin PRIMARY KEY (id_tin),
    CONSTRAINT FK_tgt_khach FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id_khach_hang),
    CONSTRAINT CK_tgt_nguoi_gui CHECK (nguoi_gui IN ('KHACH', 'AI'))
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_tgt_khach')
    CREATE INDEX IX_tgt_khach ON thu_giay_tin (id_khach_hang, id_tin);
GO
IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.tin_ngay')
    INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.tin_ngay', '20');
IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.anh_ngay')
    INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.anh_ngay', '5');
/* #247: số ảnh thử giày AI tạo cho mỗi khách / ngày */
IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.tao_anh_ngay')
    INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.tao_anh_ngay', '3');
GO

/* ============================================================
   #286: 5 hóa đơn mẫu HD001–HD005 (id 1–5) và dòng đi kèm từng lấy DEFAULT GETDATE() = giờ máy (VN)
   trong khi ngay_tao lưu UTC (hiển thị +7 giờ) → chạy script sau 17:00 thì hóa đơn nhảy sang ngày hôm sau.
   Đổi về UTC: chỉ những giờ do DEFAULT điền (trong 30 phút quanh lúc tạo CSDL), lùi đúng độ lệch giờ máy so
   với UTC; giờ ghi sẵn (VD lịch sử 01/06) hoặc do web cập nhật về sau giữ nguyên. Đổi xong giờ cách lúc tạo
   CSDL 7 tiếng → chạy lại không đổi nữa. Máy để giờ UTC thì không làm gì. Đặt lại mã hóa đơn theo giờ mới.
   ============================================================ */
DECLARE @lech286 INT = CAST(ROUND(DATEDIFF(SECOND, GETUTCDATE(), GETDATE()) / 900.0, 0) * 15 AS INT);   -- phút; VN = 420
DECLARE @tao286 DATETIME = (SELECT create_date FROM sys.databases WHERE database_id = DB_ID());
DECLARE @ids286 TABLE (id INT PRIMARY KEY);
IF @lech286 <> 0
    INSERT INTO @ids286 (id)
    SELECT id_hoa_don FROM hoa_don
    WHERE id_hoa_don BETWEEN 1 AND 5 AND ABS(DATEDIFF(MINUTE, @tao286, ngay_tao)) <= 30;
IF EXISTS (SELECT 1 FROM @ids286)
BEGIN
    UPDATE hoa_don SET ngay_cap_nhat = DATEADD(MINUTE, -@lech286, ngay_cap_nhat)
    WHERE id_hoa_don IN (SELECT id FROM @ids286) AND ABS(DATEDIFF(MINUTE, @tao286, ngay_cap_nhat)) <= 30;
    UPDATE hoa_don SET ngay_tao = DATEADD(MINUTE, -@lech286, ngay_tao)
    WHERE id_hoa_don IN (SELECT id FROM @ids286);
    UPDATE hoa_don_chi_tiet SET ngay_tao = DATEADD(MINUTE, -@lech286, ngay_tao)
    WHERE id_hoa_don IN (SELECT id FROM @ids286) AND ABS(DATEDIFF(MINUTE, @tao286, ngay_tao)) <= 30;
    UPDATE thanh_toan_hoa_don SET thoi_gian_thanh_toan = DATEADD(MINUTE, -@lech286, thoi_gian_thanh_toan)
    WHERE id_hoa_don IN (SELECT id FROM @ids286) AND ABS(DATEDIFF(MINUTE, @tao286, thoi_gian_thanh_toan)) <= 30;
    UPDATE thanh_toan_hoa_don SET ngay_tao = DATEADD(MINUTE, -@lech286, ngay_tao)
    WHERE id_hoa_don IN (SELECT id FROM @ids286) AND ABS(DATEDIFF(MINUTE, @tao286, ngay_tao)) <= 30;
    UPDATE lich_su_hoa_don SET thoi_gian_thay_doi = DATEADD(MINUTE, -@lech286, thoi_gian_thay_doi)
    WHERE id_hoa_don IN (SELECT id FROM @ids286) AND ABS(DATEDIFF(MINUTE, @tao286, thoi_gian_thay_doi)) <= 30;
    UPDATE lich_su_hoa_don SET ngay_tao = DATEADD(MINUTE, -@lech286, ngay_tao)
    WHERE id_hoa_don IN (SELECT id FROM @ids286) AND ABS(DATEDIFF(MINUTE, @tao286, ngay_tao)) <= 30;
    /* mã HD + giờ VN như MaHoaDon ở backend; trùng phút thêm -2, -3…; mã mới đã có ở đơn khác thì giữ mã cũ */
    WITH m AS (
        SELECT id_hoa_don,
               'HD' + FORMAT(DATEADD(HOUR, 7, ngay_tao), 'ddMMyyyy-HHmm') AS goc,
               ROW_NUMBER() OVER (PARTITION BY FORMAT(DATEADD(HOUR, 7, ngay_tao), 'ddMMyyyy-HHmm') ORDER BY id_hoa_don) AS n
        FROM hoa_don WHERE id_hoa_don IN (SELECT id FROM @ids286)
    ), moi AS (
        SELECT id_hoa_don, CASE WHEN n = 1 THEN goc ELSE goc + '-' + CAST(n AS VARCHAR(3)) END AS ma FROM m
    )
    UPDATE h SET ma_hoa_don = moi.ma
    FROM hoa_don h JOIN moi ON moi.id_hoa_don = h.id_hoa_don
    WHERE NOT EXISTS (SELECT 1 FROM hoa_don x WHERE x.ma_hoa_don = moi.ma AND x.id_hoa_don NOT IN (SELECT id FROM @ids286));
END
GO

/* #288: nhân viên đã nghỉ (tắt / xóa) còn lịch làm việc từ hôm nay trở đi chưa vào ca → hủy. Lịch đã qua / đã chấm công giữ nguyên. */
UPDATE l SET da_huy = 1, nguoi_cap_nhat = N'Hệ thống (nhân viên nghỉ)', ngay_cap_nhat = SYSUTCDATETIME()
FROM lich_lam_viec l
JOIN nhan_vien n ON n.id_nhan_vien = l.id_nhan_vien
WHERE l.da_huy = 0
  AND (n.trang_thai = 0 OR n.trang_thai_xoa = 1)
  AND l.ngay_lam >= CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE)
  AND NOT EXISTS (SELECT 1 FROM cham_cong cc WHERE cc.id_lich = l.id_lich);
GO
