import { createRouter, createWebHistory } from 'vue-router'
import { nextTick } from 'vue'
import { useAuth } from '../composables/useAuth'
import { apDungMeta, metaTrang, TRANG } from '../utils/seo'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue') },
  { path: '/home', name: 'home', component: () => import('../views/HomeView.vue'), meta: { tuDatMeta: true } },
  { path: '/gio-hang', name: 'gio-hang', component: () => import('../views/GioHangView.vue') },
  { path: '/thanh-toan/vnpay', name: 'thanh-toan-vnpay', component: () => import('../views/VnPayKetQuaView.vue') },
  { path: '/thanh-toan/vnpay-gia-lap', name: 'thanh-toan-vnpay-gia-lap', component: () => import('../views/VnPayGiaLapView.vue') },   // #282
  // chi tiết SP ở storefront (công khai). Không đụng /san-pham của màn quản trị:
  // '/san-pham' và '/san-pham/:id' là 2 path khác nhau nên không che nhau.
  { path: '/san-pham/:id', name: 'san-pham-detail', component: () => import('../views/SanPhamDetailView.vue'), meta: { tuDatMeta: true } },
  // M-20 đổi trả phía khách (công khai, xác thực bằng mã HĐ + SĐT)
  { path: '/doi-tra', name: 'doi-tra', component: () => import('../views/DoiTraView.vue') },
  { path: '/doi-tra/:ma', name: 'doi-tra-chi-tiet', component: () => import('../views/DoiTraChiTietView.vue') },
  { path: '/', name: 'dashboard', component: () => import('../views/DashboardView.vue') },
  { path: '/san-pham', name: 'san-pham', component: () => import('../views/SanPhamView.vue') },
  // #172: trang Thêm / Chi tiết sản phẩm (đường tĩnh 'them' xếp trên '/san-pham/:id' của cửa hàng)
  { path: '/san-pham/them', name: 'san-pham-them', component: () => import('../views/SanPhamFormView.vue'), meta: { quyen: 'san-pham' } },
  { path: '/san-pham/chi-tiet/:id(\\d+)', name: 'san-pham-sua', component: () => import('../views/SanPhamFormView.vue'), meta: { quyen: 'san-pham' } },
  // #168: Danh mục + thuộc tính sản phẩm — mỗi loại một trang, theo quyền màn Sản phẩm
  { path: '/thuoc-tinh', redirect: '/thuoc-tinh/danh-muc' },
  { path: '/thuoc-tinh/:loai', name: 'thuoc-tinh', component: () => import('../views/ThuocTinhView.vue'), meta: { quyen: 'san-pham' } },
  { path: '/nhan-vien', name: 'nhan-vien', component: () => import('../views/NhanVienView.vue') },
  // #182: thêm / sửa / xem nhân viên + phân quyền — trang riêng, theo quyền màn Nhân viên
  { path: '/nhan-vien/them', name: 'nhan-vien-them', component: () => import('../views/NhanVienFormView.vue'), meta: { quyen: 'nhan-vien' } },
  { path: '/nhan-vien/sua/:id(\\d+)', name: 'nhan-vien-sua', component: () => import('../views/NhanVienFormView.vue'), meta: { quyen: 'nhan-vien' } },
  { path: '/nhan-vien/xem/:id(\\d+)', name: 'nhan-vien-xem', component: () => import('../views/NhanVienFormView.vue'), meta: { quyen: 'nhan-vien' } },
  { path: '/phan-quyen', name: 'phan-quyen', component: () => import('../views/PhanQuyenView.vue'), meta: { quyen: 'nhan-vien' } },
  { path: '/khach-hang', name: 'khach-hang', component: () => import('../views/KhachHangView.vue') },
  // #184: thêm / sửa / xem khách hàng — trang riêng, theo quyền màn Khách hàng
  { path: '/khach-hang/them', name: 'khach-hang-them', component: () => import('../views/KhachHangFormView.vue'), meta: { quyen: 'khach-hang' } },
  { path: '/khach-hang/sua/:id(\\d+)', name: 'khach-hang-sua', component: () => import('../views/KhachHangFormView.vue'), meta: { quyen: 'khach-hang' } },
  { path: '/khach-hang/xem/:id(\\d+)', name: 'khach-hang-xem', component: () => import('../views/KhachHangFormView.vue'), meta: { quyen: 'khach-hang' } },
  { path: '/hoa-don', name: 'hoa-don', component: () => import('../views/HoaDonView.vue') },
  // #188: Đơn giao hàng gộp vào Hóa Đơn
  { path: '/don-hang', redirect: '/lich-su' },
  { path: '/dat-truoc', name: 'dat-truoc', component: () => import('../views/DatTruocView.vue') },
  { path: '/lich-su', name: 'lich-su', component: () => import('../views/LichSuView.vue') },
  // #188: chi tiết hóa đơn — trang riêng, theo quyền màn Hóa Đơn
  { path: '/lich-su/:id(\\d+)', name: 'hoa-don-chi-tiet', component: () => import('../views/HoaDonChiTietView.vue'), meta: { quyen: 'lich-su' } },
  { path: '/tra-hang', name: 'tra-hang', component: () => import('../views/PhieuTraHangView.vue') },
  { path: '/phieu-giam-gia', name: 'phieu-giam-gia', component: () => import('../views/PhieuGiamGiaView.vue') },
  // #186: thêm / sửa phiếu + chương trình giảm giá — trang riêng, theo quyền màn Khuyến mãi
  { path: '/phieu-giam-gia/them', name: 'phieu-giam-gia-them', component: () => import('../views/PhieuGiamGiaFormView.vue'), meta: { quyen: 'phieu-giam-gia' } },
  { path: '/phieu-giam-gia/sua/:id(\\d+)', name: 'phieu-giam-gia-sua', component: () => import('../views/PhieuGiamGiaFormView.vue'), meta: { quyen: 'phieu-giam-gia' } },
  { path: '/chuong-trinh-giam-gia', name: 'chuong-trinh-giam-gia', component: () => import('../views/ChuongTrinhGiamGiaView.vue'), meta: { quyen: 'phieu-giam-gia' } },
  { path: '/vong-quay', name: 'vong-quay', component: () => import('../views/VongQuayView.vue'), meta: { quyen: 'phieu-giam-gia' } },   // #230
  { path: '/diem-thuong', name: 'diem-thuong', component: () => import('../views/DiemThuongView.vue'), meta: { quyen: 'phieu-giam-gia' } },   // #221
  // #226: ca bán hàng — quản lý (quyền lich-lam-viec) + màn của mọi nhân viên (meta.moiNhanVien)
  { path: '/lich-lam-viec/ca', name: 'ca-lam-viec', component: () => import('../views/ca/CaLamViecView.vue'), meta: { quyen: 'lich-lam-viec' } },
  { path: '/lich-lam-viec/lich-nhan-vien', name: 'lich-lam-viec', component: () => import('../views/ca/LichNhanVienView.vue'), meta: { quyen: 'lich-lam-viec' } },
  { path: '/tai-khoan-cua-toi', name: 'tai-khoan-cua-toi', component: () => import('../views/NhanVienFormView.vue'), meta: { moiNhanVien: true } },   // #270
  { path: '/lich-lam-viec/cua-toi', name: 'lich-cua-toi', component: () => import('../views/ca/LichCuaToiView.vue'), meta: { moiNhanVien: true } },
  // #253: chấm công (QL + Admin) + ca bán hàng toàn cửa hàng (QL + Admin) — thay màn Doanh thu ca làm
  { path: '/lich-lam-viec/cham-cong', name: 'cham-cong', component: () => import('../views/ca/ChamCongView.vue'), meta: { quyen: 'lich-lam-viec' } },
  { path: '/ca-ban-hang', name: 'ca-ban-hang', component: () => import('../views/ca/CaBanHangView.vue'), meta: { quyen: 'ca-ban-hang' } },
  { path: '/he-thong', name: 'he-thong', component: () => import('../views/HeThongView.vue') },
  { path: '/chat', name: 'chat', component: () => import('../views/ChatView.vue') },   // #203
  { path: '/style-guide', name: 'style-guide', component: () => import('../views/StyleGuideView.vue') },
  { path: '/dang-ky', name: 'dang-ky', component: () => import('../views/DangKyView.vue') },
  { path: '/dang-nhap', name: 'dang-nhap', component: () => import('../views/KhachLoginView.vue') },
  { path: '/tai-khoan', name: 'tai-khoan', component: () => import('../views/TaiKhoanView.vue') },
  // UC-AD-67: tra cứu hóa đơn điện tử mô phỏng theo mã — công khai
  { path: '/hoa-don-dien-tu/:ma?', name: 'hoa-don-dien-tu', component: () => import('../views/HoaDonDienTuView.vue') },
  // trang chính sách storefront (UC-AD-48): đổi trả, vận chuyển, thanh toán, bảo mật, điều khoản, liên hệ
  { path: '/chinh-sach/:trang?', name: 'chinh-sach', component: () => import('../views/ChinhSachView.vue'), meta: { tuDatMeta: true } },
  { path: '/hoi-dap', name: 'hoi-dap', component: () => import('../views/HoiDapView.vue') },
  { path: '/dang-nhap/zalo', name: 'dang-nhap-zalo', component: () => import('../views/DangNhapZaloView.vue') },
  { path: '/thanh-toan-gia-lap/:id', name: 'thanh-toan-gia-lap', component: () => import('../views/ThanhToanGiaLapView.vue') },
  { path: '/dat-coc-gia-lap/:id', name: 'dat-coc-gia-lap', component: () => import('../views/ThanhToanGiaLapView.vue') },   // #276 cọc đặt trước
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  // Trang mới mở từ đầu; Back / Forward về đúng chỗ đang xem. Đổi danh mục ngay trên trang chủ (UC-AD-73)
  // thì HomeView tự cuộn tới lưới sản phẩm — router không cuộn chồng lên.
  scrollBehavior(to, from, saved) {
    if (to.name === 'home' && from.name === 'home') return false
    return saved || { top: 0 }
  },
})

