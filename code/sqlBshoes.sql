
USE master;
GO

-- Chạy lại được trên máy đã có BShoes (UC-AD-30): XÓA SẠCH CSDL cũ rồi dựng lại.
-- Không có đoạn này thì CREATE DATABASE lỗi, bảng không tạo lại và seed mới bị chặn
-- vì trùng dữ liệu cũ, trong khi SSMS vẫn chạy tiếp như đã xong.
IF DB_ID(N'BShoes') IS NOT NULL
BEGIN
    ALTER DATABASE BShoes SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE BShoes;
END
GO

CREATE DATABASE BShoes;
GO

USE BShoes;
GO


/* ============================================================
   A. TÀI KHOẢN & PHÂN QUYỀN
   ============================================================ */

CREATE TABLE vai_tro
(
    id_vai_tro INT IDENTITY(1,1) NOT NULL,
    ma_vai_tro VARCHAR(20) NOT NULL,
    ten_vai_tro NVARCHAR(100) NOT NULL,
    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_vai_tro
        PRIMARY KEY (id_vai_tro),

    CONSTRAINT UQ_vai_tro_ma
        UNIQUE (ma_vai_tro)
);
GO


CREATE TABLE nhan_vien
(
    id_nhan_vien INT IDENTITY(1,1) NOT NULL,
    id_vai_tro INT NOT NULL,

    ma_nhan_vien VARCHAR(20) NOT NULL,
    ten_nhan_vien NVARCHAR(100) NOT NULL,

    tai_khoan VARCHAR(50) NOT NULL,
    email VARCHAR(100),

    /*
        BCrypt hash (UC-AD-18), không lưu plaintext.
    */
    mat_khau VARCHAR(255),

    cccd VARCHAR(20),
    so_dien_thoai VARCHAR(20),
    dia_chi NVARCHAR(255),

    chuc_vu NVARCHAR(50),
    ngay_sinh DATE,
    gioi_tinh NVARCHAR(10),

    nguoi_tao_ma NVARCHAR(50),
    nguoi_cap_nhat NVARCHAR(50),

    ngay_tao_ma DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_nhan_vien
        PRIMARY KEY (id_nhan_vien),

    CONSTRAINT UQ_nhan_vien_ma
        UNIQUE (ma_nhan_vien),

    CONSTRAINT UQ_nhan_vien_tai_khoan
        UNIQUE (tai_khoan),

    CONSTRAINT FK_nhan_vien_vai_tro
        FOREIGN KEY (id_vai_tro)
        REFERENCES vai_tro(id_vai_tro)
);
GO


/* ============================================================
   B. DANH MỤC THUỘC TÍNH
   ============================================================ */

CREATE TABLE loai_san_pham
(
    id_loai_san_pham INT IDENTITY(1,1) NOT NULL,
    ma_loai_san_pham VARCHAR(20) NOT NULL,
    ten_loai_san_pham NVARCHAR(100) NOT NULL,
    mo_ta NVARCHAR(255),

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_loai_san_pham
        PRIMARY KEY (id_loai_san_pham),

    CONSTRAINT UQ_loai_san_pham_ma
        UNIQUE (ma_loai_san_pham)
);
GO


CREATE TABLE chat_lieu
(
    id_chat_lieu INT IDENTITY(1,1) NOT NULL,
    ma_chat_lieu VARCHAR(20) NOT NULL,
    ten_chat_lieu NVARCHAR(100) NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_chat_lieu
        PRIMARY KEY (id_chat_lieu),

    CONSTRAINT UQ_chat_lieu_ma
        UNIQUE (ma_chat_lieu)
);
GO


CREATE TABLE kieu_dang
(
    id_kieu_dang INT IDENTITY(1,1) NOT NULL,
    ma_kieu_dang VARCHAR(20) NOT NULL,
    ten_kieu_dang NVARCHAR(100) NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_kieu_dang
        PRIMARY KEY (id_kieu_dang),

    CONSTRAINT UQ_kieu_dang_ma
        UNIQUE (ma_kieu_dang)
);
GO


CREATE TABLE kieu_co_giay
(
    id_kieu_co_giay INT IDENTITY(1,1) NOT NULL,
    ma_co_giay VARCHAR(20) NOT NULL,
    ten_co_giay NVARCHAR(100) NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_kieu_co_giay
        PRIMARY KEY (id_kieu_co_giay),

    CONSTRAINT UQ_kieu_co_giay_ma
        UNIQUE (ma_co_giay)
);
GO


CREATE TABLE kieu_day_giay
(
    id_kieu_day_giay INT IDENTITY(1,1) NOT NULL,
    ma_day_giay VARCHAR(20) NOT NULL,
    ten_day_giay NVARCHAR(100) NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_kieu_day_giay
        PRIMARY KEY (id_kieu_day_giay),

    CONSTRAINT UQ_kieu_day_giay_ma
        UNIQUE (ma_day_giay)
);
GO


CREATE TABLE thuong_hieu
(
    id_thuong_hieu INT IDENTITY(1,1) NOT NULL,
    ma_thuong_hieu VARCHAR(20) NOT NULL,
    ten_thuong_hieu NVARCHAR(100) NOT NULL,
    mo_ta NVARCHAR(255),

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_thuong_hieu
        PRIMARY KEY (id_thuong_hieu),

    CONSTRAINT UQ_thuong_hieu_ma
        UNIQUE (ma_thuong_hieu)
);
GO


CREATE TABLE xuat_su
(
    id_xuat_su INT IDENTITY(1,1) NOT NULL,
    ma_xuat_su VARCHAR(20) NOT NULL,
    ten_xuat_su NVARCHAR(100) NOT NULL,
    mo_ta NVARCHAR(255),

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_xuat_su
        PRIMARY KEY (id_xuat_su),

    CONSTRAINT UQ_xuat_su_ma
        UNIQUE (ma_xuat_su)
);
GO


CREATE TABLE kich_co
(
    id_kich_co INT IDENTITY(1,1) NOT NULL,
    ma_kich_co VARCHAR(20) NOT NULL,
    ten_kich_co NVARCHAR(50) NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_kich_co
        PRIMARY KEY (id_kich_co),

    CONSTRAINT UQ_kich_co_ma
        UNIQUE (ma_kich_co)
);
GO


CREATE TABLE mau_sac
(
    id_mau_sac INT IDENTITY(1,1) NOT NULL,
    ma_mau_sac VARCHAR(20) NOT NULL,
    ten_mau_sac NVARCHAR(50) NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_mau_sac
        PRIMARY KEY (id_mau_sac),

    CONSTRAINT UQ_mau_sac_ma
        UNIQUE (ma_mau_sac)
);
GO


/* ============================================================
   C. SẢN PHẨM
   ============================================================ */

CREATE TABLE san_pham
(
    id_san_pham INT IDENTITY(1,1) NOT NULL,

    id_loai_san_pham INT NOT NULL,
    id_chat_lieu INT NOT NULL,
    id_kieu_dang INT NOT NULL,
    id_kieu_co_giay INT NOT NULL,
    id_kieu_day_giay INT NOT NULL,
    id_thuong_hieu INT NOT NULL,
    id_xuat_su INT NOT NULL,

    ma_san_pham VARCHAR(20) NOT NULL,
    ten_san_pham NVARCHAR(100) NOT NULL,
    mo_ta NVARCHAR(255),

    thoi_han_bao_hanh INT NOT NULL DEFAULT 12,

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_san_pham
        PRIMARY KEY (id_san_pham),

    CONSTRAINT UQ_san_pham_ma
        UNIQUE (ma_san_pham),

    CONSTRAINT FK_san_pham_loai
        FOREIGN KEY (id_loai_san_pham)
        REFERENCES loai_san_pham(id_loai_san_pham),

    CONSTRAINT FK_san_pham_chat_lieu
        FOREIGN KEY (id_chat_lieu)
        REFERENCES chat_lieu(id_chat_lieu),

    CONSTRAINT FK_san_pham_kieu_dang
        FOREIGN KEY (id_kieu_dang)
        REFERENCES kieu_dang(id_kieu_dang),

    CONSTRAINT FK_san_pham_co_giay
        FOREIGN KEY (id_kieu_co_giay)
        REFERENCES kieu_co_giay(id_kieu_co_giay),

    CONSTRAINT FK_san_pham_day_giay
        FOREIGN KEY (id_kieu_day_giay)
        REFERENCES kieu_day_giay(id_kieu_day_giay),

    CONSTRAINT FK_san_pham_thuong_hieu
        FOREIGN KEY (id_thuong_hieu)
        REFERENCES thuong_hieu(id_thuong_hieu),

    CONSTRAINT FK_san_pham_xuat_su
        FOREIGN KEY (id_xuat_su)
        REFERENCES xuat_su(id_xuat_su),

    CONSTRAINT CK_san_pham_bao_hanh
        CHECK (thoi_han_bao_hanh >= 0)
);
GO


/* ============================================================
   SKU
   ============================================================ */

CREATE TABLE san_pham_chi_tiet
(
    id_san_pham_chi_tiet INT IDENTITY(1,1) NOT NULL,

    id_san_pham INT NOT NULL,
    id_kich_co INT NOT NULL,
    id_mau_sac INT NOT NULL,

    sku VARCHAR(50) NOT NULL,

    so_luong_ton INT NOT NULL DEFAULT 0,
    don_gia DECIMAL(19,2) NOT NULL DEFAULT 0,

    /*
        Giá nhập (giá vốn) - dùng cho báo cáo ROI / dòng tiền (UC-AD-22).
        NULL = chưa khai báo giá nhập: SKU đó không được tính vào ROI.
    */
    gia_nhap DECIMAL(19,2) NULL,

    /*
        Ngày dự kiến SKU bắt đầu bán
    */
    ngay_du_kien_ra_mat DATETIME NULL,

    /*
        Ngày dự kiến nhập hàng / có hàng
        phục vụ preorder
    */
    ngay_du_kien_co_hang DATETIME NULL,

    image_url VARCHAR(500),

    /*
        Tồn tối thiểu (UC-AD-58): tồn <= mức này thì biến thể vào danh sách
        "Sắp hết hàng" (dashboard, màn sản phẩm).
    */
    ton_toi_thieu INT NOT NULL DEFAULT 5,

    nguoi_tao NVARCHAR(50),
    nguoi_cap_nhat NVARCHAR(50),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    /*
        0 = Ngừng bán
        1 = Đang bán
        2 = Hết hàng
        3 = Đặt trước
    */
    trang_thai INT NOT NULL DEFAULT 1,

    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_san_pham_chi_tiet
        PRIMARY KEY (id_san_pham_chi_tiet),

    CONSTRAINT UQ_san_pham_chi_tiet_sku
        UNIQUE (sku),

    /*
        Không cho phép trùng:
        1 sản phẩm + 1 size + 1 màu
    */
    CONSTRAINT UQ_san_pham_size_mau
        UNIQUE (id_san_pham, id_kich_co, id_mau_sac),

    CONSTRAINT FK_spct_san_pham
        FOREIGN KEY (id_san_pham)
        REFERENCES san_pham(id_san_pham),

    CONSTRAINT FK_spct_kich_co
        FOREIGN KEY (id_kich_co)
        REFERENCES kich_co(id_kich_co),

    CONSTRAINT FK_spct_mau_sac
        FOREIGN KEY (id_mau_sac)
        REFERENCES mau_sac(id_mau_sac),

    CONSTRAINT CK_spct_ton
        CHECK (so_luong_ton >= 0),

    CONSTRAINT CK_spct_gia
        CHECK (don_gia >= 0),

    CONSTRAINT CK_spct_gia_nhap
        CHECK (gia_nhap IS NULL OR gia_nhap >= 0),

    CONSTRAINT CK_spct_trang_thai
        CHECK (trang_thai IN (0,1,2,3)),

    CONSTRAINT CK_spct_ton_toi_thieu
        CHECK (ton_toi_thieu >= 0)
);
GO


/*
    Ảnh sản phẩm (UC-AD-47): nhiều ảnh / sản phẩm, sắp theo thu_tu.
    id_mau_sac NULL = ảnh chung cho mọi màu; có giá trị = ảnh riêng của màu đó
    (trang chi tiết đổi màu thì đổi bộ ảnh).
*/
CREATE TABLE san_pham_anh
(
    id_san_pham_anh INT IDENTITY(1,1) NOT NULL,

    id_san_pham INT NOT NULL,
    id_mau_sac INT NULL,

    duong_dan VARCHAR(500) NOT NULL,
    thu_tu INT NOT NULL DEFAULT 0,

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_san_pham_anh
        PRIMARY KEY (id_san_pham_anh),

    CONSTRAINT FK_san_pham_anh_san_pham
        FOREIGN KEY (id_san_pham)
        REFERENCES san_pham(id_san_pham),

    CONSTRAINT FK_san_pham_anh_mau_sac
        FOREIGN KEY (id_mau_sac)
        REFERENCES mau_sac(id_mau_sac),

    CONSTRAINT CK_san_pham_anh_thu_tu
        CHECK (thu_tu >= 0)
);
GO

CREATE INDEX IX_san_pham_anh_san_pham
    ON san_pham_anh(id_san_pham, thu_tu);
GO


/*
    Phiếu nhập kho (UC-AD-58): mỗi lần hàng về là một phiếu, gồm nhiều dòng biến thể.
    Thay cho nút cộng tồn trực tiếp — lần nhập nào cũng có mã, ngày, người nhập.
*/
CREATE TABLE phieu_nhap_kho
(
    id_phieu_nhap_kho INT IDENTITY(1,1) NOT NULL,

    ma_phieu_nhap VARCHAR(20) NOT NULL,
    id_nhan_vien INT NULL,

    ngay_nhap DATETIME NOT NULL DEFAULT GETDATE(),
    ghi_chu NVARCHAR(255),

    tong_so_luong INT NOT NULL DEFAULT 0,
    tong_tien DECIMAL(19,2) NOT NULL DEFAULT 0,

    nguoi_tao NVARCHAR(100),

    CONSTRAINT PK_phieu_nhap_kho
        PRIMARY KEY (id_phieu_nhap_kho),

    CONSTRAINT UQ_phieu_nhap_kho_ma
        UNIQUE (ma_phieu_nhap),

    CONSTRAINT FK_phieu_nhap_kho_nhan_vien
        FOREIGN KEY (id_nhan_vien)
        REFERENCES nhan_vien(id_nhan_vien),

    CONSTRAINT CK_phieu_nhap_kho_tong
        CHECK (tong_so_luong >= 0 AND tong_tien >= 0)
);
GO

