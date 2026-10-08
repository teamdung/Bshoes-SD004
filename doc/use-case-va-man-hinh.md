# BShoes — Danh sách màn hình & Use case

> Tài liệu **A-3**. Nguồn: sơ đồ phân rã chức năng [erd_thuc_the_chuc_nang.drawio](erd_thuc_the_chuc_nang.drawio), ERD [2607_BShoesWeb.pdf](2607_BShoesWeb.pdf), **CSDL mới nhất [code/sqlBshoes.sql](../code/sqlBshoes.sql)** (bản 2026-09-20, 27 bảng), hiện trạng code (`code/frontend/src/router/index.js`, `config/screens.js`) và [project-overview.md §4](project-overview.md#4-danh-sách-chức-năng).
> Nhãn trạng thái: **Đã có** = chạy được trong code; **Một phần** = có code nhưng phải sửa theo thiết kế / CSDL mới; **Kế hoạch** = chưa có code.
> **Mã use case (UC-xx-nn) là mã bắt buộc** dùng trong issue và commit — xem [README.md — Luật làm việc](../README.md#luật-làm-việc).
> Cập nhật: 2026-10-08.

> ⚠️ **CSDL đã đổi.** `code/sqlBshoes.sql` đã được thay bằng bản mới nhất, nhưng entity/service backend vẫn theo schema cũ. Backend sẽ **lỗi trên CSDL mới** cho tới khi các issue "đồng bộ CSDL mới" (mục 5) làm xong. Dũng điều phối qua issue QT-02.

## 1. Tổng hợp số lượng

| Hạng mục | Đã có | Kế hoạch | Tổng |
|---|---|---|---|
| Màn hình phía khách (Customer view) | 3 (M-02, M-03, M-04) | 4 (M-17 → M-20) | 7 |
| Màn hình quản trị (Seller/Admin view) | 11 (M-05 → M-15) | 1 (M-21) | 12 |
| Màn hình dùng chung (đăng nhập NV, style guide) | 2 (M-01, M-16) | — | 2 |
| **Tổng màn hình** | **16** | **5** | **21** |
| Use case phía khách (mục 3) | | | **20** |
| Use case quản trị (mục 4) | | | **25** |

## 2. Danh sách màn hình

| Mã | Màn hình | Route | View / component | Phạm vi | Trạng thái |
|---|---|---|---|---|---|
| M-01 | Đăng nhập nhân viên | `/login` | `LoginView` | Công khai | Đã có |
| M-02 | Trang chủ cửa hàng | `/home` | `HomeView` (+ `DatTruocModal`) | Khách | Đã có |
| M-03 | Chi tiết sản phẩm | `/san-pham/:id` | `SanPhamDetailView` | Khách | Đã có |
| M-04 | Giỏ hàng & đặt hàng | `/gio-hang` | `GioHangView` | Khách | Đã có |
| M-05 | Doanh thu (dashboard) | `/` | `DashboardView` | Quản trị | Đã có |
| M-06 | Sản phẩm (tab Danh mục, Thuộc tính) | `/san-pham` | `SanPhamView` | Quản trị | Đã có |
| M-07 | Bán hàng tại quầy (POS) | `/hoa-don` | `HoaDonView` | Quản trị | Đã có |
| M-08 | Giao hàng | `/don-hang` | `DonHangView` | Quản trị | Đã có |
| M-09 | Đặt trước | `/dat-truoc` | `DatTruocView` | Quản trị | Đã có |
| M-10 | Nhân viên (tab Vai trò, Phân quyền) | `/nhan-vien` | `NhanVienView` | Quản trị | Đã có |
| M-11 | Khách hàng (tab Địa chỉ) | `/khach-hang` | `KhachHangView` | Quản trị | Đã có |
| M-12 | Lịch sử hóa đơn | `/lich-su` | `LichSuView` | Quản trị | Đã có |
| M-13 | Bảo hành | `/bao-hanh` | `BaoHanhView` | Quản trị | Một phần (bảng `bao_hanh` đã bị bỏ, xem UC-AD-24) |
| M-14 | Khuyến mãi (phiếu giảm giá, chương trình giảm giá) | `/phieu-giam-gia` | `PhieuGiamGiaView` | Quản trị | Đã có (thiếu tab chương trình — UC-AD-25) |
| M-15 | Hệ thống | `/he-thong` | `HeThongView` | Quản trị | Đã có |
| M-16 | Style guide | `/style-guide` | `StyleGuideView` | Nội bộ dev | Đã có |
| M-17 | Đăng ký tài khoản khách | `/dang-ky` | `DangKyView` | Khách | Kế hoạch |
| M-18 | Đăng nhập khách | `/dang-nhap` | `DangNhapKhachView` | Khách | Kế hoạch |
| M-19 | Tài khoản của tôi (tab Thông tin, Địa chỉ, Đơn hàng, Đổi trả) | `/tai-khoan` | `TaiKhoanView` | Khách | Kế hoạch |
| M-20 | Tạo & theo dõi yêu cầu đổi trả/bảo hành | `/doi-tra`, `/doi-tra/:id` | `DoiTraView` | Khách | Kế hoạch |
| M-21 | Quản lý phiếu trả hàng / bảo hành | `/tra-hang` | `PhieuTraHangView` | Quản trị | Kế hoạch |

Route và tên view của M-17 → M-21 là **đề xuất**. Người phụ trách có thể đổi, nhưng phải cập nhật lại bảng này trong cùng PR. Muốn thêm màn quản trị mới (M-21) phải thêm 1 mục vào `SCREENS` (`config/screens.js`), 1 route và quyền ở backend.

## 3. Use case phía khách (Customer view)

Phạm vi chi tiết và tiêu chí hoàn thành của từng UC nằm trong issue tương ứng ([issues-feature.md](issues-feature.md)).

### 3.1. Sản phẩm — **Dũng** — nhánh `feature/02-san-pham-kho`

| Mã UC | Use case | Actor | Màn hình | Trạng thái | Việc chính |
|---|---|---|---|---|---|
| UC-SP-01 | Xem danh mục sản phẩm | Khách | M-02 | Đã có | Rà soát, kiểm thử F-HOME-01/02 |
| UC-SP-02 | Tìm kiếm / lọc sản phẩm | Khách | M-02 | Một phần | Bổ sung lọc theo thương hiệu, màu, size, khoảng giá |
| UC-SP-03 | Xem chi tiết sản phẩm | Khách | M-03 | Đã có | Rà soát. Hiển thị thời hạn bảo hành |
| UC-SP-04 | Chọn size & màu | Khách | M-03 | Đã có | Dùng `san_pham_chi_tiet.trang_thai` 0 Ngừng bán, 1 Đang bán, 2 Hết hàng, 3 Đặt trước |
| UC-SP-05 | Xem giá & tồn kho | Khách | M-02, M-03 | Đã có | Hiện giá sau giảm khi biến thể thuộc chương trình giảm giá |
| UC-SP-06 | Đặt trước sản phẩm | Khách | M-02, M-03 | Một phần | Hiện `ngay_du_kien_co_hang`; điều kiện đặt trước theo trạng thái 3 hoặc tồn = 0 |
| UC-SP-07 | Đồng bộ sản phẩm & biến thể theo CSDL mới | Quản lý | M-06 | Một phần | `thoi_han_bao_hanh`, `sku`, `trang_thai` INT, `ngay_du_kien_ra_mat`, `ngay_du_kien_co_hang`; bỏ `gia_nhap` |

### 3.2. Tài khoản — **Hiếu** — nhánh `feature/01-auth-nhan-vien`

| Mã UC | Use case | Actor | Màn hình | Trạng thái | Việc chính |
|---|---|---|---|---|---|
| UC-TK-01 | Đăng ký tài khoản | Khách | M-17 | Kế hoạch | CSDL mới **chưa có** cột mật khẩu cho `khach_hang`: bổ sung vào `sqlBshoes.sql` (hash BCrypt). API + form đăng ký |
| UC-TK-02 | Đăng nhập / đăng xuất | Khách | M-18 | Kế hoạch | Token khách tách khỏi token nhân viên; header storefront có trạng thái đăng nhập |
| UC-TK-03 | Xem / sửa thông tin cá nhân | Khách | M-19 (tab Thông tin) | Kế hoạch | Hồ sơ của chính mình, đổi mật khẩu |
| UC-TK-04 | Quản lý địa chỉ giao hàng | Khách | M-19 (tab Địa chỉ) | Kế hoạch | Theo khách đang đăng nhập; cột `thanh_pho`, `phuong`, `dia_chi_them`, `dia_chi_mac_dinh` |

### 3.3. Mua hàng — **Ngọc** — nhánh `feature/03-ban-hang-thong-ke`

| Mã UC | Use case | Actor | Màn hình | Trạng thái | Việc chính |
|---|---|---|---|---|---|
| UC-MH-01 | Đặt hàng | Khách | M-04 | Đã có | Hóa đơn online `loai_hoa_don = 1`, `trang_thai = 0`; chọn địa chỉ đã lưu; áp mã giảm giá |
| UC-MH-02 | Tra cứu đơn hàng | Khách | M-04, M-19 (tab Đơn hàng) | Một phần | "Đơn của tôi"; tra theo SĐT phải kèm mã đơn; trạng thái 0–4 mới |
| UC-MH-03 | Thanh toán | Khách | M-04 | Một phần | Chuyển khoản VietQR ghi `thanh_toan_hoa_don`, nhân viên xác nhận. Không tích hợp cổng thanh toán |

### 3.4. Đổi trả / Bảo hành — **Trường** — nhánh `feature/04-storefront-tra-hang`

Bảng và bộ mã đã có trong CSDL mới: `phieu_tra_hang` (`loai_phieu` 0 Trả hàng / 1 Bảo hành; `trang_thai` 0 Chờ kiểm tra → 1 Chờ duyệt → 2 Hợp lệ / 3 Từ chối → 4 Hoàn tất; `hinh_thuc_xu_ly` 0 Trả lại khách / 1 Đổi mới / 2 Hoàn tiền), `phieu_tra_hang_chi_tiet` (một phiếu nhiều dòng), `san_pham_tra_ve` (0 Chờ kiểm tra / 1 Nhập lại kho / 2 Trả nhà máy).

| Mã UC | Use case | Actor | Màn hình | Trạng thái | Việc chính |
|---|---|---|---|---|---|
| UC-DT-01 | Gửi yêu cầu trả hàng / bảo hành | Khách | M-20 | Kế hoạch | Entity `phieu_tra_hang` + `phieu_tra_hang_chi_tiet`; API tạo phiếu nhiều dòng |
| UC-DT-02 | Theo dõi xử lý yêu cầu | Khách | M-20, M-19 (tab Đổi trả) | Kế hoạch | Danh sách, chi tiết, tiến trình trạng thái |
| UC-DT-03 | Xử lý: trả lại khách / đổi mới / hoàn tiền | NV duyệt | M-21 | Kế hoạch | Hoàn tiền ghi `thanh_toan_hoa_don` trạng thái 3. CSDL không có `id_spct_doi_moi` → chốt cách ghi nhận đổi mới |
| UC-DT-04 | Kiểm tra điều kiện | NV kiểm tra | M-21 | Kế hoạch | `dat_dieu_kien`, `trong_han` (ngày mua + `thoi_han_bao_hanh` tháng); trạng thái 0 → 1 |
| UC-DT-05 | Duyệt yêu cầu | NV duyệt | M-21 | Kế hoạch | `ket_qua_duyet`, `id_nv_duyet`; trạng thái 1 → 2 / 3 |
| UC-DT-06 | Quản lý sản phẩm trả về | NV kiểm tra | M-21 | Kế hoạch | Nhập lại kho (cộng tồn) / Trả nhà máy |

Luồng nghiệp vụ tham chiếu: [architecture.md §8.3](architecture.md#83-trả-hàng--hiện-tại-đã-có-và-mục-tiêu-kế-hoạch) (phần [Suy luận] ở đó nay đã được CSDL mới chốt).

## 4. Use case quản trị (Seller/Admin view) — phân công theo module

Người phụ trách module chịu trách nhiệm rà soát, sửa lỗi và kiểm thử các UC này (phân module: [luong-man-hinh.md §2](luong-man-hinh.md#2-phân-công-theo-module)). Cột **Issue** = "có" nghĩa là đã có issue riêng; UC khác chỉ tạo issue khi phát sinh việc, và dùng đúng mã UC này.

| Mã UC | Use case | Màn hình | Trạng thái | Phụ trách | Issue |
|---|---|---|---|---|---|
| UC-AD-01 | Quản lý 9 thuộc tính (loại SP, chất liệu, kiểu dáng, kiểu cổ, kiểu dây, thương hiệu, xuất xứ, kích cỡ, màu sắc) | M-06 | Đã có | Dũng | |
| UC-AD-02 | Quản lý sản phẩm | M-06 | Đã có | Dũng | qua UC-SP-07 |
| UC-AD-03 | Quản lý biến thể (chi tiết sản phẩm) | M-06 | Đã có | Dũng | qua UC-SP-07 |
| UC-AD-04 | Nhập kho / tồn kho | M-06 | Đã có | Dũng | |
| UC-AD-05 | Giá bán | M-06 | Đã có | Dũng | |
| UC-AD-06 | Hình ảnh sản phẩm | M-06 | Đã có | Dũng | |
| UC-AD-07 | Tạo hóa đơn tại quầy (POS) | M-07 | Đã có | Ngọc | |
| UC-AD-08 | Chi tiết hóa đơn / giỏ hàng tại quầy | M-07 | Đã có | Ngọc | |
| UC-AD-09 | Thanh toán tại quầy (nhiều dòng `thanh_toan_hoa_don`) | M-07 | Một phần | Ngọc | có |
| UC-AD-10 | Trạng thái hóa đơn / giao hàng / lịch sử (bộ mã mới) | M-07, M-08, M-12 | Một phần | Ngọc | có |
| UC-AD-11 | Lịch sử hóa đơn | M-12 | Đã có | Ngọc | qua UC-AD-10 |
| UC-AD-12 | Quản lý đặt trước, chuyển thành đơn | M-09 | Một phần | Dũng | có |
| UC-AD-13 | Danh sách khách hàng | M-11 | Đã có | Hiếu | qua UC-AD-14 |
| UC-AD-14 | Khách hàng & địa chỉ theo CSDL mới | M-11 | Một phần | Hiếu | có |
| UC-AD-15 | Quản lý phiếu giảm giá | M-14 | Đã có | Ngọc | |
| UC-AD-16 | Danh sách nhân viên | M-10 | Đã có | Hiếu | |
| UC-AD-17 | Vai trò / phân quyền (CSDL mới không có `nhan_vien_quyen`) | M-10 | Một phần | Hiếu | có |
| UC-AD-18 | Tài khoản nhân viên — mã hóa mật khẩu | M-10 | Một phần | Hiếu | có |
| UC-AD-19 | Đăng nhập nhân viên | M-01 | Đã có | Hiếu | |
| UC-AD-20 | Báo cáo doanh thu | M-05 | Đã có | Ngọc | qua UC-AD-10 |
| UC-AD-21 | Báo cáo bán hàng (top SP, xu hướng) | M-05 | Đã có | Ngọc | |
| UC-AD-22 | Báo cáo hiệu quả (ROI — CSDL mới bỏ `gia_nhap`) | M-05 | Một phần | Ngọc | có |
| UC-AD-23 | Báo cáo tồn kho | M-05 | Kế hoạch | Ngọc | có |
| UC-AD-24 | Bảo hành → chuyển sang `phieu_tra_hang` (`bao_hanh` đã bị bỏ) | M-13 | Một phần | Trường | có |
| UC-AD-25 | Chương trình giảm giá theo sản phẩm (bảng mới) | M-14 | Kế hoạch | Ngọc | có |

## 5. Bảng CSDL theo module (đồng bộ code với CSDL mới)

Mỗi người đồng bộ entity / repository / service / DTO của các bảng thuộc module mình.

| Phụ trách | Bảng | Thay đổi chính so với schema cũ | Issue |
|---|---|---|---|
| Dũng | `san_pham`, `san_pham_chi_tiet`, 9 bảng thuộc tính, `dat_truoc` | thêm `thoi_han_bao_hanh`, `sku`, `ngay_du_kien_ra_mat/co_hang`; `trang_thai` biến thể và đặt trước thành INT; bỏ `gia_nhap`; `dat_truoc.id_khach_hang` bắt buộc | UC-SP-07, UC-AD-12 |
| Hiếu | `vai_tro`, `nhan_vien`, `khach_hang`, `dia_chi` | bỏ `nhan_vien_quyen` và `vai_tro.quyen`; `dia_chi` tách `thanh_pho`/`phuong`/`dia_chi_them` | UC-AD-14, UC-AD-17 |
| Ngọc | `hoa_don`, `hoa_don_chi_tiet`, `lich_su_hoa_don`, `thanh_toan_hoa_don`, `phuong_thuc_thanh_toan`, `phieu_giam_gia`, `chuong_trinh_giam_gia`, `chuong_trinh_giam_gia_spct` | bộ mã trạng thái 0–4 mới, `loai_hoa_don` 0 POS / 1 Online, bỏ `phi_ship`, thêm `tong_tien_da_thanh_toan`/`tien_con_thieu`, snapshot dòng hóa đơn, thanh toán nhiều dòng, chương trình giảm giá | UC-AD-09, UC-AD-10, UC-AD-22, UC-AD-25 |
| Trường | `phieu_tra_hang`, `phieu_tra_hang_chi_tiet`, `san_pham_tra_ve` | bảng mới; bỏ `bao_hanh` | UC-DT-01, UC-AD-24 |
| Dũng (điều phối) | Toàn bộ | chốt ngày chuyển, cập nhật architecture.md §7, §11 | QT-02 |
