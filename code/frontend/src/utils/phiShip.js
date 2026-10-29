// Phí vận chuyển (UC-AD-39): hàm thuần cho giỏ hàng / bán tại quầy. Số thật do server tính lúc
// đặt / tạo đơn; báo giá ở đây chỉ để khách và thu ngân xem trước.
import { vnd } from './format'

/** Phải trả = tạm tính − giảm giá (không âm) + phí ship — cùng công thức HoaDonServiceImpl. */
export function phaiTraCoShip(tamTinh, giamGia, phiShip) {
  return Math.max(0, (Number(tamTinh) || 0) - (Number(giamGia) || 0)) + Math.max(0, Number(phiShip) || 0)
}

const THU = ['Chủ nhật', 'Thứ Hai', 'Thứ Ba', 'Thứ Tư', 'Thứ Năm', 'Thứ Sáu', 'Thứ Bảy']

/** "2026-10-31" → "Thứ Bảy, 31/10/2026"; rỗng / sai → ''. */
export function moTaNgayGiao(iso) {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(iso || ''))
  if (!m) return ''
  const d = new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]))
  return `${THU[d.getDay()]}, ${m[3]}/${m[2]}/${m[1]}`
}

/** Dòng gợi ý dưới phí ship: đã miễn phí, hoặc còn thiếu bao nhiêu để được miễn phí. */
export function goiYMienPhi(baoGia, tamTinh) {
  if (!baoGia) return ''
  if (baoGia.mienPhi) return `Miễn phí vận chuyển (đơn từ ${vnd(baoGia.mienPhiTu)})`
  if (baoGia.mienPhiTu == null) return ''
  const thieu = Number(baoGia.mienPhiTu) - (Number(tamTinh) || 0)
  return thieu > 0 ? `Mua thêm ${vnd(thieu)} để được miễn phí vận chuyển` : ''
}

/**
 * Gọi báo giá có trễ và bỏ kết quả cũ: đổi địa chỉ liên tục chỉ gửi yêu cầu cuối, phản hồi
 * của yêu cầu trước về muộn không ghi đè. {@code goi(diaChi, tamTinh)} trả Promise báo giá.
 */
export function taoBaoGiaShip(goi, datKetQua, tre = 400) {
  let hen = null, luot = 0
  return (diaChi, tamTinh) => {
    clearTimeout(hen)
    const lan = ++luot
    const dc = String(diaChi || '').trim()
    if (!dc) { datKetQua(null); return }
    hen = setTimeout(async () => {
      try {
        const bg = await goi(dc, tamTinh)
        if (lan === luot) datKetQua(bg)
      } catch {
        if (lan === luot) datKetQua(null)
      }
    }, tre)
  }
}