CREATE TABLE phieu_nhap_kho_chi_tiet
(
    id_phieu_nhap_kho_chi_tiet INT IDENTITY(1,1) NOT NULL,

    id_phieu_nhap_kho INT NOT NULL,
    id_san_pham_chi_tiet INT NOT NULL,

    so_luong INT NOT NULL,
    gia_nhap DECIMAL(19,2) NULL,

    CONSTRAINT PK_phieu_nhap_kho_chi_tiet
        PRIMARY KEY (id_phieu_nhap_kho_chi_tiet),

    CONSTRAINT FK_pnkct_phieu
        FOREIGN KEY (id_phieu_nhap_kho)
        REFERENCES phieu_nhap_kho(id_phieu_nhap_kho),

    CONSTRAINT FK_pnkct_spct
        FOREIGN KEY (id_san_pham_chi_tiet)
        REFERENCES san_pham_chi_tiet(id_san_pham_chi_tiet),

    CONSTRAINT CK_pnkct_so_luong
        CHECK (so_luong > 0),

    CONSTRAINT CK_pnkct_gia_nhap
        CHECK (gia_nhap IS NULL OR gia_nhap >= 0)
);
GO

/*
    Biến động tồn kho (UC-AD-58): mỗi lần so_luong_ton của một biến thể đổi là một dòng,
    do trigger TR_spct_bien_dong_ton ghi nên không lần bán / hủy / trả / nhập nào lọt.
    loai:
        KHOI_TAO   tồn ban đầu khi tạo biến thể
        NHAP       nhập kho theo phiếu (tham_chieu = mã phiếu)
        DIEU_CHINH sửa tồn trực tiếp ở màn sản phẩm
        XUAT       tồn giảm: bán tại quầy / online, giữ hàng cho hóa đơn chờ, chuyển đặt trước
        HOAN       tồn tăng: hủy hóa đơn, bỏ dòng khỏi giỏ tại quầy, trả hàng
    Tổng so_luong_thay_doi của một biến thể luôn bằng tồn hiện tại.
*/
CREATE TABLE bien_dong_ton_kho
(
    id_bien_dong_ton_kho INT IDENTITY(1,1) NOT NULL,

    id_san_pham_chi_tiet INT NOT NULL,

    loai VARCHAR(20) NOT NULL,
    so_luong_thay_doi INT NOT NULL,
    ton_truoc INT NOT NULL,
    ton_sau INT NOT NULL,

    tham_chieu NVARCHAR(50),
    nguoi_thuc_hien NVARCHAR(100),

    -- Giờ UTC, giống các mốc thời gian ứng dụng ghi (Instant); giao diện tự đổi sang giờ VN.
    thoi_gian DATETIME NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT PK_bien_dong_ton_kho
        PRIMARY KEY (id_bien_dong_ton_kho),

    CONSTRAINT FK_bien_dong_ton_kho_spct
        FOREIGN KEY (id_san_pham_chi_tiet)
        REFERENCES san_pham_chi_tiet(id_san_pham_chi_tiet),

    CONSTRAINT CK_bien_dong_ton_kho_loai
        CHECK (loai IN ('KHOI_TAO','NHAP','DIEU_CHINH','XUAT','HOAN'))
);
GO

CREATE INDEX IX_bien_dong_ton_kho_spct
    ON bien_dong_ton_kho(id_san_pham_chi_tiet, thoi_gian);
GO

/*
    Ghi biến động mỗi khi so_luong_ton đổi. Loại / tham chiếu / người thực hiện lấy từ
    SESSION_CONTEXT do backend đặt (nhập kho, sửa tồn); không có thì suy theo chiều tăng
    giảm (XUAT / HOAN). SET NOCOUNT ON để không làm sai số dòng các câu UPDATE của JPA
    (trừ tồn có điều kiện dựa vào số dòng bị ảnh hưởng).
*/
CREATE TRIGGER TR_spct_bien_dong_ton
ON san_pham_chi_tiet
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO bien_dong_ton_kho
        (id_san_pham_chi_tiet, loai, so_luong_thay_doi, ton_truoc, ton_sau, tham_chieu, nguoi_thuc_hien, thoi_gian)
    SELECT
        i.id_san_pham_chi_tiet,
        CASE
            WHEN d.id_san_pham_chi_tiet IS NULL THEN 'KHOI_TAO'
            WHEN CAST(SESSION_CONTEXT(N'bshoes_loai') AS VARCHAR(20)) IN ('NHAP','DIEU_CHINH')
                THEN CAST(SESSION_CONTEXT(N'bshoes_loai') AS VARCHAR(20))
            WHEN i.so_luong_ton < d.so_luong_ton THEN 'XUAT'
            ELSE 'HOAN'
        END,
        i.so_luong_ton - ISNULL(d.so_luong_ton, 0),
        ISNULL(d.so_luong_ton, 0),
        i.so_luong_ton,
        CAST(SESSION_CONTEXT(N'bshoes_tham_chieu') AS NVARCHAR(50)),
        CAST(SESSION_CONTEXT(N'bshoes_nguoi') AS NVARCHAR(100)),
        GETUTCDATE()
    FROM inserted i
    LEFT JOIN deleted d
        ON d.id_san_pham_chi_tiet = i.id_san_pham_chi_tiet
    WHERE (d.id_san_pham_chi_tiet IS NULL AND i.so_luong_ton <> 0)
       OR (d.id_san_pham_chi_tiet IS NOT NULL AND i.so_luong_ton <> d.so_luong_ton);
END
GO


/* ============================================================
   D. KHÁCH HÀNG
   ============================================================ */

CREATE TABLE khach_hang
(
    id_khach_hang INT IDENTITY(1,1) NOT NULL,

    ma_khach_hang VARCHAR(20) NOT NULL,
    ten_khach_hang NVARCHAR(100) NOT NULL,

    gioi_tinh NVARCHAR(10),
    so_dien_thoai VARCHAR(20),
    email VARCHAR(100),

    /*
        Tài khoản khách (UC-TK-01): đăng nhập bằng email hoặc so_dien_thoai.
        BCrypt hash; NULL = khách chưa đăng ký (mua tại quầy / đặt trước).
    */
    mat_khau VARCHAR(255),

    dia_chi NVARCHAR(255),

    /* UC-AD-60: điểm thưởng hiện có (1 điểm = 1.000 ₫ khi dùng). Không bao giờ âm. */
    diem_tich_luy INT NOT NULL DEFAULT 0,

    nguoi_tao_ma NVARCHAR(50),
    nguoi_cap_nhat NVARCHAR(50),

    ngay_tao_ma DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_khach_hang
        PRIMARY KEY (id_khach_hang),

    CONSTRAINT UQ_khach_hang_ma
        UNIQUE (ma_khach_hang),

    CONSTRAINT CK_khach_hang_diem
        CHECK (diem_tich_luy >= 0)
);
GO

/*
    UC-AD-62: đăng nhập Google — google_sub là mã tài khoản Google ("sub" trong ID token),
    mỗi tài khoản Google gắn với đúng một khách. Tài khoản tạo bằng Google có mat_khau NULL,
    khách đặt mật khẩu sau ở trang Tài khoản.
*/
ALTER TABLE khach_hang ADD google_sub VARCHAR(64) NULL;
GO
CREATE UNIQUE INDEX UQ_khach_hang_google_sub ON khach_hang(google_sub) WHERE google_sub IS NOT NULL;
GO

/* UC-AD-70: đăng nhập Zalo — zalo_id là id người dùng Zalo của app BShoes, mỗi id đúng một khách. */
ALTER TABLE khach_hang ADD zalo_id VARCHAR(64) NULL;
GO
CREATE UNIQUE INDEX UQ_khach_hang_zalo_id ON khach_hang(zalo_id) WHERE zalo_id IS NOT NULL;
GO


CREATE TABLE dia_chi
(
    id_dia_chi INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NOT NULL,

    dia_chi_mac_dinh BIT NOT NULL DEFAULT 0,

    thanh_pho NVARCHAR(100),
    phuong NVARCHAR(100),
    dia_chi_them NVARCHAR(255),

    /*
        UC-AD-40: mã tỉnh / mã phường-xã theo đơn vị hành chính hai cấp từ 01/07/2025
        (code/backend/src/main/resources/dvhc). thanh_pho / phuong giữ tên để hiển thị.
        NULL = địa chỉ cũ nhập tay (trước UC-AD-40), vẫn hiển thị bình thường.
    */
    ma_tinh INT NULL,
    ma_phuong INT NULL,

    nguoi_tao NVARCHAR(50),
    nguoi_cap_nhat NVARCHAR(50),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_dia_chi
        PRIMARY KEY (id_dia_chi),

    CONSTRAINT FK_dia_chi_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang)
);
GO

/*
    Giỏ hàng lưu trên server cho khách đã đăng nhập (UC-AD-57): đổi máy / xóa trình duyệt
    không mất giỏ. Mỗi khách một dòng / biến thể. Thêm vào giỏ KHÔNG trừ kho (kho chỉ trừ khi
    đặt hàng). Khách vãng lai vẫn giữ giỏ trên trình duyệt.
*/
CREATE TABLE gio_hang_khach
(
    id_gio_hang_khach INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NOT NULL,
    id_san_pham_chi_tiet INT NOT NULL,

    so_luong INT NOT NULL,
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT PK_gio_hang_khach
        PRIMARY KEY (id_gio_hang_khach),

    CONSTRAINT FK_gio_hang_khach_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT FK_gio_hang_khach_spct
        FOREIGN KEY (id_san_pham_chi_tiet)
        REFERENCES san_pham_chi_tiet(id_san_pham_chi_tiet),

    CONSTRAINT UQ_gio_hang_khach
        UNIQUE (id_khach_hang, id_san_pham_chi_tiet),

    CONSTRAINT CK_gio_hang_khach_so_luong
        CHECK (so_luong > 0 AND so_luong <= 999)
);
GO


-- Sản phẩm yêu thích của khách đã đăng nhập (UC-AD-56)
CREATE TABLE yeu_thich
(
    id_yeu_thich INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NOT NULL,
    id_san_pham INT NOT NULL,

    ngay_tao DATETIME NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT PK_yeu_thich
        PRIMARY KEY (id_yeu_thich),

    CONSTRAINT FK_yeu_thich_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT FK_yeu_thich_san_pham
        FOREIGN KEY (id_san_pham)
        REFERENCES san_pham(id_san_pham),

    CONSTRAINT UQ_yeu_thich
        UNIQUE (id_khach_hang, id_san_pham)
);
GO


/* ============================================================
   E. CHƯƠNG TRÌNH GIẢM GIÁ
   ============================================================ */

CREATE TABLE chuong_trinh_giam_gia
(
    id_chuong_trinh INT IDENTITY(1,1) NOT NULL,

    ma_chuong_trinh VARCHAR(20) NOT NULL,
    ten_chuong_trinh NVARCHAR(150) NOT NULL,

    /*
        0 = giảm %
        1 = giảm tiền
    */
    loai_giam_gia INT NOT NULL,

    gia_tri_giam DECIMAL(19,2) NOT NULL,

    giam_toi_da DECIMAL(19,2) NULL,
    don_toi_thieu DECIMAL(19,2) NULL,

    so_luong INT NULL,

    thoi_gian_bat_dau DATETIME NOT NULL,
    thoi_gian_ket_thuc DATETIME NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    nguoi_tao NVARCHAR(50),
    nguoi_cap_nhat NVARCHAR(50),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_chuong_trinh_giam_gia
        PRIMARY KEY (id_chuong_trinh),

    CONSTRAINT UQ_chuong_trinh_giam_gia_ma
        UNIQUE (ma_chuong_trinh),

    CONSTRAINT CK_ctgg_loai
        CHECK (loai_giam_gia IN (0,1)),

    CONSTRAINT CK_ctgg_gia_tri
        CHECK (gia_tri_giam >= 0),

    CONSTRAINT CK_ctgg_thoi_gian
        CHECK (thoi_gian_ket_thuc > thoi_gian_bat_dau),

    CONSTRAINT CK_ctgg_so_luong
        CHECK (so_luong IS NULL OR so_luong >= 0)
);
GO


/*
    Liên kết chương trình giảm giá
    với từng SKU
*/
CREATE TABLE chuong_trinh_giam_gia_spct
(
    id_chuong_trinh_spct INT IDENTITY(1,1) NOT NULL,

    id_chuong_trinh INT NOT NULL,
    id_san_pham_chi_tiet INT NOT NULL,

    gia_goc DECIMAL(19,2) NOT NULL,
    gia_sau_giam DECIMAL(19,2) NOT NULL,

    gioi_han_so_luong INT NULL,
    so_luong_da_ban INT NOT NULL DEFAULT 0,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_ctgg_spct
        PRIMARY KEY (id_chuong_trinh_spct),

    CONSTRAINT FK_ctgg_spct_ctgg
        FOREIGN KEY (id_chuong_trinh)
        REFERENCES chuong_trinh_giam_gia(id_chuong_trinh),

    CONSTRAINT FK_ctgg_spct_spct
        FOREIGN KEY (id_san_pham_chi_tiet)
        REFERENCES san_pham_chi_tiet(id_san_pham_chi_tiet),

    CONSTRAINT UQ_ctgg_spct
        UNIQUE (id_chuong_trinh, id_san_pham_chi_tiet),

    CONSTRAINT CK_ctgg_spct_gia_goc
        CHECK (gia_goc >= 0),

    CONSTRAINT CK_ctgg_spct_gia_sau_giam
        CHECK (gia_sau_giam >= 0),

    CONSTRAINT CK_ctgg_spct_so_luong
        CHECK
        (
            gioi_han_so_luong IS NULL
            OR gioi_han_so_luong >= 0
        )
);
GO


/* ============================================================
   F. PHIẾU GIẢM GIÁ / VOUCHER
   ============================================================ */

CREATE TABLE phieu_giam_gia
(
    id_phieu_giam_gia INT IDENTITY(1,1) NOT NULL,

    ma_phieu_giam VARCHAR(20) NOT NULL,
    ten_phieu_giam NVARCHAR(100) NOT NULL,

    /*
        0 = %
        1 = tiền
        2 = miễn phí vận chuyển (UC-AD-54): giảm vào phí ship, tối đa gia_tri_giam
    */
    loai_giam_gia INT NOT NULL,

    gia_tri_giam DECIMAL(19,2) NOT NULL,

    don_toi_thieu DECIMAL(19,2) NULL,
    giam_toi_da DECIMAL(19,2) NULL,

    so_luong INT NULL,

    thoi_gian_bat_dau DATETIME NOT NULL,
    thoi_gian_ket_thuc DATETIME NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    nguoi_tao NVARCHAR(50),
    nguoi_cap_nhat NVARCHAR(50),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_phieu_giam_gia
        PRIMARY KEY (id_phieu_giam_gia),

    CONSTRAINT UQ_phieu_giam_gia_ma
        UNIQUE (ma_phieu_giam),

    CONSTRAINT CK_pgg_loai
        CHECK (loai_giam_gia IN (0,1,2)),

    CONSTRAINT CK_pgg_gia_tri
        CHECK (gia_tri_giam >= 0),

    CONSTRAINT CK_pgg_thoi_gian
        CHECK (thoi_gian_ket_thuc > thoi_gian_bat_dau)
);
GO


