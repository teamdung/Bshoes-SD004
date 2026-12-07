// Đánh giá sản phẩm (UC-AD-44) — hàm thuần cho giao diện.

export const DANH_GIA_TOI_DA_ANH = 5
const KIEU_ANH = ['image/jpeg', 'image/png', 'image/webp']
const TOI_DA_ANH_GOC = 10 * 1024 * 1024   // ảnh gốc ≤ 10MB; giao diện thu nhỏ còn < 1MB trước khi gửi

/** Kiểm tra ảnh khách chọn trước khi thu nhỏ: JPG / PNG / WebP, ≤ 10MB. */
export function kiemTraAnhDanhGia(file) {
  if (!file) return 'Chưa chọn ảnh.'
  if (!KIEU_ANH.includes(file.type)) return 'Chỉ nhận ảnh JPG, PNG hoặc WebP.'
  if (file.size > TOI_DA_ANH_GOC) return 'Ảnh quá lớn (tối đa 10MB).'
  return ''
}

/** Kích thước sau khi thu nhỏ: cạnh dài nhất ≤ `toiDa`, giữ tỉ lệ, không phóng to. */
export function kichThuocThuNho(rong, cao, toiDa = 1280) {
  const r = Number(rong) || 0, c = Number(cao) || 0
  const dai = Math.max(r, c)
  if (!dai || dai <= toiDa) return { rong: r, cao: c }
  const k = toiDa / dai
  return { rong: Math.round(r * k), cao: Math.round(c * k) }
}

/** 5 ô sao cho điểm trung bình: 'day' | 'nua' | 'rong' (làm tròn tới nửa sao). */
export function oSao(diem) {
  const d = Math.round((Number(diem) || 0) * 2) / 2
  return [1, 2, 3, 4, 5].map(i => (d >= i ? 'day' : d >= i - 0.5 ? 'nua' : 'rong'))
}

/** "4,5" kiểu Việt Nam. */
export function diemVN(diem) {
  return (Number(diem) || 0).toFixed(1).replace('.', ',')
}

/** Phần trăm cho thanh phân bố sao. */
export function phanTram(so, tong) {
  return tong > 0 ? Math.round((Number(so) || 0) * 100 / tong) : 0
}

export const NHAN_SAO = { 1: 'Tệ', 2: 'Không hài lòng', 3: 'Bình thường', 4: 'Hài lòng', 5: 'Tuyệt vời' }
