// Khách tự hủy đơn (UC-AD-41) — cùng luật với HuyDonRules phía server.

export const LY_DO_HUY = [
  'Đổi ý, không muốn mua nữa',
  'Đặt nhầm size / màu',
  'Muốn đổi địa chỉ nhận hàng',
  'Tìm được giá tốt hơn',
  'Khác',
]

/** Khách tự hủy được đơn online còn Chờ xác nhận, hoặc đơn thiếu hàng (chờ chọn / đợi hàng về — #196). */
export function khachHuyDuoc(don) {
  return don?.online === true && [0, 10, 11].includes(Number(don?.trangThaiCode))
}

/** Lỗi đầu tiên của form hủy, rỗng nếu hợp lệ. */
export function loiHuy(lyDo, chiTiet) {
  if (!LY_DO_HUY.includes(lyDo)) return 'Chọn lý do hủy đơn'
  const ct = String(chiTiet ?? '').trim()
  if (lyDo === 'Khác' && !ct) return 'Ghi rõ lý do hủy đơn'
  if (ct.length > 200) return 'Lý do tối đa 200 ký tự'
  return ''
}

/** Số tiền khách đã trả thành công (để báo sẽ được hoàn) — dòng thanh toán trạng thái 1. */
export function daThanhToan(don) {
  return (don?.thanhToans || []).filter(t => t.trangThai === 1).reduce((s, t) => s + (Number(t.soTien) || 0), 0)
}
