// Tìm tỉnh / phường-xã không dấu cho ô chọn địa chỉ (UC-AD-40), tách khỏi component để test được.

/** "Phường Đống Đa" → "phuong dong da": bỏ dấu, đ → d, chữ thường, gộp khoảng trắng. */
export function boDau(s) {
  return String(s ?? '')
    .normalize('NFD').replace(/[̀-ͯ]/g, '')
    .replace(/đ/g, 'd').replace(/Đ/g, 'D')
    .toLowerCase().replace(/\s+/g, ' ').trim()
}

// Tiền tố hành chính: gõ "ba dinh" phải ra "Phường Ba Đình" mà không cần gõ "phường".
const TIEN_TO = /^(thanh pho|tinh|phuong|xa|dac khu)\s+/

/**
 * Lọc danh sách { ma, ten } theo chuỗi khách gõ: mọi từ gõ vào đều phải có trong tên (không dấu).
 * Tên bắt đầu bằng chuỗi gõ (bỏ tiền tố) xếp lên trước.
 */
export function locTheoTen(ds, q, gioiHan = 50) {
  const tu = boDau(q).split(' ').filter(Boolean)
  if (!tu.length) return (ds || []).slice(0, gioiHan)
  const chuoi = tu.join(' ')
  return (ds || [])
    .map(x => ({ x, ten: boDau(x.ten) }))
    .filter(({ ten }) => tu.every(t => ten.includes(t)))
    .sort((a, b) => Number(b.ten.replace(TIEN_TO, '').startsWith(chuoi)) - Number(a.ten.replace(TIEN_TO, '').startsWith(chuoi)))
    .slice(0, gioiHan)
    .map(({ x }) => x)
}
