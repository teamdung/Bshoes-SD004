// Kiểm tra form nhân viên — cùng luật với NhanVienServiceImpl (backend chặn lại khi gọi API thẳng).

const TEN = /^[\p{L}\p{M}][\p{L}\p{M} .'-]*$/u
const TAI_KHOAN = /^[A-Za-z0-9._]{3,50}$/
const EMAIL = /^(?!\.)(?!.*\.\.)[A-Za-z0-9._%+-]+(?<!\.)@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}$/
const SDT = /^0\d{8,10}$/
const CCCD = /^\d{9,12}$/

/**
 * Lỗi đầu tiên của form, '' nếu hợp lệ. `taoMoi` (#159): tài khoản + mật khẩu do hệ thống sinh nên
 * không kiểm tra; email bắt buộc. Sửa nhân viên cũ giữ luật cũ (mật khẩu để trống = không đổi).
 */
export function loiNhanVien(f, { taoMoi = false } = {}) {
  const ten = f.ten?.trim() || ''
  if (!ten) return 'Nhập tên nhân viên'
  if (ten.length > 100) return 'Tên tối đa 100 ký tự'
  if (!TEN.test(ten)) return 'Tên chỉ gồm chữ cái và khoảng trắng'
  const tk = f.taiKhoan?.trim() || ''
  if (!taoMoi && !tk) return 'Nhập tài khoản đăng nhập'
  if (!taoMoi && !TAI_KHOAN.test(tk)) return 'Tài khoản 3–50 ký tự, chỉ gồm chữ không dấu, số, dấu chấm và gạch dưới'
  const email = f.email?.trim() || ''
  if (taoMoi && !email) return 'Nhập email nhân viên'
  if (email && (email.length > 100 || !EMAIL.test(email))) return 'Email không hợp lệ'
  const sdt = f.sdt?.trim() || ''
  if (!sdt) return 'Số điện thoại là bắt buộc'
  if (!SDT.test(sdt)) return 'Số điện thoại không hợp lệ (bắt đầu bằng 0, 9–11 chữ số)'
  const cccd = f.cccd?.trim() || ''
  if (!cccd) return 'CCCD là bắt buộc'
  if (!CCCD.test(cccd)) return 'CCCD phải là 9–12 chữ số'
  if (!f.idVaiTro) return 'Chọn vai trò cho nhân viên'
  const mk = taoMoi ? '' : (f.matKhau || '')
  if (mk) {
    if (mk.length < 6) return 'Mật khẩu phải có ít nhất 6 ký tự'
    if (!mk.trim()) return 'Mật khẩu không được chỉ gồm dấu cách'
    if (new TextEncoder().encode(mk).length > 72) return 'Mật khẩu quá dài (tối đa 72 ký tự không dấu)'
  }
  return ''
}
