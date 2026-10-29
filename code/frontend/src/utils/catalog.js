// Pure helpers for storefront category filtering (HomeView.vue).
import { boDau, khopTuKhoa } from './timKiem'

/**
 * Filter products by category id.
 * @param {Array<{idLoaiSanPham?: number|null}>} products
 * @param {number|null|undefined|0} catId falsy (null/undefined/0) => no filter, return all
 * @returns {Array} filtered products (new array)
 */
export function filterByCategory(products, catId) {
  if (!catId) return products
  return products.filter(p => p.idLoaiSanPham === catId)
}

/**
 * Filter products by a free-text keyword typed in the storefront search box.
 * Mọi từ trong từ khóa phải có trong tên / thương hiệu / mã / màu / size / danh mục
 * (UC-AD-53, xem utils/timKiem). Không dấu, không phân biệt hoa thường: "giay nike"
 * tìm ra "Giày thể thao Nike".
 * @param {Array<{ten?: string, brand?: string, ma?: string, mauSize?: string}>} products
 * @param {string} keyword blank/whitespace => no filter, return all
 * @returns {Array} filtered products
 */
export function filterByKeyword(products, keyword) {
  if (!boDau(keyword)) return products
  return products.filter(p => khopTuKhoa(p, keyword))
}

/**
 * UC-SP-02: lọc theo thương hiệu, màu, size và khoảng giá. Mỗi điều kiện để trống
 * (''/null/undefined) thì bỏ qua; các điều kiện kết hợp với nhau bằng AND, và kết hợp
 * được với filterByCategory / filterByKeyword / sắp xếp vì chỉ trả về mảng con.
 * @param {Array<{brand?: string, mau?: string, size?: string, gia?: number}>} products
 * @param {{thuongHieu?: string, mau?: string, size?: string, giaMin?: number|string, giaMax?: number|string}} f
 * @returns {Array} filtered products (new array)
 */
export function filterByAttrs(products, f = {}) {
  const giaMin = soHopLe(f.giaMin)
  const giaMax = soHopLe(f.giaMax)
  return products.filter(p =>
    (!f.thuongHieu || p.brand === f.thuongHieu) &&
    (!f.mau || p.mau === f.mau) &&
    (!f.size || String(p.size) === String(f.size)) &&
    (giaMin == null || giaHienThi(p) >= giaMin) &&
    (giaMax == null || giaHienThi(p) <= giaMax)
  )
}

/**
 * UC-SP-05: giá khách thực trả — giá sau giảm nếu biến thể đang trong chương trình giảm giá
 * (p.giaBan do apGiaKhuyenMai gắn vào), ngược lại là đơn giá. Lọc và sắp xếp theo giá này.
 */
export function giaHienThi(p) {
  return Number(p?.giaBan ?? p?.gia) || 0
}

/** % giảm làm tròn để hiện nhãn "-10%"; không giảm thì 0. */
export function phanTramGiam(giaGoc, giaBan) {
  const g = Number(giaGoc), b = Number(giaBan)
  if (!(g > 0) || !(b >= 0) || b >= g) return 0
  return Math.max(1, Math.round((1 - b / g) * 100))
}

/** Giá trị khác nhau (bỏ rỗng) của một trường, đã sắp xếp — làm option cho ô lọc. */
export function uniqueValues(products, key) {
  const vals = [...new Set(products.map(p => p[key]).filter(v => v != null && v !== ''))]
  return vals.sort((a, b) => {
    const na = Number(a), nb = Number(b)
    return Number.isFinite(na) && Number.isFinite(nb) ? na - nb : String(a).localeCompare(String(b), 'vi')
  })
}

function soHopLe(v) {
  if (v === '' || v == null) return null
  const n = Number(v)
  return Number.isFinite(n) && n >= 0 ? n : null
}