-- Ví voucher của khách (UC-AD-54): mã khách bấm "Lưu" ở trang chủ / chi tiết
CREATE TABLE vi_voucher
(
    id_vi_voucher INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NOT NULL,
    id_phieu_giam_gia INT NOT NULL,

    ngay_luu DATETIME NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT PK_vi_voucher
        PRIMARY KEY (id_vi_voucher),

    CONSTRAINT FK_vi_voucher_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT FK_vi_voucher_phieu
        FOREIGN KEY (id_phieu_giam_gia)
        REFERENCES phieu_giam_gia(id_phieu_giam_gia),

    CONSTRAINT UQ_vi_voucher
        UNIQUE (id_khach_hang, id_phieu_giam_gia)
);
GO


/* ============================================================
   G. HÓA ĐƠN
   ============================================================ */

CREATE TABLE hoa_don
(
    id_hoa_don INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NULL,
    id_phieu_giam_gia INT NULL,
    id_nhan_vien INT NULL,

    ma_hoa_don VARCHAR(20) NOT NULL,

    tong_tien_ban_dau DECIMAL(19,2) NOT NULL DEFAULT 0,
    tien_giam_gia DECIMAL(19,2) NOT NULL DEFAULT 0,

    tong_tien_phai_tra DECIMAL(19,2) NOT NULL DEFAULT 0,

    tong_tien_da_thanh_toan DECIMAL(19,2) NOT NULL DEFAULT 0,
    tien_con_thieu DECIMAL(19,2) NOT NULL DEFAULT 0,

    /*
        UC-AD-39: phí vận chuyển server tính theo bang_phi_ship lúc đặt / tạo đơn giao.
        tong_tien_phai_tra = tong_tien_ban_dau - tien_giam_gia - tien_giam_diem + phi_ship
        UC-AD-54: phi_ship là phí khách trả SAU mã freeship; tien_giam_phi_ship là phần được giảm
        (phí gốc = phi_ship + tien_giam_phi_ship).
    */
    phi_ship DECIMAL(19,2) NOT NULL DEFAULT 0,
    id_phieu_freeship INT NULL,
    tien_giam_phi_ship DECIMAL(19,2) NOT NULL DEFAULT 0,

    /* UC-AD-60: số điểm khách dùng cho đơn này và số tiền được trừ tương ứng. */
    diem_su_dung INT NOT NULL DEFAULT 0,
    tien_giam_diem DECIMAL(19,2) NOT NULL DEFAULT 0,
    ngay_giao_du_kien DATE NULL,

    ten_nguoi_nhan NVARCHAR(100),
    so_dien_thoai VARCHAR(20),
    dia_chi NVARCHAR(255),

    ghi_chu NVARCHAR(255),

    nguoi_tao NVARCHAR(50),
    nguoi_cap_nhat NVARCHAR(50),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    /*
        0 = Chờ xác nhận
        1 = Đã xác nhận
        2 = Đang giao
        3 = Hoàn thành
        4 = Đã hủy
    */
    trang_thai INT NOT NULL DEFAULT 0,

    /*
        0 = POS
        1 = Online
    */
    loai_hoa_don BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_hoa_don
        PRIMARY KEY (id_hoa_don),

    CONSTRAINT UQ_hoa_don_ma
        UNIQUE (ma_hoa_don),

    CONSTRAINT FK_hoa_don_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT FK_hoa_don_phieu_giam_gia
        FOREIGN KEY (id_phieu_giam_gia)
        REFERENCES phieu_giam_gia(id_phieu_giam_gia),

    CONSTRAINT FK_hoa_don_phieu_freeship
        FOREIGN KEY (id_phieu_freeship)
        REFERENCES phieu_giam_gia(id_phieu_giam_gia),

    CONSTRAINT FK_hoa_don_nhan_vien
        FOREIGN KEY (id_nhan_vien)
        REFERENCES nhan_vien(id_nhan_vien),

    CONSTRAINT CK_hoa_don_tien
        CHECK
        (
            tong_tien_ban_dau >= 0
            AND tien_giam_gia >= 0
            AND tong_tien_phai_tra >= 0
            AND tong_tien_da_thanh_toan >= 0
            AND tien_con_thieu >= 0
            AND phi_ship >= 0
            AND diem_su_dung >= 0
            AND tien_giam_diem >= 0
        ),

    CONSTRAINT CK_hoa_don_trang_thai
        CHECK (trang_thai IN (0,1,2,3,4))
);
GO


/* ============================================================
   HÓA ĐƠN CHI TIẾT
   ============================================================ */

CREATE TABLE hoa_don_chi_tiet
(
    id_hoa_don_chi_tiet INT IDENTITY(1,1) NOT NULL,

    id_hoa_don INT NOT NULL,
    id_san_pham_chi_tiet INT NOT NULL,

    /*
        Snapshot tại thời điểm bán
    */
    sku VARCHAR(50) NOT NULL,
    ten_san_pham NVARCHAR(100) NOT NULL,

    don_gia DECIMAL(19,2) NOT NULL,
    so_luong INT NOT NULL,

    tien_giam DECIMAL(19,2) NOT NULL DEFAULT 0,
    thanh_tien DECIMAL(19,2) NOT NULL,

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_hoa_don_chi_tiet
        PRIMARY KEY (id_hoa_don_chi_tiet),

    CONSTRAINT FK_hdct_hoa_don
        FOREIGN KEY (id_hoa_don)
        REFERENCES hoa_don(id_hoa_don),

    CONSTRAINT FK_hdct_spct
        FOREIGN KEY (id_san_pham_chi_tiet)
        REFERENCES san_pham_chi_tiet(id_san_pham_chi_tiet),

    CONSTRAINT CK_hdct_so_luong
        CHECK (so_luong > 0),

    CONSTRAINT CK_hdct_don_gia
        CHECK (don_gia >= 0),

    CONSTRAINT CK_hdct_tien_giam
        CHECK (tien_giam >= 0),

    CONSTRAINT CK_hdct_thanh_tien
        CHECK (thanh_tien >= 0)
);
GO


/*
    Đánh giá sản phẩm (UC-AD-44): mỗi dòng hóa đơn Hoàn thành của khách đánh giá một lần.
    id_san_pham lưu kèm để tính điểm trung bình theo sản phẩm; an = 1 là quản trị ẩn
    (không tính vào điểm trung bình, không hiện ở trang chi tiết).
    anh: tối đa 5 đường dẫn ảnh /api/uploads/dg-..., cách nhau bằng xuống dòng.
*/
CREATE TABLE danh_gia
(
    id_danh_gia INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NOT NULL,
    id_hoa_don_chi_tiet INT NOT NULL,
    id_san_pham INT NOT NULL,

    so_sao INT NOT NULL,
    noi_dung NVARCHAR(1000) NULL,
    anh NVARCHAR(1000) NULL,

    an BIT NOT NULL DEFAULT 0,
    ly_do_an NVARCHAR(255) NULL,

    tra_loi NVARCHAR(1000) NULL,
    nguoi_tra_loi NVARCHAR(50) NULL,
    ngay_tra_loi DATETIME NULL,

    ngay_tao DATETIME NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT PK_danh_gia
        PRIMARY KEY (id_danh_gia),

    CONSTRAINT UQ_danh_gia_hdct
        UNIQUE (id_hoa_don_chi_tiet),

    CONSTRAINT FK_danh_gia_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT FK_danh_gia_hdct
        FOREIGN KEY (id_hoa_don_chi_tiet)
        REFERENCES hoa_don_chi_tiet(id_hoa_don_chi_tiet),

    CONSTRAINT FK_danh_gia_san_pham
        FOREIGN KEY (id_san_pham)
        REFERENCES san_pham(id_san_pham),

    CONSTRAINT CK_danh_gia_so_sao
        CHECK (so_sao BETWEEN 1 AND 5)
);
GO


/* ============================================================
   H. PHƯƠNG THỨC THANH TOÁN
   ============================================================ */

CREATE TABLE phuong_thuc_thanh_toan
(
    id_phuong_thuc_thanh_toan INT IDENTITY(1,1) NOT NULL,

    ma_phuong_thuc VARCHAR(20) NOT NULL,
    ten_phuong_thuc NVARCHAR(100) NOT NULL,

    trang_thai BIT NOT NULL DEFAULT 1,
    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_phuong_thuc_thanh_toan
        PRIMARY KEY (id_phuong_thuc_thanh_toan),

    CONSTRAINT UQ_phuong_thuc_ma
        UNIQUE (ma_phuong_thuc)
);
GO


/*
    Một hóa đơn có thể có N phương thức thanh toán
*/
CREATE TABLE thanh_toan_hoa_don
(
    id_thanh_toan INT IDENTITY(1,1) NOT NULL,

    id_hoa_don INT NOT NULL,
    id_phuong_thuc_thanh_toan INT NOT NULL,

    so_tien DECIMAL(19,2) NOT NULL,

    ma_giao_dich VARCHAR(100),
    ma_tra_soat VARCHAR(100),

    thoi_gian_thanh_toan DATETIME NOT NULL DEFAULT GETDATE(),

    /*
        0 = Chờ thanh toán
        1 = Thành công
        2 = Thất bại
        3 = Hoàn tiền
    */
    trang_thai INT NOT NULL DEFAULT 0,

    ghi_chu NVARCHAR(255),

    nguoi_tao NVARCHAR(50),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_thanh_toan_hoa_don
        PRIMARY KEY (id_thanh_toan),

    CONSTRAINT FK_tt_hd
        FOREIGN KEY (id_hoa_don)
        REFERENCES hoa_don(id_hoa_don),

    CONSTRAINT FK_tt_pttt
        FOREIGN KEY (id_phuong_thuc_thanh_toan)
        REFERENCES phuong_thuc_thanh_toan(id_phuong_thuc_thanh_toan),

    CONSTRAINT CK_tt_so_tien
        CHECK (so_tien > 0),

    CONSTRAINT CK_tt_trang_thai
        CHECK (trang_thai IN (0,1,2,3))
);
GO


/* ============================================================
   I. LỊCH SỬ HÓA ĐƠN
   ============================================================ */

CREATE TABLE lich_su_hoa_don
(
    id_lich_su INT IDENTITY(1,1) NOT NULL,

    id_hoa_don INT NOT NULL,
    /*
        NULL = không phải nhân viên thao tác: "Hệ thống" (tác vụ tự động) hoặc
        "Khách hàng"; tên người thao tác lưu ở nguoi_tao.
    */
    id_nhan_vien INT NULL,

    trang_thai_cu INT NULL,
    trang_thai_moi INT NOT NULL,

    ghi_chu NVARCHAR(255),

    thoi_gian_thay_doi DATETIME NOT NULL DEFAULT GETDATE(),

    nguoi_tao NVARCHAR(50),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_lich_su_hoa_don
        PRIMARY KEY (id_lich_su),

    CONSTRAINT FK_lshd_hoa_don
        FOREIGN KEY (id_hoa_don)
        REFERENCES hoa_don(id_hoa_don),

    CONSTRAINT FK_lshd_nhan_vien
        FOREIGN KEY (id_nhan_vien)
        REFERENCES nhan_vien(id_nhan_vien)
);
GO


/*
    UC-AD-45: thông báo trong ứng dụng cho khách đã có tài khoản (chuông trên header storefront).
    Mỗi lần đơn đổi trạng thái (một dòng lich_su_hoa_don), đặt đơn, xác nhận chuyển khoản hoặc
    có kết quả đổi trả thì thêm một dòng. Đơn của khách vãng lai (không có id_khach_hang) không có.
*/
CREATE TABLE thong_bao
(
    id_thong_bao INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NOT NULL,
    id_hoa_don INT NULL,

    tieu_de NVARCHAR(200) NOT NULL,
    noi_dung NVARCHAR(500),

    da_doc BIT NOT NULL DEFAULT 0,

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_thong_bao
        PRIMARY KEY (id_thong_bao),

    CONSTRAINT FK_thong_bao_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT FK_thong_bao_hoa_don
        FOREIGN KEY (id_hoa_don)
        REFERENCES hoa_don(id_hoa_don)
);
GO

CREATE INDEX IX_thong_bao_khach ON thong_bao(id_khach_hang, da_doc);
GO


/*
    UC-AD-60: lịch sử cộng / trừ điểm thưởng. so_diem dương = cộng, âm = trừ.
    loai: TICH (đơn hoàn thành), DUNG (dùng điểm trừ tiền), HOAN_DUNG (đơn hủy, trả lại điểm đã dùng),
          TRU_TICH (hủy / trả hàng, thu lại điểm đã cộng).
    Tổng so_diem của một khách luôn bằng khach_hang.diem_tich_luy.
*/
CREATE TABLE lich_su_diem
(
    id_lich_su_diem INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NOT NULL,
    id_hoa_don INT NULL,

    so_diem INT NOT NULL,
    loai VARCHAR(20) NOT NULL,
    ghi_chu NVARCHAR(255),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_lich_su_diem
        PRIMARY KEY (id_lich_su_diem),

    CONSTRAINT FK_lsd_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT FK_lsd_hoa_don
        FOREIGN KEY (id_hoa_don)
        REFERENCES hoa_don(id_hoa_don),

    CONSTRAINT CK_lsd_loai
        CHECK (loai IN ('TICH', 'DUNG', 'HOAN_DUNG', 'TRU_TICH'))
);
GO

CREATE INDEX IX_lich_su_diem_khach ON lich_su_diem(id_khach_hang, ngay_tao);
GO


/* ============================================================
   J. TRẢ HÀNG / BẢO HÀNH
   ============================================================ */

