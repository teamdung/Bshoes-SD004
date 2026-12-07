/*
   #241: khách tự hủy yêu cầu trả hàng → phieu_tra_hang.trang_thai = 5 (Khách đã hủy).
   Máy đang dùng CSDL cũ chạy 1 lần (chạy lại không sao); máy dựng mới từ sqlBshoes.sql đã có.
   sqlcmd -S localhost -U sa -P <mk> -d BShoes -C -I -f 65001 -i code/tools/tra-hang-khach-241.sql
*/
IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_pt_trang_thai' AND definition NOT LIKE '%5%')
BEGIN
    ALTER TABLE phieu_tra_hang DROP CONSTRAINT CK_pt_trang_thai;
    ALTER TABLE phieu_tra_hang ADD CONSTRAINT CK_pt_trang_thai CHECK (trang_thai IN (0, 1, 2, 3, 4, 5));
END
GO
