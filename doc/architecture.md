# BShoes — Tài liệu kiến trúc

> Phạm vi: mô tả kiến trúc **thực tế** của mã nguồn trong `D:\DATN\code` (backend Spring Boot, frontend Vue 3, CSDL SQL Server) và đối chiếu với mô hình dữ liệu / sơ đồ chức năng mới trong `doc/`.
> Quy ước nhãn: **[Đã có]** = có trong code; **[Kế hoạch]** = có trong tài liệu mới (ERD PDF / sơ đồ chức năng drawio) nhưng chưa có trong code; **[Suy luận]** = diễn giải của người viết, cần nhóm xác nhận.
> Cập nhật: 2026-10-04.

## Mục lục

1. [Tổng quan hệ thống](#1-tổng-quan-hệ-thống)
2. [Sơ đồ kiến trúc](#2-sơ-đồ-kiến-trúc)
3. [Tech stack](#3-tech-stack)
4. [Backend](#4-backend)
5. [Frontend](#5-frontend)
6. [Xác thực và phân quyền](#6-xác-thực-và-phân-quyền)
7. [Mô hình dữ liệu](#7-mô-hình-dữ-liệu)
8. [Các luồng nghiệp vụ chính](#8-các-luồng-nghiệp-vụ-chính)
9. [Cấu hình chạy và triển khai](#9-cấu-hình-chạy-và-triển-khai)
10. [Yêu cầu phi chức năng](#10-yêu-cầu-phi-chức-năng)
11. [Khoảng cách giữa tài liệu mới và code hiện tại](#11-khoảng-cách-giữa-tài-liệu-mới-và-code-hiện-tại)

---

## 1. Tổng quan hệ thống

BShoes là hệ thống quản lý và bán giày cho một cửa hàng, được chuyển từ ứng dụng desktop NetBeans Swing cũ (`backend/ref/BShoes_lts/`, chỉ để tham khảo) sang kiến trúc web:

- **SPA Vue 3** (`code/frontend`) gồm hai "mặt":
  - **Cửa hàng (storefront, công khai)**: trang chủ, chi tiết sản phẩm, giỏ hàng, đặt hàng COD, tra cứu đơn theo SĐT, đặt trước sản phẩm hết hàng.
  - **Quản trị (sau đăng nhập nhân viên)**: Doanh thu, Sản phẩm, Bán hàng tại quầy (POS), Giao hàng, Đặt trước, Nhân viên, Khách hàng, Lịch sử hóa đơn, Bảo hành, Khuyến mãi, Hệ thống.
- **REST API Spring Boot** (`code/backend`) chạy cổng **8085**, mọi endpoint dưới `/api/**`, trả JSON dạng DTO khớp tên trường với frontend.
- **SQL Server**, CSDL tên `BShoes`, tạo bằng `code/sqlBshoes.sql`; giữ lại 1 view và 1 function được gọi qua native query.

Sơ đồ phân rã chức năng mới (`doc/erd_thuc_the_chuc_nang.drawio`) chia hệ thống thành **Customer view** và **Seller/Admin view**, khớp với hai "mặt" ở trên.

## 2. Sơ đồ kiến trúc

### 2.1. Context / Container

```mermaid
flowchart LR
    KH(["Khách hàng<br/>(không đăng nhập)"])
    NV(["Nhân viên / Quản lý / Admin"])

    subgraph Browser["Trình duyệt"]
        SPA["Vue 3 SPA<br/>Vite build<br/>localStorage: bshoes_user, giỏ hàng"]
        CAM["Camera<br/>(@zxing/browser)"]
    end

    subgraph Server["Máy chủ ứng dụng"]
        VITE["Vite dev / preview server<br/>:5173 / :4173<br/>proxy /api"]
        API["Spring Boot API :8085<br/>ApiAuthFilter + REST controllers"]
        UP[("Thư mục uploads/<br/>ảnh biến thể")]
        LOG[("logs/bshoes.log<br/>rolling log")]
    end

    DB[("SQL Server :1433<br/>CSDL BShoes")]

    KH --> SPA
    NV --> SPA
    CAM --> SPA
    SPA -- "HTTP /api/* + X-Auth-Token" --> VITE
    VITE -- proxy --> API
    API -- "JPA / Hibernate, native query" --> DB
    API --> UP
    API --> LOG
    SPA -- "POST /api/logs/client" --> API
```

Ghi chú: trong môi trường dev, trình duyệt chỉ nói chuyện với Vite (cùng origin); Vite proxy `/api` sang `:8085` (`frontend/vite.config.js`, biến `VITE_API_TARGET`). CORS trong `WebConfig` chỉ cần khi gọi API trực tiếp khác origin.

### 2.2. Kiến trúc phân lớp backend

```mermaid
flowchart TB
    subgraph Filters["Servlet filters"]
        F1["RequestLoggingFilter<br/>(log mọi /api/**)"]
        F2["ApiAuthFilter @Order(1)<br/>token + quyền màn hình"]
    end
    C["controller/ — @RestController<br/>(+ PageController Thymeleaf cũ)"]
    EH["GlobalExceptionHandler<br/>@RestControllerAdvice → JSON {error, message}"]
    S["service/ — interface<br/>service/impl/ — @Service, @Transactional"]
    R["repository/ — Spring Data JPA<br/>derived / JPQL / native query"]
    E["entity/ — JPA entity (Lombok)"]
    D["dto/ — hợp đồng REST"]
    SEC["security/ — SessionRegistry, ScreenPermissions"]
    DB[("SQL Server")]

    F1 --> F2 --> C
    C --> S
    C -. "lỗi" .-> EH
    S --> R --> DB
    R --> E
    S --> D
    C --> D
    F2 --> SEC
```

Quy ước: controller **mỏng**, không chứa nghiệp vụ; service ánh xạ entity ↔ DTO bằng tay (không dùng MapStruct); repository trả entity hoặc projection (`VoucherActiveView`).

### 2.3. Luồng một request có xác thực

```mermaid
sequenceDiagram
    autonumber
    participant V as Vue view/composable
    participant AX as api/http.js (axios)
    participant P as Vite proxy
    participant AF as ApiAuthFilter
    participant SR as SessionRegistry
    participant CT as Controller
    participant SV as Service
    participant DB as SQL Server

    V->>AX: hoaDonApi.findAll()
    AX->>AX: interceptor gắn X-Auth-Token (từ localStorage bshoes_user)
    AX->>P: GET /api/hoa-don
    P->>AF: chuyển tiếp :8085
    AF->>AF: ScreenPermissions.isPublic(method, path)?
    AF->>SR: get(token)
    alt token thiếu / hết hạn (TTL 8h idle)
        AF-->>AX: 401 {"error":true,"message":...}
        AX->>AX: xóa phiên, chuyển /login?expired=1 (trừ phiên demo)
    else không có quyền màn "hoa-don"
        AF-->>AX: 403
    else hợp lệ
        AF->>CT: chain.doFilter
        CT->>SV: findAll()
        SV->>DB: JPA query
        DB-->>SV: rows
        SV-->>CT: List<HoaDonDto>
        CT-->>AX: 200 JSON
    end
    AX-->>V: data hoặc reject (view hiện toast / DemoDataBanner)
```

## 3. Tech stack

Phiên bản lấy từ `backend/pom.xml`, `frontend/package.json` (khai báo) và `frontend/node_modules` (bản đã cài).

| Tầng | Công nghệ | Phiên bản |
|---|---|---|
| Ngôn ngữ backend | Java | 17 (`java.version`) |
| Framework | Spring Boot (parent `spring-boot-starter-parent`) | 4.1.0 |
| Web | `spring-boot-starter-webmvc` | theo Boot 4.1.0 |
| ORM | `spring-boot-starter-data-jpa` (Hibernate, dialect `SQLServerDialect`) | theo Boot |
| Validation | `spring-boot-starter-validation` (Bean Validation trên entity) | theo Boot |
| View cũ | `spring-boot-starter-thymeleaf`, `thymeleaf-extras-springsecurity6` | theo Boot — chỉ còn cho các trang Phase 1 (legacy) |
| Driver | `com.microsoft.sqlserver:mssql-jdbc` (runtime) | theo Boot |
| Tiện ích | Lombok | theo Boot |
| Bảo mật | `spring-boot-starter-security` **bị comment** — dùng servlet filter tự viết | — |
| Test backend | JUnit 5 + các starter `*-test` | README ghi 48 test |
| Build | Maven Wrapper (`mvnw`, `mvnw.cmd`) | — |
| CSDL | Microsoft SQL Server | CSDL `BShoes`, cổng 1433 |
| Frontend | Vue | ^3.5.13 (cài 3.5.39) |
| Router | vue-router | ^4.5.0 (cài 4.6.4) |
| HTTP | axios | ^1.7.9 (cài 1.18.1) |
| UI | Bootstrap (SCSS, theme xanh) | ^5.3.3 (cài 5.3.8) |
| Icon | bootstrap-icons | ^1.11.3 (cài 1.13.1) |
| Biểu đồ | chart.js (dùng ở `DashboardView.vue`) | ^4.5.1 |
| Quét mã | @zxing/browser | ^0.2.0 |
| Build tool | Vite + @vitejs/plugin-vue | ^6.0.7 (cài 6.4.3) / ^5.2.1 |
| CSS | sass | ^1.83.0 |
| Test frontend | vitest | ^2.1.8 (README ghi 132 test) |

## 4. Backend

Gói gốc: `com.vn.test.bshoes` (`code/backend/src/main/java/com/vn/test/bshoes/`).

| Gói | Nội dung thực tế |
|---|---|
| `BshoesApplication` | Điểm khởi động Spring Boot |
| `config/` | `WebConfig` (CORS `/api/**`, phục vụ `/api/uploads/**` từ thư mục `app.upload.dir`), `RequestLoggingFilter` (log method/URI/status/thời gian), `LogLocationReporter` (in đường dẫn file log khi khởi động) |
| `security/` | `ApiAuthFilter` (OncePerRequestFilter), `SessionRegistry` (token trong bộ nhớ, TTL 8 giờ idle), `ScreenPermissions` (bảng public + map tiền tố path → màn hình) |
| `controller/` | 30 lớp (28 REST controller + `GlobalExceptionHandler` + `PageController`): 10 controller thuộc tính/danh mục (`ChatLieu`, `MauSac`, `KichCo`, `KieuCoGiay`, `KieuDang`, `KieuDayGiay`, `ThuongHieu`, `XuatSu`, `LoaiSanPham`, `VaiTro`), sản phẩm (`SanPham`, `SanPhamQl`, `SanPhamChiTiet`), `HoaDon`, `HoaDonChiTiet`, `LichSuHoaDon`, `GioHang`, `DatTruoc`, `BaoHanh`, `KhachHang`, `DiaChi`, `NhanVien`, `PhieuGiamGia`, `ThongKe`, `Auth`, `Upload`, `ClientLog`, `Ping`, `GlobalExceptionHandler`, `PageController` (Thymeleaf, legacy) |
| `service/` + `service/impl/` | 25 cặp interface/impl; thêm `VoucherRules` (luật hợp lệ phiếu giảm giá, thuần, có unit test) |
| `repository/` | 23 repository Spring Data JPA + projection `VoucherActiveView` |
| `entity/` | 22 entity: 10 bảng thuộc tính + `SanPham`, `SanPhamChiTiet`, `KhachHang`, `DiaChi`, `NhanVien`, `NhanVienQuyen`, `PhieuGiamGia`, `HoaDon`, `HoaDonChiTiet`, `LichSuHoaDon`, `BaoHanh`, `DatTruoc` |
| `dto/` | 30 DTO/request (vd. `HoaDonDto`, `AddItemRequest`, `ThanhToanRequest`, `CheckoutRequest`, `DatTruocRequest`, `LoginRequest/Response`, các `ThongKe*Dto`) |
| `src/main/resources` | `application.properties`, `logback-spring.xml`, `templates/` + `static/css/` (UI Thymeleaf Phase 1 — đã bị SPA thay thế) |
| `src/test` | `BshoesApplicationTests` (context load không cần DB), `ScreenPermissionsTest`, `VoucherRulesTest`, `HoaDonDoanhThuTest`, `NhanVienServiceImplTest`, `NhanVienQuyenServiceImplTest` |

### 4.1. Danh mục REST API (tóm tắt)

| Nhóm | Base path | Endpoint đáng chú ý | Màn hình bảo vệ |
|---|---|---|---|
| Xác thực | `/api/auth` | `POST /login`, `POST /logout`, `GET /me` | công khai |
| Thuộc tính | `/api/chat-lieu`, `/mau-sac`, `/kich-co`, `/kieu-co-giay`, `/kieu-dang`, `/kieu-day-giay`, `/thuong-hieu`, `/xuat-su`, `/loai-san-pham` | CRUD chuẩn: `GET`, `GET /{id}`, `POST`, `PUT` (id trong body), `DELETE /{id}` | cần đăng nhập (không gắn màn cụ thể); `GET /api/loai-san-pham` công khai |
| Vai trò | `/api/vai-tro` | `GET`, `GET /quyen`, `PUT /{id}/quyen` | `nhan-vien` |
| Sản phẩm (cửa hàng) | `/api/san-pham` | `GET`, `GET /{id}`, `GET /search` | công khai (GET) |
| Sản phẩm (quản trị) | `/api/san-pham-ql` | `GET /recycle`, `POST /restore/{ma}`, `DELETE /soft/{ma}`, `PUT /{id}/danh-muc` | `san-pham` |
| Biến thể | `/api/san-pham-chi-tiet` | `GET /store`, `/available`, `/by-product/{id}`, `/by-ma/{ma}` (công khai); `POST /product/{idSanPham}`, `PUT /{id}`, `POST /{id}/nhap-kho`, `GET /recycle`, `POST /{id}/restore` | `san-pham` |
| Bán hàng / hóa đơn | `/api/hoa-don` | `GET /cart`, `/pos-products`, `/vouchers-active`, `/{idPhieu}/giam-gia`; `POST /create-empty`, `/{id}/items`, `PUT/DELETE /items/{idChiTiet}`, `POST /{id}/thanh-toan`, `/{id}/huy`, `/{id}/da-giao`, `/{id}/tra-hang` | `hoa-don` |
| Chi tiết HĐ | `/api/hoa-don-chi-tiet` | `GET /by-hoa-don/{id}` | `hoa-don` |
| Lịch sử HĐ | `/api/lich-su-hoa-don` | `GET`, `GET /{id}` | `lich-su` |
| Giỏ hàng khách | `/api/gio-hang` | `POST /checkout`, `GET /don-hang?soDienThoai=`, `PUT /nhan-hang/{idHoaDon}` | công khai |
| Đặt trước | `/api/dat-truoc` | `POST` (công khai), `GET /dem`, `PUT /{id}/trang-thai`, `POST /{id}/chuyen-don`, `DELETE /{id}` | `dat-truoc` |
| Bảo hành | `/api/bao-hanh` | `GET`, `POST`, `PUT /{id}/trang-thai`, `DELETE /{id}` | `bao-hanh` |
| Khách hàng | `/api/khach-hang`, `/api/dia-chi` | CRUD, `GET /search`, `GET /dia-chi/by-khach-hang/{id}` | `khach-hang` |
| Nhân viên | `/api/nhan-vien` | CRUD, `GET /search`, `GET /quyen`, `PUT /{id}/quyen`, `POST /{id}/quyen/ap-template` | `nhan-vien` |
| Khuyến mãi | `/api/phieu-giam-gia` | CRUD, `GET /search` | `phieu-giam-gia` |
| Thống kê | `/api/thong-ke` | `/hom-nay`, `/theo-ngay`, `/theo-thang`, `/theo-nam`, `/san-pham`, `/nam`, `/tong-quan`, `/dong-tien`, `/roi`, `/retention`, `/trending` | `dashboard` |
| Hạ tầng | `/api/upload` (multipart, ≤ 1MB), `/api/uploads/**`, `/api/logs/client`, `/api/ping` | — | upload cần đăng nhập; còn lại công khai |

Định dạng lỗi thống nhất (`GlobalExceptionHandler`, `ApiAuthFilter`): `{"error": true, "message": "<thông điệp tiếng Việt>"}`. `IllegalArgumentException`/`IllegalStateException` → 4xx với thông điệp nghiệp vụ; `ConstraintViolationException` → lỗi validate; `MaxUploadSizeExceededException` → lỗi upload; `Exception` → 500 kèm log stack trace.

### 4.2. Logic CSDL giữ lại

- Function `dbo.tinh_tien_giam_gia(id_phieu, tong_tien)` — tính số tiền giảm (chịu NULL, không giảm quá hóa đơn, `giam_toi_da` NULL/0 = không giới hạn). Gọi qua `HoaDonRepository.tinhGiamGia`.
- View `view_phieu_giam_gia_hoat_dong` — danh sách phiếu đang hiệu lực cho POS. Gọi qua `HoaDonRepository.getVouchersActive` → `VoucherActiveView`.
- Mọi stored procedure CRUD và trigger lịch sử cũ đã bị bỏ; lịch sử hóa đơn được ghi trong `HoaDonServiceImpl.writeHistory`.

## 5. Frontend

Thư mục `code/frontend/src/`:

| Thư mục | Vai trò |
|---|---|
| `main.js`, `App.vue` | Khởi tạo app, gắn router, global error handler → `utils/logger` |
| `router/index.js` | `createWebHistory`, lazy-load view; guard `beforeEach`: route công khai (`login`, `home`, `gio-hang`, `san-pham-detail`, `style-guide`), còn lại yêu cầu đăng nhập và có quyền màn hình |
| `config/screens.js` | **Registry màn hình quản trị** (`key`, `label`, `icon`, `to`) — dùng cho sidebar, router guard và lưới phân quyền; `key` trùng `nhan_vien_quyen.man_hinh` |
| `api/` | `http.js` (axios instance `baseURL: '/api'`, interceptor gắn token, log, xử lý 401) + 1 module/miền (`hoaDon.js`, `khachHang.js`, `sanPham.js`, `datTruoc.js`, `baoHanh.js`, `thongKe.js`, …) — mỗi hàm trả `r.data` |
| `composables/` | State dạng **module-level singleton** thay cho Pinia/Vuex: `useAuth` (phiên, quyền), `useCart` (giỏ khách, localStorage), `useLayout` (sidebar thu gọn), `useToast`; `useCrud` (CRUD chung + fallback mock), `useHoaDon` (POS), `useSanPham`, `useThongKe`, `useLichSu`, … |
| `components/layout/` | `AppShell`, `AppHeader`, `AppSidebar` |
| `components/ui/` | Primitive design system (xem `frontend-design-system.md`) |
| `components/panels/` | Tab con: `DanhMucPanel`, `ThuocTinhPanel` (trong Sản phẩm), `PhanQuyenPanel`, `VaiTroPanel` (trong Nhân viên) |
| `views/` | 16 màn: 11 màn quản trị (bọc `AppShell`) + `HomeView`, `SanPhamDetailView`, `GioHangView`, `LoginView`, `StyleGuideView` |
| `utils/` | `format` (vnd), `voucher` (tính giảm phía client), `receipt` / `warranty` (HTML in phiếu), `csv`, `upload`, `catalog` (lọc/sắp xếp, bỏ dấu), `logger` |
| `mock/` | Dữ liệu seed dùng khi API lỗi; danh sách ảnh giày `public/images/shoes/` |
| `styles/` | `_tokens.scss`, `_bootstrap.scss`, `app.scss` |

**Mẫu xử lý dữ liệu:** view → composable → `api/*` → axios. Khi đọc thất bại, composable nạp `mock/data.js`, bật cờ `isDemo` và view hiển thị `DemoDataBanner` màu đỏ. Ghi (POST/PUT/DELETE) **không** giả lập thành công: lỗi được ném lên để view hiện toast.

**Không có** state manager (Pinia), i18n hay TypeScript; toàn bộ là JavaScript + `<script setup>`.

## 6. Xác thực và phân quyền

```mermaid
sequenceDiagram
    autonumber
    participant U as Nhân viên
    participant LV as LoginView / useAuth
    participant AC as AuthController
    participant AS as AuthServiceImpl
    participant QS as NhanVienQuyenService
    participant SR as SessionRegistry

    U->>LV: tài khoản + mật khẩu
    LV->>AC: POST /api/auth/login
    AC->>AS: login(taiKhoan, matKhau)
    AS->>AS: findByTaiKhoanAndMatKhau (so sánh plaintext)
    AS->>QS: quyenCsv(idNhanVien)
    QS-->>AS: "*" nếu vai_tro.quyen = "*", ngược lại CSV từ nhan_vien_quyen
    AC->>SR: create(...) → token UUID
    AC-->>LV: LoginResponse {id, ma, ten, vaiTro, quyen, token}
    LV->>LV: lưu localStorage "bshoes_user", điều hướng landingFor(quyen)
```

- **Mô hình quyền theo màn hình** (không dùng role của Spring Security):
  - `vai_tro.quyen` — **template** CSV các màn (vd. `NV`: `dashboard,hoa-don,don-hang,dat-truoc,bao-hanh`; `ADMIN`: `*`).
  - `nhan_vien_quyen(id_nhan_vien, man_hinh)` — quyền **hiệu lực** của từng nhân viên; có thể "áp template" của vai trò (`POST /api/nhan-vien/{id}/quyen/ap-template`) rồi chỉnh tay trong tab Phân quyền.
  - Vai trò seed: ADMIN (Quản trị), QL (Quản lý), NV (Nhân viên bán hàng), KT (Kế toán), BH (Bảo hành), NK (Nhập kho).
- **Hai lớp kiểm tra cùng một bảng key**: client (`router.beforeEach` + `AppSidebar` lọc theo `allowed`) và server (`ApiAuthFilter` + `ScreenPermissions.screenFor(path)` theo tiền tố dài nhất).
- **Endpoint công khai** (`ScreenPermissions.PUBLIC`): `/api/auth/`, `/api/ping`, `POST /api/logs/client`, `/api/uploads/`, GET duyệt sản phẩm/biến thể/loại, `/api/gio-hang/*`, `POST /api/dat-truoc`.
- **Chế độ demo**: nút "Vào demo" lưu phiên `{quyen:'*', token:null, demo:true}` — chỉ xem UI với dữ liệu mock, API trả 401.
- **Giới hạn đã biết (prototype)**: mật khẩu plaintext (`mat_khau varchar(50)`), token chỉ trong RAM (restart = đăng xuất tất cả), không có tài khoản khách hàng.

## 7. Mô hình dữ liệu

Nguồn: ERD trong `doc/2607_BShoesWeb.pdf` (**mô hình đích**). Lưu ý: file `doc/erd_thuc_the_chuc_nang.drawio` thực chất là **sơ đồ phân rã chức năng**, không chứa thực thể; ERD dạng bảng nằm trong PDF. Script `code/sqlBshoes.sql` **đã là CSDL mới** (đồng bộ với `bshoes.sql` trên `main` ngày 2026-10-08, QT-02 #2); tiến độ đồng bộ code theo từng module ở [§11.1](#111-mô-hình-dữ-liệu-erd-pdf-so-với-entity-jpa).

Sơ đồ dưới đây lược bỏ các cột audit lặp lại (`nguoi_tao(_ma)`, `nguoi_cap_nhat`, `ngay_tao(_ma)`, `ngay_cap_nhat`, `trang_thai_xoa`) cho gọn; quan hệ suy ra từ cột khóa ngoại.

```mermaid
erDiagram
    chuong_trinh_giam_gia ||--o{ chuong_trinh_giam_gia_spct : "id_chuong_trinh"
    san_pham_chi_tiet ||--o{ chuong_trinh_giam_gia_spct : "id_san_pham_chi_tiet"
    san_pham_chi_tiet ||--o{ dat_truoc : "id_san_pham_chi_tiet"
    khach_hang ||--o{ dat_truoc : "id_khach_hang"
    khach_hang ||--o{ dia_chi : "id_khach_hang"
    khach_hang |o--o{ hoa_don : "id_khach_hang"
    phieu_giam_gia |o--o{ hoa_don : "id_phieu_giam_gia"
    nhan_vien |o--o{ hoa_don : "id_nhan_vien"
    hoa_don ||--o{ hoa_don_chi_tiet : "id_hoa_don"
    san_pham_chi_tiet ||--o{ hoa_don_chi_tiet : "id_san_pham_chi_tiet"
    hoa_don ||--o{ lich_su_hoa_don : "id_hoa_don"
    nhan_vien ||--o{ lich_su_hoa_don : "id_nhan_vien"
    vai_tro ||--o{ nhan_vien : "id_vai_tro"
    hoa_don ||--o{ phieu_tra_hang : "id_hoa_don"
    khach_hang |o--o{ phieu_tra_hang : "id_khach_hang"
    nhan_vien |o--o{ phieu_tra_hang : "id_nv_kiem_tra"
    nhan_vien |o--o{ phieu_tra_hang : "id_nv_duyet"
    phieu_tra_hang ||--o{ phieu_tra_hang_chi_tiet : "id_phieu_tra_hang"
    hoa_don_chi_tiet ||--o{ phieu_tra_hang_chi_tiet : "id_hoa_don_chi_tiet"
    san_pham_chi_tiet ||--o{ phieu_tra_hang_chi_tiet : "id_san_pham_chi_tiet"
    loai_san_pham ||--o{ san_pham : "id_loai_san_pham"
    chat_lieu ||--o{ san_pham : "id_chat_lieu"
    kieu_dang ||--o{ san_pham : "id_kieu_dang"
    kieu_co_giay ||--o{ san_pham : "id_kieu_co_giay"
    kieu_day_giay ||--o{ san_pham : "id_kieu_day_giay"
    thuong_hieu ||--o{ san_pham : "id_thuong_hieu"
    xuat_su ||--o{ san_pham : "id_xuat_su"
    san_pham ||--o{ san_pham_chi_tiet : "id_san_pham"
    kich_co ||--o{ san_pham_chi_tiet : "id_kich_co"
    mau_sac ||--o{ san_pham_chi_tiet : "id_mau_sac"
    phieu_tra_hang_chi_tiet ||--o{ san_pham_tra_ve : "id_phieu_tra_hang_chi_tiet"
    san_pham_chi_tiet ||--o{ san_pham_tra_ve : "id_san_pham_chi_tiet"
    nhan_vien |o--o{ san_pham_tra_ve : "id_nv_kiem_tra"
    hoa_don ||--o{ thanh_toan_hoa_don : "id_hoa_don"
    phuong_thuc_thanh_toan ||--o{ thanh_toan_hoa_don : "id_phuong_thuc_thanh_toan"
    vai_tro {
        int id_vai_tro PK
        varchar ma_vai_tro
        nvarchar ten_vai_tro
        bit trang_thai
    }
    nhan_vien {
        int id_nhan_vien PK
        int id_vai_tro FK
        varchar ma_nhan_vien
        nvarchar ten_nhan_vien
        varchar tai_khoan
        varchar email
        varchar mat_khau
        varchar cccd
        varchar so_dien_thoai
        nvarchar dia_chi
        nvarchar chuc_vu
        date ngay_sinh
        nvarchar gioi_tinh
        bit trang_thai
    }
    san_pham {
        int id_san_pham PK
        int id_loai_san_pham FK
        int id_chat_lieu FK
        int id_kieu_dang FK
        int id_kieu_co_giay FK
        int id_kieu_day_giay FK
        int id_thuong_hieu FK
        int id_xuat_su FK
        varchar ma_san_pham
        nvarchar ten_san_pham
        nvarchar mo_ta
        int thoi_han_bao_hanh "tháng, mặc định 12"
        bit trang_thai
    }
    san_pham_chi_tiet {
        int id_san_pham_chi_tiet PK
        int id_san_pham FK
        int id_kich_co FK
        int id_mau_sac FK
        varchar sku "UNIQUE"
        int so_luong_ton
        decimal don_gia
        datetime ngay_du_kien_ra_mat
        datetime ngay_du_kien_co_hang
        varchar image_url
        int trang_thai "0..3"
    }
    khach_hang {
        int id_khach_hang PK
        varchar ma_khach_hang
        nvarchar ten_khach_hang
        nvarchar gioi_tinh
        varchar so_dien_thoai
        varchar email
        nvarchar dia_chi
        bit trang_thai
    }
    dia_chi {
        int id_dia_chi PK
        int id_khach_hang FK
        bit dia_chi_mac_dinh
        nvarchar thanh_pho
        nvarchar phuong
        nvarchar dia_chi_them
        bit trang_thai
    }
    phieu_giam_gia {
        int id_phieu_giam_gia PK
        varchar ma_phieu_giam
        nvarchar ten_phieu_giam
        int loai_giam_gia
        decimal gia_tri_giam
        decimal don_toi_thieu
        decimal giam_toi_da
        int so_luong
        datetime thoi_gian_bat_dau
        datetime thoi_gian_ket_thuc
        bit trang_thai
    }
    chuong_trinh_giam_gia {
        int id_chuong_trinh PK
        varchar ma_chuong_trinh
        nvarchar ten_chuong_trinh
        int loai_giam_gia "0 %, 1 tiền"
        decimal gia_tri_giam
        decimal giam_toi_da
        decimal don_toi_thieu
        int so_luong
        datetime thoi_gian_bat_dau
        datetime thoi_gian_ket_thuc
        bit trang_thai
    }
    chuong_trinh_giam_gia_spct {
        int id_chuong_trinh_spct PK
        int id_chuong_trinh FK
        int id_san_pham_chi_tiet FK
        decimal gia_goc
        decimal gia_sau_giam
        int gioi_han_so_luong
        int so_luong_da_ban
        bit trang_thai
    }
    hoa_don {
        int id_hoa_don PK
        int id_khach_hang FK
        int id_phieu_giam_gia FK
        int id_nhan_vien FK
        varchar ma_hoa_don
        decimal tong_tien_ban_dau
        decimal tien_giam_gia
        decimal tong_tien_phai_tra
        decimal tong_tien_da_thanh_toan
        decimal tien_con_thieu
        nvarchar ten_nguoi_nhan
        varchar so_dien_thoai
        nvarchar dia_chi
        nvarchar ghi_chu
        int trang_thai "0..5"
        bit loai_hoa_don
    }
    hoa_don_chi_tiet {
        int id_hoa_don_chi_tiet PK
        int id_hoa_don FK
        int id_san_pham_chi_tiet FK
        varchar sku "snapshot"
        nvarchar ten_san_pham "snapshot"
        decimal don_gia
        int so_luong
        decimal tien_giam
        decimal thanh_tien
    }
    phuong_thuc_thanh_toan {
        int id_phuong_thuc_thanh_toan PK
        varchar ma_phuong_thuc
        nvarchar ten_phuong_thuc
        bit trang_thai
    }
    thanh_toan_hoa_don {
        int id_thanh_toan PK
        int id_hoa_don FK
        int id_phuong_thuc_thanh_toan FK
        decimal so_tien
        varchar ma_giao_dich
        varchar ma_tra_soat
        datetime thoi_gian_thanh_toan
        int trang_thai
        nvarchar ghi_chu
    }
    lich_su_hoa_don {
        int id_lich_su PK
        int id_hoa_don FK
        int id_nhan_vien FK
        int trang_thai_cu
        int trang_thai_moi
        nvarchar ghi_chu
        datetime thoi_gian_thay_doi
    }
    phieu_tra_hang {
        int id_phieu_tra_hang PK
        varchar ma_phieu_tra
        int id_hoa_don FK
        int id_khach_hang FK
        int loai_phieu
        datetime ngay_yeu_cau
        int id_nv_kiem_tra FK
        datetime ngay_kiem_tra
        bit dat_dieu_kien
        bit trong_han
        nvarchar ghi_chu_kiem_tra
        int id_nv_duyet FK
        datetime ngay_duyet
        bit ket_qua_duyet
        nvarchar ghi_chu_duyet
        int hinh_thuc_xu_ly
        decimal so_tien_hoan
        datetime ngay_xu_ly
        int trang_thai
    }
    phieu_tra_hang_chi_tiet {
        int id_phieu_tra_hang_chi_tiet PK
        int id_phieu_tra_hang FK
        int id_hoa_don_chi_tiet FK
        int id_san_pham_chi_tiet FK
        varchar sku
        nvarchar ten_san_pham
        decimal don_gia
        int so_luong
        decimal so_tien_hoan
        nvarchar ly_do
        nvarchar ghi_chu
    }
    san_pham_tra_ve {
        int id_san_pham_tra_ve PK
        int id_phieu_tra_hang_chi_tiet FK
        int id_san_pham_chi_tiet FK
        varchar sku
        int so_luong
        datetime ngay_tra_ve
        int id_nv_kiem_tra FK
        nvarchar ghi_chu
        int trang_thai
    }
    dat_truoc {
        int id_dat_truoc PK
        int id_san_pham_chi_tiet FK
        int id_khach_hang FK
        nvarchar ten_khach_hang
        varchar so_dien_thoai
        varchar email
        datetime ngay_dang_ky
        datetime ngay_du_kien
        int so_luong
        int trang_thai "0..3"
        nvarchar ghi_chu
    }
```

Các bảng thuộc tính `loai_san_pham`, `chat_lieu`, `kieu_dang`, `kieu_co_giay`, `kieu_day_giay`, `thuong_hieu`, `xuat_su`, `kich_co`, `mau_sac` có cùng khuôn: `id_*` PK, `ma_*`, `ten_*`, (`mo_ta` với loại SP / thương hiệu / xuất xứ), `trang_thai`, `trang_thai_xoa` — không vẽ chi tiết ở trên.

**Quy ước dữ liệu chung**

- Xóa mềm bằng `trang_thai_xoa = 1`; `trang_thai` là bật/tắt nghiệp vụ.
- Mã nghiệp vụ sinh sau khi insert: `SP{id}` (sản phẩm), `SPCT{id:000}-{mã màu}-{mã cỡ}` (SKU biến thể), `KH{id}` (khách), `HD{id}` (hóa đơn), `BH{id:0000}` (bảo hành). Các cột mã là `NOT NULL UNIQUE` nên lần insert đầu ghi một mã tạm duy nhất rồi cập nhật. `DT{id:0000}` (đặt trước) chỉ để hiển thị — CSDL mới không còn cột `ma_dat_truoc`.
- Cột `ngay_tao` / `ngay_cap_nhat` là `NOT NULL DEFAULT GETDATE()`, nhưng Hibernate ghi `NULL` tường minh nên DEFAULT không được áp: entity phải tự đặt (vd. `@PrePersist` trong `SanPham`, `SanPhamChiTiet`).
- Tiền tệ `decimal(19,2)` ↔ `BigDecimal`; thời gian `datetime` ↔ `Instant` / `LocalDateTime`.

**Mã trạng thái biến thể (`san_pham_chi_tiet.trang_thai`) — `TrangThaiBienThe`**

| Mã | Nhãn | Ý nghĩa |
|---|---|---|
| 0 | Ngừng bán | Ẩn khỏi cửa hàng và POS; không nhận đặt trước |
| 1 | Đang bán | Bán bình thường; tồn 0 thì cửa hàng hiện "Hết hàng" và cho đặt trước |
| 2 | Hết hàng | Tạo mới có giá mà tồn 0; nhập kho chuyển về 1 |
| 3 | Đặt trước | Chỉ nhận đặt trước (kể cả khi còn tồn); nhập kho chuyển về 1 |

**Mã trạng thái đặt trước (`dat_truoc.trang_thai`) — `TrangThaiDatTruoc`**: 0 Đang chờ, 1 Đã thông báo, 2 Đã chuyển đơn, 3 Hủy (xem §8.5).

**Mã trạng thái hóa đơn (`hoa_don.trang_thai`) — [Đã có] trong `HoaDonServiceImpl.trangThaiLabel`**

| Mã | Nhãn | Ý nghĩa |
|---|---|---|
| 0 | Chờ | Hóa đơn tạm tại quầy (tối đa 3 hóa đơn chờ cùng lúc, toàn hệ thống) |
| 1 | Thành công | Đã thanh toán tại quầy |
| 2 | Huỷ | Hủy hóa đơn chờ, đã hoàn kho |
| 3 | Chờ giao | Đơn giao hàng (POS "Đặt hàng" hoặc khách đặt online COD) |
| 4 | Đã giao | Đã giao / khách xác nhận nhận hàng |
| 5 | Trả hàng | Trả cả hóa đơn, hoàn kho |

`loai_hoa_don` hiện được dùng như cờ **"đã thu tiền / tính doanh thu"** (true khi thanh toán hoặc đã giao, false với đơn COD chưa giao và đơn đã trả hàng) — thống kê lọc theo cột này. Tên cột không phản ánh ý nghĩa đó **[cần thống nhất]**.

## 8. Các luồng nghiệp vụ chính

### 8.1. Bán hàng tại quầy (POS) — [Đã có]

```mermaid
sequenceDiagram
    autonumber
    actor NV as Nhân viên bán hàng
    participant UI as HoaDonView + useHoaDon
    participant API as HoaDonController
    participant S as HoaDonServiceImpl
    participant DB as SQL Server

    NV->>UI: "Tạo hóa đơn"
    UI->>API: POST /api/hoa-don/create-empty
    S->>DB: count(trang_thai=0) < 3 ? insert hoa_don(trang_thai=0), ma = HD{id}
    NV->>UI: chọn SP / quét QR (GET /san-pham-chi-tiet/by-ma/{ma})
    UI->>API: POST /api/hoa-don/{id}/items {idSanPhamChiTiet, soLuong}
    S->>DB: decrementStock (UPDATE ... WHERE so_luong_ton >= qty) — giữ hàng ngay
    S->>DB: insert/gộp hoa_don_chi_tiet, tính lại tổng
    NV->>UI: chọn khách (tìm theo SĐT / thêm nhanh), chọn phiếu giảm giá
    UI->>API: GET /vouchers-active, GET /{idPhieu}/giam-gia?tongTien
    NV->>UI: chọn phương thức (Tiền mặt / Chuyển khoản VietQR / Thẻ / kết hợp)
    UI->>API: POST /api/hoa-don/{id}/thanh-toan
    S->>S: VoucherRules.validate + consumeOne (so_luong > 0)
    S->>DB: dbo.tinh_tien_giam_gia, tong_phai_tra = ban_dau - giam + phi_ship
    S->>DB: trang_thai = 1 (quầy) hoặc 3 (giao hàng), loai_hoa_don = 1
    S->>DB: insert lich_su_hoa_don
    API-->>UI: HoaDonDto → in hóa đơn (utils/receipt.js)
```

Điểm chú ý: kho bị trừ **ngay khi thêm vào hóa đơn chờ**; giảm số lượng / xóa dòng / hủy hóa đơn sẽ cộng lại kho. Phương thức "Chuyển khoản VietQR" chỉ là màn hình QR + nút xác nhận thủ công phía client, không tích hợp cổng thanh toán.

### 8.2. Đặt hàng online (COD) và giao hàng — [Đã có]

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant G as GioHangView + useCart (localStorage)
    participant API as GioHangController (công khai)
    participant S as HoaDonServiceImpl
    actor NV as Nhân viên giao hàng
    participant DH as DonHangView

    KH->>G: thêm SP vào giỏ (chặn vượt tồn)
    KH->>G: nhập tên, SĐT, địa chỉ → Đặt hàng
    G->>API: POST /api/gio-hang/checkout
    S->>S: tạo hoa_don trang_thai=3, loai_hoa_don=0, COD, trừ kho từng dòng (rollback nếu thiếu)
    NV->>DH: xem tab "Chờ giao"
    DH->>S: POST /api/hoa-don/{id}/da-giao → trang_thai=4, loai_hoa_don=1
    KH->>API: GET /don-hang?soDienThoai= (tra cứu) / PUT /nhan-hang/{id}
```

### 8.3. Trả hàng — hiện tại [Đã có] và mục tiêu [Kế hoạch]

Hiện tại `POST /api/hoa-don/{id}/tra-hang`: chỉ áp dụng đơn trạng thái 1/3/4, **trả nguyên hóa đơn**, cộng lại toàn bộ kho, `trang_thai = 5`, `loai_hoa_don = 0`. Không có bước kiểm tra/duyệt, không trả từng dòng, không đổi sản phẩm.

ERD mới mô tả quy trình phiếu trả hàng/bảo hành nhiều bước (luồng dưới là **[Suy luận]** từ các cột của `phieu_tra_hang`, `san_pham_tra_ve` và nhánh "Trả hàng & Bảo hành" trong sơ đồ chức năng):

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    actor NVK as NV kiểm tra
    actor QL as NV duyệt (quản lý)
    participant SYS as Hệ thống

    KH->>SYS: Yêu cầu trả/bảo hành cho 1 dòng hóa đơn (id_hoa_don_chi_tiet, so_luong, ly_do, loai_phieu)
    SYS->>SYS: tạo phieu_tra_hang (ma_phieu_tra, ngay_yeu_cau, trang_thai = chờ kiểm tra)
    NVK->>SYS: Kiểm tra điều kiện: dat_dieu_kien, trong_han (so với san_pham.thoi_han_bao_hanh), ghi_chu_kiem_tra
    QL->>SYS: Duyệt: ket_qua_duyet, ghi_chu_duyet, ngay_duyet
    alt duyệt và hình thức = đổi mới
        SYS->>SYS: hinh_thuc_xu_ly = đổi mới, id_spct_doi_moi, trừ kho SP mới
    else duyệt và hình thức = hoàn tiền
        SYS->>SYS: so_tien_hoan, điều chỉnh doanh thu
    end
    SYS->>SYS: ghi san_pham_tra_ve (SP khách trả về, NV kiểm tra, trạng thái nhập lại kho / hỏng)
    KH->>SYS: Theo dõi xử lý (trang_thai)
```

Mã giá trị cho `loai_phieu`, `hinh_thuc_xu_ly`, `trang_thai` (int) **chưa được định nghĩa** trong ERD — cần nhóm chốt bảng mã trước khi code.

### 8.4. Bảo hành — [Đã có, theo mô hình cũ]

`BaoHanhView` + `/api/bao-hanh` dùng bảng `bao_hanh` (serial, mô tả lỗi, loại yêu cầu, đơn vị bảo hành, chi phí, thay linh kiện, ngày bắt đầu/kết thúc). Trạng thái là chuỗi: `Chưa xử lý → Đã chẩn đoán → Đang xử lý → Đã xử lý / Đã thu phí → Đã trả`. Hạn bảo hành **cố định +180 ngày** khi tạo phiếu. Theo ERD mới, `bao_hanh` sẽ được thay bằng `phieu_tra_hang` (loai_phieu = bảo hành) và hạn lấy từ `san_pham.thoi_han_bao_hanh`.

### 8.5. Đặt trước sản phẩm — [Đã có, theo CSDL mới]

```mermaid
stateDiagram-v2
    [*] --> DangCho: Khách đăng ký (biến thể trạng thái 3, hoặc tồn = 0)
    DangCho: 0 Đang chờ
    DaThongBao: 1 Đã thông báo
    DaChuyenDon: 2 Đã chuyển đơn
    Huy: 3 Hủy
    DangCho --> DaThongBao: NV báo khách khi có hàng
    DangCho --> DaChuyenDon: chuyen-don (đủ tồn)
    DaThongBao --> DaChuyenDon: chuyen-don → tạo HĐ chờ + addItem (trừ kho)
    DangCho --> Huy: đổi trạng thái / "xóa" phiếu
    DaThongBao --> Huy
    DaChuyenDon --> [*]
    Huy --> [*]
```

- `id_khach_hang` bắt buộc: dùng khách đang đăng nhập, không có thì tìm theo SĐT, chưa có thì tạo khách mới; tên/SĐT/email trên phiếu là snapshot lúc đăng ký.
- `ngay_du_kien` mặc định = `san_pham_chi_tiet.ngay_du_kien_co_hang`, chưa có thì ngày đăng ký + 30 ngày.
- Không còn `id_hoa_don`: mã hóa đơn chỉ có trong kết quả `chuyen-don` và trong ghi chú hóa đơn ("Từ phiếu đặt trước DTxxxx"). Không còn xóa mềm: "xóa" phiếu = chuyển sang Hủy.

### 8.6. Phiếu giảm giá — [Đã có]

- `loai_giam_gia`: 0 = giảm theo %, 1 = giảm số tiền cố định (theo hàm `tinh_tien_giam_gia`; phía client có `utils/voucher.js` tương ứng), `don_toi_thieu`, `giam_toi_da`, `so_luong` (số lượt), khoảng thời gian.
- Liệt kê: view `view_phieu_giam_gia_hoat_dong`. Áp dụng: `VoucherRules.validate` (đã xóa / tắt / chưa đến ngày / hết hạn / hết lượt) và trừ lượt nguyên tử `consumeOne`.
- Script SQL seed tự sinh phiếu tháng/năm 2025–2030.

### 8.7. Thống kê — [Đã có]

`/api/thong-ke/*` qua `ThongKeRepository` (native query): KPI hôm nay, doanh thu theo ngày/tháng/năm, top sản phẩm, tổng quan, dòng tiền, ROI (dùng `gia_nhap`), retention, trending; xuất Excel (bảng HTML .xls) ở client. Doanh thu chỉ cộng hóa đơn `loai_hoa_don = 1`.

## 9. Cấu hình chạy và triển khai

| Mục | Giá trị |
|---|---|
| Cổng backend | `server.port=8085` |
| Datasource | SQL Server `localhost:1433`, CSDL `BShoes` — thông tin đăng nhập nằm trong `application.properties`, **không ghi vào tài liệu**; nên chuyển sang biến môi trường khi triển khai |
| JPA | `ddl-auto=none` (schema do script SQL quản lý), `open-in-view=false` (association lazy phải fetch-join trong repository), dialect ghim `SQLServerDialect` để app vẫn khởi động khi DB chưa sẵn sàng |
| Upload | `app.upload.dir=uploads`, tối đa 1MB/file, phục vụ ở `/api/uploads/**` |
| CORS | `app.cors.origins` (mặc định localhost/127.0.0.1 cổng 5173, 4173), header cho phép `Content-Type`, `X-Auth-Token`, không gửi credentials |
| Log | `logback-spring.xml` → `logs/bshoes.log` (xoay vòng theo ngày & 10MB, giữ 7 ngày / 100MB); đặt lại bằng `-DLOG_DIR=...`; log client được đẩy về `POST /api/logs/client` và ghi chung file; mật khẩu/token bị che `***` |
| Frontend dev | `npm run dev` → `:5173`, proxy `/api` → `VITE_API_TARGET` (mặc định `http://localhost:8085`) |
| Frontend build | `npm run build` → `dist/`; `npm run preview` → `:4173` với cùng proxy |

Hiện **chưa có** cấu hình triển khai production (Dockerfile, reverse proxy, profile `prod`, HTTPS). Đề xuất **[Kế hoạch]**: build SPA rồi phục vụ `dist/` qua Nginx (hoặc copy vào `static/` của Spring Boot) với reverse proxy `/api` → 8085; HTTPS là bắt buộc để camera quét QR hoạt động ngoài localhost.

## 10. Yêu cầu phi chức năng

| Khía cạnh | Hiện trạng | Ghi chú / đề xuất |
|---|---|---|
| Bảo mật | Token UUID trong RAM, TTL 8h idle; quyền theo màn kiểm tra ở server | Mật khẩu plaintext → BCrypt; cân nhắc Spring Security/JWT; `GET /api/gio-hang/don-hang?soDienThoai=` trả đơn của bất kỳ SĐT nào và `PUT /nhan-hang/{id}` không cần xác thực → rủi ro lộ thông tin/IDOR; endpoint thuộc tính chỉ cần đăng nhập, không theo màn |
| Toàn vẹn dữ liệu | Trừ kho nguyên tử (`UPDATE ... WHERE so_luong_ton >= ?`), trừ lượt voucher có điều kiện, `@Transactional` ở service | Giới hạn 3 hóa đơn chờ là toàn cục, không theo nhân viên |
| Khả dụng | Backend khởi động được khi DB chưa sẵn sàng (degraded); SPA tự fallback mock + banner đỏ | — |
| Quan sát | Log request, log lỗi kèm body, log client gộp chung timeline | Chưa có metrics/health chuẩn (Actuator) |
| Kiểm thử | Backend 48 test, frontend 132 test (theo README, không cần DB); ~126 test case cần DB theo dõi ở `backend/docs/checklist/` | Chưa có test tích hợp với DB, chưa có E2E |
| Hiệu năng | Một số service map trong bộ nhớ (vd. `HoaDonServiceImpl.findAll` + `activeLines` từng hóa đơn → N+1) | Cần phân trang cho hóa đơn/lịch sử khi dữ liệu lớn |
| Khả năng mở rộng | Session trong RAM → chỉ chạy 1 instance | Chuyển sang token có chữ ký hoặc lưu session dùng chung |
| Đa ngôn ngữ | Chỉ tiếng Việt, chuỗi hard-code | — |

## 11. Khoảng cách giữa tài liệu mới và code hiện tại

### 11.1. Mô hình dữ liệu (CSDL mới so với entity JPA)

Đối chiếu tự động ngày 2026-10-09: tên cột trong `@Column` / `@JoinColumn` của từng entity so với `information_schema` của DB tạo từ `code/sqlBshoes.sql`. "Khớp" = không thừa, không thiếu cột.

| Bảng | Trên `develop` (+ `feature/02`) | Trên nhánh đang làm | Việc còn lại | Issue |
|---|---|---|---|---|
| `san_pham`, `san_pham_chi_tiet`, `dat_truoc` | **Khớp** (qua PR #34) | — | — | #9, #10 (Dũng) |
| thuộc tính (`loai_san_pham`, `chat_lieu`, …, `mau_sac`), `khach_hang`, `dia_chi`, `nhan_vien` | **Khớp** | — | `KhachHangServiceImpl.create` vẫn lưu khi chưa có `ma_khach_hang` / ngày tạo (NOT NULL) | #15 (Hiếu) |
| `hoa_don` | Lệch: thừa `phi_ship`, `phuong_thuc_thanh_toan`, `*_ma`; thiếu `tong_tien_da_thanh_toan`, `tien_con_thieu` | **Khớp** trên `feature/03` | Merge vào `develop` | #21, #22 (Ngọc) |
| `hoa_don_chi_tiet` | Lệch: thừa `gia_giam`, `trang_thai`, audit; thiếu `sku`, `ten_san_pham`, `don_gia`, `tien_giam` | **Khớp** trên `feature/03` | Merge vào `develop` | #22 (Ngọc) |
| `lich_su_hoa_don` | Lệch: `id` → `id_lich_su`, `trang_thai` → `trang_thai_cu` / `trang_thai_moi` | **Khớp** trên `feature/03` | Merge vào `develop` | #22 (Ngọc) |
| `phieu_giam_gia` | Lệch: `ngay_tao_ma`, `nguoi_tao_ma` → `ngay_tao`, `nguoi_tao` | **Khớp** trên `feature/03` | Merge vào `develop` | Ngọc |
| `thanh_toan_hoa_don`, `phuong_thuc_thanh_toan` | Chưa có entity | Có trên `feature/03` | Merge vào `develop` | #21 (Ngọc) |
| `phieu_tra_hang`, `phieu_tra_hang_chi_tiet`, `san_pham_tra_ve` | Chưa có entity | **Khớp** trên `feature/04` | Merge vào `develop` | #26–#32 (Trường) |
| `bao_hanh` (không có trong CSDL mới) | Còn `BaoHanh` | Đã bỏ trên `feature/04` (màn Bảo hành chuyển sang `phieu_tra_hang`) | Merge vào `develop` | #32 (Trường) |
| `nhan_vien_quyen`, `vai_tro.quyen` (không có trong CSDL mới) | Còn `NhanVienQuyen`, `VaiTro.quyen` | Còn trên mọi nhánh | Chọn phương án phân quyền | #16 (Hiếu) |
| `chuong_trinh_giam_gia`, `chuong_trinh_giam_gia_spct` | Chưa có entity | Chưa có | CRUD + áp giá sau giảm | #25 (Ngọc) |
| `san_pham_chi_tiet.gia_nhap` (không có trong CSDL mới) | Entity đã bỏ (#9) | — | `ThongKeRepository` (ROI) vẫn truy vấn `spct.gia_nhap` | #23 (Ngọc) |

**Tiến độ đồng bộ code với CSDL mới (QT-02 #2)** — cập nhật 2026-10-09. Backend chỉ chạy trọn vẹn trên CSDL mới khi `develop` có đủ các phần dưới đây:

| Issue | Module | Người làm | Issue | Code vào `develop` |
|---|---|---|---|---|
| #9 UC-SP-07, #10 UC-AD-12 | Sản phẩm & biến thể, đặt trước | Dũng | Đã đóng | Chờ duyệt PR #34 |
| #15 UC-AD-14 | Khách hàng & địa chỉ | Hiếu | Mở | Chưa (entity đã khớp, còn `create`) |
| #16 UC-AD-17 | Phân quyền (không còn `nhan_vien_quyen`) | Hiếu | Mở | Chưa |
| #21 UC-AD-09, #22 UC-AD-10 | Thanh toán, hóa đơn & lịch sử | Ngọc | Mở | Chưa (đã khớp trên `feature/03`) |
| #23 UC-AD-22 | Báo cáo ROI (bỏ `gia_nhap`) | Ngọc | Mở | Chưa |
| #26 UC-DT-01, #32 UC-AD-24 | Trả hàng / bảo hành | Trường | Đã đóng | Chưa (đã khớp trên `feature/04`, chưa có PR) |

### 11.2. Chức năng (sơ đồ phân rã chức năng so với code)

| Chức năng trong sơ đồ | Trạng thái |
|---|---|
| Khách: Sản phẩm (danh mục, tìm kiếm/lọc, chi tiết, chọn size & màu, xem giá & tồn, đặt trước) | Đã có |
| Khách: Tài khoản — Đăng nhập, Đăng ký, Thông tin cá nhân, Quản lý địa chỉ | **Chưa có** (chỉ nhân viên đăng nhập; ERD `khach_hang` cũng chưa có cột tài khoản/mật khẩu) |
| Khách: Mua hàng — Đặt hàng, Tra cứu đơn hàng | Đã có (COD; tra cứu theo SĐT) |
| Khách: Thanh toán | Một phần — chỉ COD; không có cổng thanh toán online |
| Khách: Đổi trả/Bảo hành — Yêu cầu trả hàng, Theo dõi xử lý, Đổi mới/Hoàn tiền | **Chưa có** phía khách |
| Admin: Quản lý sản phẩm (9 thuộc tính, sản phẩm, biến thể, tồn kho, giá, hình ảnh) | Đã có |
| Admin: Quản lý bán hàng (hóa đơn, chi tiết, trạng thái, thanh toán, lịch sử) | Đã có |
| Admin: Quản lý khách hàng (danh sách, địa chỉ) | Đã có |
| Admin: Khuyến mãi (phiếu giảm giá, điều kiện, thời gian, số lượng) | Đã có |
| Admin: Trả hàng & Bảo hành (phiếu, kiểm tra điều kiện, duyệt, đổi mới/hoàn tiền, sản phẩm trả về) | **Một phần** — có trả nguyên đơn + phiếu bảo hành kiểu cũ; thiếu quy trình phiếu trả hàng mới |
| Admin: Quản lý nhân viên (danh sách, vai trò/phân quyền, tài khoản, trạng thái) | Đã có |
| Admin: Báo cáo/Thống kê — Doanh thu, Bán hàng, Hiệu quả hoạt động | Đã có (doanh thu, top SP, ROI, retention, trending) |
| Admin: Báo cáo/Thống kê — Tồn kho | **Chưa có** báo cáo riêng (chỉ xem tồn trong màn Sản phẩm) |

### 11.3. Lệch tài liệu nội bộ

- **Lịch sử git tách rời:** `main` (code cũ ở thư mục gốc: `src/`, `frontend/`, `bshoes.sql`) và các nhánh `develop` / `feature/*` (cấu trúc `code/`, `doc/`, bắt đầu từ commit `8016b60`) **không có commit gốc chung**. Vì vậy `git merge origin/main` trên nhánh feature bị từ chối (`refusing to merge unrelated histories`) và PR từ nhánh feature vào `main` không tạo được. Đã xử lý ngày 2026-10-08: `main` được merge vào `develop` (nhánh tích hợp, giữ cấu trúc `code/` + `doc/`). Từ nay mỗi nhánh feature cập nhật từ `origin/develop` và mở PR vào `develop`; chỉ trưởng nhóm mở PR `develop` → `main` (xem README trên `develop`).

- `backend/README.md` mô tả `frontend/` và `sqlBshoes.sql` nằm **trong** `backend/`; thực tế chúng nằm ở `code/frontend` và `code/sqlBshoes.sql`.
- `frontend/README.md` nói "9 màn"; hiện có 16 view (thêm Giao hàng, Đặt trước, Bảo hành, storefront, chi tiết SP, giỏ hàng, style guide).
- Tên file `erd_thuc_the_chuc_nang.drawio` gợi ý ERD nhưng nội dung là sơ đồ chức năng; ERD thực thể nằm trong PDF.
