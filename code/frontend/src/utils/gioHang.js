// Phần tính toán của giỏ hàng / đơn của khách (UC-AD-35), tách khỏi view để test được.
import { tinhGiamGia } from './voucher'
import { vnd } from './format'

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

/** Khách chỉ tự hủy được đơn online còn Chờ xác nhận (UC-AD-41; server kiểm tra lại). */
export function khachHuyDuoc(don) {
  return don?.online === true && don?.trangThaiCode === 0
}

/**
 * Chuỗi lý do gửi server: lý do chọn sẵn, hoặc "Khác: <ghi thêm>". Trả '' khi chưa đủ
 * (chưa chọn, hoặc chọn Khác mà chưa ghi gì) để màn hình khóa nút xác nhận.
 */
export function lyDoHuyGui(chon, ghiThem) {
  if (!chon) return ''
  if (chon !== 'Khác') return chon
  const them = String(ghiThem || '').trim()
  return them ? `Khác: ${them}`.slice(0, 200) : ''
}

/**
 * UC-AD-43: đối chiếu giỏ (tồn / giá chụp lúc thêm) với tình trạng hiện tại từ server
 * (`GET /gio-hang/kiem-tra`: { [id]: { ton, conBan, donGia, ten, mau, size } }).
 * Mỗi dòng: 'ok' | 'het' (hết tồn, ngừng bán, bị ẩn, không còn trong CSDL) | 'vuot' (còn ít hơn số trong giỏ).
 * @returns {{ dong: Object<string, {trangThai: string, ton: number, giaMoi: number|null, doiGia: boolean}>,
 *            coHet: boolean, canhBao: string[] }}
 */
export function doiChieuGio(items, kq) {
  const dong = {}
  const canhBao = []
  for (const i of items || []) {
    const k = kq?.[i.id]
    const ten = k ? [k.ten, [k.mau, k.size].filter(Boolean).join(' / ')].filter(Boolean).join(' – ') : i.ten
    if (!k || !k.conBan || !(Number(k.ton) > 0)) {
      dong[i.id] = { trangThai: 'het', ton: 0, giaMoi: null, doiGia: false, conBan: !!k?.conBan, idSanPham: k?.idSanPham ?? null }
      canhBao.push(k && k.conBan ? `${ten} đã hết hàng.` : `${ten} không còn bán.`)
      continue
    }
    const ton = Number(k.ton)
    const giaMoi = k.donGia != null ? Number(k.donGia) : null
    const doiGia = giaMoi != null && Number(i.gia) !== giaMoi
    const vuot = Number(i.soLuong) > ton
    dong[i.id] = { trangThai: vuot ? 'vuot' : 'ok', ton, giaMoi, doiGia, conBan: true, idSanPham: k.idSanPham ?? null }
    if (vuot) canhBao.push(`${ten} chỉ còn ${ton} sản phẩm — đã giảm số lượng trong giỏ.`)
    if (doiGia) canhBao.push(`${ten} đổi giá từ ${vnd(i.gia)} thành ${vnd(giaMoi)}.`)
  }
  return { dong, coHet: Object.values(dong).some(d => d.trangThai === 'het'), canhBao }
}
