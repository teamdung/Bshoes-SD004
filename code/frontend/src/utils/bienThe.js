// Bộ mã san_pham_chi_tiet.trang_thai trong CSDL mới (khớp TrangThaiBienThe ở backend).
export const TT_NGUNG_BAN = 0
export const TT_DANG_BAN = 1
export const TT_HET_HANG = 2
export const TT_DAT_TRUOC = 3

export const TRANG_THAI_BIEN_THE = [
  { value: TT_DANG_BAN, label: 'Đang bán' },
  { value: TT_HET_HANG, label: 'Hết hàng' },
  { value: TT_DAT_TRUOC, label: 'Đặt trước' },
  { value: TT_NGUNG_BAN, label: 'Ngừng bán' },
]

/**
 * Chuẩn hóa trạng thái về số 0–3. Mock data / dữ liệu cũ còn dùng boolean
 * (true = đang bán, false = ngừng bán) nên vẫn nhận.
 */
export function trangThaiSo(t) {
  if (t === true || t == null) return TT_DANG_BAN
  if (t === false) return TT_NGUNG_BAN
  const n = Number(t)
  return [TT_NGUNG_BAN, TT_DANG_BAN, TT_HET_HANG, TT_DAT_TRUOC].includes(n) ? n : TT_DANG_BAN
}

export function nhanTrangThai(t) {
  const n = trangThaiSo(t)
  return TRANG_THAI_BIEN_THE.find(x => x.value === n).label
}

/** Còn bày bán (kể cả hết hàng / đặt trước), tức là không phải Ngừng bán. */
export function conBayBan(t) {
  return trangThaiSo(t) !== TT_NGUNG_BAN
}

/**
 * UC-SP-06: được đặt trước khi biến thể ở trạng thái Đặt trước, hoặc hết tồn mà chưa
 * ngừng bán. Khớp DatTruocServiceImpl.kiemTraDuocDatTruoc ở backend.
 */
export function choPhepDatTruoc(v) {
  if (!v) return false
  const t = trangThaiSo(v.trangThai)
  if (t === TT_NGUNG_BAN) return false
  return t === TT_DAT_TRUOC || !(Number(v.ton) > 0)
}

/** Mua ngay được khi đang có hàng và không phải hàng chỉ nhận đặt trước. */
export function choPhepMua(v) {
  if (!v) return false
  const t = trangThaiSo(v.trangThai)
  return Number(v.ton) > 0 && t !== TT_NGUNG_BAN && t !== TT_DAT_TRUOC
}

/**
 * UC-SP-04: ô màu / size có mua được không, xét cùng chiều còn lại đang chọn.
 * Ví dụ đang chọn màu Đen thì ô size 42 bị đánh dấu nếu biến thể Đen/42 hết hàng
 * hoặc ngừng bán — dù size 42 màu khác vẫn còn.
 * @param {Array} bienThe danh sách biến thể { mau, size, ton, trangThai }
 * @param {{ mau?: string|null, size?: string|null }} chon
 */
export function muaDuocTheo(bienThe, { mau = null, size = null } = {}) {
  return (bienThe || []).some(b =>
    (mau == null || b.mau === mau) && (size == null || b.size === size) && choPhepMua(b))
}

/**
 * UC-AD-33: ô màu / size chọn được nếu có biến thể mua được HOẶC đặt trước được, xét cùng
 * chiều còn lại đang chọn. Hàng chỉ nhận đặt trước không được hiện như "hết hàng".
 */
export function chonDuocTheo(bienThe, { mau = null, size = null } = {}) {
  return (bienThe || []).some(b =>
    (mau == null || b.mau === mau) && (size == null || b.size === size) && (choPhepMua(b) || choPhepDatTruoc(b)))
}

/** Ngày từ API ('2026-11-01' hoặc ISO datetime) → 'dd/mm/yyyy'; rỗng → ''. */
export function ngayVN(d) {
  if (!d) return ''
  const m = String(d).match(/^(\d{4})-(\d{2})-(\d{2})/)
  return m ? `${m[3]}/${m[2]}/${m[1]}` : ''
}

/** Ngày từ API → giá trị cho <input type="date"> ('yyyy-mm-dd'); rỗng → ''. */
export function ngayInput(d) {
  if (!d) return ''
  const m = String(d).match(/^\d{4}-\d{2}-\d{2}/)
  return m ? m[0] : ''
}
