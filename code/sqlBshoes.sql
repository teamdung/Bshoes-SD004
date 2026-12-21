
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
    /* #182: ảnh đại diện nhân viên (đường dẫn /uploads/… hoặc URL), NULL = hiện chữ viết tắt */
    anh NVARCHAR(500) NULL,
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
        REFERENCES xuat_su(id_xuat_su)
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
    /* #198: email đã xác thực bằng OTP / Google — chỉ tính khi trùng email hiện tại (điều kiện dùng COD) */
    email_da_xac_thuc VARCHAR(100) NULL,

    /*
        Tài khoản khách (UC-TK-01): đăng nhập bằng email, so_dien_thoai hoặc ten_dang_nhap (UC-AD-84).
        BCrypt hash; NULL = khách chưa đăng ký (mua tại quầy / đặt trước).
    */
    mat_khau VARCHAR(255),

    dia_chi NVARCHAR(255),

    /* UC-AD-60: điểm thưởng hiện có (1 điểm = 1.000 ₫ khi dùng). Không bao giờ âm. */
    diem_tich_luy INT NOT NULL DEFAULT 0,
    /* UC-MH-04: quản lý gỡ hạn chế COD lúc này — chỉ đếm đơn boom hàng sau mốc (NULL = chưa gỡ lần nào). */
    go_han_che_cod_luc DATETIME NULL,
    /* #184: ngày sinh (không bắt buộc) và ảnh đại diện của khách */
    ngay_sinh DATE NULL,
    anh NVARCHAR(500) NULL,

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

/* UC-AD-84: tên đăng nhập của khách (tùy chọn, không trùng) — thêm cách đăng nhập ngoài email / SĐT. */
ALTER TABLE khach_hang ADD ten_dang_nhap VARCHAR(50) NULL;
GO
CREATE UNIQUE INDEX UQ_khach_hang_ten_dang_nhap ON khach_hang(ten_dang_nhap) WHERE ten_dang_nhap IS NOT NULL;
GO


CREATE TABLE dia_chi
(
    id_dia_chi INT IDENTITY(1,1) NOT NULL,

    id_khach_hang INT NOT NULL,

    dia_chi_mac_dinh BIT NOT NULL DEFAULT 0,

    thanh_pho NVARCHAR(100),
    phuong NVARCHAR(100),
    dia_chi_them NVARCHAR(255),
    /* #184: người nhận + SĐT người nhận của địa chỉ (NULL = dùng tên / SĐT của khách) */
    ten_nguoi_nhan NVARCHAR(100) NULL,
    sdt_nguoi_nhan VARCHAR(20) NULL,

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

    /* #186: 0 = công khai (ai cũng dùng), 1 = cá nhân (chỉ khách trong phieu_giam_gia_khach_hang, mỗi khách 1 lần) */
    loai_phieu TINYINT NOT NULL DEFAULT 0,
    mo_ta NVARCHAR(500) NULL,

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

CREATE TABLE phieu_giam_gia_khach_hang
(
    /* #186: phiếu giảm giá CÁ NHÂN — khách được tặng; mỗi khách dùng 1 lần (da_dung + đơn đã dùng). */
    id INT IDENTITY(1,1) NOT NULL,
    id_phieu_giam_gia INT NOT NULL,
    id_khach_hang INT NOT NULL,
    da_dung BIT NOT NULL DEFAULT 0,
    id_hoa_don INT NULL,
    ngay_dung DATETIME NULL,
    ngay_tao DATETIME NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT PK_pgg_kh PRIMARY KEY (id),
    CONSTRAINT FK_pgg_kh_phieu FOREIGN KEY (id_phieu_giam_gia) REFERENCES phieu_giam_gia(id_phieu_giam_gia),
    CONSTRAINT FK_pgg_kh_khach FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id_khach_hang),
    CONSTRAINT UQ_pgg_kh UNIQUE (id_phieu_giam_gia, id_khach_hang)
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
    /* UC-AD-91: hãng vận chuyển của đơn giao tạo tại quầy (GHTK / GHN / GRAB / AHAMOVE); NULL = cửa hàng tự giao. */
    don_vi_van_chuyen VARCHAR(20) NULL,
    /* UC-AD-99: giao thất bại — chi phí ship 2 chiều cửa hàng chịu (đơn COD), số tiền phải hoàn cho khách
       (đơn trả trước / đơn quầy quá hạn lấy), lúc đã hoàn tiền, hạn khách đến lấy hàng (đơn quầy, trạng thái 7). */
    chi_phi_hoan_hang DECIMAL(19,2) NULL,
    tien_hoan DECIMAL(19,2) NULL,
    ngay_hoan_tien DATETIME NULL,
    han_lay_hang DATETIME NULL,
    -- #190: tiền cọc bắt buộc của đơn COD vượt ngưỡng (8 triệu, cọc 20%) — NULL = không phải đơn cọc
    tien_coc DECIMAL(19,2) NULL,
    -- #196: đơn COD không cọc chưa trừ tồn kho (nhân viên xác nhận mới trừ); 0 = đã trừ
    chua_tru_kho BIT NOT NULL CONSTRAINT DF_hoa_don_chua_tru_kho DEFAULT 0,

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

    -- 5 = Đang hoàn hàng (giao thất bại, hàng đang về kho — UC-AD-96 / UC-AD-98), 6 = Đã hoàn hàng (đã nhận lại, cộng tồn),
    -- 7 = Chờ khách lấy (đơn mua tại quầy giao thất bại, hàng giữ ở cửa hàng — UC-AD-99)
    -- 8 = Đang xử lý (đóng gói, sau Đã xác nhận), 9 = Đã giao (giao xong, chờ Hoàn thành) — #188
    -- 10 = Thiếu hàng - chờ khách chọn, 11 = Đợi hàng về — #196
    CONSTRAINT CK_hoa_don_trang_thai
        CHECK (trang_thai IN (0,1,2,3,4,5,6,7,8,9,10,11))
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
    UC-AD-96: các lần giao hàng của đơn có giao (COD, trả trước, mua tại quầy cần ship).
    Mỗi lần shipper báo giao thất bại là một dòng THAT_BAI kèm lý do; giao lại thành công sau đó
    ghi một dòng THANH_CONG. Tối đa 3 lần giao; lần thất bại thứ 3 hoặc khách từ chối nhận thì
    đơn chuyển Đang hoàn hàng (hoa_don.trang_thai = 5).
*/
CREATE TABLE lan_giao_hang
(
    id_lan_giao_hang INT IDENTITY(1,1) NOT NULL,

    id_hoa_don INT NOT NULL,
    lan_thu INT NOT NULL,

    thoi_gian DATETIME NOT NULL DEFAULT GETDATE(),

    ket_qua VARCHAR(20) NOT NULL,
    ly_do VARCHAR(30) NULL,
    ghi_chu NVARCHAR(255) NULL,
    nguoi_ghi NVARCHAR(100) NULL,
    ngay_hen_giao_lai DATE NULL,
    -- UC-AD-97: khách tự cập nhật SĐT / địa chỉ / ngày hẹn sau lần thất bại này (tóm tắt cho nhân viên)
    khach_cap_nhat NVARCHAR(255) NULL,

    CONSTRAINT PK_lan_giao_hang
        PRIMARY KEY (id_lan_giao_hang),

    CONSTRAINT FK_lgh_hoa_don
        FOREIGN KEY (id_hoa_don)
        REFERENCES hoa_don(id_hoa_don),

    CONSTRAINT CK_lgh_ket_qua
        CHECK (ket_qua IN ('THAT_BAI', 'THANH_CONG')),

    CONSTRAINT CK_lgh_ly_do
        CHECK (ly_do IS NULL OR ly_do IN ('KHONG_LIEN_LAC_DUOC', 'KHONG_NGHE_MAY', 'HEN_NGAY_KHAC', 'SAI_DIA_CHI', 'TU_CHOI_NHAN', 'KHAC')),

    CONSTRAINT CK_lgh_lan_thu
        CHECK (lan_thu >= 1)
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
        0 = Trả hàng (chỉ còn loại này)
    */
    loai_phieu INT NOT NULL DEFAULT 0,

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
        5 = Khách đã hủy (#241: khách tự hủy khi còn Chờ kiểm tra / Chờ duyệt)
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
        CHECK (loai_phieu = 0),

    CONSTRAINT CK_pt_hinh_thuc
        CHECK
        (
            hinh_thuc_xu_ly IS NULL
            OR hinh_thuc_xu_ly IN (0,1,2)
        ),

    CONSTRAINT CK_pt_so_tien
        CHECK (so_tien_hoan >= 0),

    CONSTRAINT CK_pt_trang_thai
        CHECK (trang_thai IN (0,1,2,3,4,5))   -- #241: 5 = Khách đã hủy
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
    Bằng chứng khách gửi kèm yêu cầu trả hàng (UC-AD-52):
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
('MINT', N'Xanh ngọc'),
-- UC-AD-77: màu cho dữ liệu mẫu mở rộng
('YELLOW', N'Vàng'),
('PURPLE', N'Tím'),
('BROWN', N'Nâu');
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
('TH009', N'Babolat', N'Thương hiệu tennis, pickleball Pháp'),
-- UC-AD-77: thương hiệu trong nước (Biti''s, Kamito, Zocker) và ngoài nước
('TH010', N'Biti''s', N'Thương hiệu giày Việt Nam (TP.HCM), dòng Biti''s Hunter'),
('TH011', N'Kamito', N'Thương hiệu thể thao Việt Nam: bóng đá, pickleball, chạy bộ'),
('TH012', N'Zocker', N'Thương hiệu giày bóng đá Việt Nam'),
('TH013', N'Mizuno', N'Thương hiệu thể thao Nhật Bản'),
('TH014', N'Kelme', N'Thương hiệu bóng đá Tây Ban Nha'),
('TH015', N'Joma', N'Thương hiệu thể thao Tây Ban Nha, mạnh về futsal'),
('TH016', N'X Munich', N'Thương hiệu futsal Tây Ban Nha'),
('TH017', N'Anta', N'Thương hiệu thể thao Trung Quốc'),
('TH018', N'Li-Ning', N'Thương hiệu thể thao Trung Quốc, dòng bóng rổ Way of Wade'),
('TH019', N'Rigorer', N'Thương hiệu giày bóng rổ Trung Quốc'),
('TH020', N'361°', N'Thương hiệu thể thao Trung Quốc'),
('TH021', N'AND1', N'Thương hiệu bóng rổ đường phố Mỹ'),
('TH022', N'K-Swiss', N'Thương hiệu tennis / pickleball Mỹ'),
('TH023', N'Wilson', N'Thương hiệu tennis Mỹ'),
('TH024', N'Vans', N'Thương hiệu giày trượt ván, casual Mỹ');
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

/* UC-AD-84: tài khoản khách mặc định để chạy thử — đăng nhập "nhathuy" / "123456" (cũng được bằng SĐT / email). */
INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, gioi_tinh, so_dien_thoai, email, dia_chi, mat_khau, ten_dang_nhap)
VALUES ('KH011', N'Nhật Huy', N'Nam', '0911000011', 'nhathuy@gmail.com', N'Hà Nội',
        '$2a$12$mSSwUZHCW.V0Cc4z2XsfduV1elyN6giMW7RexUJi2W13ozwh4l3NO', 'nhathuy');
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
    mo_ta
)
VALUES
(
    1, 1, 1, 1, 1, 1, 2,
    'SP001',
    N'Nike Air Force 1 White',
    N'Giày Nike Air Force 1 màu trắng'
),
(
    1, 1, 5, 1, 1, 1, 2,
    'SP002',
    N'Nike Dunk Low Panda',
    N'Nike Dunk Low màu Panda'
),
(
    2, 3, 4, 1, 2, 1, 2,
    'SP003',
    N'Nike Air Zoom Pegasus',
    N'Giày chạy bộ Nike Pegasus'
),
(
    2, 5, 4, 1, 2, 2, 3,
    'SP004',
    N'Adidas Ultraboost',
    N'Giày chạy bộ Adidas Ultraboost'
),
(
    3, 1, 4, 1, 2, 1, 3,
    'SP005',
    N'Nike Mercurial',
    N'Giày bóng đá Nike Mercurial'
),
(
    4, 3, 2, 2, 1, 1, 2,
    'SP006',
    N'Nike Air Jordan 1',
    N'Giày bóng rổ Air Jordan 1'
),
(
    5, 4, 1, 1, 1, 4, 1,
    'SP007',
    N'Converse Chuck Taylor',
    N'Giày Converse Chuck Taylor Classic'
),
(
    2, 3, 4, 1, 2, 5, 5,
    'SP008',
    N'New Balance 530',
    N'New Balance 530 thời trang'
),
-- Hàng chỉ bán qua đặt trước, cọc 15% (UC-AD-31, UC-AD-34).
-- Tên đặt theo đúng mẫu trong ảnh public/images/shoes.
(
    2, 3, 4, 1, 1, 6, 1,
    'SP009',
    N'Hoka Clifton 9',
    N'Giày chạy bộ đệm dày, êm cho chạy dài — sắp về, nhận đặt trước'
),
(
    2, 3, 4, 1, 1, 1, 1,
    'SP010',
    N'Nike Pegasus 41',
    N'Giày chạy hằng ngày đệm ReactX — sắp về, nhận đặt trước'
),
(
    2, 3, 4, 1, 1, 7, 1,
    'SP011',
    N'On Cloudsurfer',
    N'Đế CloudTec Phase êm, nhẹ — sắp về, nhận đặt trước'
),
(
    6, 3, 4, 1, 1, 8, 1,
    'SP012',
    N'Asics Gel-Game FF',
    N'Giày tennis / pickleball bám sân, đệm GEL — sắp về, nhận đặt trước'
),
(
    6, 3, 4, 1, 1, 9, 3,
    'SP013',
    N'Babolat Jet Mach 3',
    N'Giày tennis nhẹ, chuyển hướng nhanh — sắp về, nhận đặt trước'
),
(
    2, 3, 4, 1, 1, 3, 1,
    'SP014',
    N'Puma Deviate Nitro 3',
    N'Giày chạy đệm Nitro, tấm carbon — sắp về, nhận đặt trước'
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
 '/images/shoes/m/nike-air-force-1-white.webp', N'NV001'),

(1, 6, 2, 'AF1-WHT-41', 25, 2890000,
 '2026-01-01', NULL,
 '/images/shoes/m/nike-air-force-1-white.webp', N'NV001'),

(1, 7, 2, 'AF1-WHT-42', 18, 2890000,
 '2026-01-01', NULL,
 '/images/shoes/m/nike-air-force-1-white.webp', N'NV001'),

(1, 8, 2, 'AF1-WHT-43', 12, 2890000,
 '2026-01-01', NULL,
 '/images/shoes/m/nike-air-force-1-white.webp', N'NV001'),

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
 '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-do.webp', N'NV001'),

(5, 8, 3, 'MER-RED-43', 10, 2490000,
 '2026-02-15', NULL,
 '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-do.webp', N'NV001'),

-- Jordan
(6, 6, 1, 'AJ1-BLK-41', 8, 4290000,
 '2026-04-01', NULL,
 '/images/shoes/m/nike-air-jordan-1-bred.webp', N'NV001'),

(6, 7, 1, 'AJ1-BLK-42', 10, 4290000,
 '2026-04-01', NULL,
 '/images/shoes/m/nike-air-jordan-1-bred.webp', N'NV001'),

-- Converse
(7, 5, 2, 'CON-WHT-40', 20, 1590000,
 '2026-01-01', NULL,
 '/images/shoes/m/converse-chuck-taylor-all-star-classic-trang.webp', N'NV001'),

(7, 6, 2, 'CON-WHT-41', 22, 1590000,
 '2026-01-01', NULL,
 '/images/shoes/m/converse-chuck-taylor-all-star-classic-trang.webp', N'NV001'),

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
/* #274: ngày dự kiến ra mắt / có hàng tính theo NGÀY CHẠY SCRIPT (ngày cứng bên trên sẽ cũ dần) để khối
   "Đặt trước – sắp ra mắt" luôn có hàng demo; giữ thứ tự ra mắt cũ: SP10 → SP12 → SP9 → SP13 → SP11 → SP14. */
UPDATE v SET ngay_du_kien_ra_mat = DATEADD(DAY, x.ngay, CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE)),
             ngay_du_kien_co_hang = DATEADD(DAY, x.ngay, CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE))
FROM san_pham_chi_tiet v
JOIN (VALUES (10, 10), (12, 15), (9, 20), (13, 25), (11, 30), (14, 35)) x(id_san_pham, ngay) ON x.id_san_pham = v.id_san_pham
WHERE v.trang_thai = 3;
GO


/* ============================================================
   14b. ẢNH SẢN PHẨM (UC-AD-47) — ảnh theo màu, thứ tự hiển thị
   ============================================================ */

