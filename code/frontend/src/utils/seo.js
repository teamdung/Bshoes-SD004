// Thẻ SEO / chia sẻ mạng xã hội: trang chi tiết sản phẩm (UC-AD-63), mọi trang khác (UC-AD-82).
// Hàm thuần, dùng chung cho trình duyệt (cập nhật <head> khi mở trang) và plugin Vite phía
// server (chèn sẵn vào HTML để Zalo / Facebook — vốn không chạy JavaScript — đọc được).
import { duongDanSanPham } from './slug.js'

export const TEN_CUA_HANG = 'BShoes'
const ANH_MAC_DINH = '/images/shoes/img_shoe_10001.png'
export const MO_TA_MAC_DINH = 'BShoes — giày chính hãng Nike, Adidas, Biti\'s, Kamito, Li-Ning, Anta… Đổi trả 30 ngày, đặt trước mẫu mới chỉ cọc 15%.'

/**
 * Tiêu đề (và mô tả cho trang công khai) theo tên route (UC-AD-82). Trang chủ, chi tiết sản phẩm và
 * chính sách tự đặt meta theo nội dung (route.meta.tuDatMeta). `rieng`: trang công khai nhưng riêng tư
 * (giỏ, tài khoản, đăng nhập quản trị…) → không cho công cụ tìm kiếm lập chỉ mục.
 */
export const TRANG = {
  'gio-hang': { tieuDe: 'Giỏ hàng', rieng: true },
  'thanh-toan-vnpay': { tieuDe: 'Kết quả thanh toán', rieng: true },
  'thanh-toan-vnpay-gia-lap': { tieuDe: 'Thanh toán VNPay (mô phỏng)', rieng: true },
  'thanh-toan-gia-lap': { tieuDe: 'Thanh toán chuyển khoản', rieng: true },
  'doi-tra': { tieuDe: 'Đổi trả', moTa: 'Gửi yêu cầu đổi trả giày đã mua tại BShoes và theo dõi đến khi hoàn tiền.' },
  'doi-tra-chi-tiet': { tieuDe: 'Theo dõi yêu cầu đổi trả', rieng: true },
  'dang-ky': { tieuDe: 'Đăng ký tài khoản', moTa: 'Tạo tài khoản BShoes để tích điểm, lưu địa chỉ và theo dõi đơn hàng.' },
  'dang-nhap': { tieuDe: 'Đăng nhập', moTa: 'Đăng nhập BShoes bằng số điện thoại, Google hoặc Zalo.' },
  'dang-nhap-zalo': { tieuDe: 'Đăng nhập Zalo', rieng: true },
  'tai-khoan': { tieuDe: 'Tài khoản của tôi', rieng: true },
  'hoa-don-dien-tu': { tieuDe: 'Tra cứu hóa đơn điện tử', moTa: 'Tra cứu hóa đơn điện tử của đơn hàng BShoes theo mã hóa đơn.' },
  'hoi-dap': { tieuDe: 'Hỏi đáp', moTa: 'Câu hỏi thường gặp khi mua giày tại BShoes: chọn size, giao hàng, đổi trả, đặt trước.' },
  login: { tieuDe: 'Đăng nhập quản trị', rieng: true },
  dashboard: { tieuDe: 'Thống kê' },
  'san-pham': { tieuDe: 'Quản lý sản phẩm' },
  'thuoc-tinh': { tieuDe: 'Thuộc tính sản phẩm' },
  'san-pham-them': { tieuDe: 'Thêm sản phẩm' },
  'san-pham-sua': { tieuDe: 'Chi tiết sản phẩm' },
  'nhan-vien-them': { tieuDe: 'Thêm nhân viên' },
  'nhan-vien-sua': { tieuDe: 'Sửa nhân viên' },
  'nhan-vien-xem': { tieuDe: 'Thông tin nhân viên' },
  'phan-quyen': { tieuDe: 'Phân quyền' },
  'khach-hang-them': { tieuDe: 'Thêm khách hàng' },
  'khach-hang-sua': { tieuDe: 'Sửa khách hàng' },
  'khach-hang-xem': { tieuDe: 'Thông tin khách hàng' },
  'phieu-giam-gia-them': { tieuDe: 'Thêm phiếu giảm giá' },
  'phieu-giam-gia-sua': { tieuDe: 'Sửa phiếu giảm giá' },
  'chuong-trinh-giam-gia': { tieuDe: 'Chương trình giảm giá' },
  'nhan-vien': { tieuDe: 'Nhân viên' },
  'khach-hang': { tieuDe: 'Khách hàng' },
  'hoa-don': { tieuDe: 'Bán tại quầy' },
  'don-hang': { tieuDe: 'Đơn hàng' },
  'dat-truoc': { tieuDe: 'Đơn đặt trước' },
  'lich-su': { tieuDe: 'Quản lý hoá đơn' },
  'hoa-don-chi-tiet': { tieuDe: 'Chi tiết hóa đơn' },
  'tra-hang': { tieuDe: 'Phiếu trả hàng' },
  'phieu-giam-gia': { tieuDe: 'Phiếu giảm giá' },
  'he-thong': { tieuDe: 'Hệ thống' },
  'style-guide': { tieuDe: 'Style guide', rieng: true },
}

/**
 * Bộ meta của một trang thường. `anTimKiem`: trang quản trị / riêng tư → robots noindex.
 * @param {{ tieuDe?: string, moTa?: string, anh?: string, duongDan?: string, anTimKiem?: boolean }} t
 */
export function metaTrang(t, origin) {
  return {
    title: t?.tieuDe ? `${t.tieuDe} | ${TEN_CUA_HANG}` : TEN_CUA_HANG,
    description: t?.moTa || MO_TA_MAC_DINH,
    image: tuyetDoi(origin, t?.anh || ANH_MAC_DINH),
    url: tuyetDoi(origin, t?.duongDan || '/home'),
    type: 'website',
    robots: t?.anTimKiem ? 'noindex, nofollow' : '',
  }
}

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
    { key: 'property', ten: 'og:type', noiDung: meta.type || 'product' },
    { key: 'property', ten: 'og:site_name', noiDung: TEN_CUA_HANG },
    { key: 'property', ten: 'og:locale', noiDung: 'vi_VN' },
    { key: 'property', ten: 'og:title', noiDung: meta.title },
    { key: 'property', ten: 'og:description', noiDung: meta.description },
    { key: 'property', ten: 'og:image', noiDung: meta.image },
    { key: 'property', ten: 'og:url', noiDung: meta.url },
    { key: 'name', ten: 'twitter:card', noiDung: 'summary_large_image' },
    { key: 'name', ten: 'twitter:title', noiDung: meta.title },
    { key: 'name', ten: 'twitter:image', noiDung: meta.image },
    ...(meta.robots ? [{ key: 'name', ten: 'robots', noiDung: meta.robots }] : []),
  ]
}

const thoat = s => String(s ?? '').replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

/** Chèn tiêu đề + thẻ meta + canonical vào HTML (thay <title> có sẵn). Dùng phía server. */
export function chenVaoHtml(html, meta) {
  html = html.replace(/[ \t]*<meta[^>]*\bdata-seo\b[^>]*>\r?\n?/gi, '')     // bỏ meta mặc định của index.html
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
