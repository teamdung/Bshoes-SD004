// Hiển thị giá ở cửa hàng. Lọc / gom / sắp xếp sản phẩm do server làm (UC-AD-78).

/** % giảm làm tròn để hiện nhãn "-10%"; không giảm thì 0. */
export function phanTramGiam(giaGoc, giaBan) {
  const g = Number(giaGoc), b = Number(giaBan)
  if (!(g > 0) || !(b >= 0) || b >= g) return 0
  return Math.max(1, Math.round((1 - b / g) * 100))
}
