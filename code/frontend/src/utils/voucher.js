// Discount maths for the POS screen.
//
// Mirrors VoucherRules.tinhGiam (backend), which is what HoaDonServiceImpl
// .thanhToan() actually charges — the new schema dropped the SQL function
// dbo.tinh_tien_giam_gia. The two MUST agree: if
// the counter shows a discount the server does not apply, the customer is
// charged a different total than the screen promised.
//
//   loại 0 = giảm theo %          loại 1 = giảm số tiền cố định
//   dưới đơn tối thiểu            -> 0
//   giảm tối đa (nếu có)          -> trần

import { vnd } from './format'

/**
 * Một dòng mô tả phiếu cho khách (UC-AD-29), vd. "Giảm 10% (tối đa 200.000 ₫) · Đơn từ 500.000 ₫".
 * @param {{loai?: number, giaTri?: number, donToiThieu?: number, giamToiDa?: number}} v
 */
export function moTaPhieu(v) {
  const giam = Number(v.loai) === 0 ? `Giảm ${Number(v.giaTri) || 0}%` : `Giảm ${vnd(v.giaTri)}`
  const tran = Number(v.loai) === 0 && Number(v.giamToiDa) > 0 ? ` (tối đa ${vnd(v.giamToiDa)})` : ''
  const toiThieu = Number(v.donToiThieu) > 0 ? ` · Đơn từ ${vnd(v.donToiThieu)}` : ''
  return giam + tran + toiThieu
}

/**
 * @param {number} tong subtotal before discount
 * @param {{loai?: number, giaTri?: number, donToiThieu?: number, giamToiDa?: number}|null} v
 * @returns {number} discount amount, rounded, never negative, never above `tong`
 */
export function tinhGiamGia(tong, v) {
  const tongTien = Number(tong) || 0
  if (!v) return 0

  const donToiThieu = Number(v.donToiThieu) || 0
  if (tongTien < donToiThieu) return 0

  const giaTri = Number(v.giaTri) || 0
  let giam = Number(v.loai) === 0 ? tongTien * (giaTri / 100) : giaTri

  // A missing / null / 0 cap means "không giới hạn", NOT "giảm tối đa 0đ".
  // Treating it as 0 used to clamp every uncapped voucher down to no discount
  // at all, which is why khuyến mãi appeared to do nothing at the till.
  const giamToiDa = Number(v.giamToiDa)
  if (Number.isFinite(giamToiDa) && giamToiDa > 0 && giam > giamToiDa) {
    giam = giamToiDa
  }

  // Never discount more than the bill itself.
  return Math.round(Math.min(Math.max(0, giam), tongTien))
}