INSERT INTO san_pham_anh (id_san_pham, id_mau_sac, duong_dan, thu_tu)
VALUES
(1, 2, '/images/shoes/m/nike-air-force-1-white.webp', 0),
(2, 1, '/images/shoes/img_shoe_10101.png', 0),
(2, 1, '/images/shoes/img_shoe_10103.png', 1),
(2, 1, '/images/shoes/img_shoe_10107.png', 2),
(3, 4, '/images/shoes/img_shoe_10067.png', 0),
(3, 4, '/images/shoes/img_shoe_10084.png', 1),
(3, 4, '/images/shoes/img_shoe_10079.png', 2),
(4, 1, '/images/shoes/img_shoe_10045.png', 0),
(4, 1, '/images/shoes/img_shoe_10020.png', 1),
(4, 1, '/images/shoes/img_shoe_10034.png', 2),
(5, 3, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-do.webp', 0),
(6, 1, '/images/shoes/m/nike-air-jordan-1-bred.webp', 0),
(7, 2, '/images/shoes/m/converse-chuck-taylor-all-star-classic-trang.webp', 0),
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


/* ===== UC-AD-77: DỮ LIỆU MẪU MỞ RỘNG — BẮT ĐẦU ===== */
/* ============================================================
   14c. DỮ LIỆU MẪU MỞ RỘNG (UC-AD-77)
   Mỗi loại giày > 20 mẫu đang bán, hãng trong nước (Biti's, Kamito, Zocker) và ngoài nước.
   Ảnh thật của từng mẫu theo đúng màu (public/images/shoes/m — nguồn ghi ở NGUON_ANH.md).
   Khóa ngoại tra theo mã nên không phụ thuộc thứ tự id.
   ============================================================ */

INSERT INTO san_pham
(
    id_loai_san_pham, id_chat_lieu, id_kieu_dang, id_kieu_co_giay, id_kieu_day_giay, id_thuong_hieu, id_xuat_su,
    ma_san_pham, ten_san_pham, mo_ta
)
SELECT l.id_loai_san_pham, cl.id_chat_lieu, kd.id_kieu_dang, cg.id_kieu_co_giay, dg.id_kieu_day_giay, th.id_thuong_hieu, xs.id_xuat_su,
       v.ma, v.ten, v.mo_ta
FROM (VALUES
('SP015', N'Biti''s Hunter', N'Giày sneaker Biti''s Hunter — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH010', 'XS001'),
('SP016', N'Vans Old Skool', N'Giày sneaker Vans Old Skool — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH024', 'XS004'),
('SP017', N'Converse Chuck 70 At-Cx', N'Giày sneaker Converse Chuck 70 At-Cx — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH004', 'XS004'),
('SP018', N'Anta Basic', N'Giày sneaker Anta Basic — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH017', 'XS003'),
('SP019', N'Li-Ning Sportlife Platform Unisex', N'Giày thời trang unisex Li-Ning dòng Sportlife (mã AGCW377) — đế cao tôn dáng, đế giữa siêu nhẹ, viền cao su bám tốt', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP020', N'K-Swiss Mellow', N'Giày sneaker K-Swiss Mellow — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP021', N'Biti''s Hunter Neo', N'Giày sneaker Biti''s Hunter Neo — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH010', 'XS001'),
('SP022', N'Vans Range Brz Mesh', N'Giày sneaker Vans Range Brz Mesh — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH024', 'XS004'),
('SP023', N'Converse Run Star Motion Canvas Platform Foundational', N'Giày sneaker Converse Run Star Motion Canvas Platform Foundational — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH004', 'XS004'),
('SP024', N'Anta Sunny Wind V2', N'Giày sneaker Anta Sunny Wind V2 — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH017', 'XS003'),
('SP025', N'Li-Ning Soft Go 3 V3', N'Giày sneaker Li-Ning Soft Go 3 V3 — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP026', N'K-Swiss Court Tiebreak II', N'Giày sneaker K-Swiss Court Tiebreak II — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP027', N'Biti''s Hunter Nova', N'Giày sneaker Biti''s Hunter Nova — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH010', 'XS001'),
('SP028', N'Vans Rowley Classic', N'Giày sneaker Vans Rowley Classic — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH024', 'XS004'),
('SP029', N'Converse Run Star Motion Canvas Platform Seasonal Color', N'Giày sneaker Converse Run Star Motion Canvas Platform Seasonal Color — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH004', 'XS004'),
('SP030', N'Anta Light Breeze', N'Giày sneaker Anta Light Breeze — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH017', 'XS003'),
('SP031', N'Li-Ning Sportlife Platform Nam', N'Giày thời trang nam Li-Ning dòng Sportlife (mã AGCW037) — đế cao tôn dáng, đế giữa siêu nhẹ, dây dẹt ít tuột', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP032', N'K-Swiss Court Palisades', N'Giày sneaker K-Swiss Court Palisades — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP033', N'Biti''s Hunter Street', N'Giày sneaker Biti''s Hunter Street — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH010', 'XS001'),
('SP034', N'Vans Old Skool 2-Tone', N'Giày sneaker Vans Old Skool 2-Tone — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH024', 'XS004'),
('SP035', N'Converse Run Star Hike Twisted Classic Foundational Canvas', N'Giày sneaker Converse Run Star Hike Twisted Classic Foundational Canvas — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH004', 'XS004'),
('SP036', N'Anta Vitality', N'Giày sneaker Anta Vitality — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH017', 'XS003'),
('SP037', N'Li-Ning Common 80S', N'Giày sneaker Li-Ning Common 80S — phong cách đường phố, êm chân cả ngày', 'LSP001', 'CL001', 'KD001', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP038', N'Kamito Flyrun', N'Giày chạy bộ Kamito Flyrun — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH011', 'XS001'),
('SP039', N'Anta Cloud Journey', N'Giày chạy bộ Anta Cloud Journey — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP040', N'Li-Ning Super Light 23', N'Giày chạy bộ Li-Ning Super Light 23 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP041', N'Kamito Magic Run', N'Giày chạy bộ Kamito Magic Run — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH011', 'XS001'),
('SP042', N'Anta PG7 Travel V2', N'Giày chạy bộ Anta PG7 Travel V2 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP043', N'Li-Ning Infinity 6', N'Giày chạy bộ Li-Ning Infinity 6 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP044', N'Kamito TM Legend', N'Giày chạy bộ Kamito TM Legend — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH011', 'XS001'),
('SP045', N'Anta PG7 Journey', N'Giày chạy bộ Anta PG7 Journey — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP046', N'Li-Ning Chaoying', N'Giày chạy bộ Li-Ning Chaoying — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP047', N'Anta PG7 Travel', N'Giày chạy bộ Anta PG7 Travel — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP048', N'Li-Ning Feidian 6 Challenger', N'Giày chạy bộ Li-Ning Feidian 6 Challenger — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP049', N'Anta City Commuting', N'Giày chạy bộ Anta City Commuting — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP050', N'Li-Ning Chaoying Pro', N'Giày chạy bộ Li-Ning Chaoying Pro — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP051', N'Anta C202 7', N'Giày chạy bộ Anta C202 7 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP052', N'Li-Ning Chitu 9 Pro', N'Giày chạy bộ Li-Ning Chitu 9 Pro — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP053', N'Anta PG7 Travel 3', N'Giày chạy bộ Anta PG7 Travel 3 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP054', N'Li-Ning Infinity 5', N'Giày chạy bộ Li-Ning Infinity 5 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP055', N'Anta PG7 Journey 3', N'Giày chạy bộ Anta PG7 Journey 3 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP056', N'Li-Ning Jinghong Comfy', N'Giày chạy bộ Li-Ning Jinghong Comfy — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP057', N'Anta Zone 2 90', N'Giày chạy bộ Anta Zone 2 90 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP058', N'Li-Ning Chitu 9', N'Giày chạy bộ Li-Ning Chitu 9 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP059', N'Anta Light Cloud', N'Giày chạy bộ Anta Light Cloud — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH017', 'XS003'),
('SP060', N'Li-Ning Feidian 5', N'Giày chạy bộ Li-Ning Feidian 5 — đệm êm, nhẹ, thoáng khí cho chạy hằng ngày', 'LSP002', 'CL003', 'KD004', 'CG001', 'DG002', 'TH018', 'XS003'),
('SP061', N'Kamito Artista KL TF', N'Giày bóng đá Kamito Artista KL TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP062', N'Zocker Inspire Pro Gen 2', N'Giày bóng đá Zocker Inspire Pro Gen 2 — đế bám sân, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH012', 'XS001'),
('SP063', N'Nike Tiempo Maestro Academy MG', N'Giày bóng đá Nike Tiempo Maestro Academy MG — đế MG đa mặt sân, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH001', 'XS004'),
('SP064', N'adidas F50 Hyperfast Elite FG', N'Giày bóng đá adidas F50 Hyperfast Elite FG — đế FG cho sân cỏ tự nhiên, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH002', 'XS004'),
('SP065', N'Puma Ultra Ultimate Cage TT', N'Giày bóng đá Puma Ultra Ultimate Cage TT — đế TT cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH003', 'XS004'),
('SP066', N'Mizuno Morelia Neo V Pro TF', N'Giày bóng đá Mizuno Morelia Neo V Pro TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH013', 'XS005'),
('SP067', N'Kelme V-MACH 3.0.4 TF', N'Giày bóng đá Kelme V-MACH 3.0.4 TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH014', 'XS003'),
('SP068', N'Joma Top Flex 2602 IN', N'Giày bóng đá Joma Top Flex 2602 IN — đế IN cho sân futsal trong nhà, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH015', 'XS003'),
('SP069', N'Asics DS Light Club TF', N'Giày bóng đá Asics DS Light Club TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH008', 'XS002'),
('SP070', N'X Munich Prisma 25 Verde', N'Giày bóng đá X Munich Prisma 25 Verde — đế bám sân, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH016', 'XS003'),
('SP071', N'Kamito Artista Pro TF', N'Giày bóng đá Kamito Artista Pro TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP072', N'Zocker Winner Energy Gen II', N'Giày bóng đá Zocker Winner Energy Gen II — đế bám sân, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH012', 'XS001'),
('SP073', N'Nike Mercurial Superfly 11 Academy TF', N'Giày bóng đá Nike Mercurial Superfly 11 Academy TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH001', 'XS004'),
('SP074', N'adidas F50 Hyperfast League TF', N'Giày bóng đá adidas F50 Hyperfast League TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH002', 'XS004'),
('SP075', N'Puma Ultra Match TT', N'Giày bóng đá Puma Ultra Match TT — đế TT cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH003', 'XS004'),
('SP076', N'Mizuno Morelia Sala Beta Japan TF', N'Giày bóng đá Mizuno Morelia Sala Beta Japan TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH013', 'XS005'),
('SP077', N'Kelme Flash 6.0.4 TF', N'Giày bóng đá Kelme Flash 6.0.4 TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH014', 'XS003'),
('SP078', N'Joma Top Flex Rebound IN 2632', N'Giày bóng đá Joma Top Flex Rebound IN 2632 — đế IN cho sân futsal trong nhà, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH015', 'XS003'),
('SP079', N'Asics Calcetto WD 9 IC', N'Giày bóng đá Asics Calcetto WD 9 IC — đế IC cho sân futsal trong nhà, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH008', 'XS002'),
('SP080', N'X Munich Prisma 23 Amarillo', N'Giày bóng đá X Munich Prisma 23 Amarillo — đế bám sân, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH016', 'XS003'),
('SP081', N'Kamito Artista 2 KL TF Classic', N'Giày bóng đá Kamito Artista 2 KL TF Classic — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP082', N'Zocker Winner Energy', N'Giày bóng đá Zocker Winner Energy — đế bám sân, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH012', 'XS001'),
('SP083', N'Nike Mercurial Vapor 17 Pro TF', N'Giày bóng đá Nike Mercurial Vapor 17 Pro TF — đế TF cho sân cỏ nhân tạo, ôm chân, kiểm soát bóng tốt', 'LSP003', 'CL001', 'KD004', 'CG001', 'DG001', 'TH001', 'XS004'),
('SP084', N'Anta KT BM', N'Giày bóng rổ Anta KT BM — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH017', 'XS003'),
('SP085', N'Li-Ning BADFIVE 5', N'Giày bóng rổ Li-Ning BADFIVE 5 (mã ABFV025) — cổ giữa nhẹ, nảy tốt với đệm Light Foam Plus, hợp sân ngoài trời', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH018', 'XS003'),
('SP086', N'361° Zen VIII', N'Giày bóng rổ 361° Zen VIII — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH020', 'XS003'),
('SP087', N'Rigorer Rebound 1', N'Giày bóng rổ Rigorer Rebound 1 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH019', 'XS003'),
('SP088', N'AND1 Attack 4.0 Racer SE', N'Giày bóng rổ AND1 Attack 4.0 Racer SE — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH021', 'XS003'),
('SP089', N'Anta Shock Wave 8', N'Giày bóng rổ Anta Shock Wave 8 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH017', 'XS003'),
('SP090', N'Li-Ning Way of Wade 11', N'Giày bóng rổ Li-Ning Way of Wade 11 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH018', 'XS003'),
('SP091', N'361° Joker 2', N'Giày bóng rổ 361° Joker 2 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH020', 'XS003'),
('SP092', N'Rigorer BP1', N'Giày bóng rổ Rigorer BP1 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH019', 'XS003'),
('SP093', N'AND1 Mad Game Pro', N'Giày bóng rổ AND1 Mad Game Pro — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH021', 'XS003'),
('SP094', N'Anta Light Cavalry 10', N'Giày bóng rổ Anta Light Cavalry 10 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH017', 'XS003'),
('SP095', N'Li-Ning Wade 808 6 Ultra', N'Giày bóng rổ Li-Ning Wade 808 6 Ultra — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH018', 'XS003'),
('SP096', N'361° AG 6', N'Giày bóng rổ 361° AG 6 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH020', 'XS003'),
('SP097', N'Rigorer AR Battle 2', N'Giày bóng rổ Rigorer AR Battle 2 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH019', 'XS003'),
('SP098', N'AND1 Attack 4.0', N'Giày bóng rổ AND1 Attack 4.0 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH021', 'XS003'),
('SP099', N'Anta Shock Wave 7.0 Pro', N'Giày bóng rổ Anta Shock Wave 7.0 Pro — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH017', 'XS003'),
('SP100', N'Li-Ning Wade 808 6 Ultra Fear', N'Giày bóng rổ Li-Ning Wade 808 6 Ultra Fear — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH018', 'XS003'),
('SP101', N'361° Nikola Jokic Joker 1', N'Giày bóng rổ 361° Nikola Jokic Joker 1 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH020', 'XS003'),
('SP102', N'Rigorer AR1', N'Giày bóng rổ Rigorer AR1 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH019', 'XS003'),
('SP103', N'AND1 Tai Chi', N'Giày bóng rổ AND1 Tai Chi — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH021', 'XS003'),
('SP104', N'Anta Kai 2 Team', N'Giày bóng rổ Anta Kai 2 Team — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH017', 'XS003'),
('SP105', N'Li-Ning Wade Shadow 7 Mismatch', N'Giày bóng rổ Li-Ning Wade Shadow 7 Mismatch — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH018', 'XS003'),
('SP106', N'361° Shuffle 2', N'Giày bóng rổ 361° Shuffle 2 — đệm dày, cổ ôm, bám sân khi đổi hướng', 'LSP004', 'CL003', 'KD004', 'CG003', 'DG001', 'TH020', 'XS003'),
('SP107', N'Biti''s Eros', N'Giày Biti''s Eros — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH010', 'XS001'),
('SP108', N'Kamito Novastep', N'Giày Kamito Novastep — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP109', N'Converse Chuck Taylor All Star Classic Low Top', N'Giày Converse Chuck Taylor All Star Classic Low Top — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD001', 'CG001', 'DG001', 'TH004', 'XS004'),
('SP110', N'Vans Authentic', N'Giày Vans Authentic — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD001', 'CG001', 'DG001', 'TH024', 'XS004'),
('SP111', N'K-Swiss Classic Pro', N'Giày K-Swiss Classic Pro — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP112', N'Biti''s Crewmate', N'Giày Biti''s Crewmate — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH010', 'XS001'),
('SP113', N'Kamito LS01 Lifestyle', N'Giày life style Kamito LS01 — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP114', N'Converse Chuck Taylor All Star', N'Giày Converse Chuck Taylor All Star — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD001', 'CG001', 'DG001', 'TH004', 'XS004'),
('SP115', N'Vans Slip On', N'Giày Vans Slip On — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD003', 'CG001', 'DG004', 'TH024', 'XS004'),
('SP116', N'K-Swiss Classic VN', N'Giày K-Swiss Classic VN — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP117', N'Biti''s Soulmate', N'Giày Biti''s Soulmate — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH010', 'XS001'),
('SP118', N'Kamito LS03 Lifestyle', N'Giày thể thao life style Kamito LS03 — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP119', N'Converse Chuck Taylor All Star Move', N'Giày Converse Chuck Taylor All Star Move — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD001', 'CG001', 'DG001', 'TH004', 'XS004'),
('SP120', N'Vans Authentic 44 DX Anaheim Factory', N'Giày Vans Authentic 44 DX Anaheim Factory — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD001', 'CG001', 'DG001', 'TH024', 'XS004'),
('SP121', N'K-Swiss Ksrc Classic 66 NXT', N'Giày K-Swiss Ksrc Classic 66 NXT — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP122', N'Biti''s Êmbrace', N'Giày Biti''s Êmbrace — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH010', 'XS001'),
('SP123', N'Kamito LS04 Lifestyle', N'Giày life style Kamito LS04 — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP124', N'Converse Chuck Taylor All Star 1970s Hi Top', N'Giày Converse Chuck Taylor All Star 1970s Hi Top — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD002', 'CG002', 'DG001', 'TH004', 'XS004'),
('SP125', N'Vans Classic Slip-On', N'Giày Vans Classic Slip-On — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD003', 'CG001', 'DG004', 'TH024', 'XS004'),
('SP126', N'K-Swiss Classic VN VLC', N'Giày K-Swiss Classic VN VLC — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP127', N'Converse Chuck Taylor All Star 1970s Low Top', N'Giày Converse Chuck Taylor All Star 1970s Low Top — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD001', 'CG001', 'DG001', 'TH004', 'XS004'),
('SP128', N'Vans Lx Classic Slip-On 98', N'Giày Vans Lx Classic Slip-On 98 — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL004', 'KD003', 'CG001', 'DG004', 'TH024', 'XS004'),
('SP129', N'K-Swiss Lozan Klub SDE', N'Giày K-Swiss Lozan Klub SDE — đi hằng ngày, nhẹ, dễ phối đồ', 'LSP005', 'CL001', 'KD001', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP130', N'Kamito Alpha', N'Giày pickleball Kamito Alpha — đế bám sân, chống lật cổ chân', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP131', N'K-Swiss Hypercourt Express 2', N'Giày tennis / pickleball K-Swiss Hypercourt Express 2 — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP132', N'Wilson Intrigue Pro', N'Giày tennis / pickleball Wilson Intrigue Pro — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH023', 'XS003'),
('SP133', N'Li-Ning Secure Pro', N'Giày tennis / pickleball Li-Ning Secure Pro — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP134', N'Kamito Baseline', N'Giày pickleball Kamito Baseline — đế bám sân, chống lật cổ chân', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP135', N'K-Swiss Speedex', N'Giày tennis / pickleball K-Swiss Speedex — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP136', N'Wilson Intrigue Tour', N'Giày tennis / pickleball Wilson Intrigue Tour — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH023', 'XS003'),
('SP137', N'Li-Ning Sortie Pro', N'Giày tennis / pickleball Li-Ning Sortie Pro — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP138', N'Kamito Ace', N'Giày pickleball Kamito Ace — đế bám sân, chống lật cổ chân', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP139', N'K-Swiss Ultrashot 4', N'Giày tennis / pickleball K-Swiss Ultrashot 4 — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP140', N'Wilson Rush Pro 5', N'Giày tennis / pickleball Wilson Rush Pro 5 — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH023', 'XS003'),
('SP141', N'Li-Ning Sortie SE', N'Giày tennis / pickleball Li-Ning Sortie SE — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP142', N'Kamito Voltage Pro', N'Giày pickleball Kamito Voltage Pro — đế bám sân, chống lật cổ chân', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP143', N'K-Swiss Ultrashot Light 2', N'Giày tennis / pickleball K-Swiss Ultrashot Light 2 — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP144', N'Wilson Rush Tour 5', N'Giày tennis / pickleball Wilson Rush Tour 5 — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH023', 'XS003'),
('SP145', N'Li-Ning Hard King', N'Giày tennis / pickleball Li-Ning Hard King — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP146', N'Kamito All Court V2', N'Giày pickleball Kamito All Court V2 — đế bám sân, chống lật cổ chân', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP147', N'K-Swiss Ultracourt Club', N'Giày tennis / pickleball K-Swiss Ultracourt Club — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP148', N'Wilson Rush Lite 5', N'Giày tennis / pickleball Wilson Rush Lite 5 — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH023', 'XS003'),
('SP149', N'Li-Ning Secure Pro 2026', N'Giày tennis / pickleball Li-Ning Secure Pro bản 2026 (mã ATAV003) — êm nhẹ, nảy tốt, mũi chống va chạm, đế bền cho sân cứng', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH018', 'XS003'),
('SP150', N'Kamito Brillant V2', N'Giày pickleball Kamito Brillant V2 — đế bám sân, chống lật cổ chân', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH011', 'XS001'),
('SP151', N'K-Swiss Ultrashot Light', N'Giày tennis / pickleball K-Swiss Ultrashot Light — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH022', 'XS003'),
('SP152', N'Wilson Courtglide', N'Giày tennis / pickleball Wilson Courtglide — đế bền cho sân cứng, chuyển hướng nhanh', 'LSP006', 'CL003', 'KD004', 'CG001', 'DG001', 'TH023', 'XS003')
) AS v(ma, ten, mo_ta, loai, cl, kd, cg, dg, th, xs)
JOIN loai_san_pham l ON l.ma_loai_san_pham = v.loai
JOIN chat_lieu cl ON cl.ma_chat_lieu = v.cl
JOIN kieu_dang kd ON kd.ma_kieu_dang = v.kd
JOIN kieu_co_giay cg ON cg.ma_co_giay = v.cg
JOIN kieu_day_giay dg ON dg.ma_day_giay = v.dg
JOIN thuong_hieu th ON th.ma_thuong_hieu = v.th
JOIN xuat_su xs ON xs.ma_xuat_su = v.xs
ORDER BY v.ma;
GO

INSERT INTO san_pham_chi_tiet
(
    id_san_pham, id_kich_co, id_mau_sac, sku, so_luong_ton, don_gia, gia_nhap, ngay_du_kien_ra_mat, image_url, nguoi_tao
)
SELECT sp.id_san_pham, kc.id_kich_co, ms.id_mau_sac, v.sku, v.ton, v.gia, v.gia_nhap, '2026-03-01', v.anh, N'NV001'
FROM (VALUES
('SP015', 'SIZE38', 'GRAY', 'SP015-GRA-38', 25, 1020000, 630000, '/images/shoes/m/biti-s-hunter-1.webp'),
('SP015', 'SIZE39', 'GRAY', 'SP015-GRA-39', 15, 1020000, 630000, '/images/shoes/m/biti-s-hunter-1.webp'),
('SP015', 'SIZE40', 'GRAY', 'SP015-GRA-40', 32, 1020000, 630000, '/images/shoes/m/biti-s-hunter-1.webp'),
('SP015', 'SIZE41', 'GRAY', 'SP015-GRA-41', 34, 1020000, 630000, '/images/shoes/m/biti-s-hunter-1.webp'),
('SP015', 'SIZE38', 'BLACK', 'SP015-BLA-38', 33, 1020000, 630000, '/images/shoes/m/biti-s-hunter-2.webp'),
('SP015', 'SIZE39', 'BLACK', 'SP015-BLA-39', 31, 1020000, 630000, '/images/shoes/m/biti-s-hunter-2.webp'),
('SP015', 'SIZE40', 'BLACK', 'SP015-BLA-40', 16, 1020000, 630000, '/images/shoes/m/biti-s-hunter-2.webp'),
('SP015', 'SIZE41', 'BLACK', 'SP015-BLA-41', 26, 1020000, 630000, '/images/shoes/m/biti-s-hunter-2.webp'),
('SP016', 'SIZE38', 'PINK', 'SP016-PIN-38', 20, 1560000, 970000, '/images/shoes/m/vans-old-skool-1.webp'),
('SP016', 'SIZE39', 'PINK', 'SP016-PIN-39', 22, 1560000, 970000, '/images/shoes/m/vans-old-skool-1.webp'),
('SP016', 'SIZE40', 'PINK', 'SP016-PIN-40', 21, 1560000, 970000, '/images/shoes/m/vans-old-skool-1.webp'),
('SP016', 'SIZE41', 'PINK', 'SP016-PIN-41', 27, 1560000, 970000, '/images/shoes/m/vans-old-skool-1.webp'),
('SP016', 'SIZE38', 'BLACK', 'SP016-BLA-38', 26, 1560000, 970000, '/images/shoes/m/vans-old-skool-2.webp'),
('SP016', 'SIZE39', 'BLACK', 'SP016-BLA-39', 12, 1560000, 970000, '/images/shoes/m/vans-old-skool-2.webp'),
('SP016', 'SIZE40', 'BLACK', 'SP016-BLA-40', 19, 1560000, 970000, '/images/shoes/m/vans-old-skool-2.webp'),
('SP016', 'SIZE41', 'BLACK', 'SP016-BLA-41', 9, 1560000, 970000, '/images/shoes/m/vans-old-skool-2.webp'),
('SP017', 'SIZE38', 'WHITE', 'SP017-WHI-38', 31, 1500000, 930000, '/images/shoes/m/converse-chuck-70-at-cx-1.webp'),
('SP017', 'SIZE39', 'WHITE', 'SP017-WHI-39', 13, 1500000, 930000, '/images/shoes/m/converse-chuck-70-at-cx-1.webp'),
('SP017', 'SIZE40', 'WHITE', 'SP017-WHI-40', 30, 1500000, 930000, '/images/shoes/m/converse-chuck-70-at-cx-1.webp'),
('SP017', 'SIZE41', 'WHITE', 'SP017-WHI-41', 8, 1500000, 930000, '/images/shoes/m/converse-chuck-70-at-cx-1.webp'),
('SP018', 'SIZE38', 'WHITE', 'SP018-WHI-38', 31, 700000, 430000, '/images/shoes/m/anta-basic-1.webp'),
('SP018', 'SIZE39', 'WHITE', 'SP018-WHI-39', 17, 700000, 430000, '/images/shoes/m/anta-basic-1.webp'),
('SP018', 'SIZE40', 'WHITE', 'SP018-WHI-40', 18, 700000, 430000, '/images/shoes/m/anta-basic-1.webp'),
('SP018', 'SIZE41', 'WHITE', 'SP018-WHI-41', 12, 700000, 430000, '/images/shoes/m/anta-basic-1.webp'),
('SP018', 'SIZE38', 'BLACK', 'SP018-BLA-38', 24, 700000, 430000, '/images/shoes/m/anta-basic-2.webp'),
('SP018', 'SIZE39', 'BLACK', 'SP018-BLA-39', 10, 700000, 430000, '/images/shoes/m/anta-basic-2.webp'),
('SP018', 'SIZE40', 'BLACK', 'SP018-BLA-40', 13, 700000, 430000, '/images/shoes/m/anta-basic-2.webp'),
('SP018', 'SIZE41', 'BLACK', 'SP018-BLA-41', 19, 700000, 430000, '/images/shoes/m/anta-basic-2.webp'),
('SP019', 'SIZE38', 'BEIGE', 'SP019-BEI-38', 20, 1950000, 1210000, '/images/shoes/m/li-ning-agcw377-1.webp'),
('SP019', 'SIZE39', 'BEIGE', 'SP019-BEI-39', 18, 1950000, 1210000, '/images/shoes/m/li-ning-agcw377-1.webp'),
('SP019', 'SIZE40', 'BEIGE', 'SP019-BEI-40', 33, 1950000, 1210000, '/images/shoes/m/li-ning-agcw377-1.webp'),
('SP019', 'SIZE41', 'BEIGE', 'SP019-BEI-41', 35, 1950000, 1210000, '/images/shoes/m/li-ning-agcw377-1.webp'),
('SP019', 'SIZE38', 'WHITE', 'SP019-WHI-38', 29, 1950000, 1210000, '/images/shoes/m/li-ning-agcw377-3.webp'),
('SP019', 'SIZE39', 'WHITE', 'SP019-WHI-39', 23, 1950000, 1210000, '/images/shoes/m/li-ning-agcw377-3.webp'),
('SP019', 'SIZE40', 'WHITE', 'SP019-WHI-40', 12, 1950000, 1210000, '/images/shoes/m/li-ning-agcw377-3.webp'),
('SP019', 'SIZE41', 'WHITE', 'SP019-WHI-41', 18, 1950000, 1210000, '/images/shoes/m/li-ning-agcw377-3.webp'),
('SP020', 'SIZE38', 'BLACK', 'SP020-BLA-38', 28, 1220000, 760000, '/images/shoes/m/k-swiss-mellow-1.webp'),
('SP020', 'SIZE39', 'BLACK', 'SP020-BLA-39', 34, 1220000, 760000, '/images/shoes/m/k-swiss-mellow-1.webp'),
('SP020', 'SIZE40', 'BLACK', 'SP020-BLA-40', 9, 1220000, 760000, '/images/shoes/m/k-swiss-mellow-1.webp'),
('SP020', 'SIZE41', 'BLACK', 'SP020-BLA-41', 11, 1220000, 760000, '/images/shoes/m/k-swiss-mellow-1.webp'),
('SP020', 'SIZE38', 'GREEN', 'SP020-GRE-38', 15, 1220000, 760000, '/images/shoes/m/k-swiss-mellow-2.webp'),
('SP020', 'SIZE39', 'GREEN', 'SP020-GRE-39', 21, 1220000, 760000, '/images/shoes/m/k-swiss-mellow-2.webp'),
('SP020', 'SIZE40', 'GREEN', 'SP020-GRE-40', 26, 1220000, 760000, '/images/shoes/m/k-swiss-mellow-2.webp'),
('SP020', 'SIZE41', 'GREEN', 'SP020-GRE-41', 28, 1220000, 760000, '/images/shoes/m/k-swiss-mellow-2.webp'),
('SP021', 'SIZE38', 'GREEN', 'SP021-GRE-38', 13, 850000, 530000, '/images/shoes/m/biti-s-hunter-neo-1.webp'),
('SP021', 'SIZE39', 'GREEN', 'SP021-GRE-39', 35, 850000, 530000, '/images/shoes/m/biti-s-hunter-neo-1.webp'),
('SP021', 'SIZE40', 'GREEN', 'SP021-GRE-40', 20, 850000, 530000, '/images/shoes/m/biti-s-hunter-neo-1.webp'),
('SP021', 'SIZE41', 'GREEN', 'SP021-GRE-41', 26, 850000, 530000, '/images/shoes/m/biti-s-hunter-neo-1.webp'),
('SP021', 'SIZE38', 'BROWN', 'SP021-BRO-38', 30, 850000, 530000, '/images/shoes/m/biti-s-hunter-neo-2.webp'),
('SP021', 'SIZE39', 'BROWN', 'SP021-BRO-39', 20, 850000, 530000, '/images/shoes/m/biti-s-hunter-neo-2.webp'),
('SP021', 'SIZE40', 'BROWN', 'SP021-BRO-40', 31, 850000, 530000, '/images/shoes/m/biti-s-hunter-neo-2.webp'),
('SP021', 'SIZE41', 'BROWN', 'SP021-BRO-41', 29, 850000, 530000, '/images/shoes/m/biti-s-hunter-neo-2.webp'),
('SP022', 'SIZE38', 'WHITE', 'SP022-WHI-38', 18, 2070000, 1280000, '/images/shoes/m/vans-range-brz-mesh-1.webp'),
('SP022', 'SIZE39', 'WHITE', 'SP022-WHI-39', 28, 2070000, 1280000, '/images/shoes/m/vans-range-brz-mesh-1.webp'),
('SP022', 'SIZE40', 'WHITE', 'SP022-WHI-40', 19, 2070000, 1280000, '/images/shoes/m/vans-range-brz-mesh-1.webp'),
('SP022', 'SIZE41', 'WHITE', 'SP022-WHI-41', 21, 2070000, 1280000, '/images/shoes/m/vans-range-brz-mesh-1.webp'),
('SP022', 'SIZE38', 'BLACK', 'SP022-BLA-38', 9, 2070000, 1280000, '/images/shoes/m/vans-range-brz-mesh-2.webp'),
('SP022', 'SIZE39', 'BLACK', 'SP022-BLA-39', 35, 2070000, 1280000, '/images/shoes/m/vans-range-brz-mesh-2.webp'),
('SP022', 'SIZE40', 'BLACK', 'SP022-BLA-40', 12, 2070000, 1280000, '/images/shoes/m/vans-range-brz-mesh-2.webp'),
('SP022', 'SIZE41', 'BLACK', 'SP022-BLA-41', 18, 2070000, 1280000, '/images/shoes/m/vans-range-brz-mesh-2.webp'),
('SP023', 'SIZE38', 'WHITE', 'SP023-WHI-38', 28, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-1.webp'),
('SP023', 'SIZE39', 'WHITE', 'SP023-WHI-39', 30, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-1.webp'),
('SP023', 'SIZE40', 'WHITE', 'SP023-WHI-40', 29, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-1.webp'),
('SP023', 'SIZE41', 'WHITE', 'SP023-WHI-41', 31, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-1.webp'),
('SP023', 'SIZE38', 'BLACK', 'SP023-BLA-38', 27, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-2.webp'),
('SP023', 'SIZE39', 'BLACK', 'SP023-BLA-39', 17, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-2.webp'),
('SP023', 'SIZE40', 'BLACK', 'SP023-BLA-40', 18, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-2.webp'),
('SP023', 'SIZE41', 'BLACK', 'SP023-BLA-41', 8, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-2.webp'),
('SP024', 'SIZE38', 'BEIGE', 'SP024-BEI-38', 8, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-1.webp'),
('SP024', 'SIZE39', 'BEIGE', 'SP024-BEI-39', 30, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-1.webp'),
('SP024', 'SIZE40', 'BEIGE', 'SP024-BEI-40', 13, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-1.webp'),
('SP024', 'SIZE41', 'BEIGE', 'SP024-BEI-41', 35, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-1.webp'),
('SP024', 'SIZE38', 'WHITE', 'SP024-WHI-38', 25, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-2.webp'),
('SP024', 'SIZE39', 'WHITE', 'SP024-WHI-39', 15, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-2.webp'),
('SP024', 'SIZE40', 'WHITE', 'SP024-WHI-40', 12, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-2.webp'),
('SP024', 'SIZE41', 'WHITE', 'SP024-WHI-41', 22, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-2.webp'),
('SP024', 'SIZE38', 'BROWN', 'SP024-BRO-38', 10, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-3.webp'),
('SP024', 'SIZE39', 'BROWN', 'SP024-BRO-39', 24, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-3.webp'),
('SP024', 'SIZE40', 'BROWN', 'SP024-BRO-40', 15, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-3.webp'),
('SP024', 'SIZE41', 'BROWN', 'SP024-BRO-41', 17, 1600000, 990000, '/images/shoes/m/anta-sunny-wind-v2-3.webp'),
('SP025', 'SIZE38', 'BLACK', 'SP025-BLA-38', 8, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-1.webp'),
('SP025', 'SIZE39', 'BLACK', 'SP025-BLA-39', 18, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-1.webp'),
('SP025', 'SIZE40', 'BLACK', 'SP025-BLA-40', 25, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-1.webp'),
('SP025', 'SIZE41', 'BLACK', 'SP025-BLA-41', 23, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-1.webp'),
('SP025', 'SIZE38', 'BLUE', 'SP025-BLU-38', 16, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-2.webp'),
('SP025', 'SIZE39', 'BLUE', 'SP025-BLU-39', 10, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-2.webp'),
('SP025', 'SIZE40', 'BLUE', 'SP025-BLU-40', 21, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-2.webp'),
('SP025', 'SIZE41', 'BLUE', 'SP025-BLU-41', 27, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-2.webp'),
('SP025', 'SIZE38', 'BEIGE', 'SP025-BEI-38', 10, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-3.webp'),
('SP025', 'SIZE39', 'BEIGE', 'SP025-BEI-39', 32, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-3.webp'),
('SP025', 'SIZE40', 'BEIGE', 'SP025-BEI-40', 27, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-3.webp'),
('SP025', 'SIZE41', 'BEIGE', 'SP025-BEI-41', 29, 1660000, 1030000, '/images/shoes/m/li-ning-soft-go-3-v3-3.webp'),
('SP026', 'SIZE38', 'WHITE', 'SP026-WHI-38', 20, 1050000, 650000, '/images/shoes/m/k-swiss-court-tiebreak-ii-1.webp'),
('SP026', 'SIZE39', 'WHITE', 'SP026-WHI-39', 18, 1050000, 650000, '/images/shoes/m/k-swiss-court-tiebreak-ii-1.webp'),
('SP026', 'SIZE40', 'WHITE', 'SP026-WHI-40', 33, 1050000, 650000, '/images/shoes/m/k-swiss-court-tiebreak-ii-1.webp'),
('SP026', 'SIZE41', 'WHITE', 'SP026-WHI-41', 11, 1050000, 650000, '/images/shoes/m/k-swiss-court-tiebreak-ii-1.webp'),
('SP027', 'SIZE38', 'WHITE', 'SP027-WHI-38', 26, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-1.webp'),
('SP027', 'SIZE39', 'WHITE', 'SP027-WHI-39', 12, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-1.webp'),
('SP027', 'SIZE40', 'WHITE', 'SP027-WHI-40', 35, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-1.webp'),
('SP027', 'SIZE41', 'WHITE', 'SP027-WHI-41', 33, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-1.webp'),
('SP027', 'SIZE38', 'BLACK', 'SP027-BLA-38', 21, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-2.webp'),
('SP027', 'SIZE39', 'BLACK', 'SP027-BLA-39', 15, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-2.webp'),
('SP027', 'SIZE40', 'BLACK', 'SP027-BLA-40', 20, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-2.webp'),
('SP027', 'SIZE41', 'BLACK', 'SP027-BLA-41', 30, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-2.webp'),
('SP027', 'SIZE38', 'PINK', 'SP027-PIN-38', 27, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-3.webp'),
('SP027', 'SIZE39', 'PINK', 'SP027-PIN-39', 17, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-3.webp'),
('SP027', 'SIZE40', 'PINK', 'SP027-PIN-40', 30, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-3.webp'),
('SP027', 'SIZE41', 'PINK', 'SP027-PIN-41', 24, 860000, 530000, '/images/shoes/m/biti-s-hunter-nova-3.webp'),
('SP028', 'SIZE38', 'WHITE', 'SP028-WHI-38', 30, 2340000, 1450000, '/images/shoes/m/vans-rowley-classic-1.webp'),
('SP028', 'SIZE39', 'WHITE', 'SP028-WHI-39', 16, 2340000, 1450000, '/images/shoes/m/vans-rowley-classic-1.webp'),
('SP028', 'SIZE40', 'WHITE', 'SP028-WHI-40', 15, 2340000, 1450000, '/images/shoes/m/vans-rowley-classic-1.webp'),
('SP028', 'SIZE41', 'WHITE', 'SP028-WHI-41', 21, 2340000, 1450000, '/images/shoes/m/vans-rowley-classic-1.webp'),
('SP028', 'SIZE38', 'BLACK', 'SP028-BLA-38', 33, 2340000, 1450000, '/images/shoes/m/vans-rowley-classic-2.webp'),
('SP028', 'SIZE39', 'BLACK', 'SP028-BLA-39', 15, 2340000, 1450000, '/images/shoes/m/vans-rowley-classic-2.webp'),
('SP028', 'SIZE40', 'BLACK', 'SP028-BLA-40', 24, 2340000, 1450000, '/images/shoes/m/vans-rowley-classic-2.webp'),
('SP028', 'SIZE41', 'BLACK', 'SP028-BLA-41', 26, 2340000, 1450000, '/images/shoes/m/vans-rowley-classic-2.webp'),
('SP029', 'SIZE38', 'BLACK', 'SP029-BLA-38', 19, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-seasonal-color-1.webp'),
('SP029', 'SIZE39', 'BLACK', 'SP029-BLA-39', 13, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-seasonal-color-1.webp'),
('SP029', 'SIZE40', 'BLACK', 'SP029-BLA-40', 30, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-seasonal-color-1.webp'),
('SP029', 'SIZE41', 'BLACK', 'SP029-BLA-41', 24, 1560000, 970000, '/images/shoes/m/converse-run-star-motion-canvas-platform-seasonal-color-1.webp'),
('SP030', 'SIZE38', 'WHITE', 'SP030-WHI-38', 20, 980000, 610000, '/images/shoes/m/anta-light-breeze-1.webp'),
('SP030', 'SIZE39', 'WHITE', 'SP030-WHI-39', 30, 980000, 610000, '/images/shoes/m/anta-light-breeze-1.webp'),
('SP030', 'SIZE40', 'WHITE', 'SP030-WHI-40', 33, 980000, 610000, '/images/shoes/m/anta-light-breeze-1.webp'),
('SP030', 'SIZE41', 'WHITE', 'SP030-WHI-41', 31, 980000, 610000, '/images/shoes/m/anta-light-breeze-1.webp'),
('SP031', 'SIZE38', 'WHITE', 'SP031-WHI-38', 30, 1660000, 1030000, '/images/shoes/m/li-ning-agcw037-1.webp'),
('SP031', 'SIZE39', 'WHITE', 'SP031-WHI-39', 28, 1660000, 1030000, '/images/shoes/m/li-ning-agcw037-1.webp'),
('SP031', 'SIZE40', 'WHITE', 'SP031-WHI-40', 11, 1660000, 1030000, '/images/shoes/m/li-ning-agcw037-1.webp'),
('SP031', 'SIZE41', 'WHITE', 'SP031-WHI-41', 29, 1660000, 1030000, '/images/shoes/m/li-ning-agcw037-1.webp'),
('SP031', 'SIZE38', 'BLACK', 'SP031-BLA-38', 21, 1660000, 1030000, '/images/shoes/m/li-ning-agcw037-2.webp'),
('SP031', 'SIZE39', 'BLACK', 'SP031-BLA-39', 19, 1660000, 1030000, '/images/shoes/m/li-ning-agcw037-2.webp'),
('SP031', 'SIZE40', 'BLACK', 'SP031-BLA-40', 12, 1660000, 1030000, '/images/shoes/m/li-ning-agcw037-2.webp'),
('SP031', 'SIZE41', 'BLACK', 'SP031-BLA-41', 30, 1660000, 1030000, '/images/shoes/m/li-ning-agcw037-2.webp'),
('SP032', 'SIZE38', 'WHITE', 'SP032-WHI-38', 9, 820000, 510000, '/images/shoes/m/k-swiss-court-palisades-1.webp'),
('SP032', 'SIZE39', 'WHITE', 'SP032-WHI-39', 35, 820000, 510000, '/images/shoes/m/k-swiss-court-palisades-1.webp'),
('SP032', 'SIZE40', 'WHITE', 'SP032-WHI-40', 12, 820000, 510000, '/images/shoes/m/k-swiss-court-palisades-1.webp'),
('SP032', 'SIZE41', 'WHITE', 'SP032-WHI-41', 26, 820000, 510000, '/images/shoes/m/k-swiss-court-palisades-1.webp'),
('SP032', 'SIZE38', 'BLUE', 'SP032-BLU-38', 34, 820000, 510000, '/images/shoes/m/k-swiss-court-palisades-3.webp'),
('SP032', 'SIZE39', 'BLUE', 'SP032-BLU-39', 8, 820000, 510000, '/images/shoes/m/k-swiss-court-palisades-3.webp'),
('SP032', 'SIZE40', 'BLUE', 'SP032-BLU-40', 23, 820000, 510000, '/images/shoes/m/k-swiss-court-palisades-3.webp'),
('SP032', 'SIZE41', 'BLUE', 'SP032-BLU-41', 17, 820000, 510000, '/images/shoes/m/k-swiss-court-palisades-3.webp'),
('SP033', 'SIZE38', 'PINK', 'SP033-PIN-38', 14, 740000, 460000, '/images/shoes/m/biti-s-hunter-street-1.webp'),
('SP033', 'SIZE39', 'PINK', 'SP033-PIN-39', 28, 740000, 460000, '/images/shoes/m/biti-s-hunter-street-1.webp'),
('SP033', 'SIZE40', 'PINK', 'SP033-PIN-40', 15, 740000, 460000, '/images/shoes/m/biti-s-hunter-street-1.webp'),
('SP033', 'SIZE41', 'PINK', 'SP033-PIN-41', 33, 740000, 460000, '/images/shoes/m/biti-s-hunter-street-1.webp'),
('SP033', 'SIZE38', 'WHITE', 'SP033-WHI-38', 15, 740000, 460000, '/images/shoes/m/biti-s-hunter-street-2.webp'),
('SP033', 'SIZE39', 'WHITE', 'SP033-WHI-39', 29, 740000, 460000, '/images/shoes/m/biti-s-hunter-street-2.webp'),
('SP033', 'SIZE40', 'WHITE', 'SP033-WHI-40', 14, 740000, 460000, '/images/shoes/m/biti-s-hunter-street-2.webp'),
('SP033', 'SIZE41', 'WHITE', 'SP033-WHI-41', 20, 740000, 460000, '/images/shoes/m/biti-s-hunter-street-2.webp'),
('SP034', 'SIZE38', 'BLUE', 'SP034-BLU-38', 17, 1560000, 970000, '/images/shoes/m/vans-old-skool-2-tone-1.webp'),
('SP034', 'SIZE39', 'BLUE', 'SP034-BLU-39', 27, 1560000, 970000, '/images/shoes/m/vans-old-skool-2-tone-1.webp'),
('SP034', 'SIZE40', 'BLUE', 'SP034-BLU-40', 12, 1560000, 970000, '/images/shoes/m/vans-old-skool-2-tone-1.webp'),
('SP034', 'SIZE41', 'BLUE', 'SP034-BLU-41', 22, 1560000, 970000, '/images/shoes/m/vans-old-skool-2-tone-1.webp'),
('SP035', 'SIZE38', 'WHITE', 'SP035-WHI-38', 28, 1320000, 820000, '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-1.webp'),
('SP035', 'SIZE39', 'WHITE', 'SP035-WHI-39', 34, 1320000, 820000, '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-1.webp'),
('SP035', 'SIZE40', 'WHITE', 'SP035-WHI-40', 29, 1320000, 820000, '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-1.webp'),
('SP035', 'SIZE41', 'WHITE', 'SP035-WHI-41', 31, 1320000, 820000, '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-1.webp'),
('SP035', 'SIZE38', 'BLACK', 'SP035-BLA-38', 27, 1320000, 820000, '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-2.webp'),
('SP035', 'SIZE39', 'BLACK', 'SP035-BLA-39', 13, 1320000, 820000, '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-2.webp'),
('SP035', 'SIZE40', 'BLACK', 'SP035-BLA-40', 30, 1320000, 820000, '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-2.webp'),
('SP035', 'SIZE41', 'BLACK', 'SP035-BLA-41', 8, 1320000, 820000, '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-2.webp'),
('SP036', 'SIZE38', 'WHITE', 'SP036-WHI-38', 11, 800000, 500000, '/images/shoes/m/anta-vitality-1.webp'),
('SP036', 'SIZE39', 'WHITE', 'SP036-WHI-39', 21, 800000, 500000, '/images/shoes/m/anta-vitality-1.webp'),
('SP036', 'SIZE40', 'WHITE', 'SP036-WHI-40', 26, 800000, 500000, '/images/shoes/m/anta-vitality-1.webp'),
('SP036', 'SIZE41', 'WHITE', 'SP036-WHI-41', 8, 800000, 500000, '/images/shoes/m/anta-vitality-1.webp'),
('SP037', 'SIZE38', 'WHITE', 'SP037-WHI-38', 17, 1660000, 1030000, '/images/shoes/m/li-ning-common-80s-1.webp'),
('SP037', 'SIZE39', 'WHITE', 'SP037-WHI-39', 19, 1660000, 1030000, '/images/shoes/m/li-ning-common-80s-1.webp'),
('SP037', 'SIZE40', 'WHITE', 'SP037-WHI-40', 32, 1660000, 1030000, '/images/shoes/m/li-ning-common-80s-1.webp'),
('SP037', 'SIZE41', 'WHITE', 'SP037-WHI-41', 14, 1660000, 1030000, '/images/shoes/m/li-ning-common-80s-1.webp'),
('SP037', 'SIZE38', 'NAVY', 'SP037-NAV-38', 14, 1660000, 1030000, '/images/shoes/m/li-ning-common-80s-2.webp'),
('SP037', 'SIZE39', 'NAVY', 'SP037-NAV-39', 8, 1660000, 1030000, '/images/shoes/m/li-ning-common-80s-2.webp'),
('SP037', 'SIZE40', 'NAVY', 'SP037-NAV-40', 23, 1660000, 1030000, '/images/shoes/m/li-ning-common-80s-2.webp'),
('SP037', 'SIZE41', 'NAVY', 'SP037-NAV-41', 21, 1660000, 1030000, '/images/shoes/m/li-ning-common-80s-2.webp'),
('SP038', 'SIZE39', 'BLUE', 'SP038-BLU-39', 12, 800000, 500000, '/images/shoes/m/kamito-flyrun-1.webp'),
('SP038', 'SIZE40', 'BLUE', 'SP038-BLU-40', 23, 800000, 500000, '/images/shoes/m/kamito-flyrun-1.webp'),
('SP038', 'SIZE41', 'BLUE', 'SP038-BLU-41', 25, 800000, 500000, '/images/shoes/m/kamito-flyrun-1.webp'),
('SP038', 'SIZE42', 'BLUE', 'SP038-BLU-42', 15, 800000, 500000, '/images/shoes/m/kamito-flyrun-1.webp'),
('SP038', 'SIZE39', 'YELLOW', 'SP038-YEL-39', 16, 800000, 500000, '/images/shoes/m/kamito-flyrun-2.webp'),
('SP038', 'SIZE40', 'YELLOW', 'SP038-YEL-40', 35, 800000, 500000, '/images/shoes/m/kamito-flyrun-2.webp'),
('SP038', 'SIZE41', 'YELLOW', 'SP038-YEL-41', 9, 800000, 500000, '/images/shoes/m/kamito-flyrun-2.webp'),
('SP038', 'SIZE42', 'YELLOW', 'SP038-YEL-42', 27, 800000, 500000, '/images/shoes/m/kamito-flyrun-2.webp'),
('SP038', 'SIZE39', 'BLACK', 'SP038-BLA-39', 20, 800000, 500000, '/images/shoes/m/kamito-flyrun-3.webp'),
('SP038', 'SIZE40', 'BLACK', 'SP038-BLA-40', 11, 800000, 500000, '/images/shoes/m/kamito-flyrun-3.webp'),
('SP038', 'SIZE41', 'BLACK', 'SP038-BLA-41', 21, 800000, 500000, '/images/shoes/m/kamito-flyrun-3.webp'),
('SP038', 'SIZE42', 'BLACK', 'SP038-BLA-42', 11, 800000, 500000, '/images/shoes/m/kamito-flyrun-3.webp'),
('SP039', 'SIZE39', 'BEIGE', 'SP039-BEI-39', 24, 700000, 430000, '/images/shoes/m/anta-cloud-journey-1.webp'),
('SP039', 'SIZE40', 'BEIGE', 'SP039-BEI-40', 19, 700000, 430000, '/images/shoes/m/anta-cloud-journey-1.webp'),
('SP039', 'SIZE41', 'BEIGE', 'SP039-BEI-41', 33, 700000, 430000, '/images/shoes/m/anta-cloud-journey-1.webp'),
('SP039', 'SIZE42', 'BEIGE', 'SP039-BEI-42', 35, 700000, 430000, '/images/shoes/m/anta-cloud-journey-1.webp'),
('SP039', 'SIZE39', 'BLACK', 'SP039-BLA-39', 14, 700000, 430000, '/images/shoes/m/anta-cloud-journey-3.webp'),
('SP039', 'SIZE40', 'BLACK', 'SP039-BLA-40', 9, 700000, 430000, '/images/shoes/m/anta-cloud-journey-3.webp'),
('SP039', 'SIZE41', 'BLACK', 'SP039-BLA-41', 23, 700000, 430000, '/images/shoes/m/anta-cloud-journey-3.webp'),
('SP039', 'SIZE42', 'BLACK', 'SP039-BLA-42', 9, 700000, 430000, '/images/shoes/m/anta-cloud-journey-3.webp'),
('SP040', 'SIZE39', 'WHITE', 'SP040-WHI-39', 19, 2440000, 1510000, '/images/shoes/m/li-ning-super-light-23-1.webp'),
('SP040', 'SIZE40', 'WHITE', 'SP040-WHI-40', 16, 2440000, 1510000, '/images/shoes/m/li-ning-super-light-23-1.webp'),
('SP040', 'SIZE41', 'WHITE', 'SP040-WHI-41', 30, 2440000, 1510000, '/images/shoes/m/li-ning-super-light-23-1.webp'),
('SP040', 'SIZE42', 'WHITE', 'SP040-WHI-42', 24, 2440000, 1510000, '/images/shoes/m/li-ning-super-light-23-1.webp'),
('SP041', 'SIZE39', 'BLUE', 'SP041-BLU-39', 22, 800000, 500000, '/images/shoes/m/kamito-magic-run-1.webp'),
('SP041', 'SIZE40', 'BLUE', 'SP041-BLU-40', 17, 800000, 500000, '/images/shoes/m/kamito-magic-run-1.webp'),
('SP041', 'SIZE41', 'BLUE', 'SP041-BLU-41', 23, 800000, 500000, '/images/shoes/m/kamito-magic-run-1.webp'),
('SP041', 'SIZE42', 'BLUE', 'SP041-BLU-42', 9, 800000, 500000, '/images/shoes/m/kamito-magic-run-1.webp'),
('SP041', 'SIZE39', 'BEIGE', 'SP041-BEI-39', 20, 800000, 500000, '/images/shoes/m/kamito-magic-run-2.webp'),
('SP041', 'SIZE40', 'BEIGE', 'SP041-BEI-40', 23, 800000, 500000, '/images/shoes/m/kamito-magic-run-2.webp'),
('SP041', 'SIZE41', 'BEIGE', 'SP041-BEI-41', 29, 800000, 500000, '/images/shoes/m/kamito-magic-run-2.webp'),
('SP041', 'SIZE42', 'BEIGE', 'SP041-BEI-42', 27, 800000, 500000, '/images/shoes/m/kamito-magic-run-2.webp'),
('SP041', 'SIZE39', 'WHITE', 'SP041-WHI-39', 13, 800000, 500000, '/images/shoes/m/kamito-magic-run-3.webp'),
('SP041', 'SIZE40', 'WHITE', 'SP041-WHI-40', 34, 800000, 500000, '/images/shoes/m/kamito-magic-run-3.webp'),
('SP041', 'SIZE41', 'WHITE', 'SP041-WHI-41', 8, 800000, 500000, '/images/shoes/m/kamito-magic-run-3.webp'),
('SP041', 'SIZE42', 'WHITE', 'SP041-WHI-42', 30, 800000, 500000, '/images/shoes/m/kamito-magic-run-3.webp'),
('SP042', 'SIZE39', 'BEIGE', 'SP042-BEI-39', 19, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-1.webp'),
('SP042', 'SIZE40', 'BEIGE', 'SP042-BEI-40', 24, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-1.webp'),
('SP042', 'SIZE41', 'BEIGE', 'SP042-BEI-41', 18, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-1.webp'),
('SP042', 'SIZE42', 'BEIGE', 'SP042-BEI-42', 20, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-1.webp'),
('SP042', 'SIZE39', 'GRAY', 'SP042-GRA-39', 33, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-2.webp'),
('SP042', 'SIZE40', 'GRAY', 'SP042-GRA-40', 22, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-2.webp'),
('SP042', 'SIZE41', 'GRAY', 'SP042-GRA-41', 8, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-2.webp'),
('SP042', 'SIZE42', 'GRAY', 'SP042-GRA-42', 10, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-2.webp'),
('SP042', 'SIZE39', 'BLUE', 'SP042-BLU-39', 29, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-3.webp'),
('SP042', 'SIZE40', 'BLUE', 'SP042-BLU-40', 22, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-3.webp'),
('SP042', 'SIZE41', 'BLUE', 'SP042-BLU-41', 20, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-3.webp'),
('SP042', 'SIZE42', 'BLUE', 'SP042-BLU-42', 18, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-v2-3.webp'),
('SP043', 'SIZE39', 'PURPLE', 'SP043-PUR-39', 13, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-1.webp'),
('SP043', 'SIZE40', 'PURPLE', 'SP043-PUR-40', 34, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-1.webp'),
('SP043', 'SIZE41', 'PURPLE', 'SP043-PUR-41', 8, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-1.webp'),
('SP043', 'SIZE42', 'PURPLE', 'SP043-PUR-42', 14, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-1.webp'),
('SP043', 'SIZE39', 'WHITE', 'SP043-WHI-39', 12, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-2.webp'),
('SP043', 'SIZE40', 'WHITE', 'SP043-WHI-40', 35, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-2.webp'),
('SP043', 'SIZE41', 'WHITE', 'SP043-WHI-41', 29, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-2.webp'),
('SP043', 'SIZE42', 'WHITE', 'SP043-WHI-42', 15, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-2.webp'),
('SP043', 'SIZE39', 'BLACK', 'SP043-BLA-39', 31, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-3.webp'),
('SP043', 'SIZE40', 'BLACK', 'SP043-BLA-40', 24, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-3.webp'),
('SP043', 'SIZE41', 'BLACK', 'SP043-BLA-41', 30, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-3.webp'),
('SP043', 'SIZE42', 'BLACK', 'SP043-BLA-42', 16, 1660000, 1030000, '/images/shoes/m/li-ning-infinity-6-3.webp'),
('SP044', 'SIZE39', 'ORANGE', 'SP044-ORA-39', 27, 500000, 310000, '/images/shoes/m/kamito-tm-legend-1.webp'),
('SP044', 'SIZE40', 'ORANGE', 'SP044-ORA-40', 20, 500000, 310000, '/images/shoes/m/kamito-tm-legend-1.webp'),
('SP044', 'SIZE41', 'ORANGE', 'SP044-ORA-41', 30, 500000, 310000, '/images/shoes/m/kamito-tm-legend-1.webp'),
('SP044', 'SIZE42', 'ORANGE', 'SP044-ORA-42', 16, 500000, 310000, '/images/shoes/m/kamito-tm-legend-1.webp'),
('SP044', 'SIZE39', 'BLUE', 'SP044-BLU-39', 34, 500000, 310000, '/images/shoes/m/kamito-tm-legend-2.webp'),
('SP044', 'SIZE40', 'BLUE', 'SP044-BLU-40', 33, 500000, 310000, '/images/shoes/m/kamito-tm-legend-2.webp'),
('SP044', 'SIZE41', 'BLUE', 'SP044-BLU-41', 15, 500000, 310000, '/images/shoes/m/kamito-tm-legend-2.webp'),
('SP044', 'SIZE42', 'BLUE', 'SP044-BLU-42', 25, 500000, 310000, '/images/shoes/m/kamito-tm-legend-2.webp'),
('SP044', 'SIZE39', 'BROWN', 'SP044-BRO-39', 30, 500000, 310000, '/images/shoes/m/kamito-tm-legend-3.webp'),
('SP044', 'SIZE40', 'BROWN', 'SP044-BRO-40', 13, 500000, 310000, '/images/shoes/m/kamito-tm-legend-3.webp'),
('SP044', 'SIZE41', 'BROWN', 'SP044-BRO-41', 23, 500000, 310000, '/images/shoes/m/kamito-tm-legend-3.webp'),
('SP044', 'SIZE42', 'BROWN', 'SP044-BRO-42', 25, 500000, 310000, '/images/shoes/m/kamito-tm-legend-3.webp'),
('SP045', 'SIZE39', 'PINK', 'SP045-PIN-39', 26, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-1.webp'),
('SP045', 'SIZE40', 'PINK', 'SP045-PIN-40', 17, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-1.webp'),
('SP045', 'SIZE41', 'PINK', 'SP045-PIN-41', 27, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-1.webp'),
('SP045', 'SIZE42', 'PINK', 'SP045-PIN-42', 17, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-1.webp'),
('SP045', 'SIZE39', 'WHITE', 'SP045-WHI-39', 19, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-2.webp'),
('SP045', 'SIZE40', 'WHITE', 'SP045-WHI-40', 28, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-2.webp'),
('SP045', 'SIZE41', 'WHITE', 'SP045-WHI-41', 22, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-2.webp'),
('SP045', 'SIZE42', 'WHITE', 'SP045-WHI-42', 12, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-2.webp'),
('SP045', 'SIZE39', 'BEIGE', 'SP045-BEI-39', 10, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3.webp'),
('SP045', 'SIZE40', 'BEIGE', 'SP045-BEI-40', 25, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3.webp'),
('SP045', 'SIZE41', 'BEIGE', 'SP045-BEI-41', 35, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3.webp'),
('SP045', 'SIZE42', 'BEIGE', 'SP045-BEI-42', 17, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3.webp'),
('SP046', 'SIZE39', 'BLACK', 'SP046-BLA-39', 23, 1710000, 1060000, '/images/shoes/m/li-ning-chaoying-1.webp'),
('SP046', 'SIZE40', 'BLACK', 'SP046-BLA-40', 12, 1710000, 1060000, '/images/shoes/m/li-ning-chaoying-1.webp'),
('SP046', 'SIZE41', 'BLACK', 'SP046-BLA-41', 10, 1710000, 1060000, '/images/shoes/m/li-ning-chaoying-1.webp'),
('SP046', 'SIZE42', 'BLACK', 'SP046-BLA-42', 28, 1710000, 1060000, '/images/shoes/m/li-ning-chaoying-1.webp'),
('SP046', 'SIZE39', 'WHITE', 'SP046-WHI-39', 32, 1710000, 1060000, '/images/shoes/m/li-ning-chaoying-2.webp'),
('SP046', 'SIZE40', 'WHITE', 'SP046-WHI-40', 31, 1710000, 1060000, '/images/shoes/m/li-ning-chaoying-2.webp'),
('SP046', 'SIZE41', 'WHITE', 'SP046-WHI-41', 33, 1710000, 1060000, '/images/shoes/m/li-ning-chaoying-2.webp'),
('SP046', 'SIZE42', 'WHITE', 'SP046-WHI-42', 23, 1710000, 1060000, '/images/shoes/m/li-ning-chaoying-2.webp'),
('SP047', 'SIZE39', 'WHITE', 'SP047-WHI-39', 30, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-1.webp'),
('SP047', 'SIZE40', 'WHITE', 'SP047-WHI-40', 21, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-1.webp'),
('SP047', 'SIZE41', 'WHITE', 'SP047-WHI-41', 27, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-1.webp'),
('SP047', 'SIZE42', 'WHITE', 'SP047-WHI-42', 33, 1260000, 780000, '/images/shoes/m/anta-pg7-travel-1.webp'),
('SP048', 'SIZE39', 'ORANGE', 'SP048-ORA-39', 20, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-1.webp'),
('SP048', 'SIZE40', 'ORANGE', 'SP048-ORA-40', 23, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-1.webp'),
('SP048', 'SIZE41', 'ORANGE', 'SP048-ORA-41', 33, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-1.webp'),
('SP048', 'SIZE42', 'ORANGE', 'SP048-ORA-42', 19, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-1.webp'),
('SP048', 'SIZE39', 'WHITE', 'SP048-WHI-39', 30, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-2.webp'),
('SP048', 'SIZE40', 'WHITE', 'SP048-WHI-40', 33, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-2.webp'),
('SP048', 'SIZE41', 'WHITE', 'SP048-WHI-41', 15, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-2.webp'),
('SP048', 'SIZE42', 'WHITE', 'SP048-WHI-42', 25, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-2.webp'),
('SP048', 'SIZE39', 'GRAY', 'SP048-GRA-39', 33, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-3.webp'),
('SP048', 'SIZE40', 'GRAY', 'SP048-GRA-40', 30, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-3.webp'),
('SP048', 'SIZE41', 'GRAY', 'SP048-GRA-41', 12, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-3.webp'),
('SP048', 'SIZE42', 'GRAY', 'SP048-GRA-42', 34, 2940000, 1820000, '/images/shoes/m/li-ning-feidian-6-challenger-3.webp'),
('SP049', 'SIZE39', 'PINK', 'SP049-PIN-39', 33, 1120000, 690000, '/images/shoes/m/anta-city-commuting-1.webp'),
('SP049', 'SIZE40', 'PINK', 'SP049-PIN-40', 14, 1120000, 690000, '/images/shoes/m/anta-city-commuting-1.webp'),
('SP049', 'SIZE41', 'PINK', 'SP049-PIN-41', 28, 1120000, 690000, '/images/shoes/m/anta-city-commuting-1.webp'),
('SP049', 'SIZE42', 'PINK', 'SP049-PIN-42', 18, 1120000, 690000, '/images/shoes/m/anta-city-commuting-1.webp'),
('SP049', 'SIZE39', 'BLUE', 'SP049-BLU-39', 35, 1120000, 690000, '/images/shoes/m/anta-city-commuting-2.webp'),
('SP049', 'SIZE40', 'BLUE', 'SP049-BLU-40', 24, 1120000, 690000, '/images/shoes/m/anta-city-commuting-2.webp'),
('SP049', 'SIZE41', 'BLUE', 'SP049-BLU-41', 10, 1120000, 690000, '/images/shoes/m/anta-city-commuting-2.webp'),
('SP049', 'SIZE42', 'BLUE', 'SP049-BLU-42', 32, 1120000, 690000, '/images/shoes/m/anta-city-commuting-2.webp'),
('SP049', 'SIZE39', 'WHITE', 'SP049-WHI-39', 24, 1120000, 690000, '/images/shoes/m/anta-city-commuting-3.webp'),
('SP049', 'SIZE40', 'WHITE', 'SP049-WHI-40', 35, 1120000, 690000, '/images/shoes/m/anta-city-commuting-3.webp'),
('SP049', 'SIZE41', 'WHITE', 'SP049-WHI-41', 17, 1120000, 690000, '/images/shoes/m/anta-city-commuting-3.webp'),
('SP049', 'SIZE42', 'WHITE', 'SP049-WHI-42', 35, 1120000, 690000, '/images/shoes/m/anta-city-commuting-3.webp'),
('SP050', 'SIZE39', 'WHITE', 'SP050-WHI-39', 32, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-1.webp'),
('SP050', 'SIZE40', 'WHITE', 'SP050-WHI-40', 23, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-1.webp'),
('SP050', 'SIZE41', 'WHITE', 'SP050-WHI-41', 17, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-1.webp'),
('SP050', 'SIZE42', 'WHITE', 'SP050-WHI-42', 15, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-1.webp'),
('SP050', 'SIZE39', 'PINK', 'SP050-PIN-39', 33, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-2.webp'),
('SP050', 'SIZE40', 'PINK', 'SP050-PIN-40', 22, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-2.webp'),
('SP050', 'SIZE41', 'PINK', 'SP050-PIN-41', 20, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-2.webp'),
('SP050', 'SIZE42', 'PINK', 'SP050-PIN-42', 26, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-2.webp'),
('SP050', 'SIZE39', 'BEIGE', 'SP050-BEI-39', 25, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-3.webp'),
('SP050', 'SIZE40', 'BEIGE', 'SP050-BEI-40', 18, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-3.webp'),
('SP050', 'SIZE41', 'BEIGE', 'SP050-BEI-41', 8, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-3.webp'),
('SP050', 'SIZE42', 'BEIGE', 'SP050-BEI-42', 10, 2050000, 1270000, '/images/shoes/m/li-ning-chaoying-pro-3.webp'),
('SP051', 'SIZE39', 'ORANGE', 'SP051-ORA-39', 28, 2800000, 1740000, '/images/shoes/m/anta-c202-7-1.webp'),
('SP051', 'SIZE40', 'ORANGE', 'SP051-ORA-40', 19, 2800000, 1740000, '/images/shoes/m/anta-c202-7-1.webp'),
('SP051', 'SIZE41', 'ORANGE', 'SP051-ORA-41', 13, 2800000, 1740000, '/images/shoes/m/anta-c202-7-1.webp'),
('SP051', 'SIZE42', 'ORANGE', 'SP051-ORA-42', 15, 2800000, 1740000, '/images/shoes/m/anta-c202-7-1.webp'),
('SP051', 'SIZE39', 'PINK', 'SP051-PIN-39', 27, 2800000, 1740000, '/images/shoes/m/anta-c202-7-2.webp'),
('SP051', 'SIZE40', 'PINK', 'SP051-PIN-40', 8, 2800000, 1740000, '/images/shoes/m/anta-c202-7-2.webp'),
('SP051', 'SIZE41', 'PINK', 'SP051-PIN-41', 30, 2800000, 1740000, '/images/shoes/m/anta-c202-7-2.webp'),
('SP051', 'SIZE42', 'PINK', 'SP051-PIN-42', 12, 2800000, 1740000, '/images/shoes/m/anta-c202-7-2.webp'),
('SP051', 'SIZE39', 'GRAY', 'SP051-GRA-39', 25, 2800000, 1740000, '/images/shoes/m/anta-c202-7-3.webp'),
('SP051', 'SIZE40', 'GRAY', 'SP051-GRA-40', 14, 2800000, 1740000, '/images/shoes/m/anta-c202-7-3.webp'),
('SP051', 'SIZE41', 'GRAY', 'SP051-GRA-41', 8, 2800000, 1740000, '/images/shoes/m/anta-c202-7-3.webp'),
('SP051', 'SIZE42', 'GRAY', 'SP051-GRA-42', 30, 2800000, 1740000, '/images/shoes/m/anta-c202-7-3.webp'),
('SP052', 'SIZE39', 'YELLOW', 'SP052-YEL-39', 18, 2440000, 1510000, '/images/shoes/m/li-ning-chitu-9-pro-1.webp'),
('SP052', 'SIZE40', 'YELLOW', 'SP052-YEL-40', 25, 2440000, 1510000, '/images/shoes/m/li-ning-chitu-9-pro-1.webp'),
('SP052', 'SIZE41', 'YELLOW', 'SP052-YEL-41', 19, 2440000, 1510000, '/images/shoes/m/li-ning-chitu-9-pro-1.webp'),
('SP052', 'SIZE42', 'YELLOW', 'SP052-YEL-42', 9, 2440000, 1510000, '/images/shoes/m/li-ning-chitu-9-pro-1.webp'),
('SP052', 'SIZE39', 'BLACK', 'SP052-BLA-39', 18, 2440000, 1510000, '/images/shoes/m/li-ning-chitu-9-pro-2.webp'),
('SP052', 'SIZE40', 'BLACK', 'SP052-BLA-40', 13, 2440000, 1510000, '/images/shoes/m/li-ning-chitu-9-pro-2.webp'),
('SP052', 'SIZE41', 'BLACK', 'SP052-BLA-41', 11, 2440000, 1510000, '/images/shoes/m/li-ning-chitu-9-pro-2.webp'),
('SP052', 'SIZE42', 'BLACK', 'SP052-BLA-42', 33, 2440000, 1510000, '/images/shoes/m/li-ning-chitu-9-pro-2.webp'),
('SP053', 'SIZE39', 'GRAY', 'SP053-GRA-39', 20, 1600000, 990000, '/images/shoes/m/anta-pg7-travel-3-1.webp'),
('SP053', 'SIZE40', 'GRAY', 'SP053-GRA-40', 27, 1600000, 990000, '/images/shoes/m/anta-pg7-travel-3-1.webp'),
('SP053', 'SIZE41', 'GRAY', 'SP053-GRA-41', 33, 1600000, 990000, '/images/shoes/m/anta-pg7-travel-3-1.webp'),
('SP053', 'SIZE42', 'GRAY', 'SP053-GRA-42', 19, 1600000, 990000, '/images/shoes/m/anta-pg7-travel-3-1.webp'),
('SP053', 'SIZE39', 'WHITE', 'SP053-WHI-39', 15, 1600000, 990000, '/images/shoes/m/anta-pg7-travel-3-2.webp'),
('SP053', 'SIZE40', 'WHITE', 'SP053-WHI-40', 8, 1600000, 990000, '/images/shoes/m/anta-pg7-travel-3-2.webp'),
('SP053', 'SIZE41', 'WHITE', 'SP053-WHI-41', 34, 1600000, 990000, '/images/shoes/m/anta-pg7-travel-3-2.webp'),
('SP053', 'SIZE42', 'WHITE', 'SP053-WHI-42', 32, 1600000, 990000, '/images/shoes/m/anta-pg7-travel-3-2.webp'),
('SP054', 'SIZE39', 'BLACK', 'SP054-BLA-39', 33, 1760000, 1090000, '/images/shoes/m/li-ning-infinity-5-1.webp'),
('SP054', 'SIZE40', 'BLACK', 'SP054-BLA-40', 10, 1760000, 1090000, '/images/shoes/m/li-ning-infinity-5-1.webp'),
('SP054', 'SIZE41', 'BLACK', 'SP054-BLA-41', 24, 1760000, 1090000, '/images/shoes/m/li-ning-infinity-5-1.webp'),
('SP054', 'SIZE42', 'BLACK', 'SP054-BLA-42', 22, 1760000, 1090000, '/images/shoes/m/li-ning-infinity-5-1.webp'),
('SP054', 'SIZE39', 'WHITE', 'SP054-WHI-39', 18, 1760000, 1090000, '/images/shoes/m/li-ning-infinity-5-2.webp'),
('SP054', 'SIZE40', 'WHITE', 'SP054-WHI-40', 21, 1760000, 1090000, '/images/shoes/m/li-ning-infinity-5-2.webp'),
('SP054', 'SIZE41', 'WHITE', 'SP054-WHI-41', 35, 1760000, 1090000, '/images/shoes/m/li-ning-infinity-5-2.webp'),
('SP054', 'SIZE42', 'WHITE', 'SP054-WHI-42', 25, 1760000, 1090000, '/images/shoes/m/li-ning-infinity-5-2.webp'),
('SP055', 'SIZE39', 'BLACK', 'SP055-BLA-39', 19, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-1.webp'),
('SP055', 'SIZE40', 'BLACK', 'SP055-BLA-40', 32, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-1.webp'),
('SP055', 'SIZE41', 'BLACK', 'SP055-BLA-41', 14, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-1.webp'),
('SP055', 'SIZE42', 'BLACK', 'SP055-BLA-42', 16, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-1.webp'),
('SP055', 'SIZE39', 'PURPLE', 'SP055-PUR-39', 25, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-2.webp'),
('SP055', 'SIZE40', 'PURPLE', 'SP055-PUR-40', 18, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-2.webp'),
('SP055', 'SIZE41', 'PURPLE', 'SP055-PUR-41', 24, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-2.webp'),
('SP055', 'SIZE42', 'PURPLE', 'SP055-PUR-42', 22, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-2.webp'),
('SP055', 'SIZE39', 'GRAY', 'SP055-GRA-39', 11, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-3.webp'),
('SP055', 'SIZE40', 'GRAY', 'SP055-GRA-40', 24, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-3.webp'),
('SP055', 'SIZE41', 'GRAY', 'SP055-GRA-41', 30, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-3.webp'),
('SP055', 'SIZE42', 'GRAY', 'SP055-GRA-42', 12, 1280000, 790000, '/images/shoes/m/anta-pg7-journey-3-3.webp'),
('SP056', 'SIZE39', 'NAVY', 'SP056-NAV-39', 24, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-1.webp'),
('SP056', 'SIZE40', 'NAVY', 'SP056-NAV-40', 11, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-1.webp'),
('SP056', 'SIZE41', 'NAVY', 'SP056-NAV-41', 33, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-1.webp'),
('SP056', 'SIZE42', 'NAVY', 'SP056-NAV-42', 23, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-1.webp'),
('SP056', 'SIZE39', 'GRAY', 'SP056-GRA-39', 8, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-2.webp'),
('SP056', 'SIZE40', 'GRAY', 'SP056-GRA-40', 19, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-2.webp'),
('SP056', 'SIZE41', 'GRAY', 'SP056-GRA-41', 17, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-2.webp'),
('SP056', 'SIZE42', 'GRAY', 'SP056-GRA-42', 11, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-2.webp'),
('SP056', 'SIZE39', 'WHITE', 'SP056-WHI-39', 11, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-3.webp'),
('SP056', 'SIZE40', 'WHITE', 'SP056-WHI-40', 12, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-3.webp'),
('SP056', 'SIZE41', 'WHITE', 'SP056-WHI-41', 18, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-3.webp'),
('SP056', 'SIZE42', 'WHITE', 'SP056-WHI-42', 20, 1160000, 720000, '/images/shoes/m/li-ning-jinghong-comfy-3.webp'),
('SP057', 'SIZE39', 'WHITE', 'SP057-WHI-39', 13, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-1.webp'),
('SP057', 'SIZE40', 'WHITE', 'SP057-WHI-40', 10, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-1.webp'),
('SP057', 'SIZE41', 'WHITE', 'SP057-WHI-41', 8, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-1.webp'),
('SP057', 'SIZE42', 'WHITE', 'SP057-WHI-42', 26, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-1.webp'),
('SP057', 'SIZE39', 'PINK', 'SP057-PIN-39', 12, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-2.webp'),
('SP057', 'SIZE40', 'PINK', 'SP057-PIN-40', 23, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-2.webp'),
('SP057', 'SIZE41', 'PINK', 'SP057-PIN-41', 33, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-2.webp'),
('SP057', 'SIZE42', 'PINK', 'SP057-PIN-42', 31, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-2.webp'),
('SP057', 'SIZE39', 'PURPLE', 'SP057-PUR-39', 28, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-3.webp'),
('SP057', 'SIZE40', 'PURPLE', 'SP057-PUR-40', 15, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-3.webp'),
('SP057', 'SIZE41', 'PURPLE', 'SP057-PUR-41', 21, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-3.webp'),
('SP057', 'SIZE42', 'PURPLE', 'SP057-PUR-42', 11, 2400000, 1490000, '/images/shoes/m/anta-zone-2-90-3.webp'),
('SP058', 'SIZE39', 'BLUE', 'SP058-BLU-39', 14, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-1.webp'),
('SP058', 'SIZE40', 'BLUE', 'SP058-BLU-40', 17, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-1.webp'),
('SP058', 'SIZE41', 'BLUE', 'SP058-BLU-41', 35, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-1.webp'),
('SP058', 'SIZE42', 'BLUE', 'SP058-BLU-42', 25, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-1.webp'),
('SP058', 'SIZE39', 'WHITE', 'SP058-WHI-39', 29, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-2.webp'),
('SP058', 'SIZE40', 'WHITE', 'SP058-WHI-40', 30, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-2.webp'),
('SP058', 'SIZE41', 'WHITE', 'SP058-WHI-41', 20, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-2.webp'),
('SP058', 'SIZE42', 'WHITE', 'SP058-WHI-42', 26, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-2.webp'),
('SP058', 'SIZE39', 'BEIGE', 'SP058-BEI-39', 32, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-3.webp'),
('SP058', 'SIZE40', 'BEIGE', 'SP058-BEI-40', 31, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-3.webp'),
('SP058', 'SIZE41', 'BEIGE', 'SP058-BEI-41', 25, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-3.webp'),
('SP058', 'SIZE42', 'BEIGE', 'SP058-BEI-42', 27, 1760000, 1090000, '/images/shoes/m/li-ning-chitu-9-3.webp'),
('SP059', 'SIZE39', 'GRAY', 'SP059-GRA-39', 12, 700000, 430000, '/images/shoes/m/anta-light-cloud-1.webp'),
('SP059', 'SIZE40', 'GRAY', 'SP059-GRA-40', 27, 700000, 430000, '/images/shoes/m/anta-light-cloud-1.webp'),
('SP059', 'SIZE41', 'GRAY', 'SP059-GRA-41', 9, 700000, 430000, '/images/shoes/m/anta-light-cloud-1.webp'),
('SP059', 'SIZE42', 'GRAY', 'SP059-GRA-42', 31, 700000, 430000, '/images/shoes/m/anta-light-cloud-1.webp'),
('SP059', 'SIZE39', 'BLACK', 'SP059-BLA-39', 8, 700000, 430000, '/images/shoes/m/anta-light-cloud-2.webp'),
('SP059', 'SIZE40', 'BLACK', 'SP059-BLA-40', 27, 700000, 430000, '/images/shoes/m/anta-light-cloud-2.webp'),
('SP059', 'SIZE41', 'BLACK', 'SP059-BLA-41', 33, 700000, 430000, '/images/shoes/m/anta-light-cloud-2.webp'),
('SP059', 'SIZE42', 'BLACK', 'SP059-BLA-42', 11, 700000, 430000, '/images/shoes/m/anta-light-cloud-2.webp'),
('SP060', 'SIZE39', 'PURPLE', 'SP060-PUR-39', 16, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-1.webp'),
('SP060', 'SIZE40', 'PURPLE', 'SP060-PUR-40', 31, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-1.webp'),
('SP060', 'SIZE41', 'PURPLE', 'SP060-PUR-41', 33, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-1.webp'),
('SP060', 'SIZE42', 'PURPLE', 'SP060-PUR-42', 35, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-1.webp')
) AS v(ma, size, mau, sku, ton, gia, gia_nhap, anh)
JOIN san_pham sp ON sp.ma_san_pham = v.ma
JOIN kich_co kc ON kc.ma_kich_co = v.size
JOIN mau_sac ms ON ms.ma_mau_sac = v.mau
ORDER BY v.sku;
GO

INSERT INTO san_pham_chi_tiet
(
    id_san_pham, id_kich_co, id_mau_sac, sku, so_luong_ton, don_gia, gia_nhap, ngay_du_kien_ra_mat, image_url, nguoi_tao
)
SELECT sp.id_san_pham, kc.id_kich_co, ms.id_mau_sac, v.sku, v.ton, v.gia, v.gia_nhap, '2026-03-01', v.anh, N'NV001'
FROM (VALUES
('SP060', 'SIZE39', 'BLACK', 'SP060-BLA-39', 34, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-2.webp'),
('SP060', 'SIZE40', 'BLACK', 'SP060-BLA-40', 13, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-2.webp'),
('SP060', 'SIZE41', 'BLACK', 'SP060-BLA-41', 15, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-2.webp'),
('SP060', 'SIZE42', 'BLACK', 'SP060-BLA-42', 25, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-2.webp'),
('SP060', 'SIZE39', 'ORANGE', 'SP060-ORA-39', 15, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-3.webp'),
('SP060', 'SIZE40', 'ORANGE', 'SP060-ORA-40', 24, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-3.webp'),
('SP060', 'SIZE41', 'ORANGE', 'SP060-ORA-41', 30, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-3.webp'),
('SP060', 'SIZE42', 'ORANGE', 'SP060-ORA-42', 12, 2050000, 1270000, '/images/shoes/m/li-ning-feidian-5-3.webp'),
('SP061', 'SIZE40', 'RED', 'SP061-RED-40', 23, 1290000, 800000, '/images/shoes/m/kamito-artista-kl-tf-1.webp'),
('SP061', 'SIZE41', 'RED', 'SP061-RED-41', 17, 1290000, 800000, '/images/shoes/m/kamito-artista-kl-tf-1.webp'),
('SP061', 'SIZE42', 'RED', 'SP061-RED-42', 27, 1290000, 800000, '/images/shoes/m/kamito-artista-kl-tf-1.webp'),
('SP061', 'SIZE43', 'RED', 'SP061-RED-43', 13, 1290000, 800000, '/images/shoes/m/kamito-artista-kl-tf-1.webp'),
('SP061', 'SIZE40', 'WHITE', 'SP061-WHI-40', 24, 1290000, 800000, '/images/shoes/m/kamito-artista-kl-tf-2.webp'),
('SP061', 'SIZE41', 'WHITE', 'SP061-WHI-41', 10, 1290000, 800000, '/images/shoes/m/kamito-artista-kl-tf-2.webp'),
('SP061', 'SIZE42', 'WHITE', 'SP061-WHI-42', 16, 1290000, 800000, '/images/shoes/m/kamito-artista-kl-tf-2.webp'),
('SP061', 'SIZE43', 'WHITE', 'SP061-WHI-43', 30, 1290000, 800000, '/images/shoes/m/kamito-artista-kl-tf-2.webp'),
('SP062', 'SIZE40', 'MINT', 'SP062-MIN-40', 15, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-1.webp'),
('SP062', 'SIZE41', 'MINT', 'SP062-MIN-41', 9, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-1.webp'),
('SP062', 'SIZE42', 'MINT', 'SP062-MIN-42', 27, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-1.webp'),
('SP062', 'SIZE43', 'MINT', 'SP062-MIN-43', 9, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-1.webp'),
('SP062', 'SIZE40', 'RED', 'SP062-RED-40', 8, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-2.webp'),
('SP062', 'SIZE41', 'RED', 'SP062-RED-41', 18, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-2.webp'),
('SP062', 'SIZE42', 'RED', 'SP062-RED-42', 24, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-2.webp'),
('SP062', 'SIZE43', 'RED', 'SP062-RED-43', 14, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-2.webp'),
('SP062', 'SIZE40', 'PINK', 'SP062-PIN-40', 22, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-3.webp'),
('SP062', 'SIZE41', 'PINK', 'SP062-PIN-41', 32, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-3.webp'),
('SP062', 'SIZE42', 'PINK', 'SP062-PIN-42', 30, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-3.webp'),
('SP062', 'SIZE43', 'PINK', 'SP062-PIN-43', 16, 780000, 480000, '/images/shoes/m/zocker-inspire-pro-gen-2-3.webp'),
('SP063', 'SIZE40', 'WHITE', 'SP063-WHI-40', 9, 2350000, 1460000, '/images/shoes/m/nike-tiempo-maestro-academy-mg-1.webp'),
('SP063', 'SIZE41', 'WHITE', 'SP063-WHI-41', 15, 2350000, 1460000, '/images/shoes/m/nike-tiempo-maestro-academy-mg-1.webp'),
('SP063', 'SIZE42', 'WHITE', 'SP063-WHI-42', 13, 2350000, 1460000, '/images/shoes/m/nike-tiempo-maestro-academy-mg-1.webp'),
('SP063', 'SIZE43', 'WHITE', 'SP063-WHI-43', 23, 2350000, 1460000, '/images/shoes/m/nike-tiempo-maestro-academy-mg-1.webp'),
('SP063', 'SIZE40', 'BEIGE', 'SP063-BEI-40', 20, 2350000, 1460000, '/images/shoes/m/nike-tiempo-maestro-academy-mg-3.webp'),
('SP063', 'SIZE41', 'BEIGE', 'SP063-BEI-41', 22, 2350000, 1460000, '/images/shoes/m/nike-tiempo-maestro-academy-mg-3.webp'),
('SP063', 'SIZE42', 'BEIGE', 'SP063-BEI-42', 24, 2350000, 1460000, '/images/shoes/m/nike-tiempo-maestro-academy-mg-3.webp'),
('SP063', 'SIZE43', 'BEIGE', 'SP063-BEI-43', 22, 2350000, 1460000, '/images/shoes/m/nike-tiempo-maestro-academy-mg-3.webp'),
('SP064', 'SIZE40', 'MINT', 'SP064-MIN-40', 16, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-1.webp'),
('SP064', 'SIZE41', 'MINT', 'SP064-MIN-41', 18, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-1.webp'),
('SP064', 'SIZE42', 'MINT', 'SP064-MIN-42', 24, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-1.webp'),
('SP064', 'SIZE43', 'MINT', 'SP064-MIN-43', 34, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-1.webp'),
('SP064', 'SIZE40', 'WHITE', 'SP064-WHI-40', 20, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-2.webp'),
('SP064', 'SIZE41', 'WHITE', 'SP064-WHI-41', 10, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-2.webp'),
('SP064', 'SIZE42', 'WHITE', 'SP064-WHI-42', 12, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-2.webp'),
('SP064', 'SIZE43', 'WHITE', 'SP064-WHI-43', 22, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-2.webp'),
('SP064', 'SIZE40', 'YELLOW', 'SP064-YEL-40', 15, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-3.webp'),
('SP064', 'SIZE41', 'YELLOW', 'SP064-YEL-41', 29, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-3.webp'),
('SP064', 'SIZE42', 'YELLOW', 'SP064-YEL-42', 31, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-3.webp'),
('SP064', 'SIZE43', 'YELLOW', 'SP064-YEL-43', 9, 5850000, 3630000, '/images/shoes/m/adidas-f50-hyperfast-elite-fg-3.webp'),
('SP065', 'SIZE40', 'PINK', 'SP065-PIN-40', 15, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-1.webp'),
('SP065', 'SIZE41', 'PINK', 'SP065-PIN-41', 9, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-1.webp'),
('SP065', 'SIZE42', 'PINK', 'SP065-PIN-42', 23, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-1.webp'),
('SP065', 'SIZE43', 'PINK', 'SP065-PIN-43', 9, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-1.webp'),
('SP065', 'SIZE40', 'WHITE', 'SP065-WHI-40', 30, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-2.webp'),
('SP065', 'SIZE41', 'WHITE', 'SP065-WHI-41', 32, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-2.webp'),
('SP065', 'SIZE42', 'WHITE', 'SP065-WHI-42', 34, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-2.webp'),
('SP065', 'SIZE43', 'WHITE', 'SP065-WHI-43', 12, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-2.webp'),
('SP065', 'SIZE40', 'ORANGE', 'SP065-ORA-40', 16, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-3.webp'),
('SP065', 'SIZE41', 'ORANGE', 'SP065-ORA-41', 18, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-3.webp'),
('SP065', 'SIZE42', 'ORANGE', 'SP065-ORA-42', 32, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-3.webp'),
('SP065', 'SIZE43', 'ORANGE', 'SP065-ORA-43', 18, 1690000, 1050000, '/images/shoes/m/puma-ultra-ultimate-cage-tt-3.webp'),
('SP066', 'SIZE40', 'BLUE', 'SP066-BLU-40', 18, 2800000, 1740000, '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-1.webp'),
('SP066', 'SIZE41', 'BLUE', 'SP066-BLU-41', 8, 2800000, 1740000, '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-1.webp'),
('SP066', 'SIZE42', 'BLUE', 'SP066-BLU-42', 22, 2800000, 1740000, '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-1.webp'),
('SP066', 'SIZE43', 'BLUE', 'SP066-BLU-43', 8, 2800000, 1740000, '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-1.webp'),
('SP066', 'SIZE40', 'WHITE', 'SP066-WHI-40', 29, 2800000, 1740000, '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-2.webp'),
('SP066', 'SIZE41', 'WHITE', 'SP066-WHI-41', 31, 2800000, 1740000, '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-2.webp'),
('SP066', 'SIZE42', 'WHITE', 'SP066-WHI-42', 9, 2800000, 1740000, '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-2.webp'),
('SP066', 'SIZE43', 'WHITE', 'SP066-WHI-43', 23, 2800000, 1740000, '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-2.webp'),
('SP067', 'SIZE40', 'WHITE', 'SP067-WHI-40', 35, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-1.webp'),
('SP067', 'SIZE41', 'WHITE', 'SP067-WHI-41', 21, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-1.webp'),
('SP067', 'SIZE42', 'WHITE', 'SP067-WHI-42', 11, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-1.webp'),
('SP067', 'SIZE43', 'WHITE', 'SP067-WHI-43', 33, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-1.webp'),
('SP067', 'SIZE40', 'MINT', 'SP067-MIN-40', 11, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-2.webp'),
('SP067', 'SIZE41', 'MINT', 'SP067-MIN-41', 25, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-2.webp'),
('SP067', 'SIZE42', 'MINT', 'SP067-MIN-42', 35, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-2.webp'),
('SP067', 'SIZE43', 'MINT', 'SP067-MIN-43', 25, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-2.webp'),
('SP067', 'SIZE40', 'BLUE', 'SP067-BLU-40', 12, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-3.webp'),
('SP067', 'SIZE41', 'BLUE', 'SP067-BLU-41', 18, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-3.webp'),
('SP067', 'SIZE42', 'BLUE', 'SP067-BLU-42', 8, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-3.webp'),
('SP067', 'SIZE43', 'BLUE', 'SP067-BLU-43', 26, 2280000, 1410000, '/images/shoes/m/kelme-v-mach-3-0-4-tf-3.webp'),
('SP068', 'SIZE40', 'WHITE', 'SP068-WHI-40', 15, 1650000, 1020000, '/images/shoes/m/joma-top-flex-2602-in-1.webp'),
('SP068', 'SIZE41', 'WHITE', 'SP068-WHI-41', 13, 1650000, 1020000, '/images/shoes/m/joma-top-flex-2602-in-1.webp'),
('SP068', 'SIZE42', 'WHITE', 'SP068-WHI-42', 19, 1650000, 1020000, '/images/shoes/m/joma-top-flex-2602-in-1.webp'),
('SP068', 'SIZE43', 'WHITE', 'SP068-WHI-43', 33, 1650000, 1020000, '/images/shoes/m/joma-top-flex-2602-in-1.webp'),
('SP069', 'SIZE40', 'WHITE', 'SP069-WHI-40', 9, 1690000, 1050000, '/images/shoes/m/asics-ds-light-club-tf-1.webp'),
('SP069', 'SIZE41', 'WHITE', 'SP069-WHI-41', 11, 1690000, 1050000, '/images/shoes/m/asics-ds-light-club-tf-1.webp'),
('SP069', 'SIZE42', 'WHITE', 'SP069-WHI-42', 33, 1690000, 1050000, '/images/shoes/m/asics-ds-light-club-tf-1.webp'),
('SP069', 'SIZE43', 'WHITE', 'SP069-WHI-43', 11, 1690000, 1050000, '/images/shoes/m/asics-ds-light-club-tf-1.webp'),
('SP070', 'SIZE40', 'YELLOW', 'SP070-YEL-40', 14, 990000, 610000, '/images/shoes/m/x-munich-prisma-25-verde-1.webp'),
('SP070', 'SIZE41', 'YELLOW', 'SP070-YEL-41', 28, 990000, 610000, '/images/shoes/m/x-munich-prisma-25-verde-1.webp'),
('SP070', 'SIZE42', 'YELLOW', 'SP070-YEL-42', 14, 990000, 610000, '/images/shoes/m/x-munich-prisma-25-verde-1.webp'),
('SP070', 'SIZE43', 'YELLOW', 'SP070-YEL-43', 28, 990000, 610000, '/images/shoes/m/x-munich-prisma-25-verde-1.webp'),
('SP071', 'SIZE40', 'WHITE', 'SP071-WHI-40', 15, 640000, 400000, '/images/shoes/m/kamito-artista-pro-tf-1.webp'),
('SP071', 'SIZE41', 'WHITE', 'SP071-WHI-41', 29, 640000, 400000, '/images/shoes/m/kamito-artista-pro-tf-1.webp'),
('SP071', 'SIZE42', 'WHITE', 'SP071-WHI-42', 19, 640000, 400000, '/images/shoes/m/kamito-artista-pro-tf-1.webp'),
('SP071', 'SIZE43', 'WHITE', 'SP071-WHI-43', 17, 640000, 400000, '/images/shoes/m/kamito-artista-pro-tf-1.webp'),
('SP071', 'SIZE40', 'RED', 'SP071-RED-40', 16, 640000, 400000, '/images/shoes/m/kamito-artista-pro-tf-3.webp'),
('SP071', 'SIZE41', 'RED', 'SP071-RED-41', 14, 640000, 400000, '/images/shoes/m/kamito-artista-pro-tf-3.webp'),
('SP071', 'SIZE42', 'RED', 'SP071-RED-42', 28, 640000, 400000, '/images/shoes/m/kamito-artista-pro-tf-3.webp'),
('SP071', 'SIZE43', 'RED', 'SP071-RED-43', 10, 640000, 400000, '/images/shoes/m/kamito-artista-pro-tf-3.webp'),
('SP072', 'SIZE40', 'BLACK', 'SP072-BLA-40', 11, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-1.webp'),
('SP072', 'SIZE41', 'BLACK', 'SP072-BLA-41', 25, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-1.webp'),
('SP072', 'SIZE42', 'BLACK', 'SP072-BLA-42', 35, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-1.webp'),
('SP072', 'SIZE43', 'BLACK', 'SP072-BLA-43', 21, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-1.webp'),
('SP072', 'SIZE40', 'YELLOW', 'SP072-YEL-40', 31, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-2.webp'),
('SP072', 'SIZE41', 'YELLOW', 'SP072-YEL-41', 29, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-2.webp'),
('SP072', 'SIZE42', 'YELLOW', 'SP072-YEL-42', 15, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-2.webp'),
('SP072', 'SIZE43', 'YELLOW', 'SP072-YEL-43', 17, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-2.webp'),
('SP072', 'SIZE40', 'RED', 'SP072-RED-40', 27, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-3.webp'),
('SP072', 'SIZE41', 'RED', 'SP072-RED-41', 33, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-3.webp'),
('SP072', 'SIZE42', 'RED', 'SP072-RED-42', 35, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-3.webp'),
('SP072', 'SIZE43', 'RED', 'SP072-RED-43', 29, 700000, 430000, '/images/shoes/m/zocker-winner-energy-gen-ii-3.webp'),
('SP073', 'SIZE40', 'YELLOW', 'SP073-YEL-40', 13, 2750000, 1700000, '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-1.webp'),
('SP073', 'SIZE41', 'YELLOW', 'SP073-YEL-41', 23, 2750000, 1700000, '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-1.webp'),
('SP073', 'SIZE42', 'YELLOW', 'SP073-YEL-42', 9, 2750000, 1700000, '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-1.webp'),
('SP073', 'SIZE43', 'YELLOW', 'SP073-YEL-43', 35, 2750000, 1700000, '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-1.webp'),
('SP073', 'SIZE40', 'WHITE', 'SP073-WHI-40', 26, 2750000, 1700000, '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-2.webp'),
('SP073', 'SIZE41', 'WHITE', 'SP073-WHI-41', 32, 2750000, 1700000, '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-2.webp'),
('SP073', 'SIZE42', 'WHITE', 'SP073-WHI-42', 22, 2750000, 1700000, '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-2.webp'),
('SP073', 'SIZE43', 'WHITE', 'SP073-WHI-43', 28, 2750000, 1700000, '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-2.webp'),
('SP074', 'SIZE40', 'MINT', 'SP074-MIN-40', 27, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-1.webp'),
('SP074', 'SIZE41', 'MINT', 'SP074-MIN-41', 29, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-1.webp'),
('SP074', 'SIZE42', 'MINT', 'SP074-MIN-42', 35, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-1.webp'),
('SP074', 'SIZE43', 'MINT', 'SP074-MIN-43', 9, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-1.webp'),
('SP074', 'SIZE40', 'BLACK', 'SP074-BLA-40', 28, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-2.webp'),
('SP074', 'SIZE41', 'BLACK', 'SP074-BLA-41', 22, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-2.webp'),
('SP074', 'SIZE42', 'BLACK', 'SP074-BLA-42', 8, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-2.webp'),
('SP074', 'SIZE43', 'BLACK', 'SP074-BLA-43', 34, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-2.webp'),
('SP074', 'SIZE40', 'WHITE', 'SP074-WHI-40', 35, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-3.webp'),
('SP074', 'SIZE41', 'WHITE', 'SP074-WHI-41', 25, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-3.webp'),
('SP074', 'SIZE42', 'WHITE', 'SP074-WHI-42', 11, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-3.webp'),
('SP074', 'SIZE43', 'WHITE', 'SP074-WHI-43', 33, 2350000, 1460000, '/images/shoes/m/adidas-f50-hyperfast-league-tf-3.webp'),
('SP075', 'SIZE40', 'WHITE', 'SP075-WHI-40', 13, 1490000, 920000, '/images/shoes/m/puma-ultra-match-tt-1.webp'),
('SP075', 'SIZE41', 'WHITE', 'SP075-WHI-41', 27, 1490000, 920000, '/images/shoes/m/puma-ultra-match-tt-1.webp'),
('SP075', 'SIZE42', 'WHITE', 'SP075-WHI-42', 25, 1490000, 920000, '/images/shoes/m/puma-ultra-match-tt-1.webp'),
('SP075', 'SIZE43', 'WHITE', 'SP075-WHI-43', 19, 1490000, 920000, '/images/shoes/m/puma-ultra-match-tt-1.webp'),
('SP075', 'SIZE40', 'ORANGE', 'SP075-ORA-40', 31, 1490000, 920000, '/images/shoes/m/puma-ultra-match-tt-2.webp'),
('SP075', 'SIZE41', 'ORANGE', 'SP075-ORA-41', 29, 1490000, 920000, '/images/shoes/m/puma-ultra-match-tt-2.webp'),
('SP075', 'SIZE42', 'ORANGE', 'SP075-ORA-42', 27, 1490000, 920000, '/images/shoes/m/puma-ultra-match-tt-2.webp'),
('SP075', 'SIZE43', 'ORANGE', 'SP075-ORA-43', 13, 1490000, 920000, '/images/shoes/m/puma-ultra-match-tt-2.webp'),
('SP076', 'SIZE40', 'BLUE', 'SP076-BLU-40', 9, 4500000, 2790000, '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-1.webp'),
('SP076', 'SIZE41', 'BLUE', 'SP076-BLU-41', 35, 4500000, 2790000, '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-1.webp'),
('SP076', 'SIZE42', 'BLUE', 'SP076-BLU-42', 21, 4500000, 2790000, '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-1.webp'),
('SP076', 'SIZE43', 'BLUE', 'SP076-BLU-43', 35, 4500000, 2790000, '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-1.webp'),
('SP076', 'SIZE40', 'WHITE', 'SP076-WHI-40', 14, 4500000, 2790000, '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-2.webp'),
('SP076', 'SIZE41', 'WHITE', 'SP076-WHI-41', 16, 4500000, 2790000, '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-2.webp'),
('SP076', 'SIZE42', 'WHITE', 'SP076-WHI-42', 14, 4500000, 2790000, '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-2.webp'),
('SP076', 'SIZE43', 'WHITE', 'SP076-WHI-43', 24, 4500000, 2790000, '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-2.webp'),
('SP077', 'SIZE40', 'WHITE', 'SP077-WHI-40', 20, 2280000, 1410000, '/images/shoes/m/kelme-flash-6-0-4-tf-1.webp'),
('SP077', 'SIZE41', 'WHITE', 'SP077-WHI-41', 18, 2280000, 1410000, '/images/shoes/m/kelme-flash-6-0-4-tf-1.webp'),
('SP077', 'SIZE42', 'WHITE', 'SP077-WHI-42', 12, 2280000, 1410000, '/images/shoes/m/kelme-flash-6-0-4-tf-1.webp'),
('SP077', 'SIZE43', 'WHITE', 'SP077-WHI-43', 34, 2280000, 1410000, '/images/shoes/m/kelme-flash-6-0-4-tf-1.webp'),
('SP077', 'SIZE40', 'MINT', 'SP077-MIN-40', 12, 2280000, 1410000, '/images/shoes/m/kelme-flash-6-0-4-tf-2.webp'),
('SP077', 'SIZE41', 'MINT', 'SP077-MIN-41', 18, 2280000, 1410000, '/images/shoes/m/kelme-flash-6-0-4-tf-2.webp'),
('SP077', 'SIZE42', 'MINT', 'SP077-MIN-42', 8, 2280000, 1410000, '/images/shoes/m/kelme-flash-6-0-4-tf-2.webp'),
('SP077', 'SIZE43', 'MINT', 'SP077-MIN-43', 26, 2280000, 1410000, '/images/shoes/m/kelme-flash-6-0-4-tf-2.webp'),
('SP078', 'SIZE40', 'WHITE', 'SP078-WHI-40', 32, 1750000, 1080000, '/images/shoes/m/joma-top-flex-rebound-in-2632-1.webp'),
('SP078', 'SIZE41', 'WHITE', 'SP078-WHI-41', 30, 1750000, 1080000, '/images/shoes/m/joma-top-flex-rebound-in-2632-1.webp'),
('SP078', 'SIZE42', 'WHITE', 'SP078-WHI-42', 24, 1750000, 1080000, '/images/shoes/m/joma-top-flex-rebound-in-2632-1.webp'),
('SP078', 'SIZE43', 'WHITE', 'SP078-WHI-43', 26, 1750000, 1080000, '/images/shoes/m/joma-top-flex-rebound-in-2632-1.webp'),
('SP079', 'SIZE40', 'WHITE', 'SP079-WHI-40', 30, 1650000, 1020000, '/images/shoes/m/asics-calcetto-wd-9-ic-1.webp'),
('SP079', 'SIZE41', 'WHITE', 'SP079-WHI-41', 20, 1650000, 1020000, '/images/shoes/m/asics-calcetto-wd-9-ic-1.webp'),
('SP079', 'SIZE42', 'WHITE', 'SP079-WHI-42', 18, 1650000, 1020000, '/images/shoes/m/asics-calcetto-wd-9-ic-1.webp'),
('SP079', 'SIZE43', 'WHITE', 'SP079-WHI-43', 8, 1650000, 1020000, '/images/shoes/m/asics-calcetto-wd-9-ic-1.webp'),
('SP080', 'SIZE40', 'YELLOW', 'SP080-YEL-40', 31, 990000, 610000, '/images/shoes/m/x-munich-prisma-23-amarillo-1.webp'),
('SP080', 'SIZE41', 'YELLOW', 'SP080-YEL-41', 25, 990000, 610000, '/images/shoes/m/x-munich-prisma-23-amarillo-1.webp'),
('SP080', 'SIZE42', 'YELLOW', 'SP080-YEL-42', 19, 990000, 610000, '/images/shoes/m/x-munich-prisma-23-amarillo-1.webp'),
('SP080', 'SIZE43', 'YELLOW', 'SP080-YEL-43', 21, 990000, 610000, '/images/shoes/m/x-munich-prisma-23-amarillo-1.webp'),
('SP081', 'SIZE40', 'WHITE', 'SP081-WHI-40', 34, 1600000, 990000, '/images/shoes/m/kamito-artista-2-kl-tf-classic-1.webp'),
('SP081', 'SIZE41', 'WHITE', 'SP081-WHI-41', 12, 1600000, 990000, '/images/shoes/m/kamito-artista-2-kl-tf-classic-1.webp'),
('SP081', 'SIZE42', 'WHITE', 'SP081-WHI-42', 22, 1600000, 990000, '/images/shoes/m/kamito-artista-2-kl-tf-classic-1.webp'),
('SP081', 'SIZE43', 'WHITE', 'SP081-WHI-43', 20, 1600000, 990000, '/images/shoes/m/kamito-artista-2-kl-tf-classic-1.webp'),
('SP081', 'SIZE40', 'MINT', 'SP081-MIN-40', 10, 1600000, 990000, '/images/shoes/m/kamito-artista-2-kl-tf-classic-2.webp'),
('SP081', 'SIZE41', 'MINT', 'SP081-MIN-41', 16, 1600000, 990000, '/images/shoes/m/kamito-artista-2-kl-tf-classic-2.webp'),
('SP081', 'SIZE42', 'MINT', 'SP081-MIN-42', 30, 1600000, 990000, '/images/shoes/m/kamito-artista-2-kl-tf-classic-2.webp'),
('SP081', 'SIZE43', 'MINT', 'SP081-MIN-43', 16, 1600000, 990000, '/images/shoes/m/kamito-artista-2-kl-tf-classic-2.webp'),
('SP082', 'SIZE40', 'ORANGE', 'SP082-ORA-40', 31, 660000, 410000, '/images/shoes/m/zocker-winner-energy-1.webp'),
('SP082', 'SIZE41', 'ORANGE', 'SP082-ORA-41', 33, 660000, 410000, '/images/shoes/m/zocker-winner-energy-1.webp'),
('SP082', 'SIZE42', 'ORANGE', 'SP082-ORA-42', 19, 660000, 410000, '/images/shoes/m/zocker-winner-energy-1.webp'),
('SP082', 'SIZE43', 'ORANGE', 'SP082-ORA-43', 33, 660000, 410000, '/images/shoes/m/zocker-winner-energy-1.webp'),
('SP082', 'SIZE40', 'BLUE', 'SP082-BLU-40', 10, 660000, 410000, '/images/shoes/m/zocker-winner-energy-2.webp'),
('SP082', 'SIZE41', 'BLUE', 'SP082-BLU-41', 8, 660000, 410000, '/images/shoes/m/zocker-winner-energy-2.webp'),
('SP082', 'SIZE42', 'BLUE', 'SP082-BLU-42', 34, 660000, 410000, '/images/shoes/m/zocker-winner-energy-2.webp'),
('SP082', 'SIZE43', 'BLUE', 'SP082-BLU-43', 16, 660000, 410000, '/images/shoes/m/zocker-winner-energy-2.webp'),
('SP082', 'SIZE40', 'RED', 'SP082-RED-40', 10, 660000, 410000, '/images/shoes/m/zocker-winner-energy-3.webp'),
('SP082', 'SIZE41', 'RED', 'SP082-RED-41', 8, 660000, 410000, '/images/shoes/m/zocker-winner-energy-3.webp'),
('SP082', 'SIZE42', 'RED', 'SP082-RED-42', 18, 660000, 410000, '/images/shoes/m/zocker-winner-energy-3.webp'),
('SP082', 'SIZE43', 'RED', 'SP082-RED-43', 8, 660000, 410000, '/images/shoes/m/zocker-winner-energy-3.webp'),
('SP083', 'SIZE40', 'RED', 'SP083-RED-40', 16, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-1.webp'),
('SP083', 'SIZE41', 'RED', 'SP083-RED-41', 26, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-1.webp'),
('SP083', 'SIZE42', 'RED', 'SP083-RED-42', 32, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-1.webp'),
('SP083', 'SIZE43', 'RED', 'SP083-RED-43', 18, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-1.webp'),
('SP083', 'SIZE40', 'BLACK', 'SP083-BLA-40', 16, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-2.webp'),
('SP083', 'SIZE41', 'BLACK', 'SP083-BLA-41', 10, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-2.webp'),
('SP083', 'SIZE42', 'BLACK', 'SP083-BLA-42', 16, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-2.webp'),
('SP083', 'SIZE43', 'BLACK', 'SP083-BLA-43', 26, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-2.webp'),
('SP083', 'SIZE40', 'WHITE', 'SP083-WHI-40', 27, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-3.webp'),
('SP083', 'SIZE41', 'WHITE', 'SP083-WHI-41', 21, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-3.webp'),
('SP083', 'SIZE42', 'WHITE', 'SP083-WHI-42', 15, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-3.webp'),
('SP083', 'SIZE43', 'WHITE', 'SP083-WHI-43', 25, 3300000, 2050000, '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-3.webp'),
('SP084', 'SIZE40', 'BEIGE', 'SP084-BEI-40', 31, 1020000, 630000, '/images/shoes/m/anta-kt-bm-1.webp'),
('SP084', 'SIZE41', 'BEIGE', 'SP084-BEI-41', 25, 1020000, 630000, '/images/shoes/m/anta-kt-bm-1.webp'),
('SP084', 'SIZE42', 'BEIGE', 'SP084-BEI-42', 31, 1020000, 630000, '/images/shoes/m/anta-kt-bm-1.webp'),
('SP084', 'SIZE43', 'BEIGE', 'SP084-BEI-43', 33, 1020000, 630000, '/images/shoes/m/anta-kt-bm-1.webp'),
('SP084', 'SIZE40', 'WHITE', 'SP084-WHI-40', 10, 1020000, 630000, '/images/shoes/m/anta-kt-bm-3.webp'),
('SP084', 'SIZE41', 'WHITE', 'SP084-WHI-41', 24, 1020000, 630000, '/images/shoes/m/anta-kt-bm-3.webp'),
('SP084', 'SIZE42', 'WHITE', 'SP084-WHI-42', 26, 1020000, 630000, '/images/shoes/m/anta-kt-bm-3.webp'),
('SP084', 'SIZE43', 'WHITE', 'SP084-WHI-43', 16, 1020000, 630000, '/images/shoes/m/anta-kt-bm-3.webp'),
('SP085', 'SIZE40', 'YELLOW', 'SP085-YEL-40', 31, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-1.webp'),
('SP085', 'SIZE41', 'YELLOW', 'SP085-YEL-41', 21, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-1.webp'),
('SP085', 'SIZE42', 'YELLOW', 'SP085-YEL-42', 23, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-1.webp'),
('SP085', 'SIZE43', 'YELLOW', 'SP085-YEL-43', 29, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-1.webp'),
('SP085', 'SIZE40', 'PINK', 'SP085-PIN-40', 25, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-2.webp'),
('SP085', 'SIZE41', 'PINK', 'SP085-PIN-41', 19, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-2.webp'),
('SP085', 'SIZE42', 'PINK', 'SP085-PIN-42', 9, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-2.webp'),
('SP085', 'SIZE43', 'PINK', 'SP085-PIN-43', 15, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-2.webp'),
('SP085', 'SIZE40', 'BLACK', 'SP085-BLA-40', 27, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-3.webp'),
('SP085', 'SIZE41', 'BLACK', 'SP085-BLA-41', 17, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-3.webp'),
('SP085', 'SIZE42', 'BLACK', 'SP085-BLA-42', 11, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-3.webp'),
('SP085', 'SIZE43', 'BLACK', 'SP085-BLA-43', 17, 1420000, 880000, '/images/shoes/m/li-ning-abfv025-3.webp'),
('SP086', 'SIZE40', 'YELLOW', 'SP086-YEL-40', 32, 2750000, 1700000, '/images/shoes/m/361-zen-viii-1.webp'),
('SP086', 'SIZE41', 'YELLOW', 'SP086-YEL-41', 22, 2750000, 1700000, '/images/shoes/m/361-zen-viii-1.webp'),
('SP086', 'SIZE42', 'YELLOW', 'SP086-YEL-42', 12, 2750000, 1700000, '/images/shoes/m/361-zen-viii-1.webp'),
('SP086', 'SIZE43', 'YELLOW', 'SP086-YEL-43', 26, 2750000, 1700000, '/images/shoes/m/361-zen-viii-1.webp'),
('SP086', 'SIZE40', 'PINK', 'SP086-PIN-40', 14, 2750000, 1700000, '/images/shoes/m/361-zen-viii-2.webp'),
('SP086', 'SIZE41', 'PINK', 'SP086-PIN-41', 12, 2750000, 1700000, '/images/shoes/m/361-zen-viii-2.webp'),
('SP086', 'SIZE42', 'PINK', 'SP086-PIN-42', 30, 2750000, 1700000, '/images/shoes/m/361-zen-viii-2.webp'),
('SP086', 'SIZE43', 'PINK', 'SP086-PIN-43', 24, 2750000, 1700000, '/images/shoes/m/361-zen-viii-2.webp'),
('SP086', 'SIZE40', 'BLACK', 'SP086-BLA-40', 24, 2750000, 1700000, '/images/shoes/m/361-zen-viii-3.webp'),
('SP086', 'SIZE41', 'BLACK', 'SP086-BLA-41', 26, 2750000, 1700000, '/images/shoes/m/361-zen-viii-3.webp'),
('SP086', 'SIZE42', 'BLACK', 'SP086-BLA-42', 8, 2750000, 1700000, '/images/shoes/m/361-zen-viii-3.webp'),
('SP086', 'SIZE43', 'BLACK', 'SP086-BLA-43', 10, 2750000, 1700000, '/images/shoes/m/361-zen-viii-3.webp'),
('SP087', 'SIZE40', 'PINK', 'SP087-PIN-40', 8, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-1.webp'),
('SP087', 'SIZE41', 'PINK', 'SP087-PIN-41', 18, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-1.webp'),
('SP087', 'SIZE42', 'PINK', 'SP087-PIN-42', 12, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-1.webp'),
('SP087', 'SIZE43', 'PINK', 'SP087-PIN-43', 30, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-1.webp'),
('SP087', 'SIZE40', 'GRAY', 'SP087-GRA-40', 30, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-2.webp'),
('SP087', 'SIZE41', 'GRAY', 'SP087-GRA-41', 16, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-2.webp'),
('SP087', 'SIZE42', 'GRAY', 'SP087-GRA-42', 18, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-2.webp'),
('SP087', 'SIZE43', 'GRAY', 'SP087-GRA-43', 28, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-2.webp'),
('SP087', 'SIZE40', 'WHITE', 'SP087-WHI-40', 9, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-3.webp'),
('SP087', 'SIZE41', 'WHITE', 'SP087-WHI-41', 35, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-3.webp'),
('SP087', 'SIZE42', 'WHITE', 'SP087-WHI-42', 33, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-3.webp'),
('SP087', 'SIZE43', 'WHITE', 'SP087-WHI-43', 19, 2000000, 1240000, '/images/shoes/m/rigorer-rebound-1-3.webp'),
('SP088', 'SIZE40', 'GREEN', 'SP088-GRE-40', 25, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-1.webp'),
('SP088', 'SIZE41', 'GREEN', 'SP088-GRE-41', 11, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-1.webp'),
('SP088', 'SIZE42', 'GREEN', 'SP088-GRE-42', 17, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-1.webp'),
('SP088', 'SIZE43', 'GREEN', 'SP088-GRE-43', 15, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-1.webp'),
('SP088', 'SIZE40', 'GRAY', 'SP088-GRA-40', 22, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-2.webp'),
('SP088', 'SIZE41', 'GRAY', 'SP088-GRA-41', 16, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-2.webp'),
('SP088', 'SIZE42', 'GRAY', 'SP088-GRA-42', 22, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-2.webp'),
('SP088', 'SIZE43', 'GRAY', 'SP088-GRA-43', 24, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-2.webp'),
('SP088', 'SIZE40', 'WHITE', 'SP088-WHI-40', 9, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-3.webp'),
('SP088', 'SIZE41', 'WHITE', 'SP088-WHI-41', 27, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-3.webp'),
('SP088', 'SIZE42', 'WHITE', 'SP088-WHI-42', 33, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-3.webp'),
('SP088', 'SIZE43', 'WHITE', 'SP088-WHI-43', 27, 2880000, 1790000, '/images/shoes/m/and1-attack-4-0-racer-se-3.webp'),
('SP089', 'SIZE40', 'WHITE', 'SP089-WHI-40', 15, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-1.webp'),
('SP089', 'SIZE41', 'WHITE', 'SP089-WHI-41', 29, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-1.webp'),
('SP089', 'SIZE42', 'WHITE', 'SP089-WHI-42', 15, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-1.webp'),
('SP089', 'SIZE43', 'WHITE', 'SP089-WHI-43', 17, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-1.webp'),
('SP089', 'SIZE40', 'BLACK', 'SP089-BLA-40', 28, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-2.webp'),
('SP089', 'SIZE41', 'BLACK', 'SP089-BLA-41', 14, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-2.webp'),
('SP089', 'SIZE42', 'BLACK', 'SP089-BLA-42', 12, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-2.webp'),
('SP089', 'SIZE43', 'BLACK', 'SP089-BLA-43', 14, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-2.webp'),
('SP089', 'SIZE40', 'ORANGE', 'SP089-ORA-40', 29, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-3.webp'),
('SP089', 'SIZE41', 'ORANGE', 'SP089-ORA-41', 15, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-3.webp'),
('SP089', 'SIZE42', 'ORANGE', 'SP089-ORA-42', 9, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-3.webp'),
('SP089', 'SIZE43', 'ORANGE', 'SP089-ORA-43', 19, 2960000, 1840000, '/images/shoes/m/anta-shock-wave-8-3.webp'),
('SP090', 'SIZE40', 'MINT', 'SP090-MIN-40', 11, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-1.webp'),
('SP090', 'SIZE41', 'MINT', 'SP090-MIN-41', 21, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-1.webp'),
('SP090', 'SIZE42', 'MINT', 'SP090-MIN-42', 23, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-1.webp'),
('SP090', 'SIZE43', 'MINT', 'SP090-MIN-43', 13, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-1.webp'),
('SP090', 'SIZE40', 'BLACK', 'SP090-BLA-40', 16, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-2.webp'),
('SP090', 'SIZE41', 'BLACK', 'SP090-BLA-41', 14, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-2.webp'),
('SP090', 'SIZE42', 'BLACK', 'SP090-BLA-42', 20, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-2.webp'),
('SP090', 'SIZE43', 'BLACK', 'SP090-BLA-43', 10, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-2.webp'),
('SP090', 'SIZE40', 'PINK', 'SP090-PIN-40', 26, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-3.webp'),
('SP090', 'SIZE41', 'PINK', 'SP090-PIN-41', 32, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-3.webp'),
('SP090', 'SIZE42', 'PINK', 'SP090-PIN-42', 34, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-3.webp'),
('SP090', 'SIZE43', 'PINK', 'SP090-PIN-43', 16, 3980000, 2470000, '/images/shoes/m/li-ning-way-of-wade-11-3.webp'),
('SP091', 'SIZE40', 'BLACK', 'SP091-BLA-40', 14, 3250000, 2020000, '/images/shoes/m/361-joker-2-1.webp'),
('SP091', 'SIZE41', 'BLACK', 'SP091-BLA-41', 8, 3250000, 2020000, '/images/shoes/m/361-joker-2-1.webp'),
('SP091', 'SIZE42', 'BLACK', 'SP091-BLA-42', 14, 3250000, 2020000, '/images/shoes/m/361-joker-2-1.webp'),
('SP091', 'SIZE43', 'BLACK', 'SP091-BLA-43', 16, 3250000, 2020000, '/images/shoes/m/361-joker-2-1.webp'),
('SP091', 'SIZE40', 'WHITE', 'SP091-WHI-40', 21, 3250000, 2020000, '/images/shoes/m/361-joker-2-2.webp'),
('SP091', 'SIZE41', 'WHITE', 'SP091-WHI-41', 27, 3250000, 2020000, '/images/shoes/m/361-joker-2-2.webp'),
('SP091', 'SIZE42', 'WHITE', 'SP091-WHI-42', 9, 3250000, 2020000, '/images/shoes/m/361-joker-2-2.webp'),
('SP091', 'SIZE43', 'WHITE', 'SP091-WHI-43', 15, 3250000, 2020000, '/images/shoes/m/361-joker-2-2.webp'),
('SP091', 'SIZE40', 'MINT', 'SP091-MIN-40', 21, 3250000, 2020000, '/images/shoes/m/361-joker-2-3.webp'),
('SP091', 'SIZE41', 'MINT', 'SP091-MIN-41', 15, 3250000, 2020000, '/images/shoes/m/361-joker-2-3.webp'),
('SP091', 'SIZE42', 'MINT', 'SP091-MIN-42', 25, 3250000, 2020000, '/images/shoes/m/361-joker-2-3.webp'),
('SP091', 'SIZE43', 'MINT', 'SP091-MIN-43', 23, 3250000, 2020000, '/images/shoes/m/361-joker-2-3.webp'),
('SP092', 'SIZE40', 'GREEN', 'SP092-GRE-40', 22, 1250000, 780000, '/images/shoes/m/rigorer-bp1-1.webp'),
('SP092', 'SIZE41', 'GREEN', 'SP092-GRE-41', 20, 1250000, 780000, '/images/shoes/m/rigorer-bp1-1.webp'),
('SP092', 'SIZE42', 'GREEN', 'SP092-GRE-42', 18, 1250000, 780000, '/images/shoes/m/rigorer-bp1-1.webp'),
('SP092', 'SIZE43', 'GREEN', 'SP092-GRE-43', 8, 1250000, 780000, '/images/shoes/m/rigorer-bp1-1.webp'),
('SP092', 'SIZE40', 'GRAY', 'SP092-GRA-40', 25, 1250000, 780000, '/images/shoes/m/rigorer-bp1-2.webp'),
('SP092', 'SIZE41', 'GRAY', 'SP092-GRA-41', 19, 1250000, 780000, '/images/shoes/m/rigorer-bp1-2.webp'),
('SP092', 'SIZE42', 'GRAY', 'SP092-GRA-42', 17, 1250000, 780000, '/images/shoes/m/rigorer-bp1-2.webp'),
('SP092', 'SIZE43', 'GRAY', 'SP092-GRA-43', 11, 1250000, 780000, '/images/shoes/m/rigorer-bp1-2.webp'),
('SP092', 'SIZE40', 'RED', 'SP092-RED-40', 25, 1250000, 780000, '/images/shoes/m/rigorer-bp1-3.webp'),
('SP092', 'SIZE41', 'RED', 'SP092-RED-41', 19, 1250000, 780000, '/images/shoes/m/rigorer-bp1-3.webp'),
('SP092', 'SIZE42', 'RED', 'SP092-RED-42', 13, 1250000, 780000, '/images/shoes/m/rigorer-bp1-3.webp'),
('SP092', 'SIZE43', 'RED', 'SP092-RED-43', 31, 1250000, 780000, '/images/shoes/m/rigorer-bp1-3.webp'),
('SP093', 'SIZE40', 'PURPLE', 'SP093-PUR-40', 17, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-1.webp'),
('SP093', 'SIZE41', 'PURPLE', 'SP093-PUR-41', 19, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-1.webp'),
('SP093', 'SIZE42', 'PURPLE', 'SP093-PUR-42', 33, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-1.webp'),
('SP093', 'SIZE43', 'PURPLE', 'SP093-PUR-43', 11, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-1.webp'),
('SP093', 'SIZE40', 'WHITE', 'SP093-WHI-40', 12, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-2.webp'),
('SP093', 'SIZE41', 'WHITE', 'SP093-WHI-41', 34, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-2.webp'),
('SP093', 'SIZE42', 'WHITE', 'SP093-WHI-42', 8, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-2.webp'),
('SP093', 'SIZE43', 'WHITE', 'SP093-WHI-43', 10, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-2.webp'),
('SP093', 'SIZE40', 'BLACK', 'SP093-BLA-40', 35, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-3.webp'),
('SP093', 'SIZE41', 'BLACK', 'SP093-BLA-41', 33, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-3.webp'),
('SP093', 'SIZE42', 'BLACK', 'SP093-BLA-42', 11, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-3.webp'),
('SP093', 'SIZE43', 'BLACK', 'SP093-BLA-43', 9, 3500000, 2170000, '/images/shoes/m/and1-mad-game-pro-3.webp'),
('SP094', 'SIZE40', 'GRAY', 'SP094-GRA-40', 22, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-1.webp'),
('SP094', 'SIZE41', 'GRAY', 'SP094-GRA-41', 24, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-1.webp'),
('SP094', 'SIZE42', 'GRAY', 'SP094-GRA-42', 10, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-1.webp'),
('SP094', 'SIZE43', 'GRAY', 'SP094-GRA-43', 32, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-1.webp'),
('SP094', 'SIZE40', 'BEIGE', 'SP094-BEI-40', 8, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-2.webp'),
('SP094', 'SIZE41', 'BEIGE', 'SP094-BEI-41', 14, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-2.webp'),
('SP094', 'SIZE42', 'BEIGE', 'SP094-BEI-42', 20, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-2.webp'),
('SP094', 'SIZE43', 'BEIGE', 'SP094-BEI-43', 30, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-2.webp'),
('SP094', 'SIZE40', 'PINK', 'SP094-PIN-40', 28, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-3.webp'),
('SP094', 'SIZE41', 'PINK', 'SP094-PIN-41', 30, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-3.webp'),
('SP094', 'SIZE42', 'PINK', 'SP094-PIN-42', 16, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-3.webp'),
('SP094', 'SIZE43', 'PINK', 'SP094-PIN-43', 22, 1330000, 820000, '/images/shoes/m/anta-light-cavalry-10-3.webp'),
('SP095', 'SIZE40', 'ORANGE', 'SP095-ORA-40', 13, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-1.webp'),
('SP095', 'SIZE41', 'ORANGE', 'SP095-ORA-41', 35, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-1.webp'),
('SP095', 'SIZE42', 'ORANGE', 'SP095-ORA-42', 9, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-1.webp'),
('SP095', 'SIZE43', 'ORANGE', 'SP095-ORA-43', 11, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-1.webp'),
('SP095', 'SIZE40', 'RED', 'SP095-RED-40', 8, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-2.webp'),
('SP095', 'SIZE41', 'RED', 'SP095-RED-41', 18, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-2.webp'),
('SP095', 'SIZE42', 'RED', 'SP095-RED-42', 32, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-2.webp'),
('SP095', 'SIZE43', 'RED', 'SP095-RED-43', 34, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-2.webp'),
('SP095', 'SIZE40', 'GRAY', 'SP095-GRA-40', 16, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-3.webp'),
('SP095', 'SIZE41', 'GRAY', 'SP095-GRA-41', 30, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-3.webp'),
('SP095', 'SIZE42', 'GRAY', 'SP095-GRA-42', 8, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-3.webp'),
('SP095', 'SIZE43', 'GRAY', 'SP095-GRA-43', 26, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-3.webp'),
('SP096', 'SIZE40', 'RED', 'SP096-RED-40', 11, 1880000, 1170000, '/images/shoes/m/361-ag-6-1.webp'),
('SP096', 'SIZE41', 'RED', 'SP096-RED-41', 13, 1880000, 1170000, '/images/shoes/m/361-ag-6-1.webp'),
('SP096', 'SIZE42', 'RED', 'SP096-RED-42', 27, 1880000, 1170000, '/images/shoes/m/361-ag-6-1.webp'),
('SP096', 'SIZE43', 'RED', 'SP096-RED-43', 29, 1880000, 1170000, '/images/shoes/m/361-ag-6-1.webp'),
('SP096', 'SIZE40', 'MINT', 'SP096-MIN-40', 28, 1880000, 1170000, '/images/shoes/m/361-ag-6-2.webp'),
('SP096', 'SIZE41', 'MINT', 'SP096-MIN-41', 30, 1880000, 1170000, '/images/shoes/m/361-ag-6-2.webp'),
('SP096', 'SIZE42', 'MINT', 'SP096-MIN-42', 28, 1880000, 1170000, '/images/shoes/m/361-ag-6-2.webp'),
('SP096', 'SIZE43', 'MINT', 'SP096-MIN-43', 18, 1880000, 1170000, '/images/shoes/m/361-ag-6-2.webp'),
('SP096', 'SIZE40', 'PURPLE', 'SP096-PUR-40', 33, 1880000, 1170000, '/images/shoes/m/361-ag-6-3.webp'),
('SP096', 'SIZE41', 'PURPLE', 'SP096-PUR-41', 11, 1880000, 1170000, '/images/shoes/m/361-ag-6-3.webp'),
('SP096', 'SIZE42', 'PURPLE', 'SP096-PUR-42', 29, 1880000, 1170000, '/images/shoes/m/361-ag-6-3.webp'),
('SP096', 'SIZE43', 'PURPLE', 'SP096-PUR-43', 31, 1880000, 1170000, '/images/shoes/m/361-ag-6-3.webp'),
('SP097', 'SIZE40', 'WHITE', 'SP097-WHI-40', 22, 1250000, 780000, '/images/shoes/m/rigorer-ar-battle-2-1.webp'),
('SP097', 'SIZE41', 'WHITE', 'SP097-WHI-41', 12, 1250000, 780000, '/images/shoes/m/rigorer-ar-battle-2-1.webp'),
('SP097', 'SIZE42', 'WHITE', 'SP097-WHI-42', 18, 1250000, 780000, '/images/shoes/m/rigorer-ar-battle-2-1.webp'),
('SP097', 'SIZE43', 'WHITE', 'SP097-WHI-43', 16, 1250000, 780000, '/images/shoes/m/rigorer-ar-battle-2-1.webp'),
('SP097', 'SIZE40', 'BLACK', 'SP097-BLA-40', 17, 1250000, 780000, '/images/shoes/m/rigorer-ar-battle-2-2.webp'),
('SP097', 'SIZE41', 'BLACK', 'SP097-BLA-41', 35, 1250000, 780000, '/images/shoes/m/rigorer-ar-battle-2-2.webp'),
('SP097', 'SIZE42', 'BLACK', 'SP097-BLA-42', 17, 1250000, 780000, '/images/shoes/m/rigorer-ar-battle-2-2.webp'),
('SP097', 'SIZE43', 'BLACK', 'SP097-BLA-43', 31, 1250000, 780000, '/images/shoes/m/rigorer-ar-battle-2-2.webp'),
('SP098', 'SIZE40', 'BLACK', 'SP098-BLA-40', 33, 3000000, 1860000, '/images/shoes/m/and1-attack-4-0-1.webp'),
('SP098', 'SIZE41', 'BLACK', 'SP098-BLA-41', 11, 3000000, 1860000, '/images/shoes/m/and1-attack-4-0-1.webp'),
('SP098', 'SIZE42', 'BLACK', 'SP098-BLA-42', 21, 3000000, 1860000, '/images/shoes/m/and1-attack-4-0-1.webp'),
('SP098', 'SIZE43', 'BLACK', 'SP098-BLA-43', 35, 3000000, 1860000, '/images/shoes/m/and1-attack-4-0-1.webp'),
('SP098', 'SIZE40', 'GRAY', 'SP098-GRA-40', 33, 3000000, 1860000, '/images/shoes/m/and1-attack-4-0-2.webp'),
('SP098', 'SIZE41', 'GRAY', 'SP098-GRA-41', 35, 3000000, 1860000, '/images/shoes/m/and1-attack-4-0-2.webp'),
('SP098', 'SIZE42', 'GRAY', 'SP098-GRA-42', 33, 3000000, 1860000, '/images/shoes/m/and1-attack-4-0-2.webp'),
('SP098', 'SIZE43', 'GRAY', 'SP098-GRA-43', 35, 3000000, 1860000, '/images/shoes/m/and1-attack-4-0-2.webp'),
('SP099', 'SIZE40', 'BLACK', 'SP099-BLA-40', 27, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-1.webp'),
('SP099', 'SIZE41', 'BLACK', 'SP099-BLA-41', 25, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-1.webp'),
('SP099', 'SIZE42', 'BLACK', 'SP099-BLA-42', 15, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-1.webp'),
('SP099', 'SIZE43', 'BLACK', 'SP099-BLA-43', 13, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-1.webp'),
('SP099', 'SIZE40', 'PURPLE', 'SP099-PUR-40', 29, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-2.webp'),
('SP099', 'SIZE41', 'PURPLE', 'SP099-PUR-41', 35, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-2.webp'),
('SP099', 'SIZE42', 'PURPLE', 'SP099-PUR-42', 29, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-2.webp'),
('SP099', 'SIZE43', 'PURPLE', 'SP099-PUR-43', 11, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-2.webp'),
('SP099', 'SIZE40', 'ORANGE', 'SP099-ORA-40', 34, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-3.webp'),
('SP099', 'SIZE41', 'ORANGE', 'SP099-ORA-41', 28, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-3.webp'),
('SP099', 'SIZE42', 'ORANGE', 'SP099-ORA-42', 22, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-3.webp'),
('SP099', 'SIZE43', 'ORANGE', 'SP099-ORA-43', 32, 2400000, 1490000, '/images/shoes/m/anta-shock-wave-7-0-pro-3.webp'),
('SP100', 'SIZE40', 'RED', 'SP100-RED-40', 17, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-1.webp'),
('SP100', 'SIZE41', 'RED', 'SP100-RED-41', 27, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-1.webp'),
('SP100', 'SIZE42', 'RED', 'SP100-RED-42', 13, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-1.webp'),
('SP100', 'SIZE43', 'RED', 'SP100-RED-43', 23, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-1.webp'),
('SP100', 'SIZE40', 'GREEN', 'SP100-GRE-40', 22, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-2.webp'),
('SP100', 'SIZE41', 'GREEN', 'SP100-GRE-41', 32, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-2.webp'),
('SP100', 'SIZE42', 'GREEN', 'SP100-GRE-42', 26, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-2.webp'),
('SP100', 'SIZE43', 'GREEN', 'SP100-GRE-43', 24, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-2.webp'),
('SP100', 'SIZE40', 'BLACK', 'SP100-BLA-40', 25, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-3.webp'),
('SP100', 'SIZE41', 'BLACK', 'SP100-BLA-41', 31, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-3.webp'),
('SP100', 'SIZE42', 'BLACK', 'SP100-BLA-42', 29, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-3.webp'),
('SP100', 'SIZE43', 'BLACK', 'SP100-BLA-43', 19, 3980000, 2470000, '/images/shoes/m/li-ning-wade-808-6-ultra-fear-3.webp'),
('SP101', 'SIZE40', 'PURPLE', 'SP101-PUR-40', 13, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-1.webp'),
('SP101', 'SIZE41', 'PURPLE', 'SP101-PUR-41', 27, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-1.webp'),
('SP101', 'SIZE42', 'PURPLE', 'SP101-PUR-42', 9, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-1.webp'),
('SP101', 'SIZE43', 'PURPLE', 'SP101-PUR-43', 31, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-1.webp'),
('SP101', 'SIZE40', 'BEIGE', 'SP101-BEI-40', 13, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-2.webp'),
('SP101', 'SIZE41', 'BEIGE', 'SP101-BEI-41', 19, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-2.webp'),
('SP101', 'SIZE42', 'BEIGE', 'SP101-BEI-42', 33, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-2.webp'),
('SP101', 'SIZE43', 'BEIGE', 'SP101-BEI-43', 23, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-2.webp')
) AS v(ma, size, mau, sku, ton, gia, gia_nhap, anh)
JOIN san_pham sp ON sp.ma_san_pham = v.ma
JOIN kich_co kc ON kc.ma_kich_co = v.size
JOIN mau_sac ms ON ms.ma_mau_sac = v.mau
ORDER BY v.sku;
GO

INSERT INTO san_pham_chi_tiet
(
    id_san_pham, id_kich_co, id_mau_sac, sku, so_luong_ton, don_gia, gia_nhap, ngay_du_kien_ra_mat, image_url, nguoi_tao
)
SELECT sp.id_san_pham, kc.id_kich_co, ms.id_mau_sac, v.sku, v.ton, v.gia, v.gia_nhap, '2026-03-01', v.anh, N'NV001'
FROM (VALUES
('SP101', 'SIZE40', 'BLACK', 'SP101-BLA-40', 15, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-3.webp'),
('SP101', 'SIZE41', 'BLACK', 'SP101-BLA-41', 29, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-3.webp'),
('SP101', 'SIZE42', 'BLACK', 'SP101-BLA-42', 27, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-3.webp'),
('SP101', 'SIZE43', 'BLACK', 'SP101-BLA-43', 17, 3220000, 2000000, '/images/shoes/m/361-nikola-jokic-joker-1-3.webp'),
('SP102', 'SIZE40', 'PINK', 'SP102-PIN-40', 18, 1250000, 780000, '/images/shoes/m/rigorer-ar1-1.webp'),
('SP102', 'SIZE41', 'PINK', 'SP102-PIN-41', 28, 1250000, 780000, '/images/shoes/m/rigorer-ar1-1.webp'),
('SP102', 'SIZE42', 'PINK', 'SP102-PIN-42', 34, 1250000, 780000, '/images/shoes/m/rigorer-ar1-1.webp'),
('SP102', 'SIZE43', 'PINK', 'SP102-PIN-43', 24, 1250000, 780000, '/images/shoes/m/rigorer-ar1-1.webp'),
('SP102', 'SIZE40', 'BLACK', 'SP102-BLA-40', 20, 1250000, 780000, '/images/shoes/m/rigorer-ar1-2.webp'),
('SP102', 'SIZE41', 'BLACK', 'SP102-BLA-41', 10, 1250000, 780000, '/images/shoes/m/rigorer-ar1-2.webp'),
('SP102', 'SIZE42', 'BLACK', 'SP102-BLA-42', 8, 1250000, 780000, '/images/shoes/m/rigorer-ar1-2.webp'),
('SP102', 'SIZE43', 'BLACK', 'SP102-BLA-43', 14, 1250000, 780000, '/images/shoes/m/rigorer-ar1-2.webp'),
('SP102', 'SIZE40', 'BLUE', 'SP102-BLU-40', 28, 1250000, 780000, '/images/shoes/m/rigorer-ar1-3.webp'),
('SP102', 'SIZE41', 'BLUE', 'SP102-BLU-41', 14, 1250000, 780000, '/images/shoes/m/rigorer-ar1-3.webp'),
('SP102', 'SIZE42', 'BLUE', 'SP102-BLU-42', 32, 1250000, 780000, '/images/shoes/m/rigorer-ar1-3.webp'),
('SP102', 'SIZE43', 'BLUE', 'SP102-BLU-43', 14, 1250000, 780000, '/images/shoes/m/rigorer-ar1-3.webp'),
('SP103', 'SIZE40', 'RED', 'SP103-RED-40', 34, 3380000, 2100000, '/images/shoes/m/and1-tai-chi-1.webp'),
('SP103', 'SIZE41', 'RED', 'SP103-RED-41', 8, 3380000, 2100000, '/images/shoes/m/and1-tai-chi-1.webp'),
('SP103', 'SIZE42', 'RED', 'SP103-RED-42', 10, 3380000, 2100000, '/images/shoes/m/and1-tai-chi-1.webp'),
('SP103', 'SIZE43', 'RED', 'SP103-RED-43', 32, 3380000, 2100000, '/images/shoes/m/and1-tai-chi-1.webp'),
('SP103', 'SIZE40', 'WHITE', 'SP103-WHI-40', 13, 3380000, 2100000, '/images/shoes/m/and1-tai-chi-2.webp'),
('SP103', 'SIZE41', 'WHITE', 'SP103-WHI-41', 27, 3380000, 2100000, '/images/shoes/m/and1-tai-chi-2.webp'),
('SP103', 'SIZE42', 'WHITE', 'SP103-WHI-42', 33, 3380000, 2100000, '/images/shoes/m/and1-tai-chi-2.webp'),
('SP103', 'SIZE43', 'WHITE', 'SP103-WHI-43', 23, 3380000, 2100000, '/images/shoes/m/and1-tai-chi-2.webp'),
('SP104', 'SIZE40', 'BEIGE', 'SP104-BEI-40', 29, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-1.webp'),
('SP104', 'SIZE41', 'BEIGE', 'SP104-BEI-41', 27, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-1.webp'),
('SP104', 'SIZE42', 'BEIGE', 'SP104-BEI-42', 21, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-1.webp'),
('SP104', 'SIZE43', 'BEIGE', 'SP104-BEI-43', 19, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-1.webp'),
('SP104', 'SIZE40', 'WHITE', 'SP104-WHI-40', 24, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-2.webp'),
('SP104', 'SIZE41', 'WHITE', 'SP104-WHI-41', 30, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-2.webp'),
('SP104', 'SIZE42', 'WHITE', 'SP104-WHI-42', 28, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-2.webp'),
('SP104', 'SIZE43', 'WHITE', 'SP104-WHI-43', 26, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-2.webp'),
('SP104', 'SIZE40', 'BLACK', 'SP104-BLA-40', 11, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-3.webp'),
('SP104', 'SIZE41', 'BLACK', 'SP104-BLA-41', 33, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-3.webp'),
('SP104', 'SIZE42', 'BLACK', 'SP104-BLA-42', 35, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-3.webp'),
('SP104', 'SIZE43', 'BLACK', 'SP104-BLA-43', 17, 1920000, 1190000, '/images/shoes/m/anta-kai-2-team-3.webp'),
('SP105', 'SIZE40', 'MINT', 'SP105-MIN-40', 14, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-1.webp'),
('SP105', 'SIZE41', 'MINT', 'SP105-MIN-41', 20, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-1.webp'),
('SP105', 'SIZE42', 'MINT', 'SP105-MIN-42', 10, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-1.webp'),
('SP105', 'SIZE43', 'MINT', 'SP105-MIN-43', 32, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-1.webp'),
('SP105', 'SIZE40', 'PINK', 'SP105-PIN-40', 11, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-2.webp'),
('SP105', 'SIZE41', 'PINK', 'SP105-PIN-41', 13, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-2.webp'),
('SP105', 'SIZE42', 'PINK', 'SP105-PIN-42', 23, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-2.webp'),
('SP105', 'SIZE43', 'PINK', 'SP105-PIN-43', 21, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-2.webp'),
('SP105', 'SIZE40', 'BLACK', 'SP105-BLA-40', 33, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-3.webp'),
('SP105', 'SIZE41', 'BLACK', 'SP105-BLA-41', 31, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-3.webp'),
('SP105', 'SIZE42', 'BLACK', 'SP105-BLA-42', 9, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-3.webp'),
('SP105', 'SIZE43', 'BLACK', 'SP105-BLA-43', 35, 2850000, 1770000, '/images/shoes/m/li-ning-wade-shadow-7-mismatch-3.webp'),
('SP106', 'SIZE40', 'WHITE', 'SP106-WHI-40', 25, 2480000, 1540000, '/images/shoes/m/361-shuffle-2-1.webp'),
('SP106', 'SIZE41', 'WHITE', 'SP106-WHI-41', 19, 2480000, 1540000, '/images/shoes/m/361-shuffle-2-1.webp'),
('SP106', 'SIZE42', 'WHITE', 'SP106-WHI-42', 17, 2480000, 1540000, '/images/shoes/m/361-shuffle-2-1.webp'),
('SP106', 'SIZE43', 'WHITE', 'SP106-WHI-43', 27, 2480000, 1540000, '/images/shoes/m/361-shuffle-2-1.webp'),
('SP106', 'SIZE40', 'BLACK', 'SP106-BLA-40', 26, 2480000, 1540000, '/images/shoes/m/361-shuffle-2-2.webp'),
('SP106', 'SIZE41', 'BLACK', 'SP106-BLA-41', 24, 2480000, 1540000, '/images/shoes/m/361-shuffle-2-2.webp'),
('SP106', 'SIZE42', 'BLACK', 'SP106-BLA-42', 18, 2480000, 1540000, '/images/shoes/m/361-shuffle-2-2.webp'),
('SP106', 'SIZE43', 'BLACK', 'SP106-BLA-43', 8, 2480000, 1540000, '/images/shoes/m/361-shuffle-2-2.webp'),
('SP107', 'SIZE38', 'WHITE', 'SP107-WHI-38', 18, 720000, 450000, '/images/shoes/m/biti-s-eros-1.webp'),
('SP107', 'SIZE39', 'WHITE', 'SP107-WHI-39', 16, 720000, 450000, '/images/shoes/m/biti-s-eros-1.webp'),
('SP107', 'SIZE40', 'WHITE', 'SP107-WHI-40', 15, 720000, 450000, '/images/shoes/m/biti-s-eros-1.webp'),
('SP107', 'SIZE41', 'WHITE', 'SP107-WHI-41', 25, 720000, 450000, '/images/shoes/m/biti-s-eros-1.webp'),
('SP107', 'SIZE38', 'GRAY', 'SP107-GRA-38', 17, 720000, 450000, '/images/shoes/m/biti-s-eros-2.webp'),
('SP107', 'SIZE39', 'GRAY', 'SP107-GRA-39', 31, 720000, 450000, '/images/shoes/m/biti-s-eros-2.webp'),
('SP107', 'SIZE40', 'GRAY', 'SP107-GRA-40', 8, 720000, 450000, '/images/shoes/m/biti-s-eros-2.webp'),
('SP107', 'SIZE41', 'GRAY', 'SP107-GRA-41', 30, 720000, 450000, '/images/shoes/m/biti-s-eros-2.webp'),
('SP107', 'SIZE38', 'PINK', 'SP107-PIN-38', 23, 720000, 450000, '/images/shoes/m/biti-s-eros-3.webp'),
('SP107', 'SIZE39', 'PINK', 'SP107-PIN-39', 29, 720000, 450000, '/images/shoes/m/biti-s-eros-3.webp'),
('SP107', 'SIZE40', 'PINK', 'SP107-PIN-40', 18, 720000, 450000, '/images/shoes/m/biti-s-eros-3.webp'),
('SP107', 'SIZE41', 'PINK', 'SP107-PIN-41', 20, 720000, 450000, '/images/shoes/m/biti-s-eros-3.webp'),
('SP108', 'SIZE38', 'BLACK', 'SP108-BLA-38', 13, 460000, 290000, '/images/shoes/m/kamito-novastep-1.webp'),
('SP108', 'SIZE39', 'BLACK', 'SP108-BLA-39', 31, 460000, 290000, '/images/shoes/m/kamito-novastep-1.webp'),
('SP108', 'SIZE40', 'BLACK', 'SP108-BLA-40', 24, 460000, 290000, '/images/shoes/m/kamito-novastep-1.webp'),
('SP108', 'SIZE41', 'BLACK', 'SP108-BLA-41', 22, 460000, 290000, '/images/shoes/m/kamito-novastep-1.webp'),
('SP108', 'SIZE38', 'WHITE', 'SP108-WHI-38', 34, 460000, 290000, '/images/shoes/m/kamito-novastep-2.webp'),
('SP108', 'SIZE39', 'WHITE', 'SP108-WHI-39', 24, 460000, 290000, '/images/shoes/m/kamito-novastep-2.webp'),
('SP108', 'SIZE40', 'WHITE', 'SP108-WHI-40', 11, 460000, 290000, '/images/shoes/m/kamito-novastep-2.webp'),
('SP108', 'SIZE41', 'WHITE', 'SP108-WHI-41', 9, 460000, 290000, '/images/shoes/m/kamito-novastep-2.webp'),
('SP109', 'SIZE38', 'NAVY', 'SP109-NAV-38', 11, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-1.webp'),
('SP109', 'SIZE39', 'NAVY', 'SP109-NAV-39', 33, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-1.webp'),
('SP109', 'SIZE40', 'NAVY', 'SP109-NAV-40', 10, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-1.webp'),
('SP109', 'SIZE41', 'NAVY', 'SP109-NAV-41', 16, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-1.webp'),
('SP109', 'SIZE38', 'BLACK', 'SP109-BLA-38', 11, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-2.webp'),
('SP109', 'SIZE39', 'BLACK', 'SP109-BLA-39', 25, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-2.webp'),
('SP109', 'SIZE40', 'BLACK', 'SP109-BLA-40', 26, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-2.webp'),
('SP109', 'SIZE41', 'BLACK', 'SP109-BLA-41', 32, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-2.webp'),
('SP109', 'SIZE38', 'WHITE', 'SP109-WHI-38', 16, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-3.webp'),
('SP109', 'SIZE39', 'WHITE', 'SP109-WHI-39', 10, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-3.webp'),
('SP109', 'SIZE40', 'WHITE', 'SP109-WHI-40', 17, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-3.webp'),
('SP109', 'SIZE41', 'WHITE', 'SP109-WHI-41', 31, 1450000, 900000, '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-3.webp'),
('SP110', 'SIZE38', 'BEIGE', 'SP110-BEI-38', 21, 1090000, 680000, '/images/shoes/m/vans-authentic-1.webp'),
('SP110', 'SIZE39', 'BEIGE', 'SP110-BEI-39', 11, 1090000, 680000, '/images/shoes/m/vans-authentic-1.webp'),
('SP110', 'SIZE40', 'BEIGE', 'SP110-BEI-40', 8, 1090000, 680000, '/images/shoes/m/vans-authentic-1.webp'),
('SP110', 'SIZE41', 'BEIGE', 'SP110-BEI-41', 18, 1090000, 680000, '/images/shoes/m/vans-authentic-1.webp'),
('SP110', 'SIZE38', 'BLACK', 'SP110-BLA-38', 23, 1090000, 680000, '/images/shoes/m/vans-authentic-2.webp'),
('SP110', 'SIZE39', 'BLACK', 'SP110-BLA-39', 21, 1090000, 680000, '/images/shoes/m/vans-authentic-2.webp'),
('SP110', 'SIZE40', 'BLACK', 'SP110-BLA-40', 10, 1090000, 680000, '/images/shoes/m/vans-authentic-2.webp'),
('SP110', 'SIZE41', 'BLACK', 'SP110-BLA-41', 28, 1090000, 680000, '/images/shoes/m/vans-authentic-2.webp'),
('SP111', 'SIZE38', 'WHITE', 'SP111-WHI-38', 22, 1000000, 620000, '/images/shoes/m/k-swiss-classic-pro-1.webp'),
('SP111', 'SIZE39', 'WHITE', 'SP111-WHI-39', 28, 1000000, 620000, '/images/shoes/m/k-swiss-classic-pro-1.webp'),
('SP111', 'SIZE40', 'WHITE', 'SP111-WHI-40', 23, 1000000, 620000, '/images/shoes/m/k-swiss-classic-pro-1.webp'),
('SP111', 'SIZE41', 'WHITE', 'SP111-WHI-41', 9, 1000000, 620000, '/images/shoes/m/k-swiss-classic-pro-1.webp'),
('SP111', 'SIZE38', 'BLUE', 'SP111-BLU-38', 17, 1000000, 620000, '/images/shoes/m/k-swiss-classic-pro-2.webp'),
('SP111', 'SIZE39', 'BLUE', 'SP111-BLU-39', 19, 1000000, 620000, '/images/shoes/m/k-swiss-classic-pro-2.webp'),
('SP111', 'SIZE40', 'BLUE', 'SP111-BLU-40', 12, 1000000, 620000, '/images/shoes/m/k-swiss-classic-pro-2.webp'),
('SP111', 'SIZE41', 'BLUE', 'SP111-BLU-41', 26, 1000000, 620000, '/images/shoes/m/k-swiss-classic-pro-2.webp'),
('SP112', 'SIZE38', 'WHITE', 'SP112-WHI-38', 17, 610000, 380000, '/images/shoes/m/biti-s-crewmate-1.webp'),
('SP112', 'SIZE39', 'WHITE', 'SP112-WHI-39', 27, 610000, 380000, '/images/shoes/m/biti-s-crewmate-1.webp'),
('SP112', 'SIZE40', 'WHITE', 'SP112-WHI-40', 32, 610000, 380000, '/images/shoes/m/biti-s-crewmate-1.webp'),
('SP112', 'SIZE41', 'WHITE', 'SP112-WHI-41', 30, 610000, 380000, '/images/shoes/m/biti-s-crewmate-1.webp'),
('SP112', 'SIZE38', 'RED', 'SP112-RED-38', 14, 610000, 380000, '/images/shoes/m/biti-s-crewmate-3.webp'),
('SP112', 'SIZE39', 'RED', 'SP112-RED-39', 20, 610000, 380000, '/images/shoes/m/biti-s-crewmate-3.webp'),
('SP112', 'SIZE40', 'RED', 'SP112-RED-40', 35, 610000, 380000, '/images/shoes/m/biti-s-crewmate-3.webp'),
('SP112', 'SIZE41', 'RED', 'SP112-RED-41', 25, 610000, 380000, '/images/shoes/m/biti-s-crewmate-3.webp'),
('SP113', 'SIZE38', 'BLUE', 'SP113-BLU-38', 8, 500000, 310000, '/images/shoes/m/kamito-ls01-1.webp'),
('SP113', 'SIZE39', 'BLUE', 'SP113-BLU-39', 26, 500000, 310000, '/images/shoes/m/kamito-ls01-1.webp'),
('SP113', 'SIZE40', 'BLUE', 'SP113-BLU-40', 13, 500000, 310000, '/images/shoes/m/kamito-ls01-1.webp'),
('SP113', 'SIZE41', 'BLUE', 'SP113-BLU-41', 15, 500000, 310000, '/images/shoes/m/kamito-ls01-1.webp'),
('SP113', 'SIZE38', 'RED', 'SP113-RED-38', 28, 500000, 310000, '/images/shoes/m/kamito-ls01-2.webp'),
('SP113', 'SIZE39', 'RED', 'SP113-RED-39', 30, 500000, 310000, '/images/shoes/m/kamito-ls01-2.webp'),
('SP113', 'SIZE40', 'RED', 'SP113-RED-40', 17, 500000, 310000, '/images/shoes/m/kamito-ls01-2.webp'),
('SP113', 'SIZE41', 'RED', 'SP113-RED-41', 35, 500000, 310000, '/images/shoes/m/kamito-ls01-2.webp'),
('SP114', 'SIZE38', 'WHITE', 'SP114-WHI-38', 14, 930000, 580000, '/images/shoes/m/converse-chuck-taylor-all-star-1.webp'),
('SP114', 'SIZE39', 'WHITE', 'SP114-WHI-39', 28, 930000, 580000, '/images/shoes/m/converse-chuck-taylor-all-star-1.webp'),
('SP114', 'SIZE40', 'WHITE', 'SP114-WHI-40', 11, 930000, 580000, '/images/shoes/m/converse-chuck-taylor-all-star-1.webp'),
('SP114', 'SIZE41', 'WHITE', 'SP114-WHI-41', 17, 930000, 580000, '/images/shoes/m/converse-chuck-taylor-all-star-1.webp'),
('SP114', 'SIZE38', 'BLACK', 'SP114-BLA-38', 9, 930000, 580000, '/images/shoes/m/converse-chuck-taylor-all-star-2.webp'),
('SP114', 'SIZE39', 'BLACK', 'SP114-BLA-39', 31, 930000, 580000, '/images/shoes/m/converse-chuck-taylor-all-star-2.webp'),
('SP114', 'SIZE40', 'BLACK', 'SP114-BLA-40', 24, 930000, 580000, '/images/shoes/m/converse-chuck-taylor-all-star-2.webp'),
('SP114', 'SIZE41', 'BLACK', 'SP114-BLA-41', 14, 930000, 580000, '/images/shoes/m/converse-chuck-taylor-all-star-2.webp'),
('SP115', 'SIZE38', 'WHITE', 'SP115-WHI-38', 12, 1090000, 680000, '/images/shoes/m/vans-slip-on-1.webp'),
('SP115', 'SIZE39', 'WHITE', 'SP115-WHI-39', 14, 1090000, 680000, '/images/shoes/m/vans-slip-on-1.webp'),
('SP115', 'SIZE40', 'WHITE', 'SP115-WHI-40', 33, 1090000, 680000, '/images/shoes/m/vans-slip-on-1.webp'),
('SP115', 'SIZE41', 'WHITE', 'SP115-WHI-41', 15, 1090000, 680000, '/images/shoes/m/vans-slip-on-1.webp'),
('SP115', 'SIZE38', 'BLACK', 'SP115-BLA-38', 35, 1090000, 680000, '/images/shoes/m/vans-slip-on-3.webp'),
('SP115', 'SIZE39', 'BLACK', 'SP115-BLA-39', 13, 1090000, 680000, '/images/shoes/m/vans-slip-on-3.webp'),
('SP115', 'SIZE40', 'BLACK', 'SP115-BLA-40', 30, 1090000, 680000, '/images/shoes/m/vans-slip-on-3.webp'),
('SP115', 'SIZE41', 'BLACK', 'SP115-BLA-41', 12, 1090000, 680000, '/images/shoes/m/vans-slip-on-3.webp'),
('SP116', 'SIZE38', 'WHITE', 'SP116-WHI-38', 23, 1880000, 1170000, '/images/shoes/m/k-swiss-classic-vn-1.webp'),
('SP116', 'SIZE39', 'WHITE', 'SP116-WHI-39', 17, 1880000, 1170000, '/images/shoes/m/k-swiss-classic-vn-1.webp'),
('SP116', 'SIZE40', 'WHITE', 'SP116-WHI-40', 10, 1880000, 1170000, '/images/shoes/m/k-swiss-classic-vn-1.webp'),
('SP116', 'SIZE41', 'WHITE', 'SP116-WHI-41', 32, 1880000, 1170000, '/images/shoes/m/k-swiss-classic-vn-1.webp'),
('SP116', 'SIZE38', 'GREEN', 'SP116-GRE-38', 31, 1880000, 1170000, '/images/shoes/m/k-swiss-classic-vn-3.webp'),
('SP116', 'SIZE39', 'GREEN', 'SP116-GRE-39', 13, 1880000, 1170000, '/images/shoes/m/k-swiss-classic-vn-3.webp'),
('SP116', 'SIZE40', 'GREEN', 'SP116-GRE-40', 26, 1880000, 1170000, '/images/shoes/m/k-swiss-classic-vn-3.webp'),
('SP116', 'SIZE41', 'GREEN', 'SP116-GRE-41', 32, 1880000, 1170000, '/images/shoes/m/k-swiss-classic-vn-3.webp'),
('SP117', 'SIZE38', 'PINK', 'SP117-PIN-38', 28, 600000, 370000, '/images/shoes/m/biti-s-soulmate-1.webp'),
('SP117', 'SIZE39', 'PINK', 'SP117-PIN-39', 18, 600000, 370000, '/images/shoes/m/biti-s-soulmate-1.webp'),
('SP117', 'SIZE40', 'PINK', 'SP117-PIN-40', 21, 600000, 370000, '/images/shoes/m/biti-s-soulmate-1.webp'),
('SP117', 'SIZE41', 'PINK', 'SP117-PIN-41', 27, 600000, 370000, '/images/shoes/m/biti-s-soulmate-1.webp'),
('SP117', 'SIZE38', 'WHITE', 'SP117-WHI-38', 17, 600000, 370000, '/images/shoes/m/biti-s-soulmate-2.webp'),
('SP117', 'SIZE39', 'WHITE', 'SP117-WHI-39', 35, 600000, 370000, '/images/shoes/m/biti-s-soulmate-2.webp'),
('SP117', 'SIZE40', 'WHITE', 'SP117-WHI-40', 8, 600000, 370000, '/images/shoes/m/biti-s-soulmate-2.webp'),
('SP117', 'SIZE41', 'WHITE', 'SP117-WHI-41', 26, 600000, 370000, '/images/shoes/m/biti-s-soulmate-2.webp'),
('SP117', 'SIZE38', 'BROWN', 'SP117-BRO-38', 14, 600000, 370000, '/images/shoes/m/biti-s-soulmate-3.webp'),
('SP117', 'SIZE39', 'BROWN', 'SP117-BRO-39', 24, 600000, 370000, '/images/shoes/m/biti-s-soulmate-3.webp'),
('SP117', 'SIZE40', 'BROWN', 'SP117-BRO-40', 27, 600000, 370000, '/images/shoes/m/biti-s-soulmate-3.webp'),
('SP117', 'SIZE41', 'BROWN', 'SP117-BRO-41', 25, 600000, 370000, '/images/shoes/m/biti-s-soulmate-3.webp'),
('SP118', 'SIZE38', 'GRAY', 'SP118-GRA-38', 22, 500000, 310000, '/images/shoes/m/kamito-ls03-1.webp'),
('SP118', 'SIZE39', 'GRAY', 'SP118-GRA-39', 24, 500000, 310000, '/images/shoes/m/kamito-ls03-1.webp'),
('SP118', 'SIZE40', 'GRAY', 'SP118-GRA-40', 35, 500000, 310000, '/images/shoes/m/kamito-ls03-1.webp'),
('SP118', 'SIZE41', 'GRAY', 'SP118-GRA-41', 21, 500000, 310000, '/images/shoes/m/kamito-ls03-1.webp'),
('SP119', 'SIZE38', 'BLACK', 'SP119-BLA-38', 20, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-move-1.webp'),
('SP119', 'SIZE39', 'BLACK', 'SP119-BLA-39', 34, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-move-1.webp'),
('SP119', 'SIZE40', 'BLACK', 'SP119-BLA-40', 25, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-move-1.webp'),
('SP119', 'SIZE41', 'BLACK', 'SP119-BLA-41', 19, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-move-1.webp'),
('SP119', 'SIZE38', 'WHITE', 'SP119-WHI-38', 31, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-move-2.webp'),
('SP119', 'SIZE39', 'WHITE', 'SP119-WHI-39', 33, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-move-2.webp'),
('SP119', 'SIZE40', 'WHITE', 'SP119-WHI-40', 22, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-move-2.webp'),
('SP119', 'SIZE41', 'WHITE', 'SP119-WHI-41', 28, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-move-2.webp'),
('SP120', 'SIZE38', 'WHITE', 'SP120-WHI-38', 17, 2100000, 1300000, '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-1.webp'),
('SP120', 'SIZE39', 'WHITE', 'SP120-WHI-39', 11, 2100000, 1300000, '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-1.webp'),
('SP120', 'SIZE40', 'WHITE', 'SP120-WHI-40', 32, 2100000, 1300000, '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-1.webp'),
('SP120', 'SIZE41', 'WHITE', 'SP120-WHI-41', 10, 2100000, 1300000, '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-1.webp'),
('SP120', 'SIZE38', 'BLACK', 'SP120-BLA-38', 30, 2100000, 1300000, '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-2.webp'),
('SP120', 'SIZE39', 'BLACK', 'SP120-BLA-39', 20, 2100000, 1300000, '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-2.webp'),
('SP120', 'SIZE40', 'BLACK', 'SP120-BLA-40', 11, 2100000, 1300000, '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-2.webp'),
('SP120', 'SIZE41', 'BLACK', 'SP120-BLA-41', 17, 2100000, 1300000, '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-2.webp'),
('SP121', 'SIZE38', 'GREEN', 'SP121-GRE-38', 31, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-1.webp'),
('SP121', 'SIZE39', 'GREEN', 'SP121-GRE-39', 29, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-1.webp'),
('SP121', 'SIZE40', 'GREEN', 'SP121-GRE-40', 26, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-1.webp'),
('SP121', 'SIZE41', 'GREEN', 'SP121-GRE-41', 8, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-1.webp'),
('SP121', 'SIZE38', 'GRAY', 'SP121-GRA-38', 32, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-2.webp'),
('SP121', 'SIZE39', 'GRAY', 'SP121-GRA-39', 26, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-2.webp'),
('SP121', 'SIZE40', 'GRAY', 'SP121-GRA-40', 9, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-2.webp'),
('SP121', 'SIZE41', 'GRAY', 'SP121-GRA-41', 35, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-2.webp'),
('SP121', 'SIZE38', 'WHITE', 'SP121-WHI-38', 19, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-3.webp'),
('SP121', 'SIZE39', 'WHITE', 'SP121-WHI-39', 29, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-3.webp'),
('SP121', 'SIZE40', 'WHITE', 'SP121-WHI-40', 34, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-3.webp'),
('SP121', 'SIZE41', 'WHITE', 'SP121-WHI-41', 32, 3000000, 1860000, '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-3.webp'),
('SP122', 'SIZE38', 'PURPLE', 'SP122-PUR-38', 21, 620000, 380000, '/images/shoes/m/biti-s-embrace-1.webp'),
('SP122', 'SIZE39', 'PURPLE', 'SP122-PUR-39', 15, 620000, 380000, '/images/shoes/m/biti-s-embrace-1.webp'),
('SP122', 'SIZE40', 'PURPLE', 'SP122-PUR-40', 24, 620000, 380000, '/images/shoes/m/biti-s-embrace-1.webp'),
('SP122', 'SIZE41', 'PURPLE', 'SP122-PUR-41', 10, 620000, 380000, '/images/shoes/m/biti-s-embrace-1.webp'),
('SP122', 'SIZE38', 'BLACK', 'SP122-BLA-38', 23, 620000, 380000, '/images/shoes/m/biti-s-embrace-2.webp'),
('SP122', 'SIZE39', 'BLACK', 'SP122-BLA-39', 9, 620000, 380000, '/images/shoes/m/biti-s-embrace-2.webp'),
('SP122', 'SIZE40', 'BLACK', 'SP122-BLA-40', 22, 620000, 380000, '/images/shoes/m/biti-s-embrace-2.webp'),
('SP122', 'SIZE41', 'BLACK', 'SP122-BLA-41', 12, 620000, 380000, '/images/shoes/m/biti-s-embrace-2.webp'),
('SP123', 'SIZE38', 'BLUE', 'SP123-BLU-38', 29, 430000, 270000, '/images/shoes/m/kamito-ls04-1.webp'),
('SP123', 'SIZE39', 'BLUE', 'SP123-BLU-39', 11, 430000, 270000, '/images/shoes/m/kamito-ls04-1.webp'),
('SP123', 'SIZE40', 'BLUE', 'SP123-BLU-40', 24, 430000, 270000, '/images/shoes/m/kamito-ls04-1.webp'),
('SP123', 'SIZE41', 'BLUE', 'SP123-BLU-41', 22, 430000, 270000, '/images/shoes/m/kamito-ls04-1.webp'),
('SP123', 'SIZE38', 'WHITE', 'SP123-WHI-38', 14, 430000, 270000, '/images/shoes/m/kamito-ls04-2.webp'),
('SP123', 'SIZE39', 'WHITE', 'SP123-WHI-39', 20, 430000, 270000, '/images/shoes/m/kamito-ls04-2.webp'),
('SP123', 'SIZE40', 'WHITE', 'SP123-WHI-40', 11, 430000, 270000, '/images/shoes/m/kamito-ls04-2.webp'),
('SP123', 'SIZE41', 'WHITE', 'SP123-WHI-41', 33, 430000, 270000, '/images/shoes/m/kamito-ls04-2.webp'),
('SP124', 'SIZE38', 'WHITE', 'SP124-WHI-38', 11, 1200000, 740000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-1.webp'),
('SP124', 'SIZE39', 'WHITE', 'SP124-WHI-39', 17, 1200000, 740000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-1.webp'),
('SP124', 'SIZE40', 'WHITE', 'SP124-WHI-40', 18, 1200000, 740000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-1.webp'),
('SP124', 'SIZE41', 'WHITE', 'SP124-WHI-41', 20, 1200000, 740000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-1.webp'),
('SP124', 'SIZE38', 'BLACK', 'SP124-BLA-38', 8, 1200000, 740000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-2.webp'),
('SP124', 'SIZE39', 'BLACK', 'SP124-BLA-39', 30, 1200000, 740000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-2.webp'),
('SP124', 'SIZE40', 'BLACK', 'SP124-BLA-40', 33, 1200000, 740000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-2.webp'),
('SP124', 'SIZE41', 'BLACK', 'SP124-BLA-41', 31, 1200000, 740000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-2.webp'),
('SP125', 'SIZE38', 'RED', 'SP125-RED-38', 14, 1160000, 720000, '/images/shoes/m/vans-classic-slip-on-1.webp'),
('SP125', 'SIZE39', 'RED', 'SP125-RED-39', 12, 1160000, 720000, '/images/shoes/m/vans-classic-slip-on-1.webp'),
('SP125', 'SIZE40', 'RED', 'SP125-RED-40', 31, 1160000, 720000, '/images/shoes/m/vans-classic-slip-on-1.webp'),
('SP125', 'SIZE41', 'RED', 'SP125-RED-41', 25, 1160000, 720000, '/images/shoes/m/vans-classic-slip-on-1.webp'),
('SP126', 'SIZE38', 'WHITE', 'SP126-WHI-38', 22, 880000, 550000, '/images/shoes/m/k-swiss-classic-vn-vlc-1.webp'),
('SP126', 'SIZE39', 'WHITE', 'SP126-WHI-39', 32, 880000, 550000, '/images/shoes/m/k-swiss-classic-vn-vlc-1.webp'),
('SP126', 'SIZE40', 'WHITE', 'SP126-WHI-40', 31, 880000, 550000, '/images/shoes/m/k-swiss-classic-vn-vlc-1.webp'),
('SP126', 'SIZE41', 'WHITE', 'SP126-WHI-41', 21, 880000, 550000, '/images/shoes/m/k-swiss-classic-vn-vlc-1.webp'),
('SP126', 'SIZE38', 'BLACK', 'SP126-BLA-38', 13, 880000, 550000, '/images/shoes/m/k-swiss-classic-vn-vlc-2.webp'),
('SP126', 'SIZE39', 'BLACK', 'SP126-BLA-39', 11, 880000, 550000, '/images/shoes/m/k-swiss-classic-vn-vlc-2.webp'),
('SP126', 'SIZE40', 'BLACK', 'SP126-BLA-40', 8, 880000, 550000, '/images/shoes/m/k-swiss-classic-vn-vlc-2.webp'),
('SP126', 'SIZE41', 'BLACK', 'SP126-BLA-41', 10, 880000, 550000, '/images/shoes/m/k-swiss-classic-vn-vlc-2.webp'),
('SP127', 'SIZE38', 'WHITE', 'SP127-WHI-38', 32, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-1.webp'),
('SP127', 'SIZE39', 'WHITE', 'SP127-WHI-39', 18, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-1.webp'),
('SP127', 'SIZE40', 'WHITE', 'SP127-WHI-40', 17, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-1.webp'),
('SP127', 'SIZE41', 'WHITE', 'SP127-WHI-41', 23, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-1.webp'),
('SP127', 'SIZE38', 'BLACK', 'SP127-BLA-38', 31, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-2.webp'),
('SP127', 'SIZE39', 'BLACK', 'SP127-BLA-39', 21, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-2.webp'),
('SP127', 'SIZE40', 'BLACK', 'SP127-BLA-40', 18, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-2.webp'),
('SP127', 'SIZE41', 'BLACK', 'SP127-BLA-41', 32, 1140000, 710000, '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-2.webp'),
('SP128', 'SIZE38', 'PINK', 'SP128-PIN-38', 29, 1980000, 1230000, '/images/shoes/m/vans-lx-classic-slip-on-98-1.webp'),
('SP128', 'SIZE39', 'PINK', 'SP128-PIN-39', 19, 1980000, 1230000, '/images/shoes/m/vans-lx-classic-slip-on-98-1.webp'),
('SP128', 'SIZE40', 'PINK', 'SP128-PIN-40', 12, 1980000, 1230000, '/images/shoes/m/vans-lx-classic-slip-on-98-1.webp'),
('SP128', 'SIZE41', 'PINK', 'SP128-PIN-41', 22, 1980000, 1230000, '/images/shoes/m/vans-lx-classic-slip-on-98-1.webp'),
('SP129', 'SIZE38', 'NAVY', 'SP129-NAV-38', 21, 2000000, 1240000, '/images/shoes/m/k-swiss-lozan-klub-sde-1.webp'),
('SP129', 'SIZE39', 'NAVY', 'SP129-NAV-39', 19, 2000000, 1240000, '/images/shoes/m/k-swiss-lozan-klub-sde-1.webp'),
('SP129', 'SIZE40', 'NAVY', 'SP129-NAV-40', 32, 2000000, 1240000, '/images/shoes/m/k-swiss-lozan-klub-sde-1.webp'),
('SP129', 'SIZE41', 'NAVY', 'SP129-NAV-41', 34, 2000000, 1240000, '/images/shoes/m/k-swiss-lozan-klub-sde-1.webp'),
('SP130', 'SIZE39', 'RED', 'SP130-RED-39', 27, 1840000, 1140000, '/images/shoes/m/kamito-alpha-1.webp'),
('SP130', 'SIZE40', 'RED', 'SP130-RED-40', 28, 1840000, 1140000, '/images/shoes/m/kamito-alpha-1.webp'),
('SP130', 'SIZE41', 'RED', 'SP130-RED-41', 26, 1840000, 1140000, '/images/shoes/m/kamito-alpha-1.webp'),
('SP130', 'SIZE42', 'RED', 'SP130-RED-42', 12, 1840000, 1140000, '/images/shoes/m/kamito-alpha-1.webp'),
('SP130', 'SIZE39', 'BLUE', 'SP130-BLU-39', 23, 1840000, 1140000, '/images/shoes/m/kamito-alpha-2.webp'),
('SP130', 'SIZE40', 'BLUE', 'SP130-BLU-40', 32, 1840000, 1140000, '/images/shoes/m/kamito-alpha-2.webp'),
('SP130', 'SIZE41', 'BLUE', 'SP130-BLU-41', 34, 1840000, 1140000, '/images/shoes/m/kamito-alpha-2.webp'),
('SP130', 'SIZE42', 'BLUE', 'SP130-BLU-42', 32, 1840000, 1140000, '/images/shoes/m/kamito-alpha-2.webp'),
('SP130', 'SIZE39', 'WHITE', 'SP130-WHI-39', 20, 1840000, 1140000, '/images/shoes/m/kamito-alpha-3.webp'),
('SP130', 'SIZE40', 'WHITE', 'SP130-WHI-40', 19, 1840000, 1140000, '/images/shoes/m/kamito-alpha-3.webp'),
('SP130', 'SIZE41', 'WHITE', 'SP130-WHI-41', 33, 1840000, 1140000, '/images/shoes/m/kamito-alpha-3.webp'),
('SP130', 'SIZE42', 'WHITE', 'SP130-WHI-42', 35, 1840000, 1140000, '/images/shoes/m/kamito-alpha-3.webp'),
('SP131', 'SIZE39', 'WHITE', 'SP131-WHI-39', 10, 3250000, 2020000, '/images/shoes/m/k-swiss-hypercourt-express-2-1.webp'),
('SP131', 'SIZE40', 'WHITE', 'SP131-WHI-40', 9, 3250000, 2020000, '/images/shoes/m/k-swiss-hypercourt-express-2-1.webp'),
('SP131', 'SIZE41', 'WHITE', 'SP131-WHI-41', 23, 3250000, 2020000, '/images/shoes/m/k-swiss-hypercourt-express-2-1.webp'),
('SP131', 'SIZE42', 'WHITE', 'SP131-WHI-42', 21, 3250000, 2020000, '/images/shoes/m/k-swiss-hypercourt-express-2-1.webp'),
('SP131', 'SIZE39', 'BLUE', 'SP131-BLU-39', 25, 3250000, 2020000, '/images/shoes/m/k-swiss-hypercourt-express-2-3.webp'),
('SP131', 'SIZE40', 'BLUE', 'SP131-BLU-40', 26, 3250000, 2020000, '/images/shoes/m/k-swiss-hypercourt-express-2-3.webp'),
('SP131', 'SIZE41', 'BLUE', 'SP131-BLU-41', 28, 3250000, 2020000, '/images/shoes/m/k-swiss-hypercourt-express-2-3.webp'),
('SP131', 'SIZE42', 'BLUE', 'SP131-BLU-42', 14, 3250000, 2020000, '/images/shoes/m/k-swiss-hypercourt-express-2-3.webp'),
('SP132', 'SIZE39', 'BEIGE', 'SP132-BEI-39', 32, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-1.webp'),
('SP132', 'SIZE40', 'BEIGE', 'SP132-BEI-40', 15, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-1.webp'),
('SP132', 'SIZE41', 'BEIGE', 'SP132-BEI-41', 9, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-1.webp'),
('SP132', 'SIZE42', 'BEIGE', 'SP132-BEI-42', 11, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-1.webp'),
('SP132', 'SIZE39', 'WHITE', 'SP132-WHI-39', 33, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-2.webp'),
('SP132', 'SIZE40', 'WHITE', 'SP132-WHI-40', 26, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-2.webp'),
('SP132', 'SIZE41', 'WHITE', 'SP132-WHI-41', 20, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-2.webp'),
('SP132', 'SIZE42', 'WHITE', 'SP132-WHI-42', 10, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-2.webp'),
('SP132', 'SIZE39', 'GREEN', 'SP132-GRE-39', 21, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-3.webp'),
('SP132', 'SIZE40', 'GREEN', 'SP132-GRE-40', 22, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-3.webp'),
('SP132', 'SIZE41', 'GREEN', 'SP132-GRE-41', 28, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-3.webp'),
('SP132', 'SIZE42', 'GREEN', 'SP132-GRE-42', 18, 3620000, 2240000, '/images/shoes/m/wilson-intrigue-pro-3.webp'),
('SP133', 'SIZE39', 'RED', 'SP133-RED-39', 24, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-1.webp'),
('SP133', 'SIZE40', 'RED', 'SP133-RED-40', 23, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-1.webp'),
('SP133', 'SIZE41', 'RED', 'SP133-RED-41', 25, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-1.webp'),
('SP133', 'SIZE42', 'RED', 'SP133-RED-42', 35, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-1.webp'),
('SP133', 'SIZE39', 'BLACK', 'SP133-BLA-39', 12, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-2.webp'),
('SP133', 'SIZE40', 'BLACK', 'SP133-BLA-40', 35, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-2.webp'),
('SP133', 'SIZE41', 'BLACK', 'SP133-BLA-41', 25, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-2.webp'),
('SP133', 'SIZE42', 'BLACK', 'SP133-BLA-42', 11, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-2.webp'),
('SP133', 'SIZE39', 'GREEN', 'SP133-GRE-39', 23, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-3.webp'),
('SP133', 'SIZE40', 'GREEN', 'SP133-GRE-40', 24, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-3.webp'),
('SP133', 'SIZE41', 'GREEN', 'SP133-GRE-41', 34, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-3.webp'),
('SP133', 'SIZE42', 'GREEN', 'SP133-GRE-42', 24, 1990000, 1230000, '/images/shoes/m/li-ning-secure-pro-3.webp'),
('SP134', 'SIZE39', 'WHITE', 'SP134-WHI-39', 22, 900000, 560000, '/images/shoes/m/kamito-baseline-1.webp'),
('SP134', 'SIZE40', 'WHITE', 'SP134-WHI-40', 13, 900000, 560000, '/images/shoes/m/kamito-baseline-1.webp'),
('SP134', 'SIZE41', 'WHITE', 'SP134-WHI-41', 31, 900000, 560000, '/images/shoes/m/kamito-baseline-1.webp'),
('SP134', 'SIZE42', 'WHITE', 'SP134-WHI-42', 9, 900000, 560000, '/images/shoes/m/kamito-baseline-1.webp'),
('SP134', 'SIZE39', 'BLUE', 'SP134-BLU-39', 13, 900000, 560000, '/images/shoes/m/kamito-baseline-2.webp'),
('SP134', 'SIZE40', 'BLUE', 'SP134-BLU-40', 22, 900000, 560000, '/images/shoes/m/kamito-baseline-2.webp'),
('SP134', 'SIZE41', 'BLUE', 'SP134-BLU-41', 16, 900000, 560000, '/images/shoes/m/kamito-baseline-2.webp'),
('SP134', 'SIZE42', 'BLUE', 'SP134-BLU-42', 34, 900000, 560000, '/images/shoes/m/kamito-baseline-2.webp'),
('SP135', 'SIZE39', 'WHITE', 'SP135-WHI-39', 20, 1170000, 730000, '/images/shoes/m/k-swiss-speedex-1.webp'),
('SP135', 'SIZE40', 'WHITE', 'SP135-WHI-40', 23, 1170000, 730000, '/images/shoes/m/k-swiss-speedex-1.webp'),
('SP135', 'SIZE41', 'WHITE', 'SP135-WHI-41', 33, 1170000, 730000, '/images/shoes/m/k-swiss-speedex-1.webp'),
('SP135', 'SIZE42', 'WHITE', 'SP135-WHI-42', 11, 1170000, 730000, '/images/shoes/m/k-swiss-speedex-1.webp'),
('SP136', 'SIZE39', 'WHITE', 'SP136-WHI-39', 31, 4250000, 2640000, '/images/shoes/m/wilson-intrigue-tour-1.webp'),
('SP136', 'SIZE40', 'WHITE', 'SP136-WHI-40', 8, 4250000, 2640000, '/images/shoes/m/wilson-intrigue-tour-1.webp'),
('SP136', 'SIZE41', 'WHITE', 'SP136-WHI-41', 26, 4250000, 2640000, '/images/shoes/m/wilson-intrigue-tour-1.webp'),
('SP136', 'SIZE42', 'WHITE', 'SP136-WHI-42', 12, 4250000, 2640000, '/images/shoes/m/wilson-intrigue-tour-1.webp'),
('SP137', 'SIZE39', 'PINK', 'SP137-PIN-39', 12, 1920000, 1190000, '/images/shoes/m/li-ning-sortie-pro-1.webp'),
('SP137', 'SIZE40', 'PINK', 'SP137-PIN-40', 27, 1920000, 1190000, '/images/shoes/m/li-ning-sortie-pro-1.webp'),
('SP137', 'SIZE41', 'PINK', 'SP137-PIN-41', 25, 1920000, 1190000, '/images/shoes/m/li-ning-sortie-pro-1.webp'),
('SP137', 'SIZE42', 'PINK', 'SP137-PIN-42', 35, 1920000, 1190000, '/images/shoes/m/li-ning-sortie-pro-1.webp'),
('SP137', 'SIZE39', 'PURPLE', 'SP137-PUR-39', 32, 1920000, 1190000, '/images/shoes/m/li-ning-sortie-pro-2.webp'),
('SP137', 'SIZE40', 'PURPLE', 'SP137-PUR-40', 15, 1920000, 1190000, '/images/shoes/m/li-ning-sortie-pro-2.webp'),
('SP137', 'SIZE41', 'PURPLE', 'SP137-PUR-41', 25, 1920000, 1190000, '/images/shoes/m/li-ning-sortie-pro-2.webp'),
('SP137', 'SIZE42', 'PURPLE', 'SP137-PUR-42', 11, 1920000, 1190000, '/images/shoes/m/li-ning-sortie-pro-2.webp'),
('SP138', 'SIZE39', 'BLUE', 'SP138-BLU-39', 30, 1340000, 830000, '/images/shoes/m/kamito-ace-1.webp'),
('SP138', 'SIZE40', 'BLUE', 'SP138-BLU-40', 9, 1340000, 830000, '/images/shoes/m/kamito-ace-1.webp'),
('SP138', 'SIZE41', 'BLUE', 'SP138-BLU-41', 11, 1340000, 830000, '/images/shoes/m/kamito-ace-1.webp'),
('SP138', 'SIZE42', 'BLUE', 'SP138-BLU-42', 33, 1340000, 830000, '/images/shoes/m/kamito-ace-1.webp'),
('SP138', 'SIZE39', 'WHITE', 'SP138-WHI-39', 29, 1340000, 830000, '/images/shoes/m/kamito-ace-3.webp'),
('SP138', 'SIZE40', 'WHITE', 'SP138-WHI-40', 14, 1340000, 830000, '/images/shoes/m/kamito-ace-3.webp'),
('SP138', 'SIZE41', 'WHITE', 'SP138-WHI-41', 28, 1340000, 830000, '/images/shoes/m/kamito-ace-3.webp'),
('SP138', 'SIZE42', 'WHITE', 'SP138-WHI-42', 14, 1340000, 830000, '/images/shoes/m/kamito-ace-3.webp'),
('SP139', 'SIZE39', 'WHITE', 'SP139-WHI-39', 23, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-1.webp'),
('SP139', 'SIZE40', 'WHITE', 'SP139-WHI-40', 24, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-1.webp'),
('SP139', 'SIZE41', 'WHITE', 'SP139-WHI-41', 18, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-1.webp'),
('SP139', 'SIZE42', 'WHITE', 'SP139-WHI-42', 20, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-1.webp'),
('SP139', 'SIZE39', 'PINK', 'SP139-PIN-39', 10, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-2.webp'),
('SP139', 'SIZE40', 'PINK', 'SP139-PIN-40', 9, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-2.webp'),
('SP139', 'SIZE41', 'PINK', 'SP139-PIN-41', 15, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-2.webp'),
('SP139', 'SIZE42', 'PINK', 'SP139-PIN-42', 21, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-2.webp'),
('SP139', 'SIZE39', 'BLACK', 'SP139-BLA-39', 24, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-3.webp'),
('SP139', 'SIZE40', 'BLACK', 'SP139-BLA-40', 31, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-3.webp'),
('SP139', 'SIZE41', 'BLACK', 'SP139-BLA-41', 21, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-3.webp'),
('SP139', 'SIZE42', 'BLACK', 'SP139-BLA-42', 19, 4380000, 2720000, '/images/shoes/m/k-swiss-ultrashot-4-3.webp'),
('SP140', 'SIZE39', 'WHITE', 'SP140-WHI-39', 9, 4250000, 2640000, '/images/shoes/m/wilson-rush-pro-5-1.webp'),
('SP140', 'SIZE40', 'WHITE', 'SP140-WHI-40', 14, 4250000, 2640000, '/images/shoes/m/wilson-rush-pro-5-1.webp'),
('SP140', 'SIZE41', 'WHITE', 'SP140-WHI-41', 24, 4250000, 2640000, '/images/shoes/m/wilson-rush-pro-5-1.webp'),
('SP140', 'SIZE42', 'WHITE', 'SP140-WHI-42', 22, 4250000, 2640000, '/images/shoes/m/wilson-rush-pro-5-1.webp'),
('SP140', 'SIZE39', 'GREEN', 'SP140-GRE-39', 17, 4250000, 2640000, '/images/shoes/m/wilson-rush-pro-5-3.webp'),
('SP140', 'SIZE40', 'GREEN', 'SP140-GRE-40', 26, 4250000, 2640000, '/images/shoes/m/wilson-rush-pro-5-3.webp'),
('SP140', 'SIZE41', 'GREEN', 'SP140-GRE-41', 20, 4250000, 2640000, '/images/shoes/m/wilson-rush-pro-5-3.webp'),
('SP140', 'SIZE42', 'GREEN', 'SP140-GRE-42', 18, 4250000, 2640000, '/images/shoes/m/wilson-rush-pro-5-3.webp'),
('SP141', 'SIZE39', 'BLACK', 'SP141-BLA-39', 16, 1580000, 980000, '/images/shoes/m/li-ning-sortie-se-1.webp'),
('SP141', 'SIZE40', 'BLACK', 'SP141-BLA-40', 35, 1580000, 980000, '/images/shoes/m/li-ning-sortie-se-1.webp'),
('SP141', 'SIZE41', 'BLACK', 'SP141-BLA-41', 29, 1580000, 980000, '/images/shoes/m/li-ning-sortie-se-1.webp'),
('SP141', 'SIZE42', 'BLACK', 'SP141-BLA-42', 35, 1580000, 980000, '/images/shoes/m/li-ning-sortie-se-1.webp'),
('SP141', 'SIZE39', 'WHITE', 'SP141-WHI-39', 19, 1580000, 980000, '/images/shoes/m/li-ning-sortie-se-2.webp'),
('SP141', 'SIZE40', 'WHITE', 'SP141-WHI-40', 8, 1580000, 980000, '/images/shoes/m/li-ning-sortie-se-2.webp'),
('SP141', 'SIZE41', 'WHITE', 'SP141-WHI-41', 10, 1580000, 980000, '/images/shoes/m/li-ning-sortie-se-2.webp'),
('SP141', 'SIZE42', 'WHITE', 'SP141-WHI-42', 20, 1580000, 980000, '/images/shoes/m/li-ning-sortie-se-2.webp'),
('SP142', 'SIZE39', 'BLUE', 'SP142-BLU-39', 15, 1500000, 930000, '/images/shoes/m/kamito-voltage-pro-1.webp'),
('SP142', 'SIZE40', 'BLUE', 'SP142-BLU-40', 8, 1500000, 930000, '/images/shoes/m/kamito-voltage-pro-1.webp'),
('SP142', 'SIZE41', 'BLUE', 'SP142-BLU-41', 10, 1500000, 930000, '/images/shoes/m/kamito-voltage-pro-1.webp'),
('SP142', 'SIZE42', 'BLUE', 'SP142-BLU-42', 28, 1500000, 930000, '/images/shoes/m/kamito-voltage-pro-1.webp'),
('SP142', 'SIZE39', 'WHITE', 'SP142-WHI-39', 32, 1500000, 930000, '/images/shoes/m/kamito-voltage-pro-3.webp'),
('SP142', 'SIZE40', 'WHITE', 'SP142-WHI-40', 31, 1500000, 930000, '/images/shoes/m/kamito-voltage-pro-3.webp'),
('SP142', 'SIZE41', 'WHITE', 'SP142-WHI-41', 25, 1500000, 930000, '/images/shoes/m/kamito-voltage-pro-3.webp'),
('SP142', 'SIZE42', 'WHITE', 'SP142-WHI-42', 11, 1500000, 930000, '/images/shoes/m/kamito-voltage-pro-3.webp'),
('SP143', 'SIZE39', 'GREEN', 'SP143-GRE-39', 34, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-1.webp'),
('SP143', 'SIZE40', 'GREEN', 'SP143-GRE-40', 17, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-1.webp'),
('SP143', 'SIZE41', 'GREEN', 'SP143-GRE-41', 31, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-1.webp'),
('SP143', 'SIZE42', 'GREEN', 'SP143-GRE-42', 13, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-1.webp'),
('SP143', 'SIZE39', 'WHITE', 'SP143-WHI-39', 10, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-2.webp'),
('SP143', 'SIZE40', 'WHITE', 'SP143-WHI-40', 21, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-2.webp'),
('SP143', 'SIZE41', 'WHITE', 'SP143-WHI-41', 15, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-2.webp'),
('SP143', 'SIZE42', 'WHITE', 'SP143-WHI-42', 25, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-2.webp'),
('SP143', 'SIZE39', 'NAVY', 'SP143-NAV-39', 29, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-3.webp'),
('SP143', 'SIZE40', 'NAVY', 'SP143-NAV-40', 34, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-3.webp'),
('SP143', 'SIZE41', 'NAVY', 'SP143-NAV-41', 12, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-3.webp'),
('SP143', 'SIZE42', 'NAVY', 'SP143-NAV-42', 34, 2120000, 1310000, '/images/shoes/m/k-swiss-ultrashot-light-2-3.webp'),
('SP144', 'SIZE39', 'BLACK', 'SP144-BLA-39', 12, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-1.webp'),
('SP144', 'SIZE40', 'BLACK', 'SP144-BLA-40', 19, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-1.webp'),
('SP144', 'SIZE41', 'BLACK', 'SP144-BLA-41', 33, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-1.webp'),
('SP144', 'SIZE42', 'BLACK', 'SP144-BLA-42', 19, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-1.webp'),
('SP144', 'SIZE39', 'GREEN', 'SP144-GRE-39', 15, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-2.webp'),
('SP144', 'SIZE40', 'GREEN', 'SP144-GRE-40', 20, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-2.webp'),
('SP144', 'SIZE41', 'GREEN', 'SP144-GRE-41', 14, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-2.webp'),
('SP144', 'SIZE42', 'GREEN', 'SP144-GRE-42', 32, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-2.webp'),
('SP144', 'SIZE39', 'WHITE', 'SP144-WHI-39', 27, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-3.webp'),
('SP144', 'SIZE40', 'WHITE', 'SP144-WHI-40', 24, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-3.webp'),
('SP144', 'SIZE41', 'WHITE', 'SP144-WHI-41', 34, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-3.webp'),
('SP144', 'SIZE42', 'WHITE', 'SP144-WHI-42', 24, 5250000, 3260000, '/images/shoes/m/wilson-rush-tour-5-3.webp'),
('SP145', 'SIZE39', 'WHITE', 'SP145-WHI-39', 33, 1570000, 970000, '/images/shoes/m/li-ning-hard-king-1.webp'),
('SP145', 'SIZE40', 'WHITE', 'SP145-WHI-40', 30, 1570000, 970000, '/images/shoes/m/li-ning-hard-king-1.webp'),
('SP145', 'SIZE41', 'WHITE', 'SP145-WHI-41', 32, 1570000, 970000, '/images/shoes/m/li-ning-hard-king-1.webp'),
('SP145', 'SIZE42', 'WHITE', 'SP145-WHI-42', 34, 1570000, 970000, '/images/shoes/m/li-ning-hard-king-1.webp'),
('SP146', 'SIZE39', 'BLUE', 'SP146-BLU-39', 13, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-1.webp'),
('SP146', 'SIZE40', 'BLUE', 'SP146-BLU-40', 26, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-1.webp'),
('SP146', 'SIZE41', 'BLUE', 'SP146-BLU-41', 16, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-1.webp'),
('SP146', 'SIZE42', 'BLUE', 'SP146-BLU-42', 30, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-1.webp'),
('SP146', 'SIZE39', 'PINK', 'SP146-PIN-39', 15, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-2.webp'),
('SP146', 'SIZE40', 'PINK', 'SP146-PIN-40', 16, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-2.webp'),
('SP146', 'SIZE41', 'PINK', 'SP146-PIN-41', 30, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-2.webp'),
('SP146', 'SIZE42', 'PINK', 'SP146-PIN-42', 32, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-2.webp'),
('SP146', 'SIZE39', 'RED', 'SP146-RED-39', 25, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-3.webp'),
('SP146', 'SIZE40', 'RED', 'SP146-RED-40', 10, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-3.webp'),
('SP146', 'SIZE41', 'RED', 'SP146-RED-41', 28, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-3.webp'),
('SP146', 'SIZE42', 'RED', 'SP146-RED-42', 22, 900000, 560000, '/images/shoes/m/kamito-all-court-v2-3.webp'),
('SP147', 'SIZE39', 'BLUE', 'SP147-BLU-39', 31, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-1.webp'),
('SP147', 'SIZE40', 'BLUE', 'SP147-BLU-40', 20, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-1.webp'),
('SP147', 'SIZE41', 'BLUE', 'SP147-BLU-41', 18, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-1.webp'),
('SP147', 'SIZE42', 'BLUE', 'SP147-BLU-42', 32, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-1.webp'),
('SP147', 'SIZE39', 'WHITE', 'SP147-WHI-39', 16, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-2.webp'),
('SP147', 'SIZE40', 'WHITE', 'SP147-WHI-40', 19, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-2.webp'),
('SP147', 'SIZE41', 'WHITE', 'SP147-WHI-41', 21, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-2.webp'),
('SP147', 'SIZE42', 'WHITE', 'SP147-WHI-42', 27, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-2.webp')
) AS v(ma, size, mau, sku, ton, gia, gia_nhap, anh)
JOIN san_pham sp ON sp.ma_san_pham = v.ma
JOIN kich_co kc ON kc.ma_kich_co = v.size
JOIN mau_sac ms ON ms.ma_mau_sac = v.mau
ORDER BY v.sku;
GO

INSERT INTO san_pham_chi_tiet
(
    id_san_pham, id_kich_co, id_mau_sac, sku, so_luong_ton, don_gia, gia_nhap, ngay_du_kien_ra_mat, image_url, nguoi_tao
)
SELECT sp.id_san_pham, kc.id_kich_co, ms.id_mau_sac, v.sku, v.ton, v.gia, v.gia_nhap, '2026-03-01', v.anh, N'NV001'
FROM (VALUES
('SP147', 'SIZE39', 'NAVY', 'SP147-NAV-39', 31, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-3.webp'),
('SP147', 'SIZE40', 'NAVY', 'SP147-NAV-40', 8, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-3.webp'),
('SP147', 'SIZE41', 'NAVY', 'SP147-NAV-41', 26, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-3.webp'),
('SP147', 'SIZE42', 'NAVY', 'SP147-NAV-42', 16, 1750000, 1080000, '/images/shoes/m/k-swiss-ultracourt-club-3.webp'),
('SP148', 'SIZE39', 'WHITE', 'SP148-WHI-39', 8, 2530000, 1570000, '/images/shoes/m/wilson-rush-lite-5-1.webp'),
('SP148', 'SIZE40', 'WHITE', 'SP148-WHI-40', 35, 2530000, 1570000, '/images/shoes/m/wilson-rush-lite-5-1.webp'),
('SP148', 'SIZE41', 'WHITE', 'SP148-WHI-41', 29, 2530000, 1570000, '/images/shoes/m/wilson-rush-lite-5-1.webp'),
('SP148', 'SIZE42', 'WHITE', 'SP148-WHI-42', 35, 2530000, 1570000, '/images/shoes/m/wilson-rush-lite-5-1.webp'),
('SP148', 'SIZE39', 'GREEN', 'SP148-GRE-39', 12, 2530000, 1570000, '/images/shoes/m/wilson-rush-lite-5-2.webp'),
('SP148', 'SIZE40', 'GREEN', 'SP148-GRE-40', 11, 2530000, 1570000, '/images/shoes/m/wilson-rush-lite-5-2.webp'),
('SP148', 'SIZE41', 'GREEN', 'SP148-GRE-41', 29, 2530000, 1570000, '/images/shoes/m/wilson-rush-lite-5-2.webp'),
('SP148', 'SIZE42', 'GREEN', 'SP148-GRE-42', 35, 2530000, 1570000, '/images/shoes/m/wilson-rush-lite-5-2.webp'),
('SP149', 'SIZE39', 'NAVY', 'SP149-NAV-39', 21, 2060000, 1280000, '/images/shoes/m/li-ning-atav003-1.webp'),
('SP149', 'SIZE40', 'NAVY', 'SP149-NAV-40', 30, 2060000, 1280000, '/images/shoes/m/li-ning-atav003-1.webp'),
('SP149', 'SIZE41', 'NAVY', 'SP149-NAV-41', 8, 2060000, 1280000, '/images/shoes/m/li-ning-atav003-1.webp'),
('SP149', 'SIZE42', 'NAVY', 'SP149-NAV-42', 14, 2060000, 1280000, '/images/shoes/m/li-ning-atav003-1.webp'),
('SP150', 'SIZE39', 'BLUE', 'SP150-BLU-39', 17, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-1.webp'),
('SP150', 'SIZE40', 'BLUE', 'SP150-BLU-40', 22, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-1.webp'),
('SP150', 'SIZE41', 'BLUE', 'SP150-BLU-41', 8, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-1.webp'),
('SP150', 'SIZE42', 'BLUE', 'SP150-BLU-42', 34, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-1.webp'),
('SP150', 'SIZE39', 'WHITE', 'SP150-WHI-39', 10, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-2.webp'),
('SP150', 'SIZE40', 'WHITE', 'SP150-WHI-40', 21, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-2.webp'),
('SP150', 'SIZE41', 'WHITE', 'SP150-WHI-41', 19, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-2.webp'),
('SP150', 'SIZE42', 'WHITE', 'SP150-WHI-42', 9, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-2.webp'),
('SP150', 'SIZE39', 'PINK', 'SP150-PIN-39', 19, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-3.webp'),
('SP150', 'SIZE40', 'PINK', 'SP150-PIN-40', 8, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-3.webp'),
('SP150', 'SIZE41', 'PINK', 'SP150-PIN-41', 18, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-3.webp'),
('SP150', 'SIZE42', 'PINK', 'SP150-PIN-42', 12, 990000, 610000, '/images/shoes/m/kamito-brillant-v2-3.webp'),
('SP151', 'SIZE39', 'PURPLE', 'SP151-PUR-39', 33, 2250000, 1400000, '/images/shoes/m/k-swiss-ultrashot-light-1.webp'),
('SP151', 'SIZE40', 'PURPLE', 'SP151-PUR-40', 18, 2250000, 1400000, '/images/shoes/m/k-swiss-ultrashot-light-1.webp'),
('SP151', 'SIZE41', 'PURPLE', 'SP151-PUR-41', 12, 2250000, 1400000, '/images/shoes/m/k-swiss-ultrashot-light-1.webp'),
('SP151', 'SIZE42', 'PURPLE', 'SP151-PUR-42', 10, 2250000, 1400000, '/images/shoes/m/k-swiss-ultrashot-light-1.webp'),
('SP151', 'SIZE39', 'WHITE', 'SP151-WHI-39', 8, 2250000, 1400000, '/images/shoes/m/k-swiss-ultrashot-light-2.webp'),
('SP151', 'SIZE40', 'WHITE', 'SP151-WHI-40', 19, 2250000, 1400000, '/images/shoes/m/k-swiss-ultrashot-light-2.webp'),
('SP151', 'SIZE41', 'WHITE', 'SP151-WHI-41', 25, 2250000, 1400000, '/images/shoes/m/k-swiss-ultrashot-light-2.webp'),
('SP151', 'SIZE42', 'WHITE', 'SP151-WHI-42', 15, 2250000, 1400000, '/images/shoes/m/k-swiss-ultrashot-light-2.webp'),
('SP152', 'SIZE39', 'WHITE', 'SP152-WHI-39', 11, 2120000, 1310000, '/images/shoes/m/wilson-courtglide-1.webp'),
('SP152', 'SIZE40', 'WHITE', 'SP152-WHI-40', 8, 2120000, 1310000, '/images/shoes/m/wilson-courtglide-1.webp'),
('SP152', 'SIZE41', 'WHITE', 'SP152-WHI-41', 18, 2120000, 1310000, '/images/shoes/m/wilson-courtglide-1.webp'),
('SP152', 'SIZE42', 'WHITE', 'SP152-WHI-42', 32, 2120000, 1310000, '/images/shoes/m/wilson-courtglide-1.webp'),
('SP152', 'SIZE39', 'BLACK', 'SP152-BLA-39', 24, 2120000, 1310000, '/images/shoes/m/wilson-courtglide-2.webp'),
('SP152', 'SIZE40', 'BLACK', 'SP152-BLA-40', 27, 2120000, 1310000, '/images/shoes/m/wilson-courtglide-2.webp'),
('SP152', 'SIZE41', 'BLACK', 'SP152-BLA-41', 25, 2120000, 1310000, '/images/shoes/m/wilson-courtglide-2.webp'),
('SP152', 'SIZE42', 'BLACK', 'SP152-BLA-42', 23, 2120000, 1310000, '/images/shoes/m/wilson-courtglide-2.webp')
) AS v(ma, size, mau, sku, ton, gia, gia_nhap, anh)
JOIN san_pham sp ON sp.ma_san_pham = v.ma
JOIN kich_co kc ON kc.ma_kich_co = v.size
JOIN mau_sac ms ON ms.ma_mau_sac = v.mau
ORDER BY v.sku;
GO

INSERT INTO san_pham_anh (id_san_pham, id_mau_sac, duong_dan, thu_tu)
SELECT sp.id_san_pham, ms.id_mau_sac, v.anh, v.thu_tu
FROM (VALUES
('SP015', 'GRAY', '/images/shoes/m/biti-s-hunter-1.webp', 0),
('SP015', 'BLACK', '/images/shoes/m/biti-s-hunter-2.webp', 1),
('SP016', 'PINK', '/images/shoes/m/vans-old-skool-1.webp', 0),
('SP016', 'BLACK', '/images/shoes/m/vans-old-skool-2.webp', 1),
('SP017', 'WHITE', '/images/shoes/m/converse-chuck-70-at-cx-1.webp', 0),
('SP018', 'WHITE', '/images/shoes/m/anta-basic-1.webp', 0),
('SP018', 'BLACK', '/images/shoes/m/anta-basic-2.webp', 1),
('SP019', 'BEIGE', '/images/shoes/m/li-ning-agcw377-1.webp', 0),
('SP019', 'WHITE', '/images/shoes/m/li-ning-agcw377-3.webp', 1),
('SP020', 'BLACK', '/images/shoes/m/k-swiss-mellow-1.webp', 0),
('SP020', 'GREEN', '/images/shoes/m/k-swiss-mellow-2.webp', 1),
('SP021', 'GREEN', '/images/shoes/m/biti-s-hunter-neo-1.webp', 0),
('SP021', 'BROWN', '/images/shoes/m/biti-s-hunter-neo-2.webp', 1),
('SP022', 'WHITE', '/images/shoes/m/vans-range-brz-mesh-1.webp', 0),
('SP022', 'BLACK', '/images/shoes/m/vans-range-brz-mesh-2.webp', 1),
('SP023', 'WHITE', '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-1.webp', 0),
('SP023', 'BLACK', '/images/shoes/m/converse-run-star-motion-canvas-platform-foundational-2.webp', 1),
('SP024', 'BEIGE', '/images/shoes/m/anta-sunny-wind-v2-1.webp', 0),
('SP024', 'WHITE', '/images/shoes/m/anta-sunny-wind-v2-2.webp', 1),
('SP024', 'BROWN', '/images/shoes/m/anta-sunny-wind-v2-3.webp', 2),
('SP025', 'BLACK', '/images/shoes/m/li-ning-soft-go-3-v3-1.webp', 0),
('SP025', 'BLUE', '/images/shoes/m/li-ning-soft-go-3-v3-2.webp', 1),
('SP025', 'BEIGE', '/images/shoes/m/li-ning-soft-go-3-v3-3.webp', 2),
('SP026', 'WHITE', '/images/shoes/m/k-swiss-court-tiebreak-ii-1.webp', 0),
('SP027', 'WHITE', '/images/shoes/m/biti-s-hunter-nova-1.webp', 0),
('SP027', 'BLACK', '/images/shoes/m/biti-s-hunter-nova-2.webp', 1),
('SP027', 'PINK', '/images/shoes/m/biti-s-hunter-nova-3.webp', 2),
('SP028', 'WHITE', '/images/shoes/m/vans-rowley-classic-1.webp', 0),
('SP028', 'BLACK', '/images/shoes/m/vans-rowley-classic-2.webp', 1),
('SP029', 'BLACK', '/images/shoes/m/converse-run-star-motion-canvas-platform-seasonal-color-1.webp', 0),
('SP030', 'WHITE', '/images/shoes/m/anta-light-breeze-1.webp', 0),
('SP031', 'WHITE', '/images/shoes/m/li-ning-agcw037-1.webp', 0),
('SP031', 'BLACK', '/images/shoes/m/li-ning-agcw037-2.webp', 1),
('SP032', 'WHITE', '/images/shoes/m/k-swiss-court-palisades-1.webp', 0),
('SP032', 'BLUE', '/images/shoes/m/k-swiss-court-palisades-3.webp', 1),
('SP033', 'PINK', '/images/shoes/m/biti-s-hunter-street-1.webp', 0),
('SP033', 'WHITE', '/images/shoes/m/biti-s-hunter-street-2.webp', 1),
('SP034', 'BLUE', '/images/shoes/m/vans-old-skool-2-tone-1.webp', 0),
('SP035', 'WHITE', '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-1.webp', 0),
('SP035', 'BLACK', '/images/shoes/m/converse-run-star-hike-twisted-classic-foundational-canvas-2.webp', 1),
('SP036', 'WHITE', '/images/shoes/m/anta-vitality-1.webp', 0),
('SP037', 'WHITE', '/images/shoes/m/li-ning-common-80s-1.webp', 0),
('SP037', 'NAVY', '/images/shoes/m/li-ning-common-80s-2.webp', 1),
('SP038', 'BLUE', '/images/shoes/m/kamito-flyrun-1.webp', 0),
('SP038', 'YELLOW', '/images/shoes/m/kamito-flyrun-2.webp', 1),
('SP038', 'BLACK', '/images/shoes/m/kamito-flyrun-3.webp', 2),
('SP039', 'BEIGE', '/images/shoes/m/anta-cloud-journey-1.webp', 0),
('SP039', 'BLACK', '/images/shoes/m/anta-cloud-journey-3.webp', 1),
('SP040', 'WHITE', '/images/shoes/m/li-ning-super-light-23-1.webp', 0),
('SP041', 'BLUE', '/images/shoes/m/kamito-magic-run-1.webp', 0),
('SP041', 'BEIGE', '/images/shoes/m/kamito-magic-run-2.webp', 1),
('SP041', 'WHITE', '/images/shoes/m/kamito-magic-run-3.webp', 2),
('SP042', 'BEIGE', '/images/shoes/m/anta-pg7-travel-v2-1.webp', 0),
('SP042', 'GRAY', '/images/shoes/m/anta-pg7-travel-v2-2.webp', 1),
('SP042', 'BLUE', '/images/shoes/m/anta-pg7-travel-v2-3.webp', 2),
('SP043', 'PURPLE', '/images/shoes/m/li-ning-infinity-6-1.webp', 0),
('SP043', 'WHITE', '/images/shoes/m/li-ning-infinity-6-2.webp', 1),
('SP043', 'BLACK', '/images/shoes/m/li-ning-infinity-6-3.webp', 2),
('SP044', 'ORANGE', '/images/shoes/m/kamito-tm-legend-1.webp', 0),
('SP044', 'BLUE', '/images/shoes/m/kamito-tm-legend-2.webp', 1),
('SP044', 'BROWN', '/images/shoes/m/kamito-tm-legend-3.webp', 2),
('SP045', 'PINK', '/images/shoes/m/anta-pg7-journey-1.webp', 0),
('SP045', 'WHITE', '/images/shoes/m/anta-pg7-journey-2.webp', 1),
('SP045', 'BEIGE', '/images/shoes/m/anta-pg7-journey-3.webp', 2),
('SP046', 'BLACK', '/images/shoes/m/li-ning-chaoying-1.webp', 0),
('SP046', 'WHITE', '/images/shoes/m/li-ning-chaoying-2.webp', 1),
('SP047', 'WHITE', '/images/shoes/m/anta-pg7-travel-1.webp', 0),
('SP048', 'ORANGE', '/images/shoes/m/li-ning-feidian-6-challenger-1.webp', 0),
('SP048', 'WHITE', '/images/shoes/m/li-ning-feidian-6-challenger-2.webp', 1),
('SP048', 'GRAY', '/images/shoes/m/li-ning-feidian-6-challenger-3.webp', 2),
('SP049', 'PINK', '/images/shoes/m/anta-city-commuting-1.webp', 0),
('SP049', 'BLUE', '/images/shoes/m/anta-city-commuting-2.webp', 1),
('SP049', 'WHITE', '/images/shoes/m/anta-city-commuting-3.webp', 2),
('SP050', 'WHITE', '/images/shoes/m/li-ning-chaoying-pro-1.webp', 0),
('SP050', 'PINK', '/images/shoes/m/li-ning-chaoying-pro-2.webp', 1),
('SP050', 'BEIGE', '/images/shoes/m/li-ning-chaoying-pro-3.webp', 2),
('SP051', 'ORANGE', '/images/shoes/m/anta-c202-7-1.webp', 0),
('SP051', 'PINK', '/images/shoes/m/anta-c202-7-2.webp', 1),
('SP051', 'GRAY', '/images/shoes/m/anta-c202-7-3.webp', 2),
('SP052', 'YELLOW', '/images/shoes/m/li-ning-chitu-9-pro-1.webp', 0),
('SP052', 'BLACK', '/images/shoes/m/li-ning-chitu-9-pro-2.webp', 1),
('SP053', 'GRAY', '/images/shoes/m/anta-pg7-travel-3-1.webp', 0),
('SP053', 'WHITE', '/images/shoes/m/anta-pg7-travel-3-2.webp', 1),
('SP054', 'BLACK', '/images/shoes/m/li-ning-infinity-5-1.webp', 0),
('SP054', 'WHITE', '/images/shoes/m/li-ning-infinity-5-2.webp', 1),
('SP055', 'BLACK', '/images/shoes/m/anta-pg7-journey-3-1.webp', 0),
('SP055', 'PURPLE', '/images/shoes/m/anta-pg7-journey-3-2.webp', 1),
('SP055', 'GRAY', '/images/shoes/m/anta-pg7-journey-3-3.webp', 2),
('SP056', 'NAVY', '/images/shoes/m/li-ning-jinghong-comfy-1.webp', 0),
('SP056', 'GRAY', '/images/shoes/m/li-ning-jinghong-comfy-2.webp', 1),
('SP056', 'WHITE', '/images/shoes/m/li-ning-jinghong-comfy-3.webp', 2),
('SP057', 'WHITE', '/images/shoes/m/anta-zone-2-90-1.webp', 0),
('SP057', 'PINK', '/images/shoes/m/anta-zone-2-90-2.webp', 1),
('SP057', 'PURPLE', '/images/shoes/m/anta-zone-2-90-3.webp', 2),
('SP058', 'BLUE', '/images/shoes/m/li-ning-chitu-9-1.webp', 0),
('SP058', 'WHITE', '/images/shoes/m/li-ning-chitu-9-2.webp', 1),
('SP058', 'BEIGE', '/images/shoes/m/li-ning-chitu-9-3.webp', 2),
('SP059', 'GRAY', '/images/shoes/m/anta-light-cloud-1.webp', 0),
('SP059', 'BLACK', '/images/shoes/m/anta-light-cloud-2.webp', 1),
('SP060', 'PURPLE', '/images/shoes/m/li-ning-feidian-5-1.webp', 0),
('SP060', 'BLACK', '/images/shoes/m/li-ning-feidian-5-2.webp', 1),
('SP060', 'ORANGE', '/images/shoes/m/li-ning-feidian-5-3.webp', 2),
('SP061', 'RED', '/images/shoes/m/kamito-artista-kl-tf-1.webp', 0),
('SP061', 'WHITE', '/images/shoes/m/kamito-artista-kl-tf-2.webp', 1),
('SP062', 'MINT', '/images/shoes/m/zocker-inspire-pro-gen-2-1.webp', 0),
('SP062', 'RED', '/images/shoes/m/zocker-inspire-pro-gen-2-2.webp', 1),
('SP062', 'PINK', '/images/shoes/m/zocker-inspire-pro-gen-2-3.webp', 2),
('SP063', 'WHITE', '/images/shoes/m/nike-tiempo-maestro-academy-mg-1.webp', 0),
('SP063', 'BEIGE', '/images/shoes/m/nike-tiempo-maestro-academy-mg-3.webp', 1),
('SP064', 'MINT', '/images/shoes/m/adidas-f50-hyperfast-elite-fg-1.webp', 0),
('SP064', 'WHITE', '/images/shoes/m/adidas-f50-hyperfast-elite-fg-2.webp', 1),
('SP064', 'YELLOW', '/images/shoes/m/adidas-f50-hyperfast-elite-fg-3.webp', 2),
('SP065', 'PINK', '/images/shoes/m/puma-ultra-ultimate-cage-tt-1.webp', 0),
('SP065', 'WHITE', '/images/shoes/m/puma-ultra-ultimate-cage-tt-2.webp', 1),
('SP065', 'ORANGE', '/images/shoes/m/puma-ultra-ultimate-cage-tt-3.webp', 2),
('SP066', 'BLUE', '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-1.webp', 0),
('SP066', 'WHITE', '/images/shoes/m/mizuno-morelia-neo-v-pro-tf-2.webp', 1),
('SP067', 'WHITE', '/images/shoes/m/kelme-v-mach-3-0-4-tf-1.webp', 0),
('SP067', 'MINT', '/images/shoes/m/kelme-v-mach-3-0-4-tf-2.webp', 1),
('SP067', 'BLUE', '/images/shoes/m/kelme-v-mach-3-0-4-tf-3.webp', 2),
('SP068', 'WHITE', '/images/shoes/m/joma-top-flex-2602-in-1.webp', 0),
('SP069', 'WHITE', '/images/shoes/m/asics-ds-light-club-tf-1.webp', 0),
('SP070', 'YELLOW', '/images/shoes/m/x-munich-prisma-25-verde-1.webp', 0),
('SP071', 'WHITE', '/images/shoes/m/kamito-artista-pro-tf-1.webp', 0),
('SP071', 'RED', '/images/shoes/m/kamito-artista-pro-tf-3.webp', 1),
('SP072', 'BLACK', '/images/shoes/m/zocker-winner-energy-gen-ii-1.webp', 0),
('SP072', 'YELLOW', '/images/shoes/m/zocker-winner-energy-gen-ii-2.webp', 1),
('SP072', 'RED', '/images/shoes/m/zocker-winner-energy-gen-ii-3.webp', 2),
('SP073', 'YELLOW', '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-1.webp', 0),
('SP073', 'WHITE', '/images/shoes/m/nike-mercurial-superfly-11-academy-tf-2.webp', 1),
('SP074', 'MINT', '/images/shoes/m/adidas-f50-hyperfast-league-tf-1.webp', 0),
('SP074', 'BLACK', '/images/shoes/m/adidas-f50-hyperfast-league-tf-2.webp', 1),
('SP074', 'WHITE', '/images/shoes/m/adidas-f50-hyperfast-league-tf-3.webp', 2),
('SP075', 'WHITE', '/images/shoes/m/puma-ultra-match-tt-1.webp', 0),
('SP075', 'ORANGE', '/images/shoes/m/puma-ultra-match-tt-2.webp', 1),
('SP076', 'BLUE', '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-1.webp', 0),
('SP076', 'WHITE', '/images/shoes/m/mizuno-morelia-sala-beta-japan-tf-2.webp', 1),
('SP077', 'WHITE', '/images/shoes/m/kelme-flash-6-0-4-tf-1.webp', 0),
('SP077', 'MINT', '/images/shoes/m/kelme-flash-6-0-4-tf-2.webp', 1),
('SP078', 'WHITE', '/images/shoes/m/joma-top-flex-rebound-in-2632-1.webp', 0),
('SP079', 'WHITE', '/images/shoes/m/asics-calcetto-wd-9-ic-1.webp', 0),
('SP080', 'YELLOW', '/images/shoes/m/x-munich-prisma-23-amarillo-1.webp', 0),
('SP081', 'WHITE', '/images/shoes/m/kamito-artista-2-kl-tf-classic-1.webp', 0),
('SP081', 'MINT', '/images/shoes/m/kamito-artista-2-kl-tf-classic-2.webp', 1),
('SP082', 'ORANGE', '/images/shoes/m/zocker-winner-energy-1.webp', 0),
('SP082', 'BLUE', '/images/shoes/m/zocker-winner-energy-2.webp', 1),
('SP082', 'RED', '/images/shoes/m/zocker-winner-energy-3.webp', 2),
('SP083', 'RED', '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-1.webp', 0),
('SP083', 'BLACK', '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-2.webp', 1),
('SP083', 'WHITE', '/images/shoes/m/nike-mercurial-vapor-17-pro-tf-3.webp', 2),
('SP084', 'BEIGE', '/images/shoes/m/anta-kt-bm-1.webp', 0),
('SP084', 'WHITE', '/images/shoes/m/anta-kt-bm-3.webp', 1),
('SP085', 'YELLOW', '/images/shoes/m/li-ning-abfv025-1.webp', 0),
('SP085', 'PINK', '/images/shoes/m/li-ning-abfv025-2.webp', 1),
('SP085', 'BLACK', '/images/shoes/m/li-ning-abfv025-3.webp', 2),
('SP086', 'YELLOW', '/images/shoes/m/361-zen-viii-1.webp', 0),
('SP086', 'PINK', '/images/shoes/m/361-zen-viii-2.webp', 1),
('SP086', 'BLACK', '/images/shoes/m/361-zen-viii-3.webp', 2),
('SP087', 'PINK', '/images/shoes/m/rigorer-rebound-1-1.webp', 0),
('SP087', 'GRAY', '/images/shoes/m/rigorer-rebound-1-2.webp', 1),
('SP087', 'WHITE', '/images/shoes/m/rigorer-rebound-1-3.webp', 2),
('SP088', 'GREEN', '/images/shoes/m/and1-attack-4-0-racer-se-1.webp', 0),
('SP088', 'GRAY', '/images/shoes/m/and1-attack-4-0-racer-se-2.webp', 1),
('SP088', 'WHITE', '/images/shoes/m/and1-attack-4-0-racer-se-3.webp', 2),
('SP089', 'WHITE', '/images/shoes/m/anta-shock-wave-8-1.webp', 0),
('SP089', 'BLACK', '/images/shoes/m/anta-shock-wave-8-2.webp', 1),
('SP089', 'ORANGE', '/images/shoes/m/anta-shock-wave-8-3.webp', 2),
('SP090', 'MINT', '/images/shoes/m/li-ning-way-of-wade-11-1.webp', 0),
('SP090', 'BLACK', '/images/shoes/m/li-ning-way-of-wade-11-2.webp', 1),
('SP090', 'PINK', '/images/shoes/m/li-ning-way-of-wade-11-3.webp', 2),
('SP091', 'BLACK', '/images/shoes/m/361-joker-2-1.webp', 0),
('SP091', 'WHITE', '/images/shoes/m/361-joker-2-2.webp', 1),
('SP091', 'MINT', '/images/shoes/m/361-joker-2-3.webp', 2),
('SP092', 'GREEN', '/images/shoes/m/rigorer-bp1-1.webp', 0),
('SP092', 'GRAY', '/images/shoes/m/rigorer-bp1-2.webp', 1),
('SP092', 'RED', '/images/shoes/m/rigorer-bp1-3.webp', 2),
('SP093', 'PURPLE', '/images/shoes/m/and1-mad-game-pro-1.webp', 0),
('SP093', 'WHITE', '/images/shoes/m/and1-mad-game-pro-2.webp', 1),
('SP093', 'BLACK', '/images/shoes/m/and1-mad-game-pro-3.webp', 2),
('SP094', 'GRAY', '/images/shoes/m/anta-light-cavalry-10-1.webp', 0),
('SP094', 'BEIGE', '/images/shoes/m/anta-light-cavalry-10-2.webp', 1),
('SP094', 'PINK', '/images/shoes/m/anta-light-cavalry-10-3.webp', 2),
('SP095', 'ORANGE', '/images/shoes/m/li-ning-wade-808-6-ultra-1.webp', 0),
('SP095', 'RED', '/images/shoes/m/li-ning-wade-808-6-ultra-2.webp', 1),
('SP095', 'GRAY', '/images/shoes/m/li-ning-wade-808-6-ultra-3.webp', 2),
('SP096', 'RED', '/images/shoes/m/361-ag-6-1.webp', 0),
('SP096', 'MINT', '/images/shoes/m/361-ag-6-2.webp', 1),
('SP096', 'PURPLE', '/images/shoes/m/361-ag-6-3.webp', 2),
('SP097', 'WHITE', '/images/shoes/m/rigorer-ar-battle-2-1.webp', 0),
('SP097', 'BLACK', '/images/shoes/m/rigorer-ar-battle-2-2.webp', 1),
('SP098', 'BLACK', '/images/shoes/m/and1-attack-4-0-1.webp', 0),
('SP098', 'GRAY', '/images/shoes/m/and1-attack-4-0-2.webp', 1),
('SP099', 'BLACK', '/images/shoes/m/anta-shock-wave-7-0-pro-1.webp', 0),
('SP099', 'PURPLE', '/images/shoes/m/anta-shock-wave-7-0-pro-2.webp', 1),
('SP099', 'ORANGE', '/images/shoes/m/anta-shock-wave-7-0-pro-3.webp', 2),
('SP100', 'RED', '/images/shoes/m/li-ning-wade-808-6-ultra-fear-1.webp', 0),
('SP100', 'GREEN', '/images/shoes/m/li-ning-wade-808-6-ultra-fear-2.webp', 1),
('SP100', 'BLACK', '/images/shoes/m/li-ning-wade-808-6-ultra-fear-3.webp', 2),
('SP101', 'PURPLE', '/images/shoes/m/361-nikola-jokic-joker-1-1.webp', 0),
('SP101', 'BEIGE', '/images/shoes/m/361-nikola-jokic-joker-1-2.webp', 1),
('SP101', 'BLACK', '/images/shoes/m/361-nikola-jokic-joker-1-3.webp', 2),
('SP102', 'PINK', '/images/shoes/m/rigorer-ar1-1.webp', 0),
('SP102', 'BLACK', '/images/shoes/m/rigorer-ar1-2.webp', 1),
('SP102', 'BLUE', '/images/shoes/m/rigorer-ar1-3.webp', 2),
('SP103', 'RED', '/images/shoes/m/and1-tai-chi-1.webp', 0),
('SP103', 'WHITE', '/images/shoes/m/and1-tai-chi-2.webp', 1),
('SP104', 'BEIGE', '/images/shoes/m/anta-kai-2-team-1.webp', 0),
('SP104', 'WHITE', '/images/shoes/m/anta-kai-2-team-2.webp', 1),
('SP104', 'BLACK', '/images/shoes/m/anta-kai-2-team-3.webp', 2),
('SP105', 'MINT', '/images/shoes/m/li-ning-wade-shadow-7-mismatch-1.webp', 0),
('SP105', 'PINK', '/images/shoes/m/li-ning-wade-shadow-7-mismatch-2.webp', 1),
('SP105', 'BLACK', '/images/shoes/m/li-ning-wade-shadow-7-mismatch-3.webp', 2),
('SP106', 'WHITE', '/images/shoes/m/361-shuffle-2-1.webp', 0),
('SP106', 'BLACK', '/images/shoes/m/361-shuffle-2-2.webp', 1),
('SP107', 'WHITE', '/images/shoes/m/biti-s-eros-1.webp', 0),
('SP107', 'GRAY', '/images/shoes/m/biti-s-eros-2.webp', 1),
('SP107', 'PINK', '/images/shoes/m/biti-s-eros-3.webp', 2),
('SP108', 'BLACK', '/images/shoes/m/kamito-novastep-1.webp', 0),
('SP108', 'WHITE', '/images/shoes/m/kamito-novastep-2.webp', 1),
('SP109', 'NAVY', '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-1.webp', 0),
('SP109', 'BLACK', '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-2.webp', 1),
('SP109', 'WHITE', '/images/shoes/m/converse-chuck-taylor-all-star-classic-low-top-3.webp', 2),
('SP110', 'BEIGE', '/images/shoes/m/vans-authentic-1.webp', 0),
('SP110', 'BLACK', '/images/shoes/m/vans-authentic-2.webp', 1),
('SP111', 'WHITE', '/images/shoes/m/k-swiss-classic-pro-1.webp', 0),
('SP111', 'BLUE', '/images/shoes/m/k-swiss-classic-pro-2.webp', 1),
('SP112', 'WHITE', '/images/shoes/m/biti-s-crewmate-1.webp', 0),
('SP112', 'RED', '/images/shoes/m/biti-s-crewmate-3.webp', 1),
('SP113', 'BLUE', '/images/shoes/m/kamito-ls01-1.webp', 0),
('SP113', 'RED', '/images/shoes/m/kamito-ls01-2.webp', 1),
('SP114', 'WHITE', '/images/shoes/m/converse-chuck-taylor-all-star-1.webp', 0),
('SP114', 'BLACK', '/images/shoes/m/converse-chuck-taylor-all-star-2.webp', 1),
('SP115', 'WHITE', '/images/shoes/m/vans-slip-on-1.webp', 0),
('SP115', 'BLACK', '/images/shoes/m/vans-slip-on-3.webp', 1),
('SP116', 'WHITE', '/images/shoes/m/k-swiss-classic-vn-1.webp', 0),
('SP116', 'GREEN', '/images/shoes/m/k-swiss-classic-vn-3.webp', 1),
('SP117', 'PINK', '/images/shoes/m/biti-s-soulmate-1.webp', 0),
('SP117', 'WHITE', '/images/shoes/m/biti-s-soulmate-2.webp', 1),
('SP117', 'BROWN', '/images/shoes/m/biti-s-soulmate-3.webp', 2),
('SP118', 'GRAY', '/images/shoes/m/kamito-ls03-1.webp', 0),
('SP119', 'BLACK', '/images/shoes/m/converse-chuck-taylor-all-star-move-1.webp', 0),
('SP119', 'WHITE', '/images/shoes/m/converse-chuck-taylor-all-star-move-2.webp', 1),
('SP120', 'WHITE', '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-1.webp', 0),
('SP120', 'BLACK', '/images/shoes/m/vans-authentic-44-dx-anaheim-factory-2.webp', 1),
('SP121', 'GREEN', '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-1.webp', 0),
('SP121', 'GRAY', '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-2.webp', 1),
('SP121', 'WHITE', '/images/shoes/m/k-swiss-ksrc-classic-66-nxt-3.webp', 2),
('SP122', 'PURPLE', '/images/shoes/m/biti-s-embrace-1.webp', 0),
('SP122', 'BLACK', '/images/shoes/m/biti-s-embrace-2.webp', 1),
('SP123', 'BLUE', '/images/shoes/m/kamito-ls04-1.webp', 0),
('SP123', 'WHITE', '/images/shoes/m/kamito-ls04-2.webp', 1),
('SP124', 'WHITE', '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-1.webp', 0),
('SP124', 'BLACK', '/images/shoes/m/converse-chuck-taylor-all-star-1970s-hi-top-2.webp', 1),
('SP125', 'RED', '/images/shoes/m/vans-classic-slip-on-1.webp', 0),
('SP126', 'WHITE', '/images/shoes/m/k-swiss-classic-vn-vlc-1.webp', 0),
('SP126', 'BLACK', '/images/shoes/m/k-swiss-classic-vn-vlc-2.webp', 1),
('SP127', 'WHITE', '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-1.webp', 0),
('SP127', 'BLACK', '/images/shoes/m/converse-chuck-taylor-all-star-1970s-low-top-2.webp', 1),
('SP128', 'PINK', '/images/shoes/m/vans-lx-classic-slip-on-98-1.webp', 0),
('SP129', 'NAVY', '/images/shoes/m/k-swiss-lozan-klub-sde-1.webp', 0),
('SP130', 'RED', '/images/shoes/m/kamito-alpha-1.webp', 0),
('SP130', 'BLUE', '/images/shoes/m/kamito-alpha-2.webp', 1),
('SP130', 'WHITE', '/images/shoes/m/kamito-alpha-3.webp', 2),
('SP131', 'WHITE', '/images/shoes/m/k-swiss-hypercourt-express-2-1.webp', 0),
('SP131', 'BLUE', '/images/shoes/m/k-swiss-hypercourt-express-2-3.webp', 1),
('SP132', 'BEIGE', '/images/shoes/m/wilson-intrigue-pro-1.webp', 0),
('SP132', 'WHITE', '/images/shoes/m/wilson-intrigue-pro-2.webp', 1),
('SP132', 'GREEN', '/images/shoes/m/wilson-intrigue-pro-3.webp', 2),
('SP133', 'RED', '/images/shoes/m/li-ning-secure-pro-1.webp', 0),
('SP133', 'BLACK', '/images/shoes/m/li-ning-secure-pro-2.webp', 1),
('SP133', 'GREEN', '/images/shoes/m/li-ning-secure-pro-3.webp', 2),
('SP134', 'WHITE', '/images/shoes/m/kamito-baseline-1.webp', 0),
('SP134', 'BLUE', '/images/shoes/m/kamito-baseline-2.webp', 1),
('SP135', 'WHITE', '/images/shoes/m/k-swiss-speedex-1.webp', 0),
('SP136', 'WHITE', '/images/shoes/m/wilson-intrigue-tour-1.webp', 0),
('SP137', 'PINK', '/images/shoes/m/li-ning-sortie-pro-1.webp', 0),
('SP137', 'PURPLE', '/images/shoes/m/li-ning-sortie-pro-2.webp', 1),
('SP138', 'BLUE', '/images/shoes/m/kamito-ace-1.webp', 0),
('SP138', 'WHITE', '/images/shoes/m/kamito-ace-3.webp', 1),
('SP139', 'WHITE', '/images/shoes/m/k-swiss-ultrashot-4-1.webp', 0),
('SP139', 'PINK', '/images/shoes/m/k-swiss-ultrashot-4-2.webp', 1),
('SP139', 'BLACK', '/images/shoes/m/k-swiss-ultrashot-4-3.webp', 2),
('SP140', 'WHITE', '/images/shoes/m/wilson-rush-pro-5-1.webp', 0),
('SP140', 'GREEN', '/images/shoes/m/wilson-rush-pro-5-3.webp', 1),
('SP141', 'BLACK', '/images/shoes/m/li-ning-sortie-se-1.webp', 0),
('SP141', 'WHITE', '/images/shoes/m/li-ning-sortie-se-2.webp', 1),
('SP142', 'BLUE', '/images/shoes/m/kamito-voltage-pro-1.webp', 0),
('SP142', 'WHITE', '/images/shoes/m/kamito-voltage-pro-3.webp', 1),
('SP143', 'GREEN', '/images/shoes/m/k-swiss-ultrashot-light-2-1.webp', 0),
('SP143', 'WHITE', '/images/shoes/m/k-swiss-ultrashot-light-2-2.webp', 1),
('SP143', 'NAVY', '/images/shoes/m/k-swiss-ultrashot-light-2-3.webp', 2),
('SP144', 'BLACK', '/images/shoes/m/wilson-rush-tour-5-1.webp', 0),
('SP144', 'GREEN', '/images/shoes/m/wilson-rush-tour-5-2.webp', 1),
('SP144', 'WHITE', '/images/shoes/m/wilson-rush-tour-5-3.webp', 2),
('SP145', 'WHITE', '/images/shoes/m/li-ning-hard-king-1.webp', 0),
('SP146', 'BLUE', '/images/shoes/m/kamito-all-court-v2-1.webp', 0),
('SP146', 'PINK', '/images/shoes/m/kamito-all-court-v2-2.webp', 1),
('SP146', 'RED', '/images/shoes/m/kamito-all-court-v2-3.webp', 2),
('SP147', 'BLUE', '/images/shoes/m/k-swiss-ultracourt-club-1.webp', 0),
('SP147', 'WHITE', '/images/shoes/m/k-swiss-ultracourt-club-2.webp', 1),
('SP147', 'NAVY', '/images/shoes/m/k-swiss-ultracourt-club-3.webp', 2),
('SP148', 'WHITE', '/images/shoes/m/wilson-rush-lite-5-1.webp', 0),
('SP148', 'GREEN', '/images/shoes/m/wilson-rush-lite-5-2.webp', 1),
('SP149', 'NAVY', '/images/shoes/m/li-ning-atav003-1.webp', 0),
('SP150', 'BLUE', '/images/shoes/m/kamito-brillant-v2-1.webp', 0),
('SP150', 'WHITE', '/images/shoes/m/kamito-brillant-v2-2.webp', 1),
('SP150', 'PINK', '/images/shoes/m/kamito-brillant-v2-3.webp', 2),
('SP151', 'PURPLE', '/images/shoes/m/k-swiss-ultrashot-light-1.webp', 0),
('SP151', 'WHITE', '/images/shoes/m/k-swiss-ultrashot-light-2.webp', 1),
('SP152', 'WHITE', '/images/shoes/m/wilson-courtglide-1.webp', 0),
('SP152', 'BLACK', '/images/shoes/m/wilson-courtglide-2.webp', 1)
) AS v(ma, mau, anh, thu_tu)
JOIN san_pham sp ON sp.ma_san_pham = v.ma
JOIN mau_sac ms ON ms.ma_mau_sac = v.mau;
GO

/* ===== UC-AD-77: DỮ LIỆU MẪU MỞ RỘNG — KẾT THÚC ===== */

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

/*
    Mã hóa đơn: HD + ngày tháng năm - giờ phút theo ngay_tao đổi sang giờ VN (ngay_tao lưu UTC; giống MaHoaDon ở backend),
    trùng phút thêm -2, -3… theo thứ tự id. Hóa đơn mẫu ở trên chỉ ghi mã tạm HD001…HD005.
    Câu này giống code/tools/doi-ma-hoa-don.sql.
*/
WITH m AS (
    SELECT id_hoa_don,
           'HD' + FORMAT(DATEADD(HOUR, 7, ngay_tao), 'ddMMyyyy-HHmm') AS goc,
           ROW_NUMBER() OVER (PARTITION BY FORMAT(DATEADD(HOUR, 7, ngay_tao), 'ddMMyyyy-HHmm') ORDER BY id_hoa_don) AS n
    FROM hoa_don
)
UPDATE h
SET ma_hoa_don = CASE WHEN m.n = 1 THEN m.goc ELSE m.goc + '-' + CAST(m.n AS VARCHAR(3)) END
FROM hoa_don h
JOIN m ON m.id_hoa_don = h.id_hoa_don;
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
    'PT002',
    2,
    2,
    0,
    '2026-06-15 09:00:00',
    4,
    '2026-06-15 10:00:00',
    1,
    1,
    N'Lỗi đế giày, đủ điều kiện trả hàng',
    2,
    '2026-06-15 13:00:00',
    1,
    N'Đồng ý đổi sản phẩm mới cho khách',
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
    N'Sản phẩm lỗi, trả nhà máy',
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
   25b. KHÁCH MẪU CHO NHÓM KHÁCH CỦA PHIẾU CÁ NHÂN (#201)
   KH901 Hạng Vàng · KH902 Lâu không mua · KH903 Sinh nhật trong tháng — ngày tính theo lúc chạy
   script. Giống code/tools/them-khach-nhom-voucher.sql.
   ============================================================ */

IF NOT EXISTS (SELECT 1 FROM khach_hang WHERE ma_khach_hang IN ('KH901', 'KH902', 'KH903'))
BEGIN
    DECLARE @now DATETIME = SYSUTCDATETIME();
    DECLARE @homNayVN DATE = CAST(DATEADD(HOUR, 7, @now) AS DATE);
    DECLARE @cash INT = (SELECT id_phuong_thuc_thanh_toan FROM phuong_thuc_thanh_toan WHERE ma_phuong_thuc = 'CASH');
    DECLARE @nv INT = (SELECT TOP 1 id_nhan_vien FROM nhan_vien ORDER BY id_nhan_vien);
    DECLARE @maNv NVARCHAR(50) = (SELECT ma_nhan_vien FROM nhan_vien WHERE id_nhan_vien = @nv);

    -- biến thể đắt nhất đang có giá: dùng cho cả 2 đơn
    DECLARE @spct INT, @sku VARCHAR(50), @tenSp NVARCHAR(255), @gia DECIMAL(19, 2);
    SELECT TOP 1 @spct = ct.id_san_pham_chi_tiet, @sku = ct.sku, @tenSp = sp.ten_san_pham, @gia = ct.don_gia
    FROM san_pham_chi_tiet ct JOIN san_pham sp ON sp.id_san_pham = ct.id_san_pham
    WHERE ct.don_gia > 0 AND ct.trang_thai_xoa = 0
    ORDER BY ct.don_gia DESC, ct.id_san_pham_chi_tiet;

    -- khách
    INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, gioi_tinh, so_dien_thoai, email, dia_chi, ngay_sinh,
                            ngay_tao_ma, ngay_cap_nhat, trang_thai, trang_thai_xoa)
    VALUES
    ('KH901', N'Trương Hoàng Kim', N'Nữ', '0919000901', 'hoangkim.kh901@example.com', N'Hà Nội',
     '1990-04-12', DATEADD(DAY, -60, @now), @now, 1, 0),
    ('KH902', N'Lý Văn Lâu', N'Nam', '0919000902', 'vanlau.kh902@example.com', N'Hải Phòng',
     '1993-08-20', DATEADD(DAY, -200, @now), @now, 1, 0),
    ('KH903', N'Mai Thu Sinh', N'Nữ', '0919000903', 'thusinh.kh903@example.com', N'Hà Nội',
     DATEFROMPARTS(1998, MONTH(@homNayVN), 15), DATEADD(DAY, -45, @now), @now, 1, 0);

    -- 2 đơn Hoàn thành mua tại quầy: KH901 ≥ 15 triệu 30 ngày trước, KH902 1 đôi 120 ngày trước
    DECLARE @don TABLE (ma_khach VARCHAR(20), so_ngay INT, so_luong INT);
    INSERT INTO @don VALUES ('KH901', 30, CEILING(15000000 / @gia) + 1), ('KH902', 120, 1);

    DECLARE @maKhach VARCHAR(20), @soNgay INT, @sl INT, @t DATETIME, @idKhach INT, @tong DECIMAL(19, 2), @idHd INT;
    DECLARE c CURSOR LOCAL FAST_FORWARD FOR SELECT ma_khach, so_ngay, so_luong FROM @don;
    OPEN c;
    FETCH NEXT FROM c INTO @maKhach, @soNgay, @sl;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        SET @t = DATEADD(DAY, -@soNgay, @now);
        SET @tong = @gia * @sl;
        SELECT @idKhach = id_khach_hang FROM khach_hang WHERE ma_khach_hang = @maKhach;

        INSERT INTO hoa_don (id_khach_hang, id_nhan_vien, ma_hoa_don, tong_tien_ban_dau, tien_giam_gia, tong_tien_phai_tra,
                             tong_tien_da_thanh_toan, tien_con_thieu, ten_nguoi_nhan, so_dien_thoai, ghi_chu,
                             nguoi_tao, ngay_tao, ngay_cap_nhat, trang_thai, loai_hoa_don)
        SELECT @idKhach, @nv, 'HD' + FORMAT(DATEADD(HOUR, 7, @t), 'ddMMyyyy-HHmm'), @tong, 0, @tong,
               @tong, 0, k.ten_khach_hang, k.so_dien_thoai, N'Mua tại cửa hàng (dữ liệu mẫu nhóm khách #201)',
               @maNv, @t, @t, 3, 0
        FROM khach_hang k WHERE k.id_khach_hang = @idKhach;
        SET @idHd = SCOPE_IDENTITY();

        INSERT INTO hoa_don_chi_tiet (id_hoa_don, id_san_pham_chi_tiet, sku, ten_san_pham, don_gia, so_luong, tien_giam, thanh_tien, ngay_tao)
        VALUES (@idHd, @spct, @sku, @tenSp, @gia, @sl, 0, @tong, @t);

        INSERT INTO thanh_toan_hoa_don (id_hoa_don, id_phuong_thuc_thanh_toan, so_tien, thoi_gian_thanh_toan, trang_thai, ghi_chu, nguoi_tao, ngay_tao)
        VALUES (@idHd, @cash, @tong, @t, 1, N'Thanh toán đủ bằng tiền mặt', @maNv, @t);

        INSERT INTO lich_su_hoa_don (id_hoa_don, id_nhan_vien, trang_thai_cu, trang_thai_moi, ghi_chu, thoi_gian_thay_doi, nguoi_tao, ngay_tao)
        VALUES (@idHd, @nv, NULL, 0, N'Tạo hóa đơn', @t, @maNv, @t),
               (@idHd, @nv, 0, 3, N'Hoàn thành giao dịch', DATEADD(MINUTE, 5, @t), @maNv, @t);

        FETCH NEXT FROM c INTO @maKhach, @soNgay, @sl;
    END
    CLOSE c;
    DEALLOCATE c;

    PRINT N'Đã thêm 3 khách mẫu nhóm voucher (KH901–KH903) và 2 đơn hoàn thành';
END
ELSE
    PRINT N'Đã có KH901–KH903 — bỏ qua';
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
   25e. DỮ LIỆU MẪU 30 KHÁCH HÀNG — NGÀY SINH, EMAIL ĐÃ XÁC THỰC, HẠNG THÀNH VIÊN (#219)
   ============================================================ */

/*
   #219: dữ liệu mẫu khách hàng — đủ 30 khách:
     - Thêm 16 khách KH012–KH027 (có tài khoản: đăng nhập bằng email / SĐT, mật khẩu 123456).
     - Cả 30 khách: ngày sinh, email, email đã xác thực. Khách cũ chỉ được ĐIỀN chỗ còn trống (ngày sinh, mật khẩu
       123456, cờ xác thực email) — không sửa email / ngày sinh / đơn hàng có sẵn.
     - Tháng sinh: 12 tháng tháng nào cũng có khách.
     - Hạng thành viên (theo chi tiêu đơn Hoàn thành 12 tháng gần nhất): Vàng 6 · Bạc 9 · Đồng 15.
       Khách cần lên hạng mà chưa đủ chi tiêu thì thêm 1 đơn mẫu Hoàn thành mua tại quầy (không trừ tồn kho),
       kèm điểm tích lũy (1% / 1.000đ) + lịch sử điểm.
   Chạy lại nhiều lần vẫn ra cùng kết quả. Khối này cũng nằm trong code/sqlBshoes.sql (mục 25e).

   Chạy trên DB đang dùng (đổi tên DB nếu khác):
     sqlcmd -S localhost,1433 -U sa -P <mật khẩu> -d BShoes -I -f 65001 -i code/tools/them-30-khach.sql
*/
SET NOCOUNT ON;

DECLARE @now DATETIME = SYSUTCDATETIME();
-- mật khẩu "123456" (BCrypt, cùng chuỗi với tài khoản mẫu nhathuy)
DECLARE @mk VARCHAR(255) = '$2a$12$mSSwUZHCW.V0Cc4z2XsfduV1elyN6giMW7RexUJi2W13ozwh4l3NO';

-- 1) 16 khách mới -----------------------------------------------------------------------------------------
DECLARE @moi TABLE (ma VARCHAR(20), ten NVARCHAR(100), gt NVARCHAR(10), sdt VARCHAR(20), email VARCHAR(100),
                    dia_chi NVARCHAR(255), ngay_sinh DATE, tao_truoc_ngay INT);
INSERT INTO @moi VALUES
('KH012', N'Phạm Gia Huy',      N'Nam', '0913000012', 'giahuy.kh012@example.com',    N'Cầu Giấy, Hà Nội',        '1995-01-08', 300),
('KH013', N'Đỗ Thu Hà',         N'Nữ',  '0913000013', 'thuha.kh013@example.com',     N'Hai Bà Trưng, Hà Nội',    '1997-02-14', 280),
('KH014', N'Vũ Minh Quân',      N'Nam', '0913000014', 'minhquan.kh014@example.com',  N'Đống Đa, Hà Nội',         '2001-03-21', 10),
('KH015', N'Bùi Khánh Linh',    N'Nữ',  '0913000015', 'khanhlinh.kh015@example.com', N'Ba Đình, Hà Nội',         '1992-05-03', 350),
('KH016', N'Hoàng Đức Anh',     N'Nam', '0913000016', 'ducanh.kh016@example.com',    N'Thanh Xuân, Hà Nội',      '1999-06-17', 5),
('KH017', N'Ngô Phương Thảo',   N'Nữ',  '0913000017', 'phuongthao.kh017@example.com',N'Long Biên, Hà Nội',       '1996-07-09', 240),
('KH018', N'Đặng Quốc Việt',    N'Nam', '0913000018', 'quocviet.kh018@example.com',  N'Hải Châu, Đà Nẵng',       '1994-09-25', 60),
('KH019', N'Trịnh Mai Anh',     N'Nữ',  '0913000019', 'maianh.kh019@example.com',    N'Quận 1, TP. Hồ Chí Minh', '1998-10-02', 210),
('KH020', N'Lê Hoàng Nam',      N'Nam', '0913000020', 'hoangnam.kh020@example.com',  N'Quận 3, TP. Hồ Chí Minh', '1990-12-19', 320),
('KH021', N'Phan Ngọc Ánh',     N'Nữ',  '0913000021', 'ngocanh.kh021@example.com',   N'Ngô Quyền, Hải Phòng',    '2000-01-27', 15),
('KH022', N'Tạ Minh Khoa',      N'Nam', '0913000022', 'minhkhoa.kh022@example.com',  N'Ninh Kiều, Cần Thơ',      '1993-03-05', 180),
('KH023', N'Lương Bảo Ngọc',    N'Nữ',  '0913000023', 'baongoc.kh023@example.com',   N'TP. Huế',                 '2002-04-30', 90),
('KH024', N'Hồ Thanh Tùng',     N'Nam', '0913000024', 'thanhtung.kh024@example.com', N'TP. Vinh, Nghệ An',       '1997-06-11', 120),
('KH025', N'Châu Thùy Dương',   N'Nữ',  '0913000025', 'thuyduong.kh025@example.com', N'Quận 7, TP. Hồ Chí Minh', '1991-08-08', 330),
('KH026', N'Kiều Văn Thắng',    N'Nam', '0913000026', 'vanthang.kh026@example.com',  N'Biên Hòa, Đồng Nai',      '1995-10-23', 45),
('KH027', N'Mạc Hải Yến',       N'Nữ',  '0913000027', 'haiyen.kh027@example.com',    N'Thủ Đức, TP. Hồ Chí Minh','1999-11-30', 260);

INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, gioi_tinh, so_dien_thoai, email, email_da_xac_thuc, mat_khau,
                        dia_chi, ngay_sinh, nguoi_tao_ma, ngay_tao_ma, ngay_cap_nhat, trang_thai, trang_thai_xoa)
SELECT m.ma, m.ten, m.gt, m.sdt, m.email, m.email, @mk, m.dia_chi, m.ngay_sinh, N'Dữ liệu mẫu #219',
       DATEADD(DAY, -m.tao_truoc_ngay, @now), @now, 1, 0
FROM @moi m
WHERE NOT EXISTS (SELECT 1 FROM khach_hang k WHERE k.ma_khach_hang = m.ma OR k.email = m.email OR k.so_dien_thoai = m.sdt);
PRINT CONCAT(N'Đã thêm ', @@ROWCOUNT, N' khách mới');

-- 2) khách cũ: điền ngày sinh còn trống (tháng sinh rải đều), mật khẩu 123456, xác thực email -----------------
DECLARE @sinh TABLE (ma VARCHAR(20), ngay_sinh DATE);
INSERT INTO @sinh VALUES
('KH001', '1994-02-03'), ('KH002', '1996-03-12'), ('KH003', '1993-05-22'), ('KH004', '1990-07-01'),
('KH005', '1998-08-15'), ('KH006', '1995-09-09'), ('KH007', '1992-11-11'), ('KH008', '2000-12-05'),
('KH009', '1997-04-18'), ('KH010', '1999-06-26'), ('KH011', '1996-10-10');
UPDATE k SET ngay_sinh = s.ngay_sinh, ngay_cap_nhat = @now
FROM khach_hang k JOIN @sinh s ON s.ma = k.ma_khach_hang WHERE k.ngay_sinh IS NULL;

-- chỉ 30 khách mẫu (KH001–KH011, KH901–KH903, KH012–KH027) — không đụng khách khác
DECLARE @mau TABLE (ma VARCHAR(20));
INSERT INTO @mau SELECT ma FROM @sinh UNION SELECT ma FROM @moi UNION SELECT 'KH901' UNION SELECT 'KH902' UNION SELECT 'KH903';
UPDATE khach_hang SET mat_khau = @mk
WHERE mat_khau IS NULL AND trang_thai_xoa = 0 AND ma_khach_hang IN (SELECT ma FROM @mau);
UPDATE khach_hang SET email_da_xac_thuc = email
WHERE trang_thai_xoa = 0 AND email IS NOT NULL AND ma_khach_hang IN (SELECT ma FROM @mau)
  AND (email_da_xac_thuc IS NULL OR email_da_xac_thuc <> email);

-- 3) hạng thành viên: thêm đơn mẫu Hoàn thành cho khách chưa đủ chi tiêu 12 tháng ----------------------------
--    Vàng (≥ 15 triệu): KH901 KH004 KH012 KH015 KH020 KH025 · Bạc (≥ 5 triệu): KH001 KH002 KH902 KH006 KH013 KH017 KH019 KH022 KH027
DECLARE @hang TABLE (ma VARCHAR(20), muc DECIMAL(19, 2), so_ngay INT);
INSERT INTO @hang VALUES
('KH901', 18000000, 40), ('KH004', 18000000, 75), ('KH012', 18000000, 20), ('KH015', 18000000, 150), ('KH020', 18000000, 95), ('KH025', 18000000, 210),
('KH001', 7000000, 35), ('KH002', 7000000, 55), ('KH902', 7000000, 125), ('KH006', 7000000, 65), ('KH013', 7000000, 85),
('KH017', 7000000, 110), ('KH019', 7000000, 160), ('KH022', 7000000, 30), ('KH027', 7000000, 240);

DECLARE @cash INT = (SELECT id_phuong_thuc_thanh_toan FROM phuong_thuc_thanh_toan WHERE ma_phuong_thuc = 'CASH');
DECLARE @nv INT = (SELECT TOP 1 id_nhan_vien FROM nhan_vien ORDER BY id_nhan_vien);
DECLARE @maNv NVARCHAR(50) = (SELECT ma_nhan_vien FROM nhan_vien WHERE id_nhan_vien = @nv);
-- biến thể giá tầm trung (2–4 triệu) có sẵn
DECLARE @spct INT, @sku VARCHAR(50), @tenSp NVARCHAR(255), @gia DECIMAL(19, 2);
SELECT TOP 1 @spct = ct.id_san_pham_chi_tiet, @sku = ct.sku, @tenSp = sp.ten_san_pham, @gia = ct.don_gia
FROM san_pham_chi_tiet ct JOIN san_pham sp ON sp.id_san_pham = ct.id_san_pham
WHERE ct.don_gia BETWEEN 2000000 AND 4000000 AND ct.trang_thai_xoa = 0
ORDER BY ct.don_gia DESC, ct.id_san_pham_chi_tiet;

DECLARE @ma VARCHAR(20), @muc DECIMAL(19, 2), @soNgay INT, @idKhach INT, @daChi DECIMAL(19, 2), @sl INT,
        @tong DECIMAL(19, 2), @t DATETIME, @idHd INT, @maHd VARCHAR(30), @diem INT, @themDon INT = 0;
DECLARE c CURSOR LOCAL FAST_FORWARD FOR SELECT ma, muc, so_ngay FROM @hang;
OPEN c;
FETCH NEXT FROM c INTO @ma, @muc, @soNgay;
WHILE @@FETCH_STATUS = 0
BEGIN
    SET @idKhach = (SELECT id_khach_hang FROM khach_hang WHERE ma_khach_hang = @ma AND trang_thai_xoa = 0);
    SET @daChi = (SELECT ISNULL(SUM(tong_tien_phai_tra), 0) FROM hoa_don
                  WHERE id_khach_hang = @idKhach AND trang_thai = 3 AND ngay_tao >= DATEADD(DAY, -365, @now));
    IF @idKhach IS NOT NULL AND @gia IS NOT NULL AND @daChi < @muc
    BEGIN
        SET @sl = CEILING((@muc - @daChi) / @gia);
        SET @tong = @gia * @sl;
        SET @t = DATEADD(MINUTE, -@idKhach, DATEADD(DAY, -@soNgay, @now));   -- lệch phút theo khách để mã đơn không trùng
        SET @maHd = 'HD' + FORMAT(DATEADD(HOUR, 7, @t), 'ddMMyyyy-HHmm');
        IF EXISTS (SELECT 1 FROM hoa_don WHERE ma_hoa_don = @maHd) SET @maHd = @maHd + '-' + CAST(@idKhach AS VARCHAR(10));

        INSERT INTO hoa_don (id_khach_hang, id_nhan_vien, ma_hoa_don, tong_tien_ban_dau, tien_giam_gia, tong_tien_phai_tra,
                             tong_tien_da_thanh_toan, tien_con_thieu, ten_nguoi_nhan, so_dien_thoai, ghi_chu,
                             nguoi_tao, ngay_tao, ngay_cap_nhat, trang_thai, loai_hoa_don)
        SELECT @idKhach, @nv, @maHd, @tong, 0, @tong, @tong, 0, k.ten_khach_hang, k.so_dien_thoai,
               N'Mua tại cửa hàng (dữ liệu mẫu hạng thành viên #219)', @maNv, @t, @t, 3, 0
        FROM khach_hang k WHERE k.id_khach_hang = @idKhach;
        SET @idHd = SCOPE_IDENTITY();

        INSERT INTO hoa_don_chi_tiet (id_hoa_don, id_san_pham_chi_tiet, sku, ten_san_pham, don_gia, so_luong, tien_giam, thanh_tien, ngay_tao)
        VALUES (@idHd, @spct, @sku, @tenSp, @gia, @sl, 0, @tong, @t);
        INSERT INTO thanh_toan_hoa_don (id_hoa_don, id_phuong_thuc_thanh_toan, so_tien, thoi_gian_thanh_toan, trang_thai, ghi_chu, nguoi_tao, ngay_tao)
        VALUES (@idHd, @cash, @tong, @t, 1, N'Thanh toán đủ bằng tiền mặt', @maNv, @t);
        INSERT INTO lich_su_hoa_don (id_hoa_don, id_nhan_vien, trang_thai_cu, trang_thai_moi, ghi_chu, thoi_gian_thay_doi, nguoi_tao, ngay_tao)
        VALUES (@idHd, @nv, NULL, 0, N'Tạo hóa đơn', @t, @maNv, @t),
               (@idHd, @nv, 0, 3, N'Hoàn thành giao dịch', DATEADD(MINUTE, 5, @t), @maNv, @t);

        -- điểm: 1% giá trị / 1.000đ (hệ số hạng Đồng 1.0 — khách chưa có hạng lúc mua)
        SET @diem = FLOOR(@tong * 0.01 / 1000);
        IF @diem > 0
        BEGIN
            UPDATE khach_hang SET diem_tich_luy = diem_tich_luy + @diem WHERE id_khach_hang = @idKhach;
            INSERT INTO lich_su_diem (id_khach_hang, id_hoa_don, so_diem, loai, ghi_chu, ngay_tao)
            VALUES (@idKhach, @idHd, @diem, 'TICH', N'Tích điểm đơn ' + @maHd, DATEADD(MINUTE, 5, @t));
        END
        SET @themDon += 1;
    END
    FETCH NEXT FROM c INTO @ma, @muc, @soNgay;
END
CLOSE c;
DEALLOCATE c;
PRINT CONCAT(N'Đã thêm ', @themDon, N' đơn mẫu Hoàn thành để lên hạng');
GO


/* ============================================================
   25f. GỌN DỮ LIỆU SẢN PHẨM — MỖI DANH MỤC GIỮ 5, CHỈ XÓA SẢN PHẨM CHƯA TỪNG MUA BÁN (#250)
   Giữ: đã bán → đang giảm giá → có đánh giá → đang nhận đặt trước → tạo sớm nhất. Đặt sau mọi dữ liệu mẫu đơn hàng.
   ============================================================ */
SET NOCOUNT ON;
SET XACT_ABORT ON;

IF OBJECT_ID('tempdb..#sp_250') IS NOT NULL DROP TABLE #sp_250;
IF OBJECT_ID('tempdb..#xoa_250') IS NOT NULL DROP TABLE #xoa_250;

SELECT s.id_san_pham, s.id_loai_san_pham,
       CASE WHEN EXISTS (SELECT 1 FROM san_pham_chi_tiet c WHERE c.id_san_pham = s.id_san_pham AND (
                 EXISTS (SELECT 1 FROM hoa_don_chi_tiet x WHERE x.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet)
              OR EXISTS (SELECT 1 FROM dat_truoc x WHERE x.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet)
              OR EXISTS (SELECT 1 FROM phieu_tra_hang_chi_tiet x WHERE x.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet)
              OR EXISTS (SELECT 1 FROM san_pham_tra_ve x WHERE x.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet)))
            THEN 1 ELSE 0 END AS da_ban,
       CASE WHEN EXISTS (SELECT 1 FROM san_pham_chi_tiet c JOIN chuong_trinh_giam_gia_spct g ON g.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet
                         WHERE c.id_san_pham = s.id_san_pham) THEN 1 ELSE 0 END AS khuyen_mai,
       CASE WHEN EXISTS (SELECT 1 FROM danh_gia d WHERE d.id_san_pham = s.id_san_pham) THEN 1 ELSE 0 END AS co_danh_gia,
       CASE WHEN EXISTS (SELECT 1 FROM san_pham_chi_tiet c WHERE c.id_san_pham = s.id_san_pham
                         AND c.trang_thai = 3) THEN 1 ELSE 0 END AS dat_truoc   -- biến thể đang nhận đặt trước / sắp ra mắt
INTO #sp_250
FROM san_pham s;

WITH x AS (
    SELECT *, ROW_NUMBER() OVER (PARTITION BY id_loai_san_pham
                                 ORDER BY da_ban DESC, khuyen_mai DESC, co_danh_gia DESC, dat_truoc DESC, id_san_pham) AS thu_tu
    FROM #sp_250)
SELECT id_san_pham INTO #xoa_250 FROM x WHERE thu_tu > 5 AND da_ban = 0;

DECLARE @soSp INT = (SELECT COUNT(*) FROM #xoa_250);
DECLARE @soBienThe INT = (SELECT COUNT(*) FROM san_pham_chi_tiet WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250));

BEGIN TRAN;
    DELETE FROM danh_gia WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250);
    DELETE FROM yeu_thich WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250);
    DELETE FROM san_pham_anh WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250);
    DELETE FROM gio_hang_khach WHERE id_san_pham_chi_tiet IN
        (SELECT id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250));
    DELETE FROM chuong_trinh_giam_gia_spct WHERE id_san_pham_chi_tiet IN
        (SELECT id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250));
    DELETE FROM bien_dong_ton_kho WHERE id_san_pham_chi_tiet IN
        (SELECT id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250));
    DELETE FROM phieu_nhap_kho_chi_tiet WHERE id_san_pham_chi_tiet IN
        (SELECT id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250));
    DELETE FROM san_pham_chi_tiet WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250);
    DELETE FROM san_pham WHERE id_san_pham IN (SELECT id_san_pham FROM #xoa_250);
COMMIT;

PRINT CONCAT(N'#250: đã xóa ', @soSp, N' sản phẩm (', @soBienThe, N' biến thể) chưa từng mua bán');

DROP TABLE #xoa_250;
DROP TABLE #sp_250;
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
