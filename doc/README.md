# BShoes — Tài liệu dự án (DATN)

Thư mục `doc/` chứa toàn bộ tài liệu của đồ án tốt nghiệp **BShoes — Website quản lý và bán giày** (Spring Boot + Vue 3 + SQL Server). Mã nguồn nằm ở `../code/`.

## Tài liệu viết

| Tài liệu | Nội dung | Dành cho |
|---|---|---|
| [project-overview.md](project-overview.md) | Mục tiêu, phạm vi, tác nhân/vai trò, danh sách chức năng (đã có / một phần / kế hoạch), phân rã module, cài đặt & chạy, cấu trúc thư mục, quy ước code, thuật ngữ | Mọi thành viên, giảng viên hướng dẫn, người mới |
| [architecture.md](architecture.md) | Kiến trúc tổng thể, sơ đồ container / phân lớp / luồng request (Mermaid), tech stack và phiên bản, cấu trúc backend & frontend, REST API, xác thực & phân quyền, ERD (Mermaid), luồng nghiệp vụ (POS, COD, trả hàng, bảo hành, đặt trước, voucher), cấu hình chạy, yêu cầu phi chức năng, khoảng cách giữa thiết kế mới và code | Dev backend/frontend, người review kiến trúc |
| [frontend-design-system.md](frontend-design-system.md) | Design tokens (màu, chữ, khoảng cách, bo góc, bóng, breakpoint), layout shell, danh mục component và props, mẫu form/bảng/nút/modal/huy hiệu trạng thái, icon, accessibility, quy ước đặt tên, hướng dẫn dựng màn hình cho chức năng mới | Dev frontend, người thiết kế UI |
| [use-case-va-man-hinh.md](use-case-va-man-hinh.md) | **A-3** — danh sách 21 màn hình (mã M-xx) và use case có mã (UC-SP/TK/MH/DT/AD), phân công theo thành viên | Mọi thành viên, PO, QC |
| [luong-man-hinh.md](luong-man-hinh.md) | **A-4** — sơ đồ điều hướng, từng nút trên mỗi màn đi tới đâu, phân module theo người phụ trách | Dev, QC |
| [../README.md — Luật làm việc](../README.md#luật-làm-việc) | Nhánh, pull main đầu phiên, làm đúng issue, định dạng commit `<loai>(<MA-UC>): ... #<issue>`, hook, PR | Mọi thành viên |
| [issues-feature.md](issues-feature.md) | Danh sách issue theo thành viên, phụ thuộc và thứ tự làm (dữ liệu ở `issues/issues.json`) | Mọi thành viên, SM |

## Tài liệu thiết kế gốc

| File | Nội dung | Cách mở |
|---|---|---|
| [2607_BShoesWeb.pdf](2607_BShoesWeb.pdf) | **ERD mô hình dữ liệu mới** (22 bảng, gồm bảng mới `phieu_tra_hang`, `san_pham_tra_ve`, `dat_truoc` và cột mới `thoi_han_bao_hanh`, `ngay_du_kien`) — nguồn chuẩn cho mô hình dữ liệu | Trình đọc PDF |
| [erd_thuc_the_chuc_nang.drawio](erd_thuc_the_chuc_nang.drawio) | **Sơ đồ phân rã chức năng** "BSHOES Web": nhánh *Customer view* (Sản phẩm, Tài khoản, Mua hàng, Đổi trả/Bảo hành) và *Seller/Admin view* (Quản lý sản phẩm, bán hàng, khách hàng, Khuyến mãi, Trả hàng & Bảo hành, nhân viên, Báo cáo/Thống kê). Tên file có chữ "erd" nhưng nội dung là cây chức năng, không phải ERD | [draw.io / diagrams.net](https://app.diagrams.net) hoặc extension Draw.io cho VS Code |
| [erd_generated_from_sql.drawio](erd_generated_from_sql.drawio) | ERD được sinh tự động từ `code/sqlBshoes.sql` (schema thực tế sau khi đồng bộ với ERD mới) — dùng để đối chiếu với PDF | draw.io |

## Tài liệu trong mã nguồn

| Đường dẫn | Nội dung |
|---|---|
| `../code/backend/README.md` | Hướng dẫn build/chạy/test, API, logging, xác thực (tiếng Anh) |
| `../code/frontend/README.md` | Hướng dẫn SPA và design system (tiếng Anh) |
| `../code/backend/docs/checklist/` | `feature-backlog.csv` (170 chức năng và trạng thái), `testcase-checklist.csv`, `CHECKLIST-RULES.md` |
| `../code/backend/docs/regression-checklist.md` | Danh sách kiểm thử hồi quy thủ công |
| `../code/backend/docs/superpowers/` | Spec thiết kế và kế hoạch theo từng phase |
| `../code/sqlBshoes.sql` | Script tạo CSDL `BShoes` + dữ liệu mẫu |
| Route `/style-guide` của SPA | Trang trình diễn sống mọi component và màu |

## Đọc nhanh

1. Người mới: đọc [project-overview.md](project-overview.md) mục 1–4 rồi làm theo mục 6 để chạy dự án.
2. Làm chức năng mới (trả hàng, tài khoản khách…): đọc [architecture.md §11](architecture.md#11-khoảng-cách-giữa-tài-liệu-mới-và-code-hiện-tại) để biết khoảng cách với code, sau đó [frontend-design-system.md §8](frontend-design-system.md#8-hướng-dẫn-xây-màn-hình-cho-chức-năng-mới).
3. Sơ đồ Mermaid trong các file `.md` hiển thị trực tiếp trên GitHub/GitLab, VS Code (extension Markdown Preview Mermaid Support) hoặc [mermaid.live](https://mermaid.live).

> Tài liệu không chứa mật khẩu, chuỗi kết nối hay thông tin đăng nhập. Các thông tin đó nằm trong file cấu hình cục bộ và không được đưa vào tài liệu.

_Cập nhật: 2026-10-04._
