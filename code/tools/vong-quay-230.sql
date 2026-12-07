/*
   #230: sự kiện Vòng quay may mắn Tết.
     vong_quay      chương trình (thời gian, ngưỡng tiền / 1 lượt, hạn dùng / nhận quà)
     vong_quay_qua  các ô quà trên vòng quay (tỉ lệ = trọng số, số lượng giới hạn, đã trúng)
     luot_quay      mỗi lượt đã quay: SĐT / khách, quà trúng, mã nhận quà, phiếu giảm giá sinh ra, cách nhận / gửi quà
   Lượt quay tính theo SĐT: tổng tong_tien_phai_tra các đơn Hoàn thành trong thời gian chương trình; mỗi `nguong` = 1 lượt.
   Giờ (DATETIME) lưu UTC như các bảng khác; tu_ngay / den_ngay / han_qua là ngày giờ Việt Nam.
   Máy đang dùng CSDL cũ chạy 1 lần (chạy lại không sao); máy dựng mới từ sqlBshoes.sql đã có (mục 25d4).
   sqlcmd -S localhost -U sa -P <mk> -d BShoes -C -I -f 65001 -i code/tools/vong-quay-230.sql   (-f 65001: đọc file UTF-8)
*/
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
