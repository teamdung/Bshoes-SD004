// Thẻ SEO / chia sẻ mạng xã hội cho trang chi tiết sản phẩm (UC-AD-63).
// Hàm thuần, dùng chung cho trình duyệt (cập nhật <head> khi mở trang) và plugin Vite phía
// server (chèn sẵn vào HTML để Zalo / Facebook — vốn không chạy JavaScript — đọc được).
import { duongDanSanPham } from './slug.js'

export const TEN_CUA_HANG = 'BShoes'
const ANH_MAC_DINH = '/images/shoes/img_shoe_10001.png'

const so = n => Math.round(Number(n) || 0).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.')

/** Đường dẫn tuyệt đối từ đường dẫn nội bộ ("/images/..") và origin ("http://host:5173"). */
export function tuyetDoi(origin, url) {
  if (!url) return ''
  if (/^https?:\/\//i.test(url)) return url
  return String(origin || '').replace(/\/+$/, '') + (url.startsWith('/') ? url : '/' + url)
}

/** Mô tả ngắn (≤ 200 ký tự) cho thẻ description / og:description. */
export function moTaSanPham(sp) {
  const nhom = [sp?.thuongHieu, sp?.loaiSP].filter(Boolean).join(', ')
  const gia = sp?.giaTu != null ? ` Giá từ ${so(sp.giaTu)} ₫.` : ''
  const goc = String(sp?.moTa ?? '').trim()
  const moTa = goc ? ` ${goc}${/[.!?…]$/.test(goc) ? '' : '.'}` : ''
  const s = `${sp?.ten || 'Sản phẩm'}${nhom ? ' — ' + nhom : ''}.${gia}${moTa} Giày chính hãng tại ${TEN_CUA_HANG}.`
  return s.length > 200 ? s.slice(0, 197).trimEnd() + '…' : s
}

/** Bộ meta của một sản phẩm. origin = "http(s)://host[:port]" để tạo URL tuyệt đối. */
export function metaSanPham(sp, origin) {
  const anh = (sp?.anh && sp.anh[0]?.url) || sp?.imageUrl || ANH_MAC_DINH
  return {
    title: `${sp?.ten || 'Sản phẩm'} | ${TEN_CUA_HANG}`,
    description: moTaSanPham(sp),
    image: tuyetDoi(origin, anh),
    url: tuyetDoi(origin, duongDanSanPham(sp)),
  }
}

/** Danh sách thẻ <meta>: { key: 'name' | 'property', ten, noiDung }. */
export function danhSachThe(meta) {
  return [
    { key: 'name', ten: 'description', noiDung: meta.description },
    { key: 'property', ten: 'og:type', noiDung: 'product' },
    { key: 'property', ten: 'og:site_name', noiDung: TEN_CUA_HANG },
    { key: 'property', ten: 'og:locale', noiDung: 'vi_VN' },
    { key: 'property', ten: 'og:title', noiDung: meta.title },
    { key: 'property', ten: 'og:description', noiDung: meta.description },
    { key: 'property', ten: 'og:image', noiDung: meta.image },
    { key: 'property', ten: 'og:url', noiDung: meta.url },
    { key: 'name', ten: 'twitter:card', noiDung: 'summary_large_image' },
    { key: 'name', ten: 'twitter:title', noiDung: meta.title },
    { key: 'name', ten: 'twitter:image', noiDung: meta.image },
  ]
}

const thoat = s => String(s ?? '').replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

/** Chèn tiêu đề + thẻ meta + canonical vào HTML (thay <title> có sẵn). Dùng phía server. */
export function chenVaoHtml(html, meta) {
  const the = danhSachThe(meta).map(t => `<meta ${t.key}="${t.ten}" content="${thoat(t.noiDung)}" data-seo>`).join('\n    ')
  const khoi = `<title>${thoat(meta.title)}</title>\n    ${the}\n    <link rel="canonical" href="${thoat(meta.url)}" data-seo>`
  return /<title>[\s\S]*?<\/title>/i.test(html)
    ? html.replace(/<title>[\s\S]*?<\/title>/i, khoi)
    : html.replace(/<\/head>/i, `    ${khoi}\n  </head>`)
}

/** Cập nhật <head> trong trình duyệt (trang chi tiết). meta = null thì trả về mặc định. */
export function apDungMeta(meta, doc = globalThis.document) {
  if (!doc) return
  doc.querySelectorAll('[data-seo]').forEach(e => e.remove())
  if (!meta) { doc.title = TEN_CUA_HANG; return }
  doc.title = meta.title
  for (const t of danhSachThe(meta)) {
    const e = doc.createElement('meta')
    e.setAttribute(t.key, t.ten)
    e.setAttribute('content', t.noiDung || '')
    e.setAttribute('data-seo', '')
    doc.head.appendChild(e)
  }
  const c = doc.createElement('link')
  c.setAttribute('rel', 'canonical')
  c.setAttribute('href', meta.url)
  c.setAttribute('data-seo', '')
  doc.head.appendChild(c)
}
