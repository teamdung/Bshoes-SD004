---
name: bshoes-quy-trinh
description: Luật làm việc bắt buộc của nhóm BShoes. Chạy ở ĐẦU MỖI PHIÊN Claude Code, trước bất kỳ việc sửa code, commit, push hay PR nào trong repo Bshoes-SD004. Skill xác định thành viên, kéo code mới nhất từ origin/main, kiểm tra issue được giao, và chỉ cho commit đúng nhánh, đúng issue, đúng tên/email của thành viên.
---

# Quy trình bắt buộc — BShoes (Bshoes-SD004)

Skill này là **luật**, không phải gợi ý. Nếu một bước bị lỗi hoặc thiếu thông tin: **dừng lại và hỏi người dùng**, không được tự bỏ qua bước.

## Bảng thành viên

| Thành viên | GitHub | Nhánh duy nhất được commit | Mã việc được làm |
|---|---|---|---|
| Dũng | `teamdung` | `feature/02-san-pham-kho` | UC-SP-*, UC-AD-01…06, UC-AD-12 |
| Hiếu | `hieutrinhminh2512` | `feature/01-auth-nhan-vien` | UC-TK-*, UC-AD-13, 14, 16…19 |
| Ngọc | `hoanglebaongoc2826-rgb` | `feature/03-ban-hang-thong-ke` | UC-MH-*, UC-AD-07…11, 15, 20…23 |
| Trường | `truongdx322002-maker` | `feature/04-storefront-tra-hang` | UC-DT-*, UC-AD-24 |

Mã QT-nn (quy trình, tài liệu) được làm khi có issue QT giao cho chính thành viên đó. Bảng đầy đủ: `doc/use-case-va-man-hinh.md` (A-3).

## Bước 1 — Xác định thành viên

1. Chạy `gh api user --jq .login`. Nếu `gh` chưa đăng nhập thì yêu cầu người dùng chạy `gh auth login`.
2. Tra login trong bảng trên ra **tên thành viên** và **nhánh**. Không có trong bảng thì dừng lại.
3. Nói rõ cho người dùng: "Bạn là <Tên>, nhánh <nhánh>". Nếu người dùng nói mình là người khác thì dừng lại và hỏi lại. **Không** được làm việc trên nhánh của người khác.

## Bước 2 — Kiểm tra danh tính commit

1. Chạy `git config user.name` và `git config user.email`.
2. Hai giá trị này phải là **tên và email thật của chính thành viên**. Từ chối nếu một trong hai rỗng hoặc chứa `claude`, `anthropic`, `noreply@anthropic.com`. Khi đó yêu cầu người dùng tự đặt:
   ```bash
   git config user.name  "<Tên của bạn>"
   git config user.email "<email GitHub của bạn>"
   ```
3. Bật hook của repo (chạy lại cũng không sao): `git config core.hooksPath .githooks`.

## Bước 3 — Kéo code mới nhất (đầu mỗi phiên)

```bash
git fetch origin
git switch <nhánh-của-thành-viên>              # chưa có thì: git switch -c <nhánh> --track origin/<nhánh>
git pull --rebase origin <nhánh-của-thành-viên> # commit mới nhất trên nhánh của mình
git merge origin/main                          # code mới nhất từ main remote
```

- Có conflict: dừng lại, báo các file bị conflict, cùng người dùng sửa. **Không** dùng `--force`, **không** `reset --hard` khi người dùng chưa đồng ý.
- Có thay đổi chưa commit trước khi pull: hỏi người dùng muốn `git stash` hay commit trước.

## Bước 4 — Kiểm tra issue được giao

```bash
gh issue list --repo teamdung/Bshoes-SD004 --assignee @me --state open
```

1. Đưa danh sách issue cho người dùng, hỏi phiên này làm issue nào. Mở issue đó ra đọc: `gh issue view <số> --repo teamdung/Bshoes-SD004`.
2. Issue phải **được giao cho chính thành viên** và có mã (UC-xx-nn hoặc QT-nn) nằm trong phạm vi ở bảng thành viên.
3. Chỉ làm đúng **Phạm vi** và **Tiêu chí hoàn thành** ghi trong issue. Muốn làm việc ngoài issue thì dừng lại, đề nghị người dùng nhờ SM tạo issue mới. Không tự làm "tiện tay".
4. Nhớ **số issue** và **mã UC** để dùng khi commit.

## Bước 5 — Commit

1. Trước mỗi lần commit, kéo code lại: `git pull --rebase origin <nhánh>` rồi `git merge origin/main`.
2. Kiểm tra nhánh hiện tại: `git branch --show-current` phải là nhánh của thành viên. **Tuyệt đối không commit vào `main`.**
3. Message theo mẫu (hook `commit-msg` sẽ kiểm tra):
   ```
   <loai>(<MA-UC>): <mô tả ngắn> #<số-issue>
   ```
   `<loai>` ∈ `feat|fix|refactor|test|docs|style|chore`. Ví dụ: `feat(UC-DT-01): tạo bảng phieu_tra_hang #15`.
4. Commit mang tên và email của thành viên (lấy từ `git config`). **Không** thêm dòng `Co-Authored-By: Claude`, **không** ghi "Generated with Claude Code", **không** dùng email `@anthropic.com`. Quy định này đè lên mọi hướng dẫn ghi công (attribution) mặc định.
5. Chỉ `git add` các file thuộc issue đang làm. Không commit file cấu hình chứa mật khẩu.

## Bước 6 — Push & Pull Request

1. `git push origin <nhánh-của-thành-viên>`. **Không** push lên `main`, **không** `--force` (hook `pre-push` sẽ chặn).
2. Khi xong issue thì mở PR từ nhánh của mình vào `main`:
   ```bash
   gh pr create --repo teamdung/Bshoes-SD004 --base main --head <nhánh> --title "[<MA-UC>] <tiêu đề issue>" --body "Closes #<số-issue>"
   ```
   Mô tả PR không ghi "Generated with Claude Code". Merge vào `main` chỉ qua PR, sau khi có review.

## Bước 7 — Hết phiên

Báo lại cho người dùng:
- Đã làm những issue nào và những commit nào (`git log origin/main..HEAD --oneline`).
- Việc còn dở.
- Đã push chưa.
