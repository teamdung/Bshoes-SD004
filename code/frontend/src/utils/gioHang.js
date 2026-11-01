// Phần tính toán của giỏ hàng / đơn của khách (UC-AD-35), tách khỏi view để test được.
import { tinhGiamGia, tinhGiamShip, laFreeship } from './voucher'

/**
 * Số lượng khách gõ tay → số nguyên trong khoảng 1…tồn kho.
 * @param {*} raw giá trị ô nhập (chuỗi rỗng, chữ, số âm, số lẻ đều có thể)
 * @param {number|null|undefined} ton tồn kho; null = không giới hạn
 * @returns {{ soLuong: number, message: string }} message rỗng khi giá trị hợp lệ
 */
export function kepSoLuong(raw, ton) {
  const n = Math.floor(Number(raw))
  if (!Number.isFinite(n) || n < 1) return { soLuong: 1, message: 'Số lượng tối thiểu là 1.' }
  const tran = Number(ton)
  if (ton != null && Number.isFinite(tran) && tran >= 1 && n > tran) {
    return { soLuong: tran, message: `Chỉ còn ${tran} sản phẩm trong kho.` }
  }
  return { soLuong: n, message: '' }
}

/**
 * Danh sách mã giảm giá cho giỏ hiện tại: gắn tiền giảm thực tế và xếp mã tốt nhất lên đầu.
 * Thứ tự: còn hiệu lực trước → giảm nhiều hơn trước → đơn tối thiểu thấp hơn trước.
 * @param {Array<{conHieuLuc?: boolean, donToiThieu?: number}>} ds
 * @param {number} tong tạm tính của giỏ
 */
export function xepPhieu(ds, tong) {
  const tongTien = Number(tong) || 0
  return (ds || [])
    .filter(p => !laFreeship(p))          // mã freeship xếp riêng (xepPhieuShip)
    .map(p => {
      const donToiThieu = Number(p.donToiThieu) || 0
      return {
        ...p,
        tienGiam: p.conHieuLuc ? tinhGiamGia(tongTien, p) : 0,
        thieu: p.conHieuLuc && tongTien < donToiThieu ? donToiThieu - tongTien : 0,
      }
    })
    .sort((a, b) =>
      (b.conHieuLuc ? 1 : 0) - (a.conHieuLuc ? 1 : 0)
      || b.tienGiam - a.tienGiam
      || (Number(a.donToiThieu) || 0) - (Number(b.donToiThieu) || 0))
}

/** Mã giảm nhiều nhất cho giỏ hiện tại, null nếu không mã nào giảm được. */
export function phieuTotNhat(ds, tong) {
  const dau = xepPhieu(ds, tong)[0]
  return dau && dau.tienGiam > 0 ? dau : null
}

/** Mã miễn phí vận chuyển (UC-AD-54) cho giỏ + phí ship hiện tại, giảm nhiều nhất lên đầu. */
export function xepPhieuShip(ds, tong, phiShip) {
  const tongTien = Number(tong) || 0
  return (ds || [])
    .filter(laFreeship)
    .map(p => {
      const donToiThieu = Number(p.donToiThieu) || 0
      return {
        ...p,
        tienGiam: p.conHieuLuc ? tinhGiamShip(tongTien, phiShip, p) : 0,
        thieu: p.conHieuLuc && tongTien < donToiThieu ? donToiThieu - tongTien : 0,
      }
    })
    .sort((a, b) =>
      (b.conHieuLuc ? 1 : 0) - (a.conHieuLuc ? 1 : 0)
      || b.tienGiam - a.tienGiam
      || (Number(a.donToiThieu) || 0) - (Number(b.donToiThieu) || 0))
}

export function phieuShipTotNhat(ds, tong, phiShip) {
  const dau = xepPhieuShip(ds, tong, phiShip)[0]
  return dau && dau.tienGiam > 0 ? dau : null
}

/**
 * "Mua thêm X ₫ để dùng mã Y": trong các mã còn hiệu lực nhưng chưa đủ đơn tối thiểu, mã nào khi
 * đủ điều kiện sẽ giảm nhiều hơn mức đang được giảm — chọn mã cần mua thêm ít nhất.
 * @param {Array} dsXep kết quả xepPhieu
 * @param {number} dangGiam số tiền giảm hiện tại
 * @returns {{ ma: string, thieu: number, giam: number }|null}
 */
export function goiYMuaThem(dsXep, dangGiam) {
  let tot = null
  for (const p of dsXep || []) {
    if (!p.conHieuLuc || !(p.thieu > 0)) continue
    const giam = tinhGiamGia(Number(p.donToiThieu) || 0, p)
    if (giam <= (Number(dangGiam) || 0)) continue
    if (!tot || p.thieu < tot.thieu) tot = { ma: p.ma, thieu: p.thieu, giam }
  }
  return tot
}

/** Lọc đơn theo mã trạng thái; null = tất cả. */
export function locDonTheoTrangThai(dons, code) {
  return code == null ? (dons || []) : (dons || []).filter(d => d.trangThaiCode === code)
}

/** Đếm số đơn theo từng mã trạng thái, kèm `tatCa`. */
export function demTheoTrangThai(dons) {
  const dem = { tatCa: 0 }
  for (const d of dons || []) {
    dem.tatCa++
    dem[d.trangThaiCode] = (dem[d.trangThaiCode] || 0) + 1
  }
  return dem
}
