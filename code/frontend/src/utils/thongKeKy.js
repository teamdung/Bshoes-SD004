// #229: màn Thống kê — chọn kỳ biểu đồ (tháng / quý / năm) và so sánh 2 kỳ.

/** Kỳ: { kieu: 'THANG'|'QUY'|'NAM', nam, thang?, quy? } → nhãn hiển thị. */
export function tenKy(k) {
  if (!k) return ''
  if (k.kieu === 'NAM') return `năm ${k.nam}`
  if (k.kieu === 'QUY') return `Q${k.quy}/${k.nam}`
  return `tháng ${String(k.thang).padStart(2, '0')}/${k.nam}`
}

/** Kỳ đang diễn ra theo ngày hôm nay. */
export function kyHienTai(kieu, homNay = new Date()) {
  const nam = homNay.getFullYear(), thang = homNay.getMonth() + 1
  if (kieu === 'NAM') return { kieu, nam }
  if (kieu === 'QUY') return { kieu, nam, quy: Math.floor((thang - 1) / 3) + 1 }
  return { kieu: 'THANG', nam, thang }
}

/** Kỳ liền trước (mặc định để so sánh). */
export function kyTruoc(k) {
  if (k.kieu === 'NAM') return { kieu: 'NAM', nam: k.nam - 1 }
  if (k.kieu === 'QUY') return k.quy > 1 ? { kieu: 'QUY', nam: k.nam, quy: k.quy - 1 } : { kieu: 'QUY', nam: k.nam - 1, quy: 4 }
  return k.thang > 1 ? { kieu: 'THANG', nam: k.nam, thang: k.thang - 1 } : { kieu: 'THANG', nam: k.nam - 1, thang: 12 }
}

/** Tham số gửi API /thong-ke/bieu-do. */
export const thamSoKy = (k) => ({ kieu: k.kieu, nam: k.nam, thang: k.kieu === 'THANG' ? k.thang : undefined, quy: k.kieu === 'QUY' ? k.quy : undefined })

/** 'yyyy-MM' (input type=month) ⇄ kỳ tháng. */
export const thangInput = (k) => `${k.nam}-${String(k.thang).padStart(2, '0')}`
export function tuThangInput(s) {
  const [nam, thang] = String(s || '').split('-').map(Number)
  return nam && thang ? { kieu: 'THANG', nam, thang } : null
}

/** % thay đổi A so với B (làm tròn); B = 0 → null. */
export function phanTramSo(a, b) {
  const x = Number(a) || 0, y = Number(b) || 0
  return y === 0 ? null : Math.round(((x - y) / y) * 100)
}

/** Rút gọn tiền cho trục biểu đồ: 25.000.000 → 25tr, 1.500.000.000 → 1,5 tỷ. */
export function tienGon(v) {
  const n = Number(v) || 0, a = Math.abs(n)
  const dau = n < 0 ? '-' : ''
  if (a >= 1e9) return dau + (a / 1e9).toLocaleString('vi-VN', { maximumFractionDigits: 1 }) + ' tỷ'
  if (a >= 1e6) return dau + (a / 1e6).toLocaleString('vi-VN', { maximumFractionDigits: 1 }) + 'tr'
  if (a >= 1e3) return dau + Math.round(a / 1e3) + 'k'
  return dau + a
}
