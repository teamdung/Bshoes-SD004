// #230: Vòng quay may mắn — hàm thuần cho vòng quay (SVG) và hiển thị quà. Server quyết định kết quả.

export const LOAI_QUA = Object.freeze({
  VOUCHER_TIEN: 'Voucher giảm tiền',
  VOUCHER_PHAN_TRAM: 'Voucher giảm %',
  HIEN_VAT: 'Quà hiện vật',
  KHONG_TRUNG: 'Chúc may mắn lần sau',
})

export const TRANG_THAI_NHAN = Object.freeze({
  0: 'Chưa chọn cách nhận',
  1: 'Chờ lấy tại cửa hàng',
  2: 'Gửi kèm đơn tiếp theo',
  3: 'Chờ shop gửi ship',
  4: 'Đã gửi',
  5: 'Đã nhận',
})

const MAU_MAC_DINH = ['#E53935', '#FB8C00', '#FDD835', '#43A047', '#1E88E5', '#8E24AA', '#00897B', '#6D4C41']
export const mauO = (o, i) => o?.mau || MAU_MAC_DINH[i % MAU_MAC_DINH.length]

/** Màu chữ đọc được trên nền ô (nền sáng → chữ tối). */
export function mauChu(hex) {
  const h = String(hex || '').replace('#', '')
  if (h.length !== 6) return '#fff'
  const [r, g, b] = [0, 2, 4].map(i => parseInt(h.slice(i, i + 2), 16))
  return (r * 299 + g * 587 + b * 114) / 1000 > 160 ? '#1F2933' : '#fff'
}

/** Đường path SVG của ô thứ i trong n ô (tâm 0,0, bán kính r; ô 0 bắt đầu ở đỉnh, đi theo chiều kim đồng hồ). */
export function duongO(i, n, r) {
  const a0 = (i / n) * 2 * Math.PI - Math.PI / 2
  const a1 = ((i + 1) / n) * 2 * Math.PI - Math.PI / 2
  const p = (a) => `${(r * Math.cos(a)).toFixed(2)} ${(r * Math.sin(a)).toFixed(2)}`
  const lon = a1 - a0 > Math.PI ? 1 : 0
  return `M 0 0 L ${p(a0)} A ${r} ${r} 0 ${lon} 1 ${p(a1)} Z`
}

/** Góc (độ) giữa ô thứ i, tính từ đỉnh theo chiều kim đồng hồ. */
export const gocGiua = (i, n) => ((i + 0.5) / n) * 360

/**
 * Góc quay mới để ô viTri dừng dưới kim (kim ở đỉnh): quay thêm `vong` vòng tính từ góc hiện tại,
 * lệch ngẫu nhiên trong ô (lech ∈ [-0.35, 0.35] bề rộng ô) cho tự nhiên.
 */
export function gocDich(gocHienTai, viTri, n, vong = 6, lech = 0) {
  const can = (360 - gocGiua(viTri, n) - lech * (360 / n) + 360) % 360
  const hienTai = ((gocHienTai % 360) + 360) % 360
  let them = can - hienTai
  if (them < 0) them += 360
  return gocHienTai + vong * 360 + them
}

/** Chữ trên ô: cắt bớt cho vừa. */
export const chuO = (ten, toiDa = 16) => (String(ten || '').length > toiDa ? String(ten).slice(0, toiDa - 1) + '…' : String(ten || ''))

/** SĐT người dùng gõ → chỉ còn số (+84 → 0). */
export function sdtSach(s) {
  let d = String(s || '').replace(/\D/g, '')
  if (d.startsWith('84') && d.length === 11) d = '0' + d.slice(2)
  return d
}
export const sdtHopLe = (s) => /^0\d{9}$/.test(sdtSach(s))

// #233: xác suất ô quà lưu theo phần vạn (30% = 3000; tổng các ô đang bật = 10000).
/** Phần vạn → % (số). */
export const phanTramTuPhanVan = (pv) => (Number(pv) || 0) / 100
/** Ô nhập % ('0,5' / '12.25' / 30) → phần vạn (làm tròn 0,01%); không hợp lệ → null. */
export function phanVanTuPhanTram(v) {
  const s = String(v ?? '').trim().replace(',', '.')
  if (s === '') return 0
  const n = Number(s)
  if (!Number.isFinite(n) || n < 0 || n > 100) return null
  return Math.round(n * 100)
}
/** Hiển thị %: 35.71 → '35,71', 30 → '30'. */
export const hienPhanTram = (pt) => (Math.round((Number(pt) || 0) * 100) / 100).toLocaleString('vi-VN', { maximumFractionDigits: 2 })

/**
 * #234: ngắt tên quà thành nhiều dòng theo từ, mỗi dòng tối đa `toiDa` ký tự (từ dài hơn thì cắt nhỏ) — hiện đầy đủ,
 * không còn "…". 'Đôi giày bất kỳ ≤ 2 triệu', 12 → ['Đôi giày bất', 'kỳ ≤ 2 triệu'].
 */
export function ngatDong(ten, toiDa = 12) {
  const dong = []
  let hienTai = ''
  for (let tu of String(ten || '').trim().split(/\s+/).filter(Boolean)) {
    while (tu.length > toiDa) {   // từ quá dài: cắt thành khúc
      if (hienTai) { dong.push(hienTai); hienTai = '' }
      dong.push(tu.slice(0, toiDa)); tu = tu.slice(toiDa)
    }
    if (!hienTai) hienTai = tu
    else if ((hienTai + ' ' + tu).length <= toiDa) hienTai += ' ' + tu
    else { dong.push(hienTai); hienTai = tu }
  }
  if (hienTai) dong.push(hienTai)
  return dong
}