CREATE TABLE phieu_tra_hang
(
    id_phieu_tra_hang INT IDENTITY(1,1) NOT NULL,

    ma_phieu_tra VARCHAR(20) NOT NULL,

    id_hoa_don INT NOT NULL,
    id_khach_hang INT NULL,

    /*
        0 = Trả hàng
        1 = Bảo hành
    */
    loai_phieu INT NOT NULL,

    ngay_yeu_cau DATETIME NOT NULL DEFAULT GETDATE(),

    id_nv_kiem_tra INT NULL,
    ngay_kiem_tra DATETIME NULL,

    dat_dieu_kien BIT NULL,
    trong_han BIT NULL,

    ghi_chu_kiem_tra NVARCHAR(255),

    id_nv_duyet INT NULL,
    ngay_duyet DATETIME NULL,

    ket_qua_duyet BIT NULL,
    ghi_chu_duyet NVARCHAR(255),

    /* UC-AD-52: ngày cửa hàng nhận được hàng khách gửi trả (phiếu trả hàng đã duyệt) */
    ngay_nhan_hang_tra DATETIME NULL,

    /*
        0 = Trả lại khách
        1 = Đổi mới
        2 = Hoàn tiền
    */
    hinh_thuc_xu_ly INT NULL,

    so_tien_hoan DECIMAL(19,2) NOT NULL DEFAULT 0,

    ngay_xu_ly DATETIME NULL,

    /*
        0 = Chờ kiểm tra
        1 = Chờ duyệt
        2 = Hợp lệ
        3 = Từ chối
        4 = Hoàn tất
    */
    trang_thai INT NOT NULL DEFAULT 0,

    nguoi_tao NVARCHAR(50),
    nguoi_cap_nhat NVARCHAR(50),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    trang_thai_xoa BIT NOT NULL DEFAULT 0,

    CONSTRAINT PK_phieu_tra_hang
        PRIMARY KEY (id_phieu_tra_hang),

    CONSTRAINT UQ_phieu_tra_hang_ma
        UNIQUE (ma_phieu_tra),

    CONSTRAINT FK_pt_hoa_don
        FOREIGN KEY (id_hoa_don)
        REFERENCES hoa_don(id_hoa_don),

    CONSTRAINT FK_pt_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT FK_pt_nv_kiem_tra
        FOREIGN KEY (id_nv_kiem_tra)
        REFERENCES nhan_vien(id_nhan_vien),

    CONSTRAINT FK_pt_nv_duyet
        FOREIGN KEY (id_nv_duyet)
        REFERENCES nhan_vien(id_nhan_vien),

    CONSTRAINT CK_pt_loai
        CHECK (loai_phieu IN (0,1)),

    CONSTRAINT CK_pt_hinh_thuc
        CHECK
        (
            hinh_thuc_xu_ly IS NULL
            OR hinh_thuc_xu_ly IN (0,1,2)
        ),

    CONSTRAINT CK_pt_so_tien
        CHECK (so_tien_hoan >= 0),

    CONSTRAINT CK_pt_trang_thai
        CHECK (trang_thai IN (0,1,2,3,4))
);
GO


/* ============================================================
   CHI TIẾT TRẢ HÀNG
   ============================================================ */

CREATE TABLE phieu_tra_hang_chi_tiet
(
    id_phieu_tra_hang_chi_tiet INT IDENTITY(1,1) NOT NULL,

    id_phieu_tra_hang INT NOT NULL,

    id_hoa_don_chi_tiet INT NOT NULL,

    id_san_pham_chi_tiet INT NOT NULL,

    /*
        Snapshot SKU
    */
    sku VARCHAR(50) NOT NULL,

    ten_san_pham NVARCHAR(100) NOT NULL,

    don_gia DECIMAL(19,2) NOT NULL,

    so_luong INT NOT NULL,

    so_tien_hoan DECIMAL(19,2) NOT NULL DEFAULT 0,

    ly_do NVARCHAR(255),

    ghi_chu NVARCHAR(255),

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_phieu_tra_hang_chi_tiet
        PRIMARY KEY (id_phieu_tra_hang_chi_tiet),

    CONSTRAINT FK_ptct_phieu_tra
        FOREIGN KEY (id_phieu_tra_hang)
        REFERENCES phieu_tra_hang(id_phieu_tra_hang),

    CONSTRAINT FK_ptct_hoa_don_ct
        FOREIGN KEY (id_hoa_don_chi_tiet)
        REFERENCES hoa_don_chi_tiet(id_hoa_don_chi_tiet),

    CONSTRAINT FK_ptct_spct
        FOREIGN KEY (id_san_pham_chi_tiet)
        REFERENCES san_pham_chi_tiet(id_san_pham_chi_tiet),

    CONSTRAINT CK_ptct_so_luong
        CHECK (so_luong > 0),

    CONSTRAINT CK_ptct_don_gia
        CHECK (don_gia >= 0),

    CONSTRAINT CK_ptct_tien_hoan
        CHECK (so_tien_hoan >= 0)
);
GO


/*
    Bằng chứng khách gửi kèm yêu cầu trả hàng / bảo hành (UC-AD-52):
    trả hàng bắt buộc ít nhất 1 ảnh, tối đa 5 ảnh + 1 video ngắn.
    loai: 0 = ảnh, 1 = video
*/
CREATE TABLE bang_chung_tra_hang
(
    id_bang_chung INT IDENTITY(1,1) NOT NULL,

    id_phieu_tra_hang INT NOT NULL,

    loai INT NOT NULL,
    duong_dan VARCHAR(255) NOT NULL,

    ngay_tao DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_bang_chung_tra_hang
        PRIMARY KEY (id_bang_chung),

    CONSTRAINT FK_bctr_phieu_tra
        FOREIGN KEY (id_phieu_tra_hang)
        REFERENCES phieu_tra_hang(id_phieu_tra_hang),

    CONSTRAINT CK_bctr_loai
        CHECK (loai IN (0,1))
);
GO


/* ============================================================
   SẢN PHẨM TRẢ VỀ KHO
   ============================================================ */

CREATE TABLE san_pham_tra_ve
(
    id_san_pham_tra_ve INT IDENTITY(1,1) NOT NULL,

    id_phieu_tra_hang_chi_tiet INT NOT NULL,

    id_san_pham_chi_tiet INT NOT NULL,

    /*
        Snapshot SKU
    */
    sku VARCHAR(50) NOT NULL,

    so_luong INT NOT NULL,

    ngay_tra_ve DATETIME NOT NULL DEFAULT GETDATE(),

    id_nv_kiem_tra INT NULL,

    ghi_chu NVARCHAR(255),

    /*
        0 = Chờ kiểm tra
        1 = Nhập lại kho
        2 = Trả nhà máy
    */
    trang_thai INT NOT NULL DEFAULT 0,

    CONSTRAINT PK_san_pham_tra_ve
        PRIMARY KEY (id_san_pham_tra_ve),

    CONSTRAINT FK_sptv_ptct
        FOREIGN KEY (id_phieu_tra_hang_chi_tiet)
        REFERENCES phieu_tra_hang_chi_tiet(id_phieu_tra_hang_chi_tiet),

    CONSTRAINT FK_sptv_spct
        FOREIGN KEY (id_san_pham_chi_tiet)
        REFERENCES san_pham_chi_tiet(id_san_pham_chi_tiet),

    CONSTRAINT FK_sptv_nv
        FOREIGN KEY (id_nv_kiem_tra)
        REFERENCES nhan_vien(id_nhan_vien),

    CONSTRAINT CK_sptv_so_luong
        CHECK (so_luong > 0),

    CONSTRAINT CK_sptv_trang_thai
        CHECK (trang_thai IN (0,1,2))
);
GO


/* ============================================================
   K. ĐẶT TRƯỚC
   ============================================================ */

CREATE TABLE dat_truoc
(
    id_dat_truoc INT IDENTITY(1,1) NOT NULL,

    id_san_pham_chi_tiet INT NOT NULL,
    id_khach_hang INT NOT NULL,

    /*
        Snapshot thông tin khách
    */
    ten_khach_hang NVARCHAR(100) NOT NULL,
    so_dien_thoai VARCHAR(20),
    email VARCHAR(100),

    ngay_dang_ky DATETIME NOT NULL DEFAULT GETDATE(),

    ngay_du_kien DATETIME NULL,

    so_luong INT NOT NULL DEFAULT 1,

    /*
        0 = Chờ hàng về
        1 = Đã báo khách
        2 = Đã tạo đơn
        3 = Đã hủy
    */
    trang_thai INT NOT NULL DEFAULT 0,

    ghi_chu NVARCHAR(255),

    /* Tiền cọc, tối thiểu 15% giá trị phiếu (UC-AD-31) */
    tien_coc DECIMAL(18,2) NOT NULL DEFAULT 0,

    /*
        0 = Chưa nhận cọc
        1 = Đã nhận cọc
        2 = Đã hoàn cọc (phiếu hủy sau khi đã nhận cọc)
    */
    trang_thai_coc INT NOT NULL DEFAULT 0,

    /* Địa chỉ giao khi tạo đơn; trống = nhận tại cửa hàng */
    dia_chi NVARCHAR(255) NULL,

    CONSTRAINT PK_dat_truoc
        PRIMARY KEY (id_dat_truoc),

    CONSTRAINT FK_dat_truoc_spct
        FOREIGN KEY (id_san_pham_chi_tiet)
        REFERENCES san_pham_chi_tiet(id_san_pham_chi_tiet),

    CONSTRAINT FK_dat_truoc_khach_hang
        FOREIGN KEY (id_khach_hang)
        REFERENCES khach_hang(id_khach_hang),

    CONSTRAINT CK_dat_truoc_so_luong
        CHECK (so_luong > 0),

    CONSTRAINT CK_dat_truoc_trang_thai
        CHECK (trang_thai IN (0,1,2,3)),

    CONSTRAINT CK_dat_truoc_tien_coc
        CHECK (tien_coc >= 0),

    CONSTRAINT CK_dat_truoc_trang_thai_coc
        CHECK (trang_thai_coc IN (0,1,2))
);
GO

/* ============================================================
   CẤU HÌNH HỆ THỐNG (khóa → giá trị), sửa ở màn Hệ thống.
   UC-AD-61: kênh hỗ trợ khách — ho_tro.hotline, ho_tro.zalo, ho_tro.messenger,
   ho_tro.hien (1 = hiện nút hỗ trợ nổi ở storefront). Giá trị rỗng = ẩn kênh đó.
   ============================================================ */
CREATE TABLE cau_hinh
(
    khoa VARCHAR(50) NOT NULL,
    gia_tri NVARCHAR(500) NULL,

    nguoi_cap_nhat NVARCHAR(50),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT PK_cau_hinh
        PRIMARY KEY (khoa)
);
GO


/* ============================================================
   BẢNG PHÍ VẬN CHUYỂN (UC-AD-39)
   Mỗi dòng một vùng. Xác định vùng của địa chỉ theo thu_tu tăng dần:
   dòng đầu tiên có tinh_thanh khớp (và phuong_xa khớp nếu có) được chọn;
   dòng tinh_thanh NULL là vùng mặc định (tỉnh khác).
   ============================================================ */
CREATE TABLE bang_phi_ship
(
    id_bang_phi_ship INT IDENTITY(1,1) NOT NULL,
    ma_vung VARCHAR(20) NOT NULL,
    ten_vung NVARCHAR(100) NOT NULL,
    thu_tu INT NOT NULL DEFAULT 0,

    /* NULL = mọi tỉnh / thành còn lại */
    tinh_thanh NVARCHAR(100) NULL,

    /* Danh sách phường / quận cách nhau dấu phẩy; NULL = cả tỉnh / thành */
    phuong_xa NVARCHAR(1000) NULL,

    phi_ship DECIMAL(19,2) NOT NULL DEFAULT 0,

    /* Tạm tính đơn từ mức này trở lên thì miễn phí ship; NULL = không miễn phí */
    mien_phi_tu DECIMAL(19,2) NULL,

    so_ngay_giao INT NOT NULL DEFAULT 3,
    nguoi_cap_nhat NVARCHAR(50),
    ngay_cap_nhat DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_bang_phi_ship
        PRIMARY KEY (id_bang_phi_ship),

    CONSTRAINT UQ_bang_phi_ship_ma
        UNIQUE (ma_vung),

    CONSTRAINT CK_bang_phi_ship
        CHECK
        (
            phi_ship >= 0
            AND (mien_phi_tu IS NULL OR mien_phi_tu >= 0)
            AND so_ngay_giao BETWEEN 0 AND 60
        )
);
GO

/* ============================================================
   HÓA ĐƠN ĐIỆN TỬ (MÔ PHỎNG) — UC-AD-67
   Không tích hợp nhà cung cấp hóa đơn điện tử thật. Mỗi hóa đơn Hoàn thành
   lập tối đa một hóa đơn điện tử; số tiền / thuế chốt lúc lập (giá bán đã gồm
   thuế GTGT nên tách ngược: tien_thue = tong * thue_suat / (100 + thue_suat)).
   ============================================================ */
CREATE TABLE hoa_don_dien_tu
(
    id_hoa_don_dien_tu INT IDENTITY(1,1) NOT NULL,
    id_hoa_don INT NOT NULL,
    ky_hieu VARCHAR(10) NOT NULL,
    so_hoa_don INT NOT NULL,
    ma_tra_cuu VARCHAR(20) NOT NULL,

    ten_don_vi NVARCHAR(200) NOT NULL,
    ma_so_thue VARCHAR(14) NOT NULL,
    dia_chi NVARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL,

    tien_truoc_thue DECIMAL(19,2) NOT NULL,
    thue_suat INT NOT NULL,
    tien_thue DECIMAL(19,2) NOT NULL,
    tong_thanh_toan DECIMAL(19,2) NOT NULL,

    /*
        0 = Chưa gửi email (chờ dịch vụ email UC-AD-45)
        1 = Đã gửi
        2 = Gửi lỗi
    */
    trang_thai_email INT NOT NULL DEFAULT 0,

    ngay_lap DATETIME NOT NULL DEFAULT GETDATE(),
    nguoi_tao NVARCHAR(50),

    CONSTRAINT PK_hoa_don_dien_tu
        PRIMARY KEY (id_hoa_don_dien_tu),

    CONSTRAINT UQ_hddt_hoa_don
        UNIQUE (id_hoa_don),

    CONSTRAINT UQ_hddt_ma_tra_cuu
        UNIQUE (ma_tra_cuu),

    CONSTRAINT UQ_hddt_so
        UNIQUE (ky_hieu, so_hoa_don),

    CONSTRAINT FK_hddt_hoa_don
        FOREIGN KEY (id_hoa_don)
        REFERENCES hoa_don(id_hoa_don),

    CONSTRAINT CK_hddt_tien
        CHECK
        (
            tien_truoc_thue >= 0
            AND tien_thue >= 0
            AND tong_thanh_toan = tien_truoc_thue + tien_thue
            AND thue_suat BETWEEN 0 AND 100
        ),

    CONSTRAINT CK_hddt_email
        CHECK (trang_thai_email IN (0,1,2))
);
GO

/* ============================================================
   NHẬT KÝ THAO TÁC NHÂN VIÊN — UC-AD-66
   Ghi lại các thao tác quan trọng: sửa giá, nhập kho, hủy đơn,
   xác nhận thanh toán, hoàn tiền, đổi quyền.
   Tuyệt đối KHÔNG ghi mật khẩu, mã OTP hay token vào nhật ký.
   ============================================================ */
