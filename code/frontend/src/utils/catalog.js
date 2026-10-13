// Pure helpers for storefront category filtering (HomeView.vue).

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
 * Matches the product name, the brand, and the màu/size label — the three things
 * the placeholder promises ("Tìm giày, thương hiệu, mã sản phẩm...").
 * Accent- and case-insensitive, so "giay" finds "Giày".
 * @param {Array<{ten?: string, brand?: string, mauSize?: string}>} products
 * @param {string} keyword blank/whitespace => no filter, return all
 * @returns {Array} filtered products
 */
export function filterByKeyword(products, keyword) {
  const k = normalize(keyword)
  if (!k) return products
  return products.filter(p =>
    normalize(p.ten).includes(k) ||
    normalize(p.brand).includes(k) ||
    normalize(p.mauSize).includes(k)
  )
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

// Lowercases and strips Vietnamese diacritics so "giay the thao" matches
// "Giày thể thao". đ/Đ has no combining form, so it is replaced explicitly.
function normalize(value) {
  return String(value ?? '')
    .toLowerCase()
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .replace(/đ/g, 'd')
    .trim()
}
