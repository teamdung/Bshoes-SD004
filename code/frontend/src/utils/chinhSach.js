// Trình bày tham số chính sách (UC-AD-48) — số liệu lấy từ /api/gio-hang/chinh-sach.

const so = n => Math.round(Number(n) || 0).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.')
export const tien = n => `${so(n)} ₫`

/** Ngưỡng miễn phí ship thấp nhất trong các vùng (null nếu không vùng nào miễn phí). */
export function mienPhiThapNhat(bang) {
  const ds = (bang || []).map(v => Number(v.mienPhiTu)).filter(x => x > 0)
  return ds.length ? Math.min(...ds) : null
}

/** "20.000 ₫ · giao khoảng 1 ngày · miễn phí cho đơn từ 3.000.000 ₫" */
export function moTaVung(v) {
  const phan = [Number(v?.phiShip) > 0 ? tien(v.phiShip) : 'Miễn phí']
  if (v?.soNgayGiao) phan.push(`giao khoảng ${v.soNgayGiao} ngày`)
  if (Number(v?.mienPhiTu) > 0) phan.push(`miễn phí cho đơn từ ${tien(v.mienPhiTu)}`)
  return phan.join(' · ')
}

/** Dòng ngắn cho banner / trang chi tiết: "Freeship đơn từ 3.000.000 ₫ · đổi trả 30 ngày". */
export function camKetNgan(cs) {
  if (!cs) return ''
  const mp = mienPhiThapNhat(cs.phiShip)
  return [mp ? `Freeship đơn từ ${tien(mp)}` : null, cs.hanTraHangNgay ? `đổi trả ${cs.hanTraHangNgay} ngày` : null]
    .filter(Boolean).join(' · ')
}

/** Các trang chính sách — dùng cho menu trang và footer. */
export const TRANG_CHINH_SACH = [
  { ma: 'doi-tra', ten: 'Chính sách đổi trả' },
  { ma: 'bao-hanh', ten: 'Chính sách bảo hành' },
  { ma: 'van-chuyen', ten: 'Chính sách vận chuyển' },
  { ma: 'thanh-toan', ten: 'Chính sách thanh toán' },
  { ma: 'bao-mat', ten: 'Bảo mật thông tin' },
  { ma: 'dieu-khoan', ten: 'Điều khoản sử dụng' },
  { ma: 'lien-he', ten: 'Liên hệ' },
]