CREATE TABLE nhat_ky_thao_tac
(
    id_nhat_ky INT IDENTITY(1,1) NOT NULL,
    nguoi_thao_tac NVARCHAR(100) NOT NULL,
    hanh_dong NVARCHAR(50) NOT NULL,
    doi_tuong NVARCHAR(50) NOT NULL,
    doi_tuong_id VARCHAR(50) NULL,
    gia_tri_cu NVARCHAR(500) NULL,
    gia_tri_moi NVARCHAR(500) NULL,
    mo_ta NVARCHAR(500) NULL,
    thoi_gian DATETIME NOT NULL DEFAULT GETDATE(),

    CONSTRAINT PK_nhat_ky_thao_tac PRIMARY KEY (id_nhat_ky)
);
GO

CREATE INDEX idx_nktt_thoi_gian ON nhat_ky_thao_tac (thoi_gian DESC);
CREATE INDEX idx_nktt_hanh_dong ON nhat_ky_thao_tac (hanh_dong);
CREATE INDEX idx_nktt_nguoi ON nhat_ky_thao_tac (nguoi_thao_tac);
GO


/* ============================================================
   L. INDEX
   ============================================================ */

CREATE INDEX IX_nhan_vien_vai_tro
ON nhan_vien(id_vai_tro);
GO

CREATE INDEX IX_spct_san_pham
ON san_pham_chi_tiet(id_san_pham);
GO

CREATE INDEX IX_spct_kich_co
ON san_pham_chi_tiet(id_kich_co);
GO

CREATE INDEX IX_spct_mau_sac
ON san_pham_chi_tiet(id_mau_sac);
GO

CREATE INDEX IX_spct_trang_thai
ON san_pham_chi_tiet(trang_thai);
GO

CREATE INDEX IX_dia_chi_khach_hang
ON dia_chi(id_khach_hang);
GO

/*
    UC-TK-01: email / SĐT là tên đăng nhập của khách nên không được trùng.
    Lọc NULL (khách mua tại quầy không có email) và bản ghi đã xóa mềm.
*/
CREATE UNIQUE INDEX UX_khach_hang_email
ON khach_hang(email)
WHERE email IS NOT NULL AND trang_thai_xoa = 0;
GO

CREATE UNIQUE INDEX UX_khach_hang_so_dien_thoai
ON khach_hang(so_dien_thoai)
WHERE so_dien_thoai IS NOT NULL AND trang_thai_xoa = 0;
GO

CREATE INDEX IX_ctgg_spct
ON chuong_trinh_giam_gia_spct(id_san_pham_chi_tiet);
GO

CREATE INDEX IX_ctgg_thoi_gian
ON chuong_trinh_giam_gia(thoi_gian_bat_dau, thoi_gian_ket_thuc);
GO

CREATE INDEX IX_hoa_don_khach_hang
ON hoa_don(id_khach_hang);
GO

CREATE INDEX IX_hoa_don_nhan_vien
ON hoa_don(id_nhan_vien);
GO

CREATE INDEX IX_hoa_don_ngay_tao
ON hoa_don(ngay_tao);
GO

CREATE INDEX IX_hdct_hoa_don
ON hoa_don_chi_tiet(id_hoa_don);
GO

CREATE INDEX IX_hdct_spct
ON hoa_don_chi_tiet(id_san_pham_chi_tiet);
GO

CREATE INDEX IX_thanh_toan_hoa_don
ON thanh_toan_hoa_don(id_hoa_don);
GO

CREATE INDEX IX_lich_su_hoa_don
ON lich_su_hoa_don(id_hoa_don);
GO

CREATE INDEX IX_phieu_tra_hang_hoa_don
ON phieu_tra_hang(id_hoa_don);
GO

CREATE INDEX IX_ptct_phieu_tra
ON phieu_tra_hang_chi_tiet(id_phieu_tra_hang);
GO

CREATE INDEX IX_ptct_spct
ON phieu_tra_hang_chi_tiet(id_san_pham_chi_tiet);
GO

CREATE INDEX IX_sptv_spct
ON san_pham_tra_ve(id_san_pham_chi_tiet);
GO

CREATE INDEX IX_dat_truoc_spct
ON dat_truoc(id_san_pham_chi_tiet);
GO

CREATE INDEX IX_dat_truoc_khach_hang
ON dat_truoc(id_khach_hang);
GO


/* ============================================================
   M. DỮ LIỆU MẶC ĐỊNH
   ============================================================ */

INSERT INTO vai_tro
(
    ma_vai_tro,
    ten_vai_tro
)
VALUES
('ADMIN', N'Quản trị viên'),
('MANAGER', N'Quản lý'),
('STAFF', N'Nhân viên');
GO


INSERT INTO phuong_thuc_thanh_toan
(
    ma_phuong_thuc,
    ten_phuong_thuc
)
VALUES
('CASH', N'Tiền mặt'),
('BANK', N'Chuyển khoản'),
('QR', N'QR Code'),
('CARD', N'Thẻ ngân hàng'),
('VNPAY', N'VNPay');
GO


INSERT INTO bang_phi_ship
(
    ma_vung,
    ten_vung,
    thu_tu,
    tinh_thanh,
    phuong_xa,
    phi_ship,
    mien_phi_tu,
    so_ngay_giao
)
VALUES
('NOI_THANH', N'Nội thành Hà Nội', 1, N'Hà Nội',
 N'Ba Đình, Hoàn Kiếm, Hai Bà Trưng, Đống Đa, Tây Hồ, Cầu Giấy, Thanh Xuân, Hoàng Mai, Long Biên, Nam Từ Liêm, Bắc Từ Liêm, Hà Đông',
 20000, 3000000, 1),
('NGOAI_THANH', N'Ngoại thành Hà Nội', 2, N'Hà Nội', NULL, 30000, 3000000, 2),
('TINH_KHAC', N'Tỉnh / thành khác', 3, NULL, NULL, 40000, 3000000, 4);
GO


/* Kênh hỗ trợ khách (UC-AD-61) — số / đường dẫn mẫu, đổi ở màn Hệ thống. */
INSERT INTO cau_hinh (khoa, gia_tri)
VALUES
('ho_tro.hien', '1'),
('ho_tro.hotline', '0901000000'),
('ho_tro.zalo', 'https://zalo.me/0901000000'),
('ho_tro.messenger', 'https://m.me/bshoes.vn');
GO


/* ============================================================
   N. KIỂM TRA
   ============================================================ */

SELECT
    DB_NAME() AS DatabaseName;
GO

SELECT
    TABLE_NAME
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;
GO


/* ============================================================
   O. KIỂM TRA FOREIGN KEY
   ============================================================ */

SELECT
    fk.name AS ForeignKeyName,
    OBJECT_NAME(fk.parent_object_id) AS TableName,
    COL_NAME(fkc.parent_object_id, fkc.parent_column_id) AS ColumnName,
    OBJECT_NAME(fk.referenced_object_id) AS ReferencedTable,
    COL_NAME(fkc.referenced_object_id, fkc.referenced_column_id) AS ReferencedColumn
FROM sys.foreign_keys fk
INNER JOIN sys.foreign_key_columns fkc
    ON fk.object_id = fkc.constraint_object_id
ORDER BY TableName, ForeignKeyName;
GO



USE BShoes;
GO

/* ============================================================
   BShoes - SEED DATA
   Dữ liệu mẫu phục vụ phát triển và demo
   ============================================================ */


/* ============================================================
   1. DỮ LIỆU SIZE
   ============================================================ */

INSERT INTO kich_co (ma_kich_co, ten_kich_co)
VALUES
('SIZE36', '36'),
('SIZE37', '37'),
('SIZE38', '38'),
('SIZE39', '39'),
('SIZE40', '40'),
('SIZE41', '41'),
('SIZE42', '42'),
('SIZE43', '43'),
('SIZE44', '44'),
('SIZE45', '45');
GO


/* ============================================================
   2. DỮ LIỆU MÀU SẮC
   ============================================================ */

INSERT INTO mau_sac (ma_mau_sac, ten_mau_sac)
VALUES
('BLACK', N'Đen'),
('WHITE', N'Trắng'),
('RED', N'Đỏ'),
('BLUE', N'Xanh dương'),
('GREEN', N'Xanh lá'),
('GRAY', N'Xám'),
('BEIGE', N'Be'),
('NAVY', N'Xanh navy'),
('ORANGE', N'Cam'),
('PINK', N'Hồng'),
('MINT', N'Xanh ngọc');
GO


/* ============================================================
   3. LOẠI SẢN PHẨM
   ============================================================ */

INSERT INTO loai_san_pham
(
    ma_loai_san_pham,
    ten_loai_san_pham,
    mo_ta
)
VALUES
('LSP001', N'Sneaker', N'Giày sneaker thời trang'),
('LSP002', N'Running', N'Giày chạy bộ'),
('LSP003', N'Football', N'Giày bóng đá'),
('LSP004', N'Basketball', N'Giày bóng rổ'),
('LSP005', N'Casual', N'Giày đi hàng ngày'),
('LSP006', N'Tennis & Pickleball', N'Giày sân tennis, pickleball');
GO


/* ============================================================
   4. CHẤT LIỆU
   ============================================================ */

INSERT INTO chat_lieu
(
    ma_chat_lieu,
    ten_chat_lieu
)
VALUES
('CL001', N'Da tổng hợp'),
('CL002', N'Da thật'),
('CL003', N'Mesh'),
('CL004', N'Canvas'),
('CL005', N'Flyknit');
GO


/* ============================================================
   5. KIỂU DÁNG
   ============================================================ */

INSERT INTO kieu_dang
(
    ma_kieu_dang,
    ten_kieu_dang
)
VALUES
('KD001', N'Thấp cổ'),
('KD002', N'Cao cổ'),
('KD003', N'Slip-on'),
('KD004', N'Sport'),
('KD005', N'Retro');
GO


/* ============================================================
   6. KIỂU CỔ GIÀY
   ============================================================ */

INSERT INTO kieu_co_giay
(
    ma_co_giay,
    ten_co_giay
)
VALUES
('CG001', N'Cổ thấp'),
('CG002', N'Cổ cao'),
('CG003', N'Cổ trung');
GO


/* ============================================================
   7. KIỂU DÂY GIÀY
   ============================================================ */

INSERT INTO kieu_day_giay
(
    ma_day_giay,
    ten_day_giay
)
VALUES
('DG001', N'Dây dẹt'),
('DG002', N'Dây tròn'),
('DG003', N'Dây co giãn'),
('DG004', N'Không dây');
GO


/* ============================================================
   8. THƯƠNG HIỆU
   ============================================================ */

INSERT INTO thuong_hieu
(
    ma_thuong_hieu,
    ten_thuong_hieu,
    mo_ta
)
VALUES
('TH001', N'Nike', N'Thương hiệu thể thao quốc tế'),
('TH002', N'Adidas', N'Thương hiệu thể thao Đức'),
('TH003', N'Puma', N'Thương hiệu thể thao Đức'),
('TH004', N'Converse', N'Thương hiệu giày casual'),
('TH005', N'New Balance', N'Thương hiệu giày thể thao'),
('TH006', N'Hoka', N'Giày chạy bộ đệm dày'),
('TH007', N'On', N'Giày chạy bộ Thụy Sĩ, đế CloudTec'),
('TH008', N'Asics', N'Thương hiệu thể thao Nhật Bản'),
('TH009', N'Babolat', N'Thương hiệu tennis, pickleball Pháp');
GO


/* ============================================================
   9. XUẤT XỨ
   ============================================================ */

INSERT INTO xuat_su
(
    ma_xuat_su,
    ten_xuat_su,
    mo_ta
)
VALUES
('XS001', N'Việt Nam', N'Sản xuất tại Việt Nam'),
('XS002', N'Indonesia', N'Sản xuất tại Indonesia'),
('XS003', N'China', N'Sản xuất tại Trung Quốc'),
('XS004', N'Vietnam Factory', N'Nhà máy Việt Nam'),
('XS005', N'Japan', N'Sản xuất tại Nhật Bản');
GO


/* ============================================================
   10. NHÂN VIÊN
   ============================================================ */

INSERT INTO nhan_vien
(
    id_vai_tro,
    ma_nhan_vien,
    ten_nhan_vien,
    tai_khoan,
    email,
    mat_khau,
    cccd,
    so_dien_thoai,
    dia_chi,
    chuc_vu,
    ngay_sinh,
    gioi_tinh
)
VALUES
(
    1,
    'NV001',
    N'Nguyễn Đình Dũng',
    'dung',
    'dung@bshoes.vn',
    '$2a$12$mSSwUZHCW.V0Cc4z2XsfduV1elyN6giMW7RexUJi2W13ozwh4l3NO',
    '001234567890',
    '0901000001',
    N'Hà Nội',
    N'Quản trị viên',
    '1995-01-10',
    N'Nam'
),
(
    2,
    'NV002',
    N'Trịnh Minh Hiếu',
    'hieu',
    'hieu@bshoes.vn',
    '$2a$12$mSSwUZHCW.V0Cc4z2XsfduV1elyN6giMW7RexUJi2W13ozwh4l3NO',
    '001234567891',
    '0901000002',
    N'Hà Nội',
    N'Quản lý',
    '1996-05-15',
    N'Nam'
),
(
    3,
    'NV003',
    N'Hoàng Lê Bảo Ngọc',
    'ngoc',
    'ngoc@bshoes.vn',
    '$2a$12$mSSwUZHCW.V0Cc4z2XsfduV1elyN6giMW7RexUJi2W13ozwh4l3NO',
    '001234567892',
    '0901000003',
    N'Hà Nội',
    N'Nhân viên bán hàng',
    '1999-03-20',
    N'Nữ'
),
(
    3,
    'NV004',
    N'Đoàn Xuân Trường',
    'truong',
    'truong@bshoes.vn',
    '$2a$12$mSSwUZHCW.V0Cc4z2XsfduV1elyN6giMW7RexUJi2W13ozwh4l3NO',
    '001234567893',
    '0901000004',
    N'Hà Nội',
    N'Nhân viên bán hàng',
    '1998-08-12',
    N'Nam'
);
GO


/* ============================================================
   11. KHÁCH HÀNG
   ============================================================ */

INSERT INTO khach_hang
(
    ma_khach_hang,
    ten_khach_hang,
    gioi_tinh,
    so_dien_thoai,
    email,
    dia_chi
)
VALUES
('KH001', N'Nguyễn Minh Anh', N'Nữ', '0911000001',
 'minhanh@gmail.com', N'Hà Nội'),

('KH002', N'Trần Quốc Bảo', N'Nam', '0911000002',
 'quocbao@gmail.com', N'Hà Nội'),

('KH003', N'Lê Hoàng Long', N'Nam', '0911000003',
 'hoanglong@gmail.com', N'Hải Phòng'),

('KH004', N'Phạm Ngọc Lan', N'Nữ', '0911000004',
 'ngoclan@gmail.com', N'Bắc Ninh'),

