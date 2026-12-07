// Đường dẫn thân thiện cho sản phẩm (UC-AD-63): /san-pham/nike-air-force-1-white-sp001
// = tên không dấu + "-" + mã sản phẩm (chữ thường). Mã đứng cuối nên đổi tên vẫn tìm được,
// và link cũ /san-pham/<id> vẫn chạy.
import { boDau } from './timKiem'

/** "Nike Air Force 1 White" + "SP001" → "nike-air-force-1-white-sp001". */
export function taoSlug(ten, ma) {
  const phanTen = boDau(ten).replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 80).replace(/-+$/, '')
  const phanMa = String(ma ?? '').trim().toLowerCase().replace(/[^a-z0-9]+/g, '')
  return [phanTen, phanMa].filter(Boolean).join('-')
}

/**
 * Đường dẫn tới trang chi tiết. Có mã thì dùng slug, không có (dữ liệu cũ / demo) thì /san-pham/<id>.
 * Nhận cả dạng sản phẩm ({ id, ten, ma }) lẫn dạng biến thể storefront ({ idSanPham, ten, maSanPham }).
 */
export function duongDanSanPham(p) {
  if (!p) return '/home'
  const ma = p.maSanPham ?? p.ma
  const id = p.idSanPham ?? p.id
  // Dạng biến thể: `ma` là SKU chứ không phải mã sản phẩm — chỉ tin maSanPham.
  const maSp = p.idSanPham != null ? p.maSanPham : ma
  if (maSp && p.ten) return `/san-pham/${taoSlug(p.ten, maSp)}`
  return `/san-pham/${id}`
}

/**
 * Đường dẫn danh mục trên cửa hàng (UC-AD-73): /home?danh-muc=tennis-pickleball — chia sẻ được, F5 / Back giữ đúng
 * danh mục. Không có tên (mục "Tất cả") → /home.
 */
export function duongDanDanhMuc(ten) {
  const s = ten ? taoSlug(ten) : ''
  return s ? { path: '/home', query: { 'danh-muc': s } } : { path: '/home' }
}

/** Danh mục ứng với slug trên URL (so theo tên không dấu); không khớp → null. */
export function timDanhMuc(ds, slug, ten = c => c.name) {
  if (!slug) return null
  return (ds || []).find(c => taoSlug(ten(c)) === slug) || null
}

/**
 * Đọc tham số :id của trang chi tiết: số → { id }; slug kết thúc bằng mã "sp<số>" → { ma: 'SP…' };
 * còn lại → null (không hợp lệ).
 */
export function docThamSo(param) {
  const s = String(param ?? '').trim()
  if (/^\d+$/.test(s)) return { id: Number(s) }
  const m = s.toLowerCase().match(/(?:^|-)(sp\d+)$/)
  return m ? { ma: m[1].toUpperCase() } : null
}
