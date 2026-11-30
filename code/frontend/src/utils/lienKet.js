// #215: ngân hàng / thẻ liên kết (mô phỏng) — kiểm tra phía giao diện (server kiểm tra lại), hiển thị.

/** Màu nhận diện ngân hàng / loại thẻ cho ô biểu tượng. */
export const MAU_NGAN_HANG = Object.freeze({
  VCB: '#0B7A3E', TCB: '#E31837', MB: '#1E3A8A', BIDV: '#00599C', VTB: '#00558C', AGR: '#9E1B32', ACB: '#1C4C9C',
  VPB: '#00843D', TPB: '#5C2D91', STB: '#0069B4', SHB: '#F26F21', HDB: '#E30613',
  VISA: '#1A1F71', MASTERCARD: '#EB001B', JCB: '#0E4C96',
})

export const TEN_THE = Object.freeze({ VISA: 'Visa', MASTERCARD: 'Mastercard', JCB: 'JCB' })

export const chiSo = (s) => String(s || '').replace(/[\s-]/g, '')

export function luhn(so) {
  let tong = 0, gap = false
  for (let i = so.length - 1; i >= 0; i--) {
    let d = so.charCodeAt(i) - 48
    if (gap) { d *= 2; if (d > 9) d -= 9 }
    tong += d
    gap = !gap
  }
  return tong % 10 === 0
}

/** Loại thẻ theo đầu số: 4 Visa; 51–55, 2221–2720 Mastercard; 3528–3589 JCB; khác → null. */
export function loaiThe(so) {
  const s = chiSo(so)
  if (s.startsWith('4')) return 'VISA'
  const d2 = Number(s.slice(0, 2)), d4 = Number(s.slice(0, 4))
  if (s.length >= 2 && d2 >= 51 && d2 <= 55) return 'MASTERCARD'
  if (s.length >= 4 && d4 >= 2221 && d4 <= 2720) return 'MASTERCARD'
  if (s.length >= 4 && d4 >= 3528 && d4 <= 3589) return 'JCB'
  return null
}

/** "4111111111111111" → "4111 1111 1111 1111" (gõ tới đâu nhóm tới đó). */
export function dinhDangSoThe(s) {
  return chiSo(s).replace(/\D/g, '').slice(0, 19).replace(/(\d{4})(?=\d)/g, '$1 ')
}

/** "1228" / "12/28" → "12/28". */
export function dinhDangHetHan(s) {
  const d = String(s || '').replace(/\D/g, '').slice(0, 4)
  return d.length > 2 ? d.slice(0, 2) + '/' + d.slice(2) : d
}

/** Tên in trên thẻ: in hoa, không dấu. */
export function tenIn(s) {
  return String(s || '').normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D')
    .toUpperCase().replace(/\s+/g, ' ').trimStart()
}

/** Lỗi đầu tiên của form thêm (null = hợp lệ). thangNay: Date để test. */
export function loiThemLienKet(f, thangNay = new Date()) {
  const so = chiSo(f.soTaiKhoan)
  const ten = tenIn(f.chuTaiKhoan).trim()
  if (f.loai === 'NGAN_HANG') {
    if (!f.maNganHang) return 'Chọn ngân hàng'
    if (!/^\d{8,19}$/.test(so)) return 'Số tài khoản / số thẻ ATM gồm 8–19 chữ số'
  } else {
    if (!/^\d{13,19}$/.test(so) || !luhn(so)) return 'Số thẻ không hợp lệ'
    if (!loaiThe(so)) return 'Chỉ nhận thẻ Visa, Mastercard hoặc JCB'
    const m = /^(0[1-9]|1[0-2])\/(\d{2})$/.exec(f.hetHan || '')
    if (!m) return 'Ngày hết hạn dạng MM/YY'
    const nam = 2000 + Number(m[2]), thang = Number(m[1])
    if (nam < thangNay.getFullYear() || (nam === thangNay.getFullYear() && thang < thangNay.getMonth() + 1)) return 'Thẻ đã hết hạn'
    if (!/^\d{3,4}$/.test(String(f.cvv || ''))) return 'Mã CVV gồm 3–4 chữ số'
  }
  if (!/^[A-Z ]{2,50}$/.test(ten)) return 'Nhập tên chủ tài khoản (chữ cái, không số)'
  return null
}

/** "Vietcombank •••• 1234". */
export const moTaLienKet = (lk) => (lk ? `${lk.tenNganHang} •••• ${lk.soCuoi}` : '')

/** Khoản thanh toán bằng ngân hàng / thẻ liên kết đang chờ OTP của đơn (null nếu không có). */
export const dongChoThe = (don) => (don?.thanhToans || []).find(t => t.trangThai === 0 && t.maPhuongThuc === 'CARD') || null