('KH005', N'Đỗ Minh Đức', N'Nam', '0911000005',
 'minhduc@gmail.com', N'Hà Nội'),

('KH006', N'Vũ Thanh Hằng', N'Nữ', '0911000006',
 'thanhhang@gmail.com', N'Hà Nội'),

('KH007', N'Nguyễn Thành Công', N'Nam', '0911000007',
 'thanhcong@gmail.com', N'Hải Dương'),

('KH008', N'Bùi Thu Trang', N'Nữ', '0911000008',
 'thutrang@gmail.com', N'Hà Nội'),

('KH009', N'Hoàng Văn Sơn', N'Nam', '0911000009',
 'vanson@gmail.com', N'Hưng Yên'),

('KH010', N'Đặng Mỹ Linh', N'Nữ', '0911000010',
 'mylinh@gmail.com', N'Hà Nội');
GO


/* ============================================================
   12. ĐỊA CHỈ KHÁCH HÀNG
   ============================================================ */

INSERT INTO dia_chi
(
    id_khach_hang,
    dia_chi_mac_dinh,
    thanh_pho,
    phuong,
    dia_chi_them
)
VALUES
(1, 1, N'Hà Nội', N'Cầu Giấy', N'12 Trần Thái Tông'),
(1, 0, N'Hà Nội', N'Nam Từ Liêm', N'25 Lê Đức Thọ'),

(2, 1, N'Hà Nội', N'Đống Đa', N'35 Nguyễn Lương Bằng'),

(3, 1, N'Hải Phòng', N'Lê Chân', N'20 Tô Hiệu'),

(4, 1, N'Bắc Ninh', N'Võ Cường', N'15 Nguyễn Quyền'),

(5, 1, N'Hà Nội', N'Hoàng Mai', N'45 Giải Phóng'),

(6, 1, N'Hà Nội', N'Thanh Xuân', N'80 Nguyễn Trãi'),

(7, 1, N'Hải Dương', N'Thành phố Hải Dương', N'12 Đại lộ Hồ Chí Minh'),

(8, 1, N'Hà Nội', N'Ba Đình', N'100 Đội Cấn'),

(9, 1, N'Hưng Yên', N'Văn Giang', N'20 Ecopark'),

(10, 1, N'Hà Nội', N'Hai Bà Trưng', N'50 Bạch Mai');
GO


/* ============================================================
   13. SẢN PHẨM
   ============================================================ */

INSERT INTO san_pham
(
    id_loai_san_pham,
    id_chat_lieu,
    id_kieu_dang,
    id_kieu_co_giay,
    id_kieu_day_giay,
    id_thuong_hieu,
    id_xuat_su,
    ma_san_pham,
    ten_san_pham,
    mo_ta,
    thoi_han_bao_hanh
)
VALUES
(
    1, 1, 1, 1, 1, 1, 2,
    'SP001',
    N'Nike Air Force 1 White',
    N'Giày Nike Air Force 1 màu trắng',
    12
),
(
    1, 1, 5, 1, 1, 1, 2,
    'SP002',
    N'Nike Dunk Low Panda',
    N'Nike Dunk Low màu Panda',
    12
),
(
    2, 3, 4, 1, 2, 1, 2,
    'SP003',
    N'Nike Air Zoom Pegasus',
    N'Giày chạy bộ Nike Pegasus',
    12
),
(
    2, 5, 4, 1, 2, 2, 3,
    'SP004',
    N'Adidas Ultraboost',
    N'Giày chạy bộ Adidas Ultraboost',
    12
),
(
    3, 1, 4, 1, 2, 1, 3,
    'SP005',
    N'Nike Mercurial',
    N'Giày bóng đá Nike Mercurial',
    12
),
(
    4, 3, 2, 2, 1, 1, 2,
    'SP006',
    N'Nike Air Jordan 1',
    N'Giày bóng rổ Air Jordan 1',
    12
),
(
    5, 4, 1, 1, 1, 4, 1,
    'SP007',
    N'Converse Chuck Taylor',
    N'Giày Converse Chuck Taylor Classic',
    6
),
(
    2, 3, 4, 1, 2, 5, 5,
    'SP008',
    N'New Balance 530',
    N'New Balance 530 thời trang',
    12
),
-- Hàng chỉ bán qua đặt trước, cọc 15% (UC-AD-31, UC-AD-34).
-- Tên đặt theo đúng mẫu trong ảnh public/images/shoes.
(
    2, 3, 4, 1, 1, 6, 1,
    'SP009',
    N'Hoka Clifton 9',
    N'Giày chạy bộ đệm dày, êm cho chạy dài — sắp về, nhận đặt trước',
    12
),
(
    2, 3, 4, 1, 1, 1, 1,
    'SP010',
    N'Nike Pegasus 41',
    N'Giày chạy hằng ngày đệm ReactX — sắp về, nhận đặt trước',
    12
),
(
    2, 3, 4, 1, 1, 7, 1,
    'SP011',
    N'On Cloudsurfer',
    N'Đế CloudTec Phase êm, nhẹ — sắp về, nhận đặt trước',
    12
),
(
    6, 3, 4, 1, 1, 8, 1,
    'SP012',
    N'Asics Gel-Game FF',
    N'Giày tennis / pickleball bám sân, đệm GEL — sắp về, nhận đặt trước',
    6
),
(
    6, 3, 4, 1, 1, 9, 3,
    'SP013',
    N'Babolat Jet Mach 3',
    N'Giày tennis nhẹ, chuyển hướng nhanh — sắp về, nhận đặt trước',
    6
),
(
    2, 3, 4, 1, 1, 3, 1,
    'SP014',
    N'Puma Deviate Nitro 3',
    N'Giày chạy đệm Nitro, tấm carbon — sắp về, nhận đặt trước',
    12
);
GO


/* ============================================================
   14. SKU - SẢN PHẨM CHI TIẾT
   ============================================================ */

INSERT INTO san_pham_chi_tiet
(
    id_san_pham,
    id_kich_co,
    id_mau_sac,
    sku,
    so_luong_ton,
    don_gia,
    ngay_du_kien_ra_mat,
    ngay_du_kien_co_hang,
    image_url,
    nguoi_tao
)
VALUES

-- Nike Air Force 1
(1, 5, 2, 'AF1-WHT-40', 20, 2890000,
 '2026-01-01', NULL,
 '/images/shoes/img_shoe_10041.png', N'NV001'),

(1, 6, 2, 'AF1-WHT-41', 25, 2890000,
 '2026-01-01', NULL,
 '/images/shoes/img_shoe_10041.png', N'NV001'),

(1, 7, 2, 'AF1-WHT-42', 18, 2890000,
 '2026-01-01', NULL,
 '/images/shoes/img_shoe_10041.png', N'NV001'),

(1, 8, 2, 'AF1-WHT-43', 12, 2890000,
 '2026-01-01', NULL,
 '/images/shoes/img_shoe_10041.png', N'NV001'),

-- Nike Dunk Panda
(2, 5, 1, 'DUNK-PANDA-40', 15, 3190000,
 '2026-02-01', NULL,
 '/images/shoes/img_shoe_10101.png', N'NV001'),

(2, 6, 1, 'DUNK-PANDA-41', 17, 3190000,
 '2026-02-01', NULL,
 '/images/shoes/img_shoe_10101.png', N'NV001'),

(2, 7, 1, 'DUNK-PANDA-42', 10, 3190000,
 '2026-02-01', NULL,
 '/images/shoes/img_shoe_10101.png', N'NV001'),

-- Pegasus
(3, 6, 4, 'PEG-BLU-41', 30, 2790000,
 '2026-01-15', NULL,
 '/images/shoes/img_shoe_10067.png', N'NV001'),

(3, 7, 4, 'PEG-BLU-42', 25, 2790000,
 '2026-01-15', NULL,
 '/images/shoes/img_shoe_10067.png', N'NV001'),

(3, 8, 4, 'PEG-BLU-43', 20, 2790000,
 '2026-01-15', NULL,
 '/images/shoes/img_shoe_10067.png', N'NV001'),

-- Adidas Ultraboost
(4, 6, 1, 'UB-BLK-41', 15, 3890000,
 '2026-03-01', NULL,
 '/images/shoes/img_shoe_10045.png', N'NV001'),

(4, 7, 1, 'UB-BLK-42', 18, 3890000,
 '2026-03-01', NULL,
 '/images/shoes/img_shoe_10045.png', N'NV001'),

-- Mercurial
(5, 7, 3, 'MER-RED-42', 12, 2490000,
 '2026-02-15', NULL,
 '/images/shoes/img_shoe_10023.png', N'NV001'),

(5, 8, 3, 'MER-RED-43', 10, 2490000,
 '2026-02-15', NULL,
 '/images/shoes/img_shoe_10023.png', N'NV001'),

-- Jordan
(6, 6, 1, 'AJ1-BLK-41', 8, 4290000,
 '2026-04-01', NULL,
 '/images/shoes/img_shoe_10063.png', N'NV001'),

(6, 7, 1, 'AJ1-BLK-42', 10, 4290000,
 '2026-04-01', NULL,
 '/images/shoes/img_shoe_10063.png', N'NV001'),

-- Converse
(7, 5, 2, 'CON-WHT-40', 20, 1590000,
 '2026-01-01', NULL,
 '/images/shoes/img_shoe_10111.png', N'NV001'),

(7, 6, 2, 'CON-WHT-41', 22, 1590000,
 '2026-01-01', NULL,
 '/images/shoes/img_shoe_10111.png', N'NV001'),

-- New Balance
(8, 6, 6, 'NB530-GRY-41', 16, 2990000,
 '2026-05-01', NULL,
 '/images/shoes/img_shoe_10021.png', N'NV001'),

(8, 7, 6, 'NB530-GRY-42', 14, 2990000,
 '2026-05-01', NULL,
 '/images/shoes/img_shoe_10021.png', N'NV001');
GO

