// Bảng quy đổi size giày (UC-AD-47). Số liệu tham khảo theo chiều dài bàn chân;
// mỗi hãng / dòng có thể lệch khoảng nửa size, xem GHI_CHU_HANG.

/** EU → UK / US nam / US nữ / chiều dài chân tối đa (cm). */
export const BANG_SIZE = [
  { eu: 36, uk: 3.5, usNam: 4, usNu: 5.5, cm: 22.5 },
  { eu: 37, uk: 4, usNam: 5, usNu: 6.5, cm: 23 },
  { eu: 38, uk: 5, usNam: 5.5, usNu: 7, cm: 24 },
  { eu: 39, uk: 6, usNam: 6.5, usNu: 8, cm: 24.5 },
  { eu: 40, uk: 6.5, usNam: 7, usNu: 8.5, cm: 25 },
  { eu: 41, uk: 7.5, usNam: 8, usNu: 9.5, cm: 26 },
  { eu: 42, uk: 8, usNam: 8.5, usNu: 10, cm: 26.5 },
  { eu: 43, uk: 9, usNam: 9.5, usNu: 11, cm: 27.5 },
  { eu: 44, uk: 9.5, usNam: 10, usNu: 11.5, cm: 28 },
  { eu: 45, uk: 10.5, usNam: 11, usNu: 12.5, cm: 29 },
]

/** Lời khuyên chọn size theo thương hiệu (không phân biệt hoa thường). */
export const GHI_CHU_HANG = {
  nike: 'Form Nike hơi ôm: chân bè hoặc mang tất dày nên tăng 0,5 size.',
  jordan: 'Air Jordan form chuẩn, chân bè nên tăng 0,5 size.',
  adidas: 'Adidas thường đúng size; Ultraboost ôm chân hơn, có thể tăng 0,5 size.',
  converse: 'Converse Chuck Taylor rộng: thường giảm 0,5 – 1 size so với giày thể thao.',
  'new balance': 'New Balance đúng size, có bản dành cho chân bè.',
  puma: 'Puma đúng size.',
  hoka: 'Hoka đúng size, mũi giày rộng thoải mái.',
  asics: 'Asics đúng size; giày tennis nên chọn vừa khít.',
  on: 'On ôm chân, chân bè nên tăng 0,5 size.',
  babolat: 'Babolat đúng size.',
}

export function ghiChuHang(thuongHieu) {
  return GHI_CHU_HANG[String(thuongHieu || '').trim().toLowerCase()] || ''
}

/**
 * Gợi ý size EU từ chiều dài bàn chân (cm): size nhỏ nhất có chiều dài ≥ chân.
 * Chân dài hơn size lớn nhất → null (không có size phù hợp); số không hợp lệ → null.
 */
export function goiYSize(cm) {
  const n = Number(String(cm ?? '').replace(',', '.'))
  if (!Number.isFinite(n) || n < 15 || n > 35) return null
  const hang = BANG_SIZE.find(r => r.cm >= n)
  return hang ? hang.eu : null
}

/** Size của sản phẩm dạng "42" hay "Size 42" đều đổi ra số EU; không đọc được thì null. */
export function soEu(size) {
  const m = String(size ?? '').match(/\d+(\.\d+)?/)
  return m ? Number(m[0]) : null
}

/** Định dạng số kiểu Việt Nam: 3.5 → "3,5". */
export function soVN(n) {
  return String(n).replace('.', ',')
}
