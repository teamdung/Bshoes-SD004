# BShoes — Danh sách issue theo thành viên

> Mỗi issue ứng với đúng **một** mã (UC-xx-nn hoặc QT-nn) trong [use-case-va-man-hinh.md](use-case-va-man-hinh.md) (A-3). Phạm vi và tiêu chí hoàn thành đầy đủ nằm trong từng issue trên GitHub (dữ liệu gốc: [issues/issues.json](issues/issues.json), tạo bằng `code/tools/create-issues.ps1`).
> Commit phải ghi đúng số issue được giao: `<loai>(<MA-UC>): <mô tả> #<số-issue>` — xem [README.md — Luật làm việc](../README.md#luật-làm-việc).
> Repo: https://github.com/teamdung/Bshoes-SD004/issues · Cập nhật: 2026-10-08.

## Tổng hợp

| Thành viên | GitHub | Module | Nhánh | Số issue | Kế hoạch | Một phần | Đã có (rà soát) |
|---|---|---|---|---|---|---|---|
| Dũng | `teamdung` | Sản phẩm | `feature/02-san-pham-kho` | 9 | 1 | 4 | 4 |
| Hiếu | `hieutrinhminh2512` | Tài khoản & nhân sự | `feature/01-auth-nhan-vien` | 7 | 4 | 3 | 0 |
| Ngọc | `hoanglebaongoc2826-rgb` | Mua hàng & bán hàng | `feature/03-ban-hang-thong-ke` | 8 | 2 | 5 | 1 |
| Trường | `truongdx322002-maker` | Đổi trả / Bảo hành | `feature/04-storefront-tra-hang` | 8 | 7 | 1 | 0 |
| **Tổng** | | | | **32** | **14** | **13** | **5** |

## Dũng — Sản phẩm

| Issue | Mã | Tiêu đề | Màn | Trạng thái | Phụ thuộc |
|---|---|---|---|---|---|
| [#2](https://github.com/teamdung/Bshoes-SD004/issues/2) | QT-02 | Điều phối đồng bộ code với CSDL mới (sqlBshoes.sql) | Tất cả | Kế hoạch | UC-SP-07 (#9), UC-AD-12 (#10), UC-AD-14 (#15), UC-AD-17 (#16), UC-AD-09 (#21), UC-AD-10 (#22), UC-AD-22 (#23), UC-AD-24 (#32), UC-DT-01 (#26) |
| [#3](https://github.com/teamdung/Bshoes-SD004/issues/3) | UC-SP-01 | Xem danh mục sản phẩm | M-02 | Đã có | — |
| [#4](https://github.com/teamdung/Bshoes-SD004/issues/4) | UC-SP-02 | Tìm kiếm / lọc sản phẩm | M-02 | Một phần | — |
| [#5](https://github.com/teamdung/Bshoes-SD004/issues/5) | UC-SP-03 | Xem chi tiết sản phẩm | M-03 | Đã có | UC-SP-07 (#9) |
| [#6](https://github.com/teamdung/Bshoes-SD004/issues/6) | UC-SP-04 | Chọn size & màu | M-03 | Đã có | UC-SP-07 (#9) |
| [#7](https://github.com/teamdung/Bshoes-SD004/issues/7) | UC-SP-05 | Xem giá & tồn kho | M-02, M-03 | Đã có | UC-AD-25 (#25) |
| [#8](https://github.com/teamdung/Bshoes-SD004/issues/8) | UC-SP-06 | Đặt trước sản phẩm | M-02, M-03 | Một phần | UC-SP-07 (#9), UC-AD-12 (#10) |
| [#9](https://github.com/teamdung/Bshoes-SD004/issues/9) | UC-SP-07 | Đồng bộ sản phẩm & biến thể theo CSDL mới | M-06 | Một phần | — |
| [#10](https://github.com/teamdung/Bshoes-SD004/issues/10) | UC-AD-12 | Đồng bộ đặt trước theo CSDL mới | M-09 | Một phần | UC-SP-07 (#9) |

## Hiếu — Tài khoản & nhân sự

| Issue | Mã | Tiêu đề | Màn | Trạng thái | Phụ thuộc |
|---|---|---|---|---|---|
| [#11](https://github.com/teamdung/Bshoes-SD004/issues/11) | UC-TK-01 | Đăng ký tài khoản khách hàng | M-17 | Hoàn thành | — |
| [#12](https://github.com/teamdung/Bshoes-SD004/issues/12) | UC-TK-02 | Đăng nhập / đăng xuất khách hàng | M-18 | Hoàn thành | UC-TK-01 (#11) |
| [#13](https://github.com/teamdung/Bshoes-SD004/issues/13) | UC-TK-03 | Xem / sửa thông tin cá nhân | M-19 | Hoàn thành | UC-TK-02 (#12) |
| [#14](https://github.com/teamdung/Bshoes-SD004/issues/14) | UC-TK-04 | Quản lý địa chỉ giao hàng (phía khách) | M-19 | Hoàn thành | UC-TK-02 (#12), UC-AD-14 (#15) |
| [#15](https://github.com/teamdung/Bshoes-SD004/issues/15) | UC-AD-14 | Đồng bộ khách hàng & địa chỉ theo CSDL mới | M-11 | Hoàn thành | — |
| [#16](https://github.com/teamdung/Bshoes-SD004/issues/16) | UC-AD-17 | Phân quyền khi CSDL mới không có nhan_vien_quyen | M-10 | Hoàn thành | — |
| [#17](https://github.com/teamdung/Bshoes-SD004/issues/17) | UC-AD-18 | Mã hóa mật khẩu nhân viên (BCrypt) | M-01, M-10 | Hoàn thành | — |

## Ngọc — Mua hàng & bán hàng

| Issue | Mã | Tiêu đề | Màn | Trạng thái | Phụ thuộc |
|---|---|---|---|---|---|
| [#18](https://github.com/teamdung/Bshoes-SD004/issues/18) | UC-MH-01 | Đặt hàng (checkout) | M-04 | Đã có | UC-AD-10 (#22), UC-TK-02 (#12), UC-TK-04 (#14) |
| [#19](https://github.com/teamdung/Bshoes-SD004/issues/19) | UC-MH-02 | Tra cứu đơn hàng | M-04, M-19 | Một phần | UC-AD-10 (#22), UC-TK-02 (#12) |
| [#20](https://github.com/teamdung/Bshoes-SD004/issues/20) | UC-MH-03 | Thanh toán đơn online | M-04 | Một phần | UC-AD-09 (#21) |
| [#21](https://github.com/teamdung/Bshoes-SD004/issues/21) | UC-AD-09 | Thanh toán nhiều dòng theo CSDL mới | M-07 | Một phần | UC-AD-10 (#22) |
| [#22](https://github.com/teamdung/Bshoes-SD004/issues/22) | UC-AD-10 | Trạng thái hóa đơn & lịch sử theo CSDL mới | M-07, M-08, M-12 | Một phần | — |
| [#23](https://github.com/teamdung/Bshoes-SD004/issues/23) | UC-AD-22 | Báo cáo ROI khi CSDL mới bỏ gia_nhap | M-05 | Một phần | UC-AD-10 (#22) |
| [#24](https://github.com/teamdung/Bshoes-SD004/issues/24) | UC-AD-23 | Báo cáo tồn kho | M-05 | Kế hoạch | UC-SP-07 (#9) |
| [#25](https://github.com/teamdung/Bshoes-SD004/issues/25) | UC-AD-25 | Chương trình giảm giá theo sản phẩm | M-14 | Kế hoạch | UC-SP-07 (#9) |

## Trường — Đổi trả / Bảo hành

| Issue | Mã | Tiêu đề | Màn | Trạng thái | Phụ thuộc |
|---|---|---|---|---|---|
| [#1](https://github.com/teamdung/Bshoes-SD004/issues/1) | QT-01 | Thiết lập quy trình: A-3, A-4, skill, git hook, README, CSDL mới | — | Kế hoạch | — |
| [#26](https://github.com/teamdung/Bshoes-SD004/issues/26) | UC-DT-01 | Gửi yêu cầu trả hàng / bảo hành | M-20 | Kế hoạch | UC-TK-02 (#12) |
| [#27](https://github.com/teamdung/Bshoes-SD004/issues/27) | UC-DT-02 | Theo dõi xử lý yêu cầu | M-20, M-19 | Kế hoạch | UC-DT-01 (#26) |
| [#28](https://github.com/teamdung/Bshoes-SD004/issues/28) | UC-DT-03 | Xử lý: trả lại khách / đổi mới / hoàn tiền | M-21 | Kế hoạch | UC-DT-05 (#30) |
| [#29](https://github.com/teamdung/Bshoes-SD004/issues/29) | UC-DT-04 | Kiểm tra điều kiện trả / bảo hành | M-21 | Kế hoạch | UC-DT-01 (#26), UC-SP-07 (#9), UC-AD-17 (#16) |
| [#30](https://github.com/teamdung/Bshoes-SD004/issues/30) | UC-DT-05 | Duyệt yêu cầu trả / bảo hành | M-21 | Kế hoạch | UC-DT-04 (#29) |
| [#31](https://github.com/teamdung/Bshoes-SD004/issues/31) | UC-DT-06 | Quản lý sản phẩm trả về | M-21 | Kế hoạch | UC-DT-05 (#30) |
| [#32](https://github.com/teamdung/Bshoes-SD004/issues/32) | UC-AD-24 | Chuyển màn Bảo hành sang phieu_tra_hang | M-13 | Một phần | UC-DT-01 (#26) |

## Thứ tự nên làm

Code backend vẫn chạy theo schema cũ, trong khi `code/sqlBshoes.sql` đã là CSDL mới. Vì vậy:

1. **Ưu tiên 1, mọi người làm song song:** đồng bộ module của mình với CSDL mới. Dũng làm #9 và #10. Hiếu làm #15 và #16. Ngọc làm #22, rồi #21 và #23. Trường làm #26 và #32. Dũng điều phối ngày chuyển qua #2.
2. **Hiếu làm UC-TK-01 → UC-TK-02 (#11, #12) sớm.** Đơn của khách (Ngọc) và yêu cầu đổi trả (Trường) cần có đăng nhập khách.
3. Còn lại làm theo cột Phụ thuộc. Issue phụ thuộc chưa xong thì làm issue khác của mình trước.
4. Các issue có ghi "chọn phương án" (#16, #23, #28): ghi phương án vào issue và chờ nhóm đồng ý trước khi code.

## Nhãn (labels)

`use-case`; `feature:san-pham`, `feature:tai-khoan`, `feature:mua-hang`, `feature:doi-tra`, `feature:quy-trinh`; `trang-thai:da-co`, `trang-thai:mot-phan`, `trang-thai:ke-hoach`.
