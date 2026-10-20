// Kiểm tra dữ liệu tài khoản khách (UC-TK-01..04) — cùng luật với backend
// KhachHangServiceImpl / DiaChiServiceImpl, để báo lỗi ngay trên form thay vì đợi server.
// Mỗi hàm trả '' khi hợp lệ, hoặc thông báo lỗi đầu tiên.

export const MAT_KHAU_TOI_THIEU = 6
const EMAIL_RE = /^[^@\s]+@[^@\s]+\.[^@\s]+$/
// Bắt đầu bằng 0, tổng 9–11 chữ số (giống form khách hàng M-11).
const SDT_RE = /^0\d{8,10}$/

const t = (s) => (s == null ? '' : String(s).trim())

export function loiLienHe({ email, sdt }) {
  const e = t(email)
  const p = t(sdt)
  if (!e && !p) return 'Nhập email hoặc số điện thoại để làm tên đăng nhập'
  if (e && !EMAIL_RE.test(e)) return 'Email không hợp lệ'
  if (p && !SDT_RE.test(p)) return 'Số điện thoại không hợp lệ (bắt đầu bằng 0, 9–11 chữ số)'
  return ''
}

export function loiMatKhauMoi(matKhau, nhapLai) {
  if (!matKhau || matKhau.length < MAT_KHAU_TOI_THIEU) return `Mật khẩu phải có ít nhất ${MAT_KHAU_TOI_THIEU} ký tự`
  if (nhapLai !== undefined && matKhau !== nhapLai) return 'Mật khẩu nhập lại không khớp'
  return ''
}

/** Form đăng ký /dang-ky. */
export function loiDangKy(f) {
  if (!t(f.ten)) return 'Nhập họ tên'
  return loiLienHe(f) || loiMatKhauMoi(f.matKhau, f.nhapLai)
}

/** Form thông tin cá nhân (tab Thông tin của /tai-khoan). */
export function loiHoSo(f) {
  if (!t(f.ten)) return 'Nhập họ tên'
  return loiLienHe(f)
}

/** Form đổi mật khẩu: bắt buộc mật khẩu hiện tại. */
export function loiDoiMatKhau({ matKhauCu, matKhauMoi, nhapLai }) {
  if (!matKhauCu) return 'Nhập mật khẩu hiện tại'
  const loi = loiMatKhauMoi(matKhauMoi, nhapLai)
  if (loi) return loi
  if (matKhauCu === matKhauMoi) return 'Mật khẩu mới phải khác mật khẩu hiện tại'
  return ''
}

/** Form địa chỉ (tab Địa chỉ của /tai-khoan và tab Địa chỉ ở M-11). */
export function loiDiaChi(a) {
  if (!t(a.diaChiThem)) return 'Nhập số nhà, tên đường'
  if (!t(a.phuong)) return 'Nhập phường / xã'
  if (!t(a.thanhPho)) return 'Nhập tỉnh / thành phố'
  return ''
}

/** "12 Trần Thái Tông, Cầu Giấy, Hà Nội" — bỏ phần trống. */
export function dongDiaChi(a) {
  return [a?.diaChiThem, a?.phuong, a?.thanhPho].map(t).filter(Boolean).join(', ')
}

/** ?redirect sau khi đăng nhập / đăng ký: chỉ nhận đường dẫn nội bộ, không theo ra trang ngoài. */
export function duongDanQuayLai(r, macDinh = '/tai-khoan') {
  return typeof r === 'string' && r.startsWith('/') && !r.startsWith('//') ? r : macDinh
}

/** Lấy thông báo lỗi server (GlobalExceptionHandler trả { message }). */
export function loiServer(e, macDinh = 'Có lỗi xảy ra, vui lòng thử lại') {
  return e?.response?.data?.message || macDinh
}