-- Biến thể trạng thái 3 = Đặt trước: chỉ đặt trước (cọc 15%), không mua thẳng (UC-AD-31).
-- 6 mẫu × 2–3 màu × 4–5 size, tồn 0 tới khi hàng về (UC-AD-34). Mỗi màu dùng ảnh của đúng màu đó.
INSERT INTO san_pham_chi_tiet
(
    id_san_pham,
    id_kich_co,
    id_mau_sac,
    sku,
    so_luong_ton,
    don_gia,
    ngay_du_kien_ra_mat,
    ngay_du_kien_co_hang,
    image_url,
    trang_thai,
    nguoi_tao
)
VALUES
(9, 4, 9, 'CLIFTON9-ORG-39', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10114.png', 3, N'NV001'),

(9, 5, 9, 'CLIFTON9-ORG-40', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10114.png', 3, N'NV001'),

(9, 6, 9, 'CLIFTON9-ORG-41', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10114.png', 3, N'NV001'),

(9, 7, 9, 'CLIFTON9-ORG-42', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10114.png', 3, N'NV001'),

(9, 8, 9, 'CLIFTON9-ORG-43', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10114.png', 3, N'NV001'),

(9, 4, 10, 'CLIFTON9-PNK-39', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10136.png', 3, N'NV001'),

(9, 5, 10, 'CLIFTON9-PNK-40', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10136.png', 3, N'NV001'),

(9, 6, 10, 'CLIFTON9-PNK-41', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10136.png', 3, N'NV001'),

(9, 7, 10, 'CLIFTON9-PNK-42', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10136.png', 3, N'NV001'),

(9, 8, 10, 'CLIFTON9-PNK-43', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10136.png', 3, N'NV001'),

(9, 4, 1, 'CLIFTON9-BLK-39', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10040.png', 3, N'NV001'),

(9, 5, 1, 'CLIFTON9-BLK-40', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10040.png', 3, N'NV001'),

(9, 6, 1, 'CLIFTON9-BLK-41', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10040.png', 3, N'NV001'),

(9, 7, 1, 'CLIFTON9-BLK-42', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10040.png', 3, N'NV001'),

(9, 8, 1, 'CLIFTON9-BLK-43', 0, 3890000,
 '2026-12-05', '2026-12-05',
 '/images/shoes/img_shoe_10040.png', 3, N'NV001'),

(10, 4, 4, 'PEGASUS41-BLU-39', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10085.png', 3, N'NV001'),

(10, 5, 4, 'PEGASUS41-BLU-40', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10085.png', 3, N'NV001'),

(10, 6, 4, 'PEGASUS41-BLU-41', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10085.png', 3, N'NV001'),

(10, 7, 4, 'PEGASUS41-BLU-42', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10085.png', 3, N'NV001'),

(10, 8, 4, 'PEGASUS41-BLU-43', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10085.png', 3, N'NV001'),

(10, 4, 2, 'PEGASUS41-WHT-39', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10054.png', 3, N'NV001'),

(10, 5, 2, 'PEGASUS41-WHT-40', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10054.png', 3, N'NV001'),

(10, 6, 2, 'PEGASUS41-WHT-41', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10054.png', 3, N'NV001'),

(10, 7, 2, 'PEGASUS41-WHT-42', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10054.png', 3, N'NV001'),

(10, 8, 2, 'PEGASUS41-WHT-43', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10054.png', 3, N'NV001'),

(10, 4, 6, 'PEGASUS41-GRY-39', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10011.png', 3, N'NV001'),

(10, 5, 6, 'PEGASUS41-GRY-40', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10011.png', 3, N'NV001'),

(10, 6, 6, 'PEGASUS41-GRY-41', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10011.png', 3, N'NV001'),

(10, 7, 6, 'PEGASUS41-GRY-42', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10011.png', 3, N'NV001'),

(10, 8, 6, 'PEGASUS41-GRY-43', 0, 3690000,
 '2026-11-25', '2026-11-25',
 '/images/shoes/img_shoe_10011.png', 3, N'NV001'),

(11, 4, 1, 'CLOUDSURFER-BLK-39', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10124.png', 3, N'NV001'),

(11, 5, 1, 'CLOUDSURFER-BLK-40', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10124.png', 3, N'NV001'),

(11, 6, 1, 'CLOUDSURFER-BLK-41', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10124.png', 3, N'NV001'),

(11, 7, 1, 'CLOUDSURFER-BLK-42', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10124.png', 3, N'NV001'),

(11, 8, 1, 'CLOUDSURFER-BLK-43', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10124.png', 3, N'NV001'),

(11, 4, 2, 'CLOUDSURFER-WHT-39', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10072.png', 3, N'NV001'),

(11, 5, 2, 'CLOUDSURFER-WHT-40', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10072.png', 3, N'NV001'),

(11, 6, 2, 'CLOUDSURFER-WHT-41', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10072.png', 3, N'NV001'),

(11, 7, 2, 'CLOUDSURFER-WHT-42', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10072.png', 3, N'NV001'),

(11, 8, 2, 'CLOUDSURFER-WHT-43', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10072.png', 3, N'NV001'),

(11, 4, 6, 'CLOUDSURFER-GRY-39', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10120.png', 3, N'NV001'),

(11, 5, 6, 'CLOUDSURFER-GRY-40', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10120.png', 3, N'NV001'),

(11, 6, 6, 'CLOUDSURFER-GRY-41', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10120.png', 3, N'NV001'),

(11, 7, 6, 'CLOUDSURFER-GRY-42', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10120.png', 3, N'NV001'),

(11, 8, 6, 'CLOUDSURFER-GRY-43', 0, 4290000,
 '2026-12-15', '2026-12-15',
 '/images/shoes/img_shoe_10120.png', 3, N'NV001'),

(12, 4, 2, 'GELGAMEFF-WHT-39', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10127.png', 3, N'NV001'),

(12, 5, 2, 'GELGAMEFF-WHT-40', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10127.png', 3, N'NV001'),

(12, 6, 2, 'GELGAMEFF-WHT-41', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10127.png', 3, N'NV001'),

(12, 7, 2, 'GELGAMEFF-WHT-42', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10127.png', 3, N'NV001'),

(12, 8, 2, 'GELGAMEFF-WHT-43', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10127.png', 3, N'NV001'),

(12, 4, 6, 'GELGAMEFF-GRY-39', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10074.png', 3, N'NV001'),

(12, 5, 6, 'GELGAMEFF-GRY-40', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10074.png', 3, N'NV001'),

(12, 6, 6, 'GELGAMEFF-GRY-41', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10074.png', 3, N'NV001'),

(12, 7, 6, 'GELGAMEFF-GRY-42', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10074.png', 3, N'NV001'),

(12, 8, 6, 'GELGAMEFF-GRY-43', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10074.png', 3, N'NV001'),

(12, 4, 7, 'GELGAMEFF-BEI-39', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10083.png', 3, N'NV001'),

(12, 5, 7, 'GELGAMEFF-BEI-40', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10083.png', 3, N'NV001'),

(12, 6, 7, 'GELGAMEFF-BEI-41', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10083.png', 3, N'NV001'),

(12, 7, 7, 'GELGAMEFF-BEI-42', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10083.png', 3, N'NV001'),

(12, 8, 7, 'GELGAMEFF-BEI-43', 0, 2590000,
 '2026-11-30', '2026-11-30',
 '/images/shoes/img_shoe_10083.png', 3, N'NV001'),

(13, 4, 3, 'JETMACH3-RED-39', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10134.png', 3, N'NV001'),

(13, 5, 3, 'JETMACH3-RED-40', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10134.png', 3, N'NV001'),

(13, 6, 3, 'JETMACH3-RED-41', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10134.png', 3, N'NV001'),

(13, 7, 3, 'JETMACH3-RED-42', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10134.png', 3, N'NV001'),

(13, 8, 3, 'JETMACH3-RED-43', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10134.png', 3, N'NV001'),

(13, 4, 4, 'JETMACH3-BLU-39', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10140.png', 3, N'NV001'),

(13, 5, 4, 'JETMACH3-BLU-40', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10140.png', 3, N'NV001'),

(13, 6, 4, 'JETMACH3-BLU-41', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10140.png', 3, N'NV001'),

(13, 7, 4, 'JETMACH3-BLU-42', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10140.png', 3, N'NV001'),

(13, 8, 4, 'JETMACH3-BLU-43', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10140.png', 3, N'NV001'),

(13, 4, 8, 'JETMACH3-NVY-39', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10096.png', 3, N'NV001'),

(13, 5, 8, 'JETMACH3-NVY-40', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10096.png', 3, N'NV001'),

(13, 6, 8, 'JETMACH3-NVY-41', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10096.png', 3, N'NV001'),

(13, 7, 8, 'JETMACH3-NVY-42', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10096.png', 3, N'NV001'),

(13, 8, 8, 'JETMACH3-NVY-43', 0, 3990000,
 '2026-12-10', '2026-12-10',
 '/images/shoes/img_shoe_10096.png', 3, N'NV001'),

(14, 5, 11, 'DEVIATE3-MNT-40', 0, 3490000,
 '2026-12-20', '2026-12-20',
 '/images/shoes/img_shoe_10014.png', 3, N'NV001'),

(14, 6, 11, 'DEVIATE3-MNT-41', 0, 3490000,
 '2026-12-20', '2026-12-20',
 '/images/shoes/img_shoe_10014.png', 3, N'NV001'),

(14, 7, 11, 'DEVIATE3-MNT-42', 0, 3490000,
 '2026-12-20', '2026-12-20',
 '/images/shoes/img_shoe_10014.png', 3, N'NV001'),

(14, 8, 11, 'DEVIATE3-MNT-43', 0, 3490000,
 '2026-12-20', '2026-12-20',
 '/images/shoes/img_shoe_10014.png', 3, N'NV001'),

(14, 5, 4, 'DEVIATE3-BLU-40', 0, 3490000,
 '2026-12-20', '2026-12-20',
 '/images/shoes/img_shoe_10056.png', 3, N'NV001'),

(14, 6, 4, 'DEVIATE3-BLU-41', 0, 3490000,
 '2026-12-20', '2026-12-20',
 '/images/shoes/img_shoe_10056.png', 3, N'NV001'),

(14, 7, 4, 'DEVIATE3-BLU-42', 0, 3490000,
 '2026-12-20', '2026-12-20',
 '/images/shoes/img_shoe_10056.png', 3, N'NV001'),

(14, 8, 4, 'DEVIATE3-BLU-43', 0, 3490000,
 '2026-12-20', '2026-12-20',
 '/images/shoes/img_shoe_10056.png', 3, N'NV001');
GO


/* ============================================================
   14b. ẢNH SẢN PHẨM (UC-AD-47) — ảnh theo màu, thứ tự hiển thị
   ============================================================ */

INSERT INTO san_pham_anh (id_san_pham, id_mau_sac, duong_dan, thu_tu)
VALUES
(1, 2, '/images/shoes/img_shoe_10041.png', 0),
(1, 2, '/images/shoes/img_shoe_10046.png', 1),
(1, 2, '/images/shoes/img_shoe_10042.png', 2),
(2, 1, '/images/shoes/img_shoe_10101.png', 0),
(2, 1, '/images/shoes/img_shoe_10103.png', 1),
(2, 1, '/images/shoes/img_shoe_10107.png', 2),
(3, 4, '/images/shoes/img_shoe_10067.png', 0),
(3, 4, '/images/shoes/img_shoe_10084.png', 1),
(3, 4, '/images/shoes/img_shoe_10079.png', 2),
(4, 1, '/images/shoes/img_shoe_10045.png', 0),
(4, 1, '/images/shoes/img_shoe_10020.png', 1),
(4, 1, '/images/shoes/img_shoe_10034.png', 2),
(5, 3, '/images/shoes/img_shoe_10023.png', 0),
(5, 3, '/images/shoes/img_shoe_10068.png', 1),
(6, 1, '/images/shoes/img_shoe_10063.png', 0),
(6, 1, '/images/shoes/img_shoe_10010.png', 1),
(6, 1, '/images/shoes/img_shoe_10090.png', 2),
(7, 2, '/images/shoes/img_shoe_10111.png', 0),
(7, 2, '/images/shoes/img_shoe_10108.png', 1),
(8, 6, '/images/shoes/img_shoe_10021.png', 0),
(8, 6, '/images/shoes/img_shoe_10059.png', 1),
(8, 6, '/images/shoes/img_shoe_10035.png', 2),
(9, 9, '/images/shoes/img_shoe_10114.png', 0),
(9, 9, '/images/shoes/img_shoe_10113.png', 1),
(9, 10, '/images/shoes/img_shoe_10136.png', 2),
(9, 10, '/images/shoes/img_shoe_10137.png', 3),
(9, 1, '/images/shoes/img_shoe_10040.png', 4),
(9, 1, '/images/shoes/img_shoe_10032.png', 5),
(10, 4, '/images/shoes/img_shoe_10085.png', 0),
(10, 4, '/images/shoes/img_shoe_10086.png', 1),
(10, 2, '/images/shoes/img_shoe_10054.png', 2),
(10, 2, '/images/shoes/img_shoe_10044.png', 3),
(10, 6, '/images/shoes/img_shoe_10011.png', 4),
(10, 6, '/images/shoes/img_shoe_10013.png', 5),
(11, 1, '/images/shoes/img_shoe_10124.png', 0),
(11, 1, '/images/shoes/img_shoe_10052.png', 1),
(11, 2, '/images/shoes/img_shoe_10072.png', 2),
(11, 2, '/images/shoes/img_shoe_10094.png', 3),
(11, 6, '/images/shoes/img_shoe_10120.png', 4),
(11, 6, '/images/shoes/img_shoe_10095.png', 5),
(12, 2, '/images/shoes/img_shoe_10127.png', 0),
(12, 2, '/images/shoes/img_shoe_10128.png', 1),
(12, 6, '/images/shoes/img_shoe_10074.png', 2),
(12, 6, '/images/shoes/img_shoe_10064.png', 3),
(12, 7, '/images/shoes/img_shoe_10083.png', 4),
(12, 7, '/images/shoes/img_shoe_10100.png', 5),
(13, 3, '/images/shoes/img_shoe_10134.png', 0),
(13, 3, '/images/shoes/img_shoe_10135.png', 1),
(13, 4, '/images/shoes/img_shoe_10140.png', 2),
(13, 4, '/images/shoes/img_shoe_10138.png', 3),
(13, 8, '/images/shoes/img_shoe_10096.png', 4),
(13, 8, '/images/shoes/img_shoe_10109.png', 5),
(14, 11, '/images/shoes/img_shoe_10014.png', 0),
(14, 11, '/images/shoes/img_shoe_10061.png', 1),
(14, 4, '/images/shoes/img_shoe_10056.png', 2),
(14, 4, '/images/shoes/img_shoe_10057.png', 3);
GO


/* ============================================================
   15. CHƯƠNG TRÌNH GIẢM GIÁ
   ============================================================ */

INSERT INTO chuong_trinh_giam_gia
(
    ma_chuong_trinh,
    ten_chuong_trinh,
    loai_giam_gia,
    gia_tri_giam,
    giam_toi_da,
    don_toi_thieu,
    so_luong,
    thoi_gian_bat_dau,
    thoi_gian_ket_thuc
)
VALUES
(
    'CTGG001',
    N'Flash Sale Nike',
    0,
    10,
    500000,
    1000000,
    100,
    '2026-01-01',
    '2026-12-31'
),
(
    'CTGG002',
    N'Giảm 300K Adidas',
    1,
    300000,
    NULL,
    2000000,
    50,
    '2026-01-01',
    '2026-12-31'
),
(
    'CTGG003',
    N'Khuyến mãi giày chạy bộ',
    0,
    15,
    600000,
    1500000,
    100,
    '2026-03-01',
    '2026-12-31'
);
GO


/* ============================================================
   16. GIẢM GIÁ THEO TỪNG SKU
   ============================================================ */

INSERT INTO chuong_trinh_giam_gia_spct
(
    id_chuong_trinh,
    id_san_pham_chi_tiet,
    gia_goc,
    gia_sau_giam,
    gioi_han_so_luong
)
VALUES
-- Nike Air Force 1
(1, 1, 2890000, 2601000, 20),
(1, 2, 2890000, 2601000, 20),
(1, 3, 2890000, 2601000, 20),

-- Nike Dunk
(1, 5, 3190000, 2871000, 15),
(1, 6, 3190000, 2871000, 15),

-- Adidas Ultraboost
(2, 11, 3890000, 3590000, 20),
(2, 12, 3890000, 3590000, 20),

-- Pegasus
(3, 8, 2790000, 2371500, 20),
(3, 9, 2790000, 2371500, 20),
(3, 10, 2790000, 2371500, 20);
GO


/* ============================================================
   17. VOUCHER
   ============================================================ */

INSERT INTO phieu_giam_gia
(
    ma_phieu_giam,
    ten_phieu_giam,
    loai_giam_gia,
    gia_tri_giam,
    don_toi_thieu,
    giam_toi_da,
    so_luong,
    thoi_gian_bat_dau,
    thoi_gian_ket_thuc
)
VALUES
(
    'SALE100',
    N'Giảm 100K',
    1,
    100000,
    1000000,
    NULL,
    100,
    '2026-01-01',
    '2026-12-31'
),
(
    'SALE10',
    N'Giảm 10%',
    0,
    10,
    2000000,
    300000,
    100,
    '2026-01-01',
    '2026-12-31'
),
(
    'VIP300',
    N'Khách VIP giảm 300K',
    1,
    300000,
    3000000,
    NULL,
    50,
    '2026-01-01',
    '2026-12-31'
),
(
    'FREESHIP',
    N'Miễn phí vận chuyển',
    2,
    30000,
    300000,
    NULL,
    200,
    '2026-01-01',
    '2026-12-31'
),
(
    'FREESHIP50',
    N'Giảm 50K phí vận chuyển',
    2,
    50000,
    1500000,
    NULL,
    50,
    '2026-01-01',
    '2026-12-31'
),
(
    'HE2026',
    N'Giảm 50K mùa hè',
    1,
    50000,
    500000,
    NULL,
    100,
    '2026-06-01',
    '2026-08-31'
);
GO


/* ============================================================
   18. HÓA ĐƠN
   ============================================================ */

INSERT INTO hoa_don
(
    id_khach_hang,
    id_phieu_giam_gia,
    id_nhan_vien,
    ma_hoa_don,
    tong_tien_ban_dau,
    tien_giam_gia,
    tong_tien_phai_tra,
    tong_tien_da_thanh_toan,
    tien_con_thieu,
    ten_nguoi_nhan,
    so_dien_thoai,
    dia_chi,
    ghi_chu,
    trang_thai,
    loai_hoa_don
)
VALUES
(
    1, 1, 3,
    'HD001',
    2890000,
    100000,
    2790000,
    2790000,
    0,
    N'Nguyễn Minh Anh',
    '0911000001',
    N'12 Trần Thái Tông, Cầu Giấy, Hà Nội',
    N'Mua tại cửa hàng',
    3,
    0
),
(
    2, 2, 3,
    'HD002',
    6380000,
    638000,
    5742000,
    5742000,
    0,
    N'Trần Quốc Bảo',
    '0911000002',
    N'35 Nguyễn Lương Bằng, Đống Đa, Hà Nội',
    N'Giao hàng tận nơi',
    3,
    1
),
(
    3, NULL, 4,
    'HD003',
    2790000,
    0,
    2790000,
    2000000,
    790000,
    N'Lê Hoàng Long',
    '0911000003',
    N'20 Tô Hiệu, Lê Chân, Hải Phòng',
    N'Thanh toán một phần',
    2,
    1
),
(
    4, 3, 3,
    'HD004',
    9370000,
    300000,
    9070000,
    9070000,
    0,
    N'Phạm Ngọc Lan',
    '0911000004',
    N'15 Nguyễn Quyền, Bắc Ninh',
    N'Khách VIP',
    3,
    0
),
(
    5, NULL, 4,
    'HD005',
    1590000,
    0,
    1590000,
    0,
    1590000,
    N'Đỗ Minh Đức',
    '0911000005',
    N'45 Giải Phóng, Hoàng Mai, Hà Nội',
    N'Chờ thanh toán',
    0,
    1
);
GO


/* ============================================================
   19. HÓA ĐƠN CHI TIẾT
   ============================================================ */

INSERT INTO hoa_don_chi_tiet
(
    id_hoa_don,
    id_san_pham_chi_tiet,
    sku,
    ten_san_pham,
    don_gia,
    so_luong,
    tien_giam,
    thanh_tien
)
VALUES

-- HD001
-- Dòng hàng ghi giá trước voucher (giống đơn tạo từ app); voucher trừ ở tổng hóa đơn.
(1, 1, 'AF1-WHT-40',
 N'Nike Air Force 1 White',
 2890000, 1, 0, 2890000),

-- HD002: 2 sản phẩm
(2, 5, 'DUNK-PANDA-40',
 N'Nike Dunk Low Panda',
 3190000, 1, 0, 3190000),

(2, 6, 'DUNK-PANDA-41',
 N'Nike Dunk Low Panda',
 3190000, 1, 0, 3190000),

-- HD003
(3, 8, 'PEG-BLU-41',
 N'Nike Air Zoom Pegasus',
 2790000, 1, 0, 2790000),

-- HD004
(4, 11, 'UB-BLK-41',
 N'Adidas Ultraboost',
 3890000, 1, 0, 3890000),

(4, 12, 'UB-BLK-42',
 N'Adidas Ultraboost',
 3890000, 1, 0, 3890000),

(4, 17, 'CON-WHT-40',
 N'Converse Chuck Taylor',
 1590000, 1, 0, 1590000),

-- HD005
(5, 18, 'CON-WHT-41',
 N'Converse Chuck Taylor',
 1590000, 1, 0, 1590000);
GO


/* Đánh giá mẫu (UC-AD-44): khách đánh giá các dòng của đơn Hoàn thành. */
INSERT INTO danh_gia (id_khach_hang, id_hoa_don_chi_tiet, id_san_pham, so_sao, noi_dung)
SELECT h.id_khach_hang, c.id_hoa_don_chi_tiet, v.id_san_pham,
       CASE ROW_NUMBER() OVER (ORDER BY c.id_hoa_don_chi_tiet) % 3 WHEN 0 THEN 4 ELSE 5 END,
       CASE ROW_NUMBER() OVER (ORDER BY c.id_hoa_don_chi_tiet) % 3
           WHEN 0 THEN N'Giày đẹp, đi hơi chật nửa size, nên lấy lớn hơn một size.'
           WHEN 1 THEN N'Hàng chính hãng, đóng gói cẩn thận, giao nhanh. Rất hài lòng!'
           ELSE N'Đi êm chân, màu giống ảnh. Sẽ ủng hộ shop tiếp.' END
FROM hoa_don_chi_tiet c
JOIN hoa_don h ON h.id_hoa_don = c.id_hoa_don
JOIN san_pham_chi_tiet v ON v.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet
WHERE h.trang_thai = 3 AND h.id_khach_hang IS NOT NULL
  AND c.id_hoa_don_chi_tiet NOT IN (SELECT MAX(c2.id_hoa_don_chi_tiet) FROM hoa_don_chi_tiet c2
                                    JOIN hoa_don h2 ON h2.id_hoa_don = c2.id_hoa_don
                                    WHERE h2.trang_thai = 3 AND h2.id_khach_hang IS NOT NULL);
GO


/* ============================================================
   20. THANH TOÁN HÓA ĐƠN
   ============================================================ */

-- HD001: tiền mặt
INSERT INTO thanh_toan_hoa_don
(
    id_hoa_don,
    id_phuong_thuc_thanh_toan,
    so_tien,
    ma_giao_dich,
    trang_thai,
    ghi_chu,
    nguoi_tao
)
VALUES
(1, 1, 2790000, NULL, 1,
 N'Thanh toán đủ bằng tiền mặt', N'NV003');


-- HD002: CHIA 2 PHƯƠNG THỨC
-- 3.000.000 tiền mặt
-- 2.742.000 chuyển khoản

INSERT INTO thanh_toan_hoa_don
(
    id_hoa_don,
    id_phuong_thuc_thanh_toan,
    so_tien,
    trang_thai,
    ghi_chu,
    nguoi_tao
)
VALUES
(2, 1, 3000000, 1,
 N'Thanh toán tiền mặt', N'NV003');

INSERT INTO thanh_toan_hoa_don
(
    id_hoa_don,
    id_phuong_thuc_thanh_toan,
    so_tien,
    ma_giao_dich,
    trang_thai,
    ghi_chu,
    nguoi_tao
)
VALUES
(2, 2, 2742000,
 'BANK-HD002-001',
 1,
 N'Thanh toán chuyển khoản',
 N'NV003');


-- HD003: thanh toán một phần bằng chuyển khoản

INSERT INTO thanh_toan_hoa_don
(
    id_hoa_don,
    id_phuong_thuc_thanh_toan,
    so_tien,
    ma_giao_dich,
    trang_thai,
    ghi_chu,
    nguoi_tao
)
VALUES
(3, 2, 2000000,
 'BANK-HD003-001',
 1,
 N'Khách chuyển khoản trước',
 N'NV004');


-- HD004: 2 phương thức
INSERT INTO thanh_toan_hoa_don
(
    id_hoa_don,
    id_phuong_thuc_thanh_toan,
    so_tien,
    trang_thai,
    ghi_chu,
    nguoi_tao
)
VALUES
(4, 1, 4000000, 1,
 N'Thanh toán tiền mặt', N'NV003');

INSERT INTO thanh_toan_hoa_don
(
    id_hoa_don,
    id_phuong_thuc_thanh_toan,
    so_tien,
    ma_giao_dich,
    trang_thai,
    ghi_chu,
    nguoi_tao
)
VALUES
(4, 2, 5070000,
 'BANK-HD004-001',
 1,
 N'Thanh toán chuyển khoản', N'NV003');
GO


/* ============================================================
   21. LỊCH SỬ HÓA ĐƠN
   ============================================================ */

INSERT INTO lich_su_hoa_don
(
    id_hoa_don,
    id_nhan_vien,
    trang_thai_cu,
    trang_thai_moi,
    ghi_chu,
    thoi_gian_thay_doi,
    nguoi_tao
)
VALUES

-- HD001
(1, 3, NULL, 0,
 N'Tạo hóa đơn',
 '2026-06-01 09:00:00',
 N'NV003'),

(1, 3, 0, 1,
 N'Xác nhận hóa đơn',
 '2026-06-01 09:02:00',
 N'NV003'),

(1, 3, 1, 3,
 N'Hoàn thành giao dịch',
 '2026-06-01 09:10:00',
 N'NV003'),

-- HD002
(2, 3, NULL, 0,
 N'Tạo hóa đơn online',
 '2026-06-02 10:00:00',
 N'NV003'),

(2, 3, 0, 1,
 N'Xác nhận đơn hàng',
 '2026-06-02 10:10:00',
 N'NV003'),

(2, 3, 1, 2,
 N'Bàn giao đơn vị vận chuyển',
 '2026-06-02 11:00:00',
 N'NV003'),

(2, 3, 2, 3,
 N'Giao hàng thành công',
 '2026-06-03 15:00:00',
 N'NV003'),

-- HD003
(3, 4, NULL, 0,
 N'Tạo đơn hàng online',
 '2026-06-03 14:00:00',
 N'NV004'),

(3, 4, 0, 1,
 N'Xác nhận đơn hàng',
 '2026-06-03 14:05:00',
 N'NV004'),

(3, 4, 1, 2,
 N'Đang chờ thanh toán phần còn lại',
 '2026-06-03 15:00:00',
 N'NV004'),

-- HD004
(4, 3, NULL, 0,
 N'Tạo hóa đơn',
 '2026-06-04 10:00:00',
 N'NV003'),

(4, 3, 0, 1,
 N'Xác nhận',
 '2026-06-04 10:05:00',
 N'NV003'),

(4, 3, 1, 3,
 N'Hoàn thành',
 '2026-06-04 10:30:00',
 N'NV003'),

-- HD005
(5, 4, NULL, 0,
 N'Tạo đơn hàng',
 '2026-06-05 16:00:00',
 N'NV004');
GO


/* ============================================================
   22. PHIẾU TRẢ HÀNG
   ============================================================ */

INSERT INTO phieu_tra_hang
(
    ma_phieu_tra,
    id_hoa_don,
    id_khach_hang,
    loai_phieu,
    ngay_yeu_cau,
    id_nv_kiem_tra,
    ngay_kiem_tra,
    dat_dieu_kien,
    trong_han,
    ghi_chu_kiem_tra,
    id_nv_duyet,
    ngay_duyet,
    ket_qua_duyet,
    ghi_chu_duyet,
    hinh_thuc_xu_ly,
    so_tien_hoan,
    ngay_xu_ly,
    trang_thai,
    nguoi_tao
)
VALUES
(
    'PT001',
    1,
    1,
    0,
    '2026-06-10 10:00:00',
    4,
    '2026-06-10 11:00:00',
    1,
    1,
    N'Sản phẩm còn nguyên vẹn, đủ điều kiện trả hàng',
    2,
    '2026-06-10 13:00:00',
    1,
    N'Đồng ý cho khách trả hàng',
    2,
    2790000,
    '2026-06-10 14:00:00',
    4,
    N'NV003'
),
(
    'BH001',
    2,
    2,
    1,
    '2026-06-15 09:00:00',
    4,
    '2026-06-15 10:00:00',
    1,
    1,
    N'Lỗi đế giày trong thời hạn bảo hành',
    2,
    '2026-06-15 13:00:00',
    1,
    N'Chấp nhận bảo hành đổi sản phẩm',
    1,
    0,
    '2026-06-15 14:00:00',
    4,
    N'NV003'
);
GO


/* ============================================================
   23. CHI TIẾT TRẢ HÀNG
   ============================================================ */

INSERT INTO phieu_tra_hang_chi_tiet
(
    id_phieu_tra_hang,
    id_hoa_don_chi_tiet,
    id_san_pham_chi_tiet,
    sku,
    ten_san_pham,
    don_gia,
    so_luong,
    so_tien_hoan,
    ly_do,
    ghi_chu
)
VALUES
(
    1,
    1,
    1,
    'AF1-WHT-40',
    N'Nike Air Force 1 White',
    2890000,
    1,
    2790000,
    N'Khách không còn nhu cầu',
    N'Sản phẩm còn mới'
),
(
    2,
    2,
    5,
    'DUNK-PANDA-40',
    N'Nike Dunk Low Panda',
    3190000,
    1,
    0,
    N'Lỗi sản phẩm',
    N'Đổi sản phẩm mới'
);
GO


/* ============================================================
   24. SẢN PHẨM TRẢ VỀ
   ============================================================ */

INSERT INTO san_pham_tra_ve
(
    id_phieu_tra_hang_chi_tiet,
    id_san_pham_chi_tiet,
    sku,
    so_luong,
    id_nv_kiem_tra,
    ghi_chu,
    trang_thai
)
VALUES
(
    1,
    1,
    'AF1-WHT-40',
    1,
    4,
    N'Sản phẩm đạt chất lượng, nhập lại kho',
    1
),
(
    2,
    5,
    'DUNK-PANDA-40',
    1,
    4,
    N'Sản phẩm lỗi, chuyển xử lý bảo hành',
    2
);
GO


/* ============================================================
   25. ĐẶT TRƯỚC
   ============================================================ */

INSERT INTO dat_truoc
(
    id_san_pham_chi_tiet,
    id_khach_hang,
    ten_khach_hang,
    so_dien_thoai,
    email,
    ngay_dang_ky,
    ngay_du_kien,
    so_luong,
    trang_thai,
    ghi_chu,
    tien_coc,
    trang_thai_coc
)
VALUES
(
    19,
    6,
    N'Vũ Thanh Hằng',
    '0911000006',
    'thanhhang@gmail.com',
    '2026-06-01',
    '2026-07-01',
    1,
    0,
    N'Đăng ký nhận thông báo khi New Balance 530 về hàng',
    449000,
    1
),
(
    20,
    8,
    N'Bùi Thu Trang',
    '0911000008',
    'thutrang@gmail.com',
    '2026-06-02',
    '2026-07-01',
    1,
    1,
    N'Đã thông báo khách',
    449000,
    1
),
(
    16,
    9,
    N'Hoàng Văn Sơn',
    '0911000009',
    'vanson@gmail.com',
    '2026-06-03',
    '2026-06-20',
    1,
    2,
    N'Đã chuyển thành đơn hàng',
    644000,
    1
);
GO


/* ============================================================
   26. KIỂM TRA DỮ LIỆU
   ============================================================ */

SELECT 'vai_tro' AS Bang, COUNT(*) AS SoLuong FROM vai_tro
UNION ALL
SELECT 'nhan_vien', COUNT(*) FROM nhan_vien
UNION ALL
SELECT 'khach_hang', COUNT(*) FROM khach_hang
UNION ALL
SELECT 'san_pham', COUNT(*) FROM san_pham
UNION ALL
SELECT 'san_pham_chi_tiet', COUNT(*) FROM san_pham_chi_tiet
UNION ALL
SELECT 'chuong_trinh_giam_gia', COUNT(*) FROM chuong_trinh_giam_gia
UNION ALL
SELECT 'chuong_trinh_giam_gia_spct', COUNT(*) FROM chuong_trinh_giam_gia_spct
UNION ALL
SELECT 'phieu_giam_gia', COUNT(*) FROM phieu_giam_gia
UNION ALL
SELECT 'hoa_don', COUNT(*) FROM hoa_don
UNION ALL
SELECT 'hoa_don_chi_tiet', COUNT(*) FROM hoa_don_chi_tiet
UNION ALL
SELECT 'thanh_toan_hoa_don', COUNT(*) FROM thanh_toan_hoa_don
UNION ALL
SELECT 'lich_su_hoa_don', COUNT(*) FROM lich_su_hoa_don
UNION ALL
SELECT 'phieu_tra_hang', COUNT(*) FROM phieu_tra_hang
UNION ALL
SELECT 'phieu_tra_hang_chi_tiet', COUNT(*) FROM phieu_tra_hang_chi_tiet
UNION ALL
SELECT 'nhat_ky_thao_tac', COUNT(*) FROM nhat_ky_thao_tac
