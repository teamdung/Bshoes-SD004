# BShoes — Website quản lý và bán giày (Bshoes-SD004)

Spring Boot + Vue 3 + SQL Server. Code nằm ở [`code/`](code/), tài liệu ở [`doc/`](doc/README.md).

## Nhánh `develop` — nhánh tích hợp

`develop` là nơi gộp chức năng của tất cả thành viên trước khi đưa vào `main`.

```
feature/01-auth-nhan-vien     ─┐
feature/02-san-pham-kho       ─┤  PR  ─►  develop  ─►  PR  ─►  main
feature/03-ban-hang-thong-ke  ─┤
feature/04-storefront-tra-hang─┘
```

### Đã làm (2026-10-08)

- Đã merge `main` vào `develop`. Hai nhánh **không có lịch sử chung**:
  - `main` giữ cấu trúc cũ ở thư mục gốc (`src/`, `frontend/`, `pom.xml`, ...).
  - `develop` và mọi nhánh `feature/*` dùng cấu trúc mới `code/backend`, `code/frontend`, `doc/`.
- Toàn bộ code trong `main` đã có bản mới hơn trong `develop`, nên giữ cấu trúc của `develop`. Những phần chỉ `main` có đã được đưa sang:
  - `bshoes.sql` → [`code/sqlBshoes.sql`](code/sqlBshoes.sql) (CSDL mới, trùng nội dung với nhánh feature/04)
  - `doc-school/` → [`doc/doc-school/`](doc/doc-school/) (Workshop 1 & 2, DBML, Feature outline)
- Đã thử merge 4 nhánh `feature/01` → `feature/04` vào `develop`: **không có conflict**.
- Đã chạy thử `develop`: backend lên ở cổng 8085, frontend ở cổng 5173, API đọc được dữ liệu từ CSDL.

### Việc cần làm — Hiếu đọc

1. **Mỗi thành viên** cập nhật nhánh của mình từ `develop` (không phải từ `main` nữa):
   ```bash
   git fetch origin
   git switch <nhánh-của-bạn>
   git merge origin/develop
   ```
2. Xong chức năng thì mở **PR từ nhánh của mình vào `develop`**. Không mở PR vào `main`.
3. Khi `develop` đã gộp đủ chức năng và chạy ổn, **trưởng nhóm mở một PR `develop` → `main`**.
   - Lưu ý: PR này sẽ **xoá cấu trúc cũ ở thư mục gốc của `main`** (`src/`, `frontend/`, `pom.xml`, `bshoes.sql`, ...) và thay bằng `code/` + `doc/`. Đây là thay đổi có chủ đích.
4. Nhánh `feature/04` cũng thêm file `README.md` ở thư mục gốc. Khi merge nhánh đó vào `develop`, README sẽ bị conflict: giữ cả hai phần nội dung.

### Chạy thử

1. CSDL: chạy [`code/sqlBshoes.sql`](code/sqlBshoes.sql) trong SQL Server (tạo database `BShoes`).
2. Backend:
   ```bash
   cd code/backend
   ./mvnw spring-boot:run        # http://localhost:8085
   ```
3. Frontend:
   ```bash
   cd code/frontend
   npm ci
   npm run dev                   # http://localhost:5173
   ```

Chi tiết cài đặt xem [doc/project-overview.md](doc/project-overview.md).
