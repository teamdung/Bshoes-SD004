# BShoes — hướng dẫn cho Claude Code

**Bắt buộc:** Ở đầu mỗi phiên, trước khi đọc, sửa code, commit, push hay tạo PR, phải chạy skill `bshoes-quy-trinh` (`.claude/skills/bshoes-quy-trinh/SKILL.md`). Làm đủ các bước của skill và tuân thủ skill suốt phiên.

Tóm tắt luật (chi tiết trong skill và `README.md`):
- Đầu phiên: `git fetch`, pull nhánh của mình, merge `origin/main`.
- Chỉ làm đúng issue được giao cho người dùng hiện tại (`gh issue list --assignee @me`).
- Chỉ commit vào nhánh feature của người dùng. Tuyệt đối không commit hoặc push vào `main`.
- Commit message: `<loai>(<MA-UC>): <mô tả> #<số-issue>`.
- Commit mang tên và email của thành viên. Không thêm `Co-Authored-By: Claude`, không thêm "Generated with Claude Code" vào commit hoặc PR.

Tài liệu dự án: `doc/README.md`. Code: `code/backend` (Spring Boot), `code/frontend` (Vue 3), `code/sqlBshoes.sql`.
