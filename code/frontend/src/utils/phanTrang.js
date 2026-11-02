// Phân trang danh sách ở cửa hàng (UC-AD-75): sản phẩm đang bán 10 / trang, hàng đặt trước 5 / trang.

/** Số trang (ít nhất 1 để thanh phân trang luôn có "trang 1"). */
export function tongTrang(soMuc, moiTrang) {
  return Math.max(1, Math.ceil((Number(soMuc) || 0) / moiTrang))
}

/** Đưa số trang về khoảng hợp lệ 1..tổng (trang vượt quá sau khi lọc bớt → trang cuối). */
export function kepTrang(trang, soMuc, moiTrang) {
  const t = Math.floor(Number(trang)) || 1
  return Math.min(Math.max(1, t), tongTrang(soMuc, moiTrang))
}

/** Các mục của trang `trang`. */
export function catTrang(ds, trang, moiTrang) {
  const t = kepTrang(trang, ds.length, moiTrang)
  return ds.slice((t - 1) * moiTrang, t * moiTrang)
}

/** "Hiển thị 11–20 trên 45" → { tu: 11, den: 20, tong: 45 }; danh sách rỗng → tu = den = 0. */
export function khoangHienThi(trang, soMuc, moiTrang) {
  if (!soMuc) return { tu: 0, den: 0, tong: 0 }
  const t = kepTrang(trang, soMuc, moiTrang)
  return { tu: (t - 1) * moiTrang + 1, den: Math.min(t * moiTrang, soMuc), tong: soMuc }
}

/**
 * Nút số trang có rút gọn: luôn có trang đầu, trang cuối và `lanCan` trang mỗi bên trang hiện tại;
 * khoảng trống thay bằng '…'. Vd trang 6 / 12 → [1, '…', 5, 6, 7, '…', 12].
 */
export function dsNutTrang(trang, tong, lanCan = 1) {
  const nut = []
  for (let i = 1; i <= tong; i++) {
    if (i === 1 || i === tong || Math.abs(i - trang) <= lanCan) nut.push(i)
    else if (nut[nut.length - 1] !== '…') nut.push('…')
  }
  // '…' chỉ thay đúng 1 trang thì hiện luôn số trang đó
  return nut.map((x, k) => (x === '…' && nut[k + 1] - nut[k - 1] === 2 ? nut[k - 1] + 1 : x))
}

/** Đọc ?trang= trên URL: số nguyên dương, sai / thiếu → 1. */
export function docTrang(q) {
  const n = Number(Array.isArray(q) ? q[0] : q)
  return Number.isInteger(n) && n > 0 ? n : 1
}
