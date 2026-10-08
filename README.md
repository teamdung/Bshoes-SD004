# BShoes — Website quản lý và bán giày (Bshoes-SD004)

Spring Boot + Vue 3 + SQL Server. Code nằm ở [`code/`](code/), tài liệu ở [`doc/`](doc/README.md).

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
