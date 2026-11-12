// Phiên đăng nhập của KHÁCH (UC-TK-02) — tách hẳn khỏi phiên nhân viên (useAuth):
// khóa localStorage riêng, token riêng, backend giữ ở map riêng.
import { ref, computed } from 'vue'
import { authApi } from '../api/auth'

const KEY = 'bshoes_customer'

export function readCustomer() {
  try {
    const parsed = JSON.parse(localStorage.getItem(KEY) || 'null')
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : null
  } catch {
    return null
  }
}

const customer = ref(readCustomer())

function persist(c) {
  customer.value = c
  try {
    if (c) localStorage.setItem(KEY, JSON.stringify(c))
    else localStorage.removeItem(KEY)
  } catch {
    // quota / private mode — phiên trong bộ nhớ vẫn dùng được cho tab này
  }
}

export function useCustomerAuth() {
  const isAuthed = computed(() => !!customer.value?.token)

  async function login(taiKhoan, matKhau) {
    const data = await authApi.khachLogin(taiKhoan, matKhau)
    persist(data)
    return data
  }

  // Hủy token phía server trước (best-effort), rồi xóa phiên trên máy dù server lỗi.
  async function logout() {
    const token = customer.value?.token
    if (token) await authApi.khachLogout(token)
    persist(null)
  }

  function getToken() {
    return customer.value?.token
  }

  /** Sau khi sửa hồ sơ: cập nhật tên hiển thị trên header storefront. */
  function capNhatTen(ten) {
    if (customer.value) persist({ ...customer.value, ten })
  }

  /** Token hết hạn / server khởi động lại: gọi khi API khách trả 401. */
  function hetPhien() {
    persist(null)
  }

  /**
   * Việc cần tài khoản (đặt trước có cọc, lưu voucher) gọi hàm này; mua hàng thường thì
   * khách vãng lai không cần đăng nhập (#149, bỏ yêu cầu của UC-AD-27). Đã đăng nhập thì
   * trả về true; chưa thì chuyển sang /dang-nhap (có link đăng ký) và quay lại trang
   * hiện tại sau khi đăng nhập / đăng ký xong.
   */
  function canDangNhap(router) {
    if (isAuthed.value) return true
    router.push({ path: '/dang-nhap', query: { redirect: router.currentRoute.value.fullPath } })
    return false
  }

  return { customer, isAuthed, login, logout, persist, getToken, capNhatTen, hetPhien, canDangNhap }
}
