/*
   #250: gọn dữ liệu sản phẩm — mỗi loại sản phẩm (danh mục) chỉ giữ 5 sản phẩm; chỉ xóa sản phẩm CHƯA TỪNG mua bán
   (không có trong hóa đơn, đặt trước, phiếu trả hàng, sản phẩm trả về).
   Thứ tự giữ lại trong mỗi danh mục:
     1. đã từng bán (luôn giữ, kể cả khi quá 5)
     2. đang trong chương trình giảm giá → có đánh giá → có đặt trước / sắp ra mắt
     3. tạo sớm nhất (id nhỏ nhất)
   Xóa kèm dữ liệu phụ của sản phẩm bị xóa: đánh giá, yêu thích, ảnh, giỏ hàng, dòng chương trình giảm giá,
   lịch sử tồn kho, dòng phiếu nhập kho, biến thể. Chạy lại không sao (lần sau không còn gì để xóa).
   Máy đang dùng CSDL cũ: SAO LƯU trước, rồi chạy 1 lần. Máy dựng mới từ sqlBshoes.sql đã có (mục 25f).
   sqlcmd -S localhost -U sa -P <mk> -d BShoes -C -I -f 65001 -i code/tools/don-san-pham-250.sql
*/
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
