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

### PR #37 — tài khoản, phân quyền, BCrypt (Hiếu đọc)

PR [#37](https://github.com/teamdung/Bshoes-SD004/pull/37) từ `feature/01-auth-nhan-vien` vào `main`, đóng #11–#17 và #36. Chưa merge.

**Việc phải làm trước khi merge**

1. **Chạy lại [`code/sqlBshoes.sql`](code/sqlBshoes.sql).** Bản trên `main` hiện không dựng được CSDL (chỉ 21/27 bảng). PR cũng thêm unique index cho email / SĐT của khách.
2. Thử trên CSDL thật (máy làm PR không có SQL Server nên chưa thử):
   - Nhân viên seed `dung` (ADMIN), `hieu` (MANAGER), `ngoc`, `truong` (STAFF), mật khẩu **`123456`**.
   - Script tự xóa CSDL `BShoes` cũ rồi dựng lại: **mọi dữ liệu nhập tay trên máy sẽ mất**. Tắt backend trước khi chạy.
   - Khách: `/dang-ky` → `/tai-khoan` → sửa hồ sơ, đổi mật khẩu, thêm / đặt mặc định / xóa địa chỉ.
   - Đăng nhập `ngoc`: vào được Bảo hành, không vào được Nhân viên.
3. Nhóm xác nhận **phương án phân quyền (b)** trên PR (#16).

**Đã sửa**

| Issue | Nội dung |
|---|---|
| #36 | Dấu xung đột merge trong `sqlBshoes.sql`; `nhan_vien.mat_khau` khai báo 2 lần; `dat_truoc.mat_khau` thêm nhầm. |
| #16 UC-AD-17 | Quyền cố định theo vai trò (`HardcodedPermissions`). ADMIN: tất cả. MANAGER: mọi màn trừ Hệ thống. STAFF: Bán hàng, Giao hàng, Đặt trước, Khách hàng, Bảo hành, Trả hàng. Tab Phân quyền / Vai trò chỉ xem. Bỏ `VaiTro.quyen` vì cột không tồn tại, trước đây làm đăng nhập lỗi SQL. |
| #17 UC-AD-18 | Mật khẩu nhân viên và khách hash BCrypt qua `PasswordHasher`. Sửa chữ bị hỏng mã hóa ở commit `8513950`. |
| #15 UC-AD-14 | Tạo khách / địa chỉ chạy được trên CSDL mới. Tab Địa chỉ ở M-11 trước đây dùng cột BIT `dia_chi_mac_dinh` làm ô "số nhà, đường". |
| #11–#14 UC-TK | Đăng ký, đăng nhập (token khách không gọi được API quản trị), hồ sơ, đổi mật khẩu, sổ địa chỉ ở `/tai-khoan`. |

**Còn chờ quyết định**

- Khách đã có hồ sơ do mua tại quầy / đặt trước (cùng SĐT) không tự đăng ký được bằng SĐT đó, vì không xác minh được chủ SĐT. Muốn cho nhận lại hồ sơ cũ thì cần OTP, tách issue riêng.

**Kiểm tra:** backend `./mvnw test` 180/180, frontend `npm test` 218/218, `npm run build` đạt.

### Chạy thử

1. CSDL: chạy [`code/sqlBshoes.sql`](code/sqlBshoes.sql) trong SQL Server (tạo database `BShoes`).
2. Backend:
   ```bash
   cd code/backend
   ./mvnw spring-boot:run        # http://localhost:8085
   ```
   Kết nối CSDL đọc từ biến môi trường `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. Không đặt thì dùng
   mặc định cho máy dev (`localhost:1433`, database `BShoes`, `sa` / `123`). Khi triển khai, đặt biến
   thay vì sửa `application.properties`, ví dụ:
   ```bash
   DB_URL='jdbc:sqlserver://db-host:1433;databaseName=BShoes;encrypt=true' DB_USERNAME=bshoes DB_PASSWORD='<mật khẩu>' ./mvnw spring-boot:run
   ```
3. Frontend:
   ```bash
   cd code/frontend
   npm ci
   npm run dev                   # http://localhost:5173
   ```
4. Gửi email (mật khẩu nhân viên mới, mã OTP, thông báo đơn hàng…) — **mỗi máy tự cài 1 lần**, xem mục dưới.

### Cài Gmail để hệ thống gửi email (mỗi máy 1 lần)

Backend gửi mail qua Gmail của chính bạn. Thông tin Gmail đặt trong **biến môi trường của Windows**, không ghi vào code, không commit lên GitHub. Máy chưa cài thì app vẫn chạy bình thường nhưng **không gửi email nào** (log backend có dòng `Chưa cấu hình SMTP (MAIL_HOST) — bỏ qua email ...`).

1. **Bật xác minh 2 bước** cho Gmail: <https://myaccount.google.com/signinoptions/twosv> (chưa bật thì Google không cho tạo mật khẩu ứng dụng).
2. **Tạo mật khẩu ứng dụng**: <https://myaccount.google.com/apppasswords> → đặt tên `BShoes` → **Tạo** → Google hiện 16 ký tự dạng `abcd efgh ijkl mnop`. Chép lại, **bỏ dấu cách**. Đây không phải mật khẩu Gmail thường; không gửi cho ai, không dán vào code.
3. **Đặt biến môi trường**: mở **PowerShell** (không cần quyền admin), sửa 2 dòng đầu rồi chạy:
   ```powershell
   $gmail = "tenban@gmail.com"
   $matKhauUngDung = "abcdefghijklmnop"
   [Environment]::SetEnvironmentVariable("MAIL_HOST", "smtp.gmail.com", "User")
   [Environment]::SetEnvironmentVariable("MAIL_PORT", "587", "User")
   [Environment]::SetEnvironmentVariable("MAIL_USERNAME", $gmail, "User")
   [Environment]::SetEnvironmentVariable("MAIL_PASSWORD", $matKhauUngDung, "User")
   [Environment]::SetEnvironmentVariable("MAIL_FROM", "BShoes <$gmail>", "User")
   ```
4. **Tắt hẳn rồi mở lại** IntelliJ / VS Code / cửa sổ terminal đang chạy backend (chương trình chỉ đọc biến môi trường lúc mở), rồi chạy lại backend.
5. **Kiểm tra**: tạo thử 1 nhân viên với email của bạn → hộp thư nhận được mật khẩu (xem cả mục Spam). Log backend có dòng `Đã gửi email tới ...`.
   - Log `Chưa cấu hình SMTP` → chương trình chưa nhận biến: làm lại bước 4 (tắt hẳn IntelliJ, không chỉ bấm chạy lại).
   - Log `Gửi email tới ... lỗi: Authentication failed` → sai Gmail hoặc mật khẩu ứng dụng: tạo mật khẩu ứng dụng mới, chạy lại bước 3–4.

Muốn tắt gửi mail: chạy `[Environment]::SetEnvironmentVariable("MAIL_HOST", $null, "User")` rồi mở lại IntelliJ. Muốn thu hồi: xóa mật khẩu ứng dụng `BShoes` ở trang <https://myaccount.google.com/apppasswords>.

Chi tiết cài đặt xem [doc/project-overview.md](doc/project-overview.md).
| Tài liệu | File |
|---|---|
| A-1 Kiến trúc hệ thống | [doc/architecture.md](doc/architecture.md) |
| A-2 Cơ sở dữ liệu | [doc/2607_BShoesWeb.pdf](doc/2607_BShoesWeb.pdf) (ERD), [doc/erd_generated_from_sql.drawio](doc/erd_generated_from_sql.drawio), [code/sqlBshoes.sql](code/sqlBshoes.sql) |
| A-3 Màn hình & use case | [doc/use-case-va-man-hinh.md](doc/use-case-va-man-hinh.md) |
| A-4 Luồng màn hình | [doc/luong-man-hinh.md](doc/luong-man-hinh.md) |
| A-5 Design system | [doc/frontend-design-system.md](doc/frontend-design-system.md) |
| Danh sách issue | [doc/issues-feature.md](doc/issues-feature.md) |
| Cài đặt & chạy | [doc/project-overview.md §6](doc/project-overview.md#6-cài-đặt-và-chạy) |

---

## Luật làm việc

> **Mọi thành viên bắt buộc tuân thủ.** Ai dùng Claude Code thì Claude phải chạy skill [`bshoes-quy-trinh`](.claude/skills/bshoes-quy-trinh/SKILL.md) ở đầu **mỗi phiên** (file [`CLAUDE.md`](CLAUDE.md) đã yêu cầu sẵn) và theo skill đó suốt phiên. Ai commit tay cũng phải theo đúng các luật dưới đây. Git hook trong [`.githooks/`](.githooks/) sẽ chặn các vi phạm.

### 1. Thành viên, nhánh và phạm vi

| Thành viên | GitHub | Nhánh duy nhất được commit | Mã việc được làm |
|---|---|---|---|
| Dũng | `teamdung` | `feature/02-san-pham-kho` | UC-SP-*, UC-AD-01…06, UC-AD-12 |
| Hiếu | `hieutrinhminh2512` | `feature/01-auth-nhan-vien` | UC-TK-*, UC-AD-13, 14, 16…19 |
| Ngọc | `hoanglebaongoc2826-rgb` | `feature/03-ban-hang-thong-ke` | UC-MH-*, UC-AD-07…11, 15, 20…23 |
| Trường | `truongdx322002-maker` | `feature/04-storefront-tra-hang` | UC-DT-*, UC-AD-24 |

Mã QT-nn dùng cho việc quy trình và tài liệu, ai được giao issue QT thì người đó làm. Mã UC lấy từ [A-3](doc/use-case-va-man-hinh.md).

### 2. Cài đặt một lần trên mỗi máy

```bash
git clone https://github.com/teamdung/Bshoes-SD004.git
cd Bshoes-SD004
git config user.name  "<Tên của bạn>"          # tên THẬT của bạn
git config user.email "<email GitHub của bạn>" # email THẬT của bạn
git config core.hooksPath .githooks            # bật hook kiểm tra luật
gh auth login                                  # GitHub CLI, dùng để xem issue
```

### 3. Đầu mỗi phiên làm việc: kéo code mới nhất từ main remote

```bash
git fetch origin
git switch <nhánh-của-bạn>
git pull --rebase origin <nhánh-của-bạn>   # commit mới nhất trên nhánh của bạn
git merge origin/main                      # code mới nhất từ main
```

### 4. Kiểm tra issue và làm đúng issue được giao

```bash
gh issue list --repo teamdung/Bshoes-SD004 --assignee @me --state open
gh issue view <số-issue> --repo teamdung/Bshoes-SD004
```

- Chỉ làm issue **được giao cho chính bạn**, đúng **tên issue** và **mã UC**, đúng phạm vi và tiêu chí hoàn thành ghi trong issue.
- Muốn làm việc ngoài issue thì báo SM tạo issue mới trước. Không làm "tiện tay".

### 5. Commit

- **Chỉ commit trên nhánh được giao** (bảng mục 1). **Tuyệt đối không commit vào `main`.**
- Trước mỗi lần commit, kéo code lại như mục 3.
- Message bắt buộc có mã UC và `#id` của issue được giao:
  ```
  <loai>(<MA-UC>): <mô tả ngắn> #<số-issue>
  ```
  `<loai>` ∈ `feat | fix | refactor | test | docs | style | chore`. Ví dụ: `feat(UC-DT-01): tạo bảng phieu_tra_hang #15`.
- **Commit phải mang tên và email của chính thành viên.** Không commit dưới tên Claude: không có dòng `Co-Authored-By: Claude`, không có chữ "Generated with Claude Code", không dùng email `@anthropic.com`.

### 6. Push và Pull Request

- Chỉ `git push origin <nhánh-của-bạn>`. Không push lên `main`, không `--force`.
- Xong issue thì mở PR từ nhánh của bạn vào `main`, tiêu đề `[<MA-UC>] <tên issue>`, mô tả ghi `Closes #<số-issue>`. Merge vào `main` **chỉ qua PR**, sau khi có ít nhất 1 người review.
- Trước khi mở PR phải build và test đạt: `cd code/backend && ./mvnw test`; `cd code/frontend && npm ci && npm test && npm run build`. Nếu PR đổi schema thì phải sửa cả `code/sqlBshoes.sql` lẫn entity trong cùng PR.
- Không commit mật khẩu hay chuỗi kết nối thật.

### 7. Hook kiểm tra tự động (`.githooks/`)

| Hook | Chặn |
|---|---|
| `pre-commit` | Commit trên `main`/`develop` hoặc ngoài `feature/*`; thiếu `user.name`/`user.email`; danh tính chứa claude/anthropic |
| `commit-msg` | Message sai mẫu `<loai>(<MA-UC>): ... #<số>`; có `Co-Authored-By: Claude` hoặc "Generated with Claude" |
| `pre-push` | Push trực tiếp lên `main`/`develop` |

Hook chỉ kiểm tra định dạng. Còn việc `#id` có đúng issue của bạn và nhánh có đúng người hay không, người review PR sẽ kiểm tra.