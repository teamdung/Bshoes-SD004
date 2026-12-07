// Kiểm tra dữ liệu tài khoản khách (UC-TK-01..04) — cùng luật với backend
// KhachHangServiceImpl / DiaChiServiceImpl, để báo lỗi ngay trên form thay vì đợi server.
// Mỗi hàm trả '' khi hợp lệ, hoặc thông báo lỗi đầu tiên.

export const MAT_KHAU_TOI_THIEU = 6
export const MAT_KHAU_TOI_DA_BYTE = 72   // giới hạn của BCrypt
export const TEN_TOI_DA = 100            // ten_khach_hang NVARCHAR(100)
export const EMAIL_TOI_DA = 100          // email VARCHAR(100)
// Phần trước @ không bắt đầu / kết thúc bằng dấu chấm, không có ".."; đuôi tên miền ít nhất 2 chữ cái.
const EMAIL_RE = /^(?!\.)(?!.*\.\.)[A-Za-z0-9._%+-]+(?<!\.)@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}$/
// Di động 10 số đầu 03/05/07/08/09, hoặc máy bàn 11 số đầu 02.
const SDT_RE = /^(0[35789]\d{8}|02\d{9})$/
// Chữ cái (kể cả tiếng Việt có dấu), khoảng trắng và . ' -
const TEN_RE = /^[\p{L}\p{M}][\p{L}\p{M} .'-]*$/u
const GIOI_TINH = ['Nam', 'Nữ']

const t = (s) => (s == null ? '' : String(s).trim())

export function loiLienHe({ email, sdt }) {
  const e = t(email)
  const p = t(sdt)
  if (!e && !p) return 'Nhập email hoặc số điện thoại để làm tên đăng nhập'
  if (e.length > EMAIL_TOI_DA) return `Email tối đa ${EMAIL_TOI_DA} ký tự`
  if (e && !EMAIL_RE.test(e)) return 'Email không hợp lệ'
  if (p && !SDT_RE.test(p)) return 'Số điện thoại không hợp lệ (di động 10 số đầu 03/05/07/08/09, máy bàn 11 số đầu 02)'
  return ''
}

export function loiMatKhauMoi(matKhau, nhapLai) {
  if (!matKhau || matKhau.length < MAT_KHAU_TOI_THIEU) return `Mật khẩu phải có ít nhất ${MAT_KHAU_TOI_THIEU} ký tự`
  if (!matKhau.trim()) return 'Mật khẩu không được chỉ gồm dấu cách'
  if (new TextEncoder().encode(matKhau).length > MAT_KHAU_TOI_DA_BYTE) {
    return `Mật khẩu quá dài (tối đa ${MAT_KHAU_TOI_DA_BYTE} ký tự không dấu)`
  }
  if (nhapLai !== undefined && matKhau !== nhapLai) return 'Mật khẩu nhập lại không khớp'
  return ''
}

/** Họ tên + giới tính, dùng chung cho đăng ký và hồ sơ. */
function loiTen({ ten, gioiTinh }) {
  const n = t(ten)
  if (!n) return 'Nhập họ tên'
  if (n.length > TEN_TOI_DA) return `Họ tên tối đa ${TEN_TOI_DA} ký tự`
  if (!TEN_RE.test(n)) return 'Họ tên chỉ gồm chữ cái và khoảng trắng'
  if (t(gioiTinh) && !GIOI_TINH.includes(t(gioiTinh))) return 'Giới tính chỉ nhận Nam hoặc Nữ'
  return ''
}

/** Form đăng ký /dang-ky. */
export function loiDangKy(f) {
  return loiTen(f) || loiLienHe(f) || loiMatKhauMoi(f.matKhau, f.nhapLai)
}

/** Form thông tin cá nhân (tab Thông tin của /tai-khoan). */
export function loiHoSo(f) {
  return loiTen(f) || loiLienHe(f)
}

/** Form đổi mật khẩu: bắt buộc mật khẩu hiện tại. */
export function loiDoiMatKhau({ matKhauCu, matKhauMoi, nhapLai }, coMatKhau = true) {
  // UC-AD-62: tài khoản tạo bằng Google chưa có mật khẩu → đặt mới, không hỏi mật khẩu hiện tại
  if (!coMatKhau) return loiMatKhauMoi(matKhauMoi, nhapLai)
  if (!matKhauCu) return 'Nhập mật khẩu hiện tại'
  const loi = loiMatKhauMoi(matKhauMoi, nhapLai)
  if (loi) return loi
  if (matKhauCu === matKhauMoi) return 'Mật khẩu mới phải khác mật khẩu hiện tại'
  return ''
}

/**
 * Form địa chỉ (tab Địa chỉ của /tai-khoan và tab Địa chỉ ở M-11). UC-AD-40: tỉnh và phường / xã
 * phải chọn từ danh mục (có mã), không nhận chữ gõ tay.
 */
export function loiDiaChi(a) {
  if (!t(a.diaChiThem)) return 'Nhập số nhà, tên đường'
  if (t(a.diaChiThem).length > 255) return 'Số nhà, tên đường tối đa 255 ký tự'
  if (a.maTinh == null) return 'Chọn tỉnh / thành phố'
  if (a.maPhuong == null) return 'Chọn phường / xã'
  return ''
}

/** "12 Trần Thái Tông, Cầu Giấy, Hà Nội" — bỏ phần trống. */
export function dongDiaChi(a) {
  return [a?.diaChiThem, a?.phuong, a?.thanhPho].map(t).filter(Boolean).join(', ')
}

/**
 * ?redirect sau khi đăng nhập / đăng ký: chỉ nhận đường dẫn nội bộ, không theo ra trang ngoài.
 * Không có trang cần quay lại → về cửa hàng (UC-AD-85), khách tiếp tục mua sắm thay vì vào trang Tài khoản.
 */
export function duongDanQuayLai(r, macDinh = '/home') {
  return typeof r === 'string' && r.startsWith('/') && !r.startsWith('//') ? r : macDinh
}

/** Lấy thông báo lỗi server (GlobalExceptionHandler trả { message }). */
export function loiServer(e, macDinh = 'Có lỗi xảy ra, vui lòng thử lại') {
  return e?.response?.data?.message || macDinh
}
