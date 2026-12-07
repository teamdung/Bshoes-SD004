import { describe, it, expect } from 'vitest'
import { tuyetDoi, moTaSanPham, metaSanPham, danhSachThe, chenVaoHtml } from './seo'

const sp = { id: 1, ma: 'SP001', ten: 'Nike Air Force 1 White', thuongHieu: 'Nike', loaiSP: 'Sneaker', giaTu: 2890000,
  imageUrl: '/images/shoes/img_shoe_10041.png', anh: [{ url: '/images/shoes/img_shoe_10046.png' }] }

describe('thẻ SEO / chia sẻ (UC-AD-63)', () => {
  it('URL tuyệt đối', () => {
    expect(tuyetDoi('http://host:5173/', '/images/a.png')).toBe('http://host:5173/images/a.png')
    expect(tuyetDoi('http://host', 'https://cdn/x.jpg')).toBe('https://cdn/x.jpg')
    expect(tuyetDoi('http://host', '')).toBe('')
  })
  it('mô tả có tên, hãng, danh mục, giá; tối đa 200 ký tự', () => {
    expect(moTaSanPham(sp)).toBe('Nike Air Force 1 White — Nike, Sneaker. Giá từ 2.890.000 ₫. Giày chính hãng tại BShoes.')
    expect(moTaSanPham({ ...sp, moTa: 'x'.repeat(500) }).length).toBeLessThanOrEqual(200)
    expect(moTaSanPham({ ...sp, moTa: 'Giày màu trắng' })).toContain('Giày màu trắng. Giày chính hãng')
    expect(moTaSanPham({ ...sp, moTa: 'Êm chân!' })).toContain('Êm chân! Giày chính hãng')
  })
  it('meta: ảnh đầu thư viện, URL slug tuyệt đối', () => {
    const m = metaSanPham(sp, 'https://bshoes.vn')
    expect(m.title).toBe('Nike Air Force 1 White | BShoes')
    expect(m.image).toBe('https://bshoes.vn/images/shoes/img_shoe_10046.png')
    expect(m.url).toBe('https://bshoes.vn/san-pham/nike-air-force-1-white-sp001')
  })
  it('đủ thẻ Open Graph cho Zalo / Facebook', () => {
    const ten = danhSachThe(metaSanPham(sp, 'http://h')).map(t => t.ten)
    expect(ten).toEqual(expect.arrayContaining(['description', 'og:title', 'og:description', 'og:image', 'og:url', 'og:type', 'twitter:card']))
  })
  it('chèn vào HTML thay <title> cũ, có canonical, thoát ký tự đặc biệt', () => {
    const html = '<html><head><meta charset="UTF-8" />\n    <title>BShoes</title>\n  </head><body></body></html>'
    const out = chenVaoHtml(html, metaSanPham({ ...sp, ten: 'Giày "A" <B> & C' }, 'http://h'))
    expect(out).toContain('<title>Giày &quot;A&quot; &lt;B&gt; &amp; C | BShoes</title>')
    expect(out).toContain('<meta property="og:image" content="http://h/images/shoes/img_shoe_10046.png" data-seo>')
    expect(out).toContain('<link rel="canonical" href="http://h/san-pham/giay-a-b-c-sp001" data-seo>')
    expect(out.match(/<title>/g)).toHaveLength(1)
    expect(chenVaoHtml('<head></head>', metaSanPham(sp, 'http://h'))).toContain('<title>Nike Air Force 1 White | BShoes</title>')
  })
})

describe('metaTrang / meta mọi trang (UC-AD-82)', () => {
  it('tiêu đề "<trang> | BShoes", og:type website, mô tả mặc định, URL tuyệt đối', async () => {
    const { metaTrang, danhSachThe, MO_TA_MAC_DINH } = await import('./seo')
    const m = metaTrang({ tieuDe: 'Giỏ hàng', duongDan: '/gio-hang' }, 'http://h:5173')
    expect(m).toMatchObject({ title: 'Giỏ hàng | BShoes', description: MO_TA_MAC_DINH, url: 'http://h:5173/gio-hang', robots: '' })
    const the = danhSachThe(m)
    expect(the.find(t => t.ten === 'og:type').noiDung).toBe('website')
    expect(the.some(t => t.ten === 'robots')).toBe(false)
  })
  it('trang quản trị → robots noindex; không tiêu đề → tên cửa hàng', async () => {
    const { metaTrang, danhSachThe } = await import('./seo')
    expect(danhSachThe(metaTrang({ tieuDe: 'Tổng quan', anTimKiem: true }, 'http://h')).find(t => t.ten === 'robots').noiDung).toBe('noindex, nofollow')
    expect(metaTrang({}, 'http://h').title).toBe('BShoes')
  })
  it('mọi route có tiêu đề', async () => {
    const { TRANG } = await import('./seo')
    for (const ten of ['gio-hang', 'dang-nhap', 'hoi-dap', 'dashboard', 'san-pham', 'hoa-don', 'tai-khoan']) expect(TRANG[ten]?.tieuDe).toBeTruthy()
  })
  it('chenVaoHtml bỏ meta mặc định (data-seo) của index.html, không để trùng description', async () => {
    const { chenVaoHtml, metaTrang } = await import('./seo')
    const html = '<head>\n    <title>Cũ</title>\n    <meta name="description" content="mặc định" data-seo />\n</head>'
    const kq = chenVaoHtml(html, metaTrang({ tieuDe: 'X' }, 'http://h'))
    expect(kq.match(/name="description"/g)).toHaveLength(1)
    expect(kq).not.toContain('mặc định')
  })
})