// Public routes bypass auth; storefront + chi tiết SP + giỏ hàng + login are open to everyone.
const PUBLIC = ['login', 'home', 'gio-hang', 'thanh-toan-vnpay', 'thanh-toan-vnpay-gia-lap', 'san-pham-detail', 'doi-tra', 'doi-tra-chi-tiet', 'style-guide', 'dang-ky', 'dang-nhap', 'tai-khoan', 'hoa-don-dien-tu', 'chinh-sach', 'hoi-dap', 'thanh-toan-gia-lap', 'dat-coc-gia-lap', 'dang-nhap-zalo']

router.beforeEach((to) => {
  const { isAuthed, allowed, landingRoute } = useAuth()
  if (PUBLIC.includes(to.name)) return true
  if (!isAuthed.value) return { name: 'login', query: { redirect: to.fullPath } }
  // permission gate: a screen this role can't access -> send to its role landing
  // (landingRoute is '/login' when the role has no permissions at all).
  if (to.meta?.moiNhanVien) return true   // #226: Lịch của tôi / Doanh thu ca làm — nhân viên nào đăng nhập cũng vào được
  if (to.name && !allowed.value.includes(to.meta?.quyen || to.name)) {
    return landingRoute.value
  }
  return true
})

// Tiêu đề tab + meta mô tả / Open Graph theo trang (UC-AD-82). Đợi nextTick: trang cũ (vd chi tiết sản phẩm)
// trả meta về mặc định lúc unmount — đặt sau đó để không bị ghi đè. Trang quản trị: robots noindex.
router.afterEach((to) => {
  if (to.meta?.tuDatMeta) return
  nextTick(() => apDungMeta(metaTrang({ ...TRANG[to.name], duongDan: to.fullPath, anTimKiem: !PUBLIC.includes(to.name) || !!TRANG[to.name]?.rieng }, window.location.origin)))
})

export default router
