// Màn Bán tại quầy (UC-AD-32): một nút "Thanh toán (hình thức)" (#194, trước là "Tạo hóa đơn") cho cả bán tại quầy lẫn giao hàng.
// Hàm thuần để test được: quyết định bấm nút thì làm gì, KHÔNG gọi API.

import { tachThanhToan } from './thanhToan'

const SDT = /^0\d{9,10}$/

/**
 * @param {object} d  { giaoHang, nguoiNhan, sdtNhan, diaChi, hinhThuc, phaiTra, khachDua }
 * @returns {{ loi: string } | { buoc: 'thu-tien' } | { buoc: 'qr', soTien: number, nhan: string }}
 *   - loi: chặn, hiện thông báo
 *   - thu-tien: gửi luôn (tiền mặt; đơn giao hàng được thu thiếu — phần còn lại COD khi giao)
 *   - qr: hiện mã VietQR cho phần chuyển khoản rồi mới gửi
 */
export function xuLyTaoHoaDon(d) {
  const phai = Math.max(0, Number(d.phaiTra) || 0)
  const dua = Number(d.khachDua) || 0
  const giao = !!d.giaoHang

  if (giao) {
    if (!String(d.nguoiNhan ?? '').trim()) return { loi: 'Nhập tên người nhận để giao hàng.' }
    if (!SDT.test(String(d.sdtNhan ?? '').trim())) return { loi: 'Số điện thoại người nhận không hợp lệ.' }
    if (!String(d.diaChi ?? '').trim()) return { loi: 'Nhập địa chỉ giao hàng.' }
  }
  if (dua < 0) return { loi: 'Tiền khách đưa không được âm.' }

  if (d.hinhThuc === 'Tiền mặt') {
    // Tại quầy để trống / 0 = khách đưa đúng số phải trả (không cần gõ); trả lại số đó để
    // hóa đơn / phiếu in ghi Khách đưa = Phải trả, tiền thừa 0.
    if (!giao && dua === 0) return { buoc: 'thu-tien', khachDua: phai }
    // Bán tại quầy phải thu đủ mới hoàn thành; đơn giao hàng thu thiếu = COD khi giao.
    if (!giao && dua < phai) return { loi: `Khách đưa chưa đủ — còn thiếu ${(phai - dua).toLocaleString('vi-VN')} ₫` }
    return { buoc: 'thu-tien' }
  }
  if (d.hinhThuc === 'Tiền mặt + Chuyển khoản') {
    if (dua > phai) return { loi: `Tiền mặt không được quá ${phai.toLocaleString('vi-VN')} ₫` }
    return { buoc: 'qr', soTien: phai - dua, nhan: `Tiền mặt ${dua.toLocaleString('vi-VN')} ₫ · chuyển khoản phần còn lại` }
  }
  // Chuyển khoản: toàn bộ số phải trả qua QR
  return { buoc: 'qr', soTien: phai, nhan: '' }
}

/** Thông báo sau khi tạo xong: hóa đơn tại quầy vào Lịch sử, đơn giao hàng sang Đơn giao hàng. */
export function ketQuaTaoHoaDon(ma, giaoHang) {
  return giaoHang
    ? { text: `Đã tạo đơn giao ${ma} — đã chuyển sang Hóa Đơn`, link: `/lich-su?ma=${encodeURIComponent(ma)}`, linkText: 'Mở đơn giao' }
    : { text: `Đã thanh toán ${ma} — đã lưu vào Lịch sử`, link: `/lich-su?ma=${encodeURIComponent(ma)}`, linkText: 'Mở hóa đơn / xuất hóa đơn điện tử' }
}

/**
 * Dòng thanh toán gửi lên khi tạo hóa đơn. Đơn giao hàng trả tiền mặt chỉ ghi phần khách
 * trả trước (có thể 0 — server bỏ dòng 0đ); phần còn lại là tien_con_thieu, thu khi giao (COD).
 * Trước đây đơn giao tiền mặt luôn bị ghi là đã thu đủ dù khách chưa trả đồng nào.
 */
export function dongThanhToanTaoHoaDon({ giaoHang, hinhThuc, phaiTra, khachDua }) {
  const phai = Math.max(0, Math.round(Number(phaiTra) || 0))
  if (giaoHang && hinhThuc === 'Tiền mặt') {
    const traTruoc = Math.min(phai, Math.max(0, Math.round(Number(khachDua) || 0)))
    return [{ maPhuongThuc: 'CASH', soTien: traTruoc }]
  }
  return tachThanhToan(hinhThuc, phai, khachDua)
}

/**
 * Tên hiển thị của một tab đơn ở quầy (UC-AD-88): mã hóa đơn thật khi đã có trên server, còn tab
 * chưa thêm sản phẩm nào (chỉ nằm trên máy, UC-AD-87) thì là "Đơn mới" — không bịa mã HD tạm.
 */
export function tenDon(h) {
  return h?.ma || 'Đơn mới'
}

/** #194: nhãn nút chốt đơn theo hình thức đang chọn — "Thanh toán (Tiền mặt)". */
export function nhanNutThanhToan(hinhThuc) {
  return hinhThuc ? `Thanh toán (${hinhThuc})` : 'Thanh toán'
}

/** #194: câu hỏi ở hộp xác nhận — "Xác nhận thanh toán tiền mặt hóa đơn HD...?" */
export function cauXacNhanThanhToan(hinhThuc, ma) {
  const ht = String(hinhThuc || '').toLowerCase()
  return `Xác nhận thanh toán${ht ? ' ' + ht : ''} ${ma ? 'hóa đơn ' + ma : 'đơn mới này'}?`
}

/** UC-AD-89: mỗi thu ngân mở tối đa 5 đơn cùng lúc (khớp HoaDonServiceImpl.MAX_PENDING). */
export const TOI_DA_DON_MO = 5
