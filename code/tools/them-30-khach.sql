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
