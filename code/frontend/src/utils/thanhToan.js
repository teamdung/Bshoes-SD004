// Tách số phải trả thành các dòng thanh_toan_hoa_don gửi lên server (UC-AD-09).
// Mỗi dòng: { maPhuongThuc: 'CASH'|'BANK'|'CARD'|'QR', soTien }.
//
// Tiền mặt ghi đúng số PHẢI TRẢ chứ không ghi số khách đưa: tiền thừa trả lại khách,
// không phải tiền cửa hàng thu. Server từ chối nếu tổng các dòng vượt số phải trả.

import { vnd } from './format'

export const MA_PHUONG_THUC = Object.freeze({
  'Tiền mặt': 'CASH',
  'Chuyển khoản': 'BANK',
  'Thẻ': 'CARD',
  'QR': 'QR',
})

/**
 * @param {string} hinhThuc nhãn trên màn POS ('Tiền mặt', 'Chuyển khoản', 'Thẻ', 'Tiền mặt + Chuyển khoản')
 * @param {number} phaiTra số phải trả
 * @param {number} khachDua tiền mặt khách đưa (chỉ dùng cho kết hợp)
 * @returns {{maPhuongThuc: string, soTien: number}[]}
 */
export function tachThanhToan(hinhThuc, phaiTra, khachDua = 0) {
  const phai = Math.max(0, Math.round(Number(phaiTra) || 0))
  if (phai === 0) return []
  if (hinhThuc === 'Tiền mặt + Chuyển khoản') {
    const tienMat = Math.min(phai, Math.max(0, Math.round(Number(khachDua) || 0)))
    return [
      { maPhuongThuc: 'CASH', soTien: tienMat },
      { maPhuongThuc: 'BANK', soTien: phai - tienMat },
    ].filter(d => d.soTien > 0)
  }
  return [{ maPhuongThuc: MA_PHUONG_THUC[hinhThuc] || 'CASH', soTien: phai }]
}

const TEN_TRANG_THAI = { 0: 'Chờ thanh toán', 1: 'Thành công', 2: 'Thất bại', 3: 'Hoàn tiền' }
export function trangThaiThanhToan(code) {
  return TEN_TRANG_THAI[code] ?? 'Khác'
}

// Ảnh VietQR cho chuyển khoản. Cùng tài khoản nhận như màn POS (HoaDonView); nội dung CK là
// mã đơn để nhân viên đối chiếu khi xác nhận (UC-MH-03).
export function vietQrUrl(soTien, noiDung) {
  const amount = Math.max(0, Math.round(Number(soTien) || 0))
  return `https://img.vietqr.io/image/970436-1234567890-compact2.png?amount=${amount}`
    + `&addInfo=${encodeURIComponent(noiDung || 'BShoes')}&accountName=BShoes`
}

/** Dòng thanh toán chuyển khoản đang chờ nhân viên xác nhận (nếu có). VNPay không tính — xem dongChoVnPay. */
export function dongChoXacNhan(don) {
  return (don?.thanhToans || []).find(t => t.trangThai === 0 && (t.maPhuongThuc ?? 'BANK') === 'BANK') || null
}

/** UC-AD-49: khoản VNPay khách chưa thanh toán xong (thanh toán lại / đổi sang COD). */
export function dongChoVnPay(don) {
  return (don?.thanhToans || []).find(t => t.trangThai === 0 && t.maPhuongThuc === 'VNPAY') || null
}

/**
 * Gộp các dòng thanh_toan_hoa_don THÀNH CÔNG theo hình thức (UC-AD-38) — khách trả
 * 2 lần tiền mặt thì cộng vào một dòng "Tiền mặt". Thứ tự theo lần trả đầu tiên.
 * @returns {{phuongThuc: string, soTien: number}[]}
 */
export function gopTheoHinhThuc(thanhToans) {
  const gop = new Map()
  for (const t of thanhToans || []) {
    if (t?.trangThai !== 1) continue
    const ten = t.phuongThuc || t.maPhuongThuc || 'Khác'
    gop.set(ten, (gop.get(ten) || 0) + (Number(t.soTien) || 0))
  }
  return [...gop].map(([phuongThuc, soTien]) => ({ phuongThuc, soTien }))
}

/** "Tiền mặt 300.000 ₫ + Chuyển khoản 200.000 ₫"; rỗng khi chưa thu đồng nào. */
export function moTaHinhThuc(thanhToans) {
  return gopTheoHinhThuc(thanhToans).map(g => `${g.phuongThuc} ${vnd(g.soTien)}`).join(' + ')
}

/**
 * Tổng tiền đã hoàn cho khách (dòng trạng thái 3). Trả cả hóa đơn thì server đổi các dòng
 * thành công sang 3; trả một phần qua phiếu trả hàng thì thêm dòng 3 mới — cả hai đều cộng ở đây.
 */
export function tongHoanTien(thanhToans) {
  return (thanhToans || []).filter(t => t?.trangThai === 3).reduce((s, t) => s + (Number(t.soTien) || 0), 0)
}

/**
 * UC-AD-42: thời gian còn lại để chuyển khoản trước khi đơn tự hủy (don.hanThanhToan là Instant).
 * null nếu đơn không có hạn; { quaHan: true } khi đã quá hạn.
 */
export function hanConLai(don, now = Date.now()) {
  const han = don?.hanThanhToan ? Date.parse(don.hanThanhToan) : NaN
  if (Number.isNaN(han)) return null
  const ms = han - now
  if (ms <= 0) return { quaHan: true, text: 'Đã quá hạn chuyển khoản — đơn sẽ tự hủy' }
  const phut = Math.ceil(ms / 60000)
  const gio = Math.floor(phut / 60)
  const text = gio > 0 ? `${gio} giờ ${phut % 60} phút` : `${phut} phút`
  return { quaHan: false, text: `Còn ${text} để chuyển khoản, quá hạn đơn tự hủy` }
}

/** UC-AD-51: số ngày còn được yêu cầu trả hàng (don.hanTraHang là Instant, chỉ có với đơn Hoàn thành). */
export function hanTraHangConLai(don, now = Date.now()) {
  const han = don?.hanTraHang ? Date.parse(don.hanTraHang) : NaN
  if (Number.isNaN(han)) return null
  const ngay = Math.ceil((han - now) / 86400000)
  if (ngay <= 0) return { het: true, text: 'Đã hết hạn yêu cầu trả hàng' }
  return { het: false, text: `Còn ${ngay} ngày để yêu cầu trả hàng` }
}
