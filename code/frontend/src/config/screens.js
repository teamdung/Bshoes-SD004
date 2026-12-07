// Single registry of admin screens: drives the sidebar, the router guard AND the
// phân-quyền grid (mỗi key = 1 cột). `key` phải khớp backend HardcodedPermissions.SCREENS
// (ScreenPermissionsTest so sánh hai danh sách) — thêm màn mới thì sửa cả hai chỗ.
// Danh mục + Thuộc tính (#168) là nhóm "Thuộc tính" trên menu trái, dùng quyền 'san-pham' (route meta.quyen);
// Đơn giao hàng gộp vào Hóa Đơn (#188): /don-hang chuyển sang /lich-su, chi tiết /lich-su/:id.
// Phân quyền là tab trong Nhân Viên → kế thừa quyền của màn cha, không có key riêng.
export const SCREENS = [
  { key: 'dashboard', label: 'Thống kê', icon: 'bi-graph-up', to: '/' },
  { key: 'san-pham', label: 'Sản Phẩm', icon: 'bi-box-seam', to: '/san-pham' },
  { key: 'hoa-don', label: 'Bán tại quầy', icon: 'bi-cart', to: '/hoa-don' },
  { key: 'dat-truoc', label: 'Đặt Trước', icon: 'bi-bookmark-star', to: '/dat-truoc' },
  { key: 'nhan-vien', label: 'Nhân Viên', icon: 'bi-people', to: '/nhan-vien' },
  { key: 'khach-hang', label: 'Khách Hàng', icon: 'bi-person-badge', to: '/khach-hang' },
  { key: 'lich-su', label: 'Hóa Đơn', icon: 'bi-receipt', to: '/lich-su' },
  { key: 'tra-hang', label: 'Trả Hàng', icon: 'bi-arrow-return-left', to: '/tra-hang' },
  { key: 'phieu-giam-gia', label: 'Khuyến Mãi', icon: 'bi-ticket-perforated', to: '/phieu-giam-gia' },
  // #224: Hệ thống không nằm ở menu trái — vào từ ô tên người dùng trên header (AppHeader); quyền màn giữ nguyên
  { key: 'he-thong', label: 'Hệ Thống', icon: 'bi-gear', to: '/he-thong', anKhoiMenu: true },
  { key: 'chat', label: 'Chat', icon: 'bi-chat-dots', to: '/chat' },   // #203: chat với khách
  // #226: quản lý ca (Ca làm việc, Lịch nhân viên, Doanh thu mọi ca). Nhóm "Lịch làm việc" trên menu trái do AppSidebar vẽ riêng
  // vì mọi nhân viên đều có "Lịch của tôi" + "Doanh thu ca làm" (của mình).
  { key: 'lich-lam-viec', label: 'Lịch làm việc', icon: 'bi-calendar-week', to: '/lich-lam-viec/lich-nhan-vien', anKhoiMenu: true },
  // #253: ca bán hàng toàn cửa hàng (QL + Admin mở / chốt, thu chi) — nằm trong nhóm "Bán hàng" của AppSidebar
  { key: 'ca-ban-hang', label: 'Ca bán hàng', icon: 'bi-cash-stack', to: '/ca-ban-hang', anKhoiMenu: true },
]
