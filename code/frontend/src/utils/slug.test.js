import { describe, it, expect } from 'vitest'
import { taoSlug, duongDanSanPham, docThamSo, duongDanDanhMuc, timDanhMuc } from './slug'

describe('slug sản phẩm (UC-AD-63)', () => {
  it('tên không dấu + mã', () => {
    expect(taoSlug('Nike Air Force 1 White', 'SP001')).toBe('nike-air-force-1-white-sp001')
    expect(taoSlug('Giày Đá Bóng  Mercurial!!', 'SP5')).toBe('giay-da-bong-mercurial-sp5')
    expect(taoSlug('Asics Gel-Game FF', 'SP012')).toBe('asics-gel-game-ff-sp012')
  })
  it('tên rỗng chỉ còn mã; tên quá dài bị cắt', () => {
    expect(taoSlug('', 'SP7')).toBe('sp7')
    expect(taoSlug('a'.repeat(200), 'SP1').length).toBeLessThanOrEqual(84)
  })
  it('đường dẫn từ sản phẩm và từ biến thể storefront', () => {
    expect(duongDanSanPham({ id: 1, ten: 'Nike Air Force 1 White', ma: 'SP001' })).toBe('/san-pham/nike-air-force-1-white-sp001')
    expect(duongDanSanPham({ id: 5, idSanPham: 1, ten: 'Nike Air Force 1 White', ma: 'AF1-WHT-40', maSanPham: 'SP001' }))
      .toBe('/san-pham/nike-air-force-1-white-sp001')
  })
  it('thiếu mã thì về /san-pham/<id>; SKU của biến thể không bị nhầm là mã sản phẩm', () => {
    expect(duongDanSanPham({ id: 3, ten: 'X' })).toBe('/san-pham/3')
    expect(duongDanSanPham({ id: 9, idSanPham: 2, ten: 'X', ma: 'AF1-WHT-40' })).toBe('/san-pham/2')
    expect(duongDanSanPham(null)).toBe('/home')
  })
  it('đọc tham số: số, slug, sai', () => {
    expect(docThamSo('12')).toEqual({ id: 12 })
    expect(docThamSo('nike-air-force-1-white-sp001')).toEqual({ ma: 'SP001' })
    expect(docThamSo('sp15')).toEqual({ ma: 'SP15' })
    expect(docThamSo('nike-air-force')).toBeNull()
    expect(docThamSo('abc-sp')).toBeNull()
    expect(docThamSo('')).toBeNull()
  })
  it('đi một vòng: tạo slug rồi đọc lại đúng mã', () => {
    expect(docThamSo(taoSlug('Puma Deviate Nitro 3', 'SP014'))).toEqual({ ma: 'SP014' })
  })
})

describe('đường dẫn danh mục (UC-AD-73)', () => {
  it('tên danh mục → /home?danh-muc=<slug không dấu>; "Tất cả" → /home', () => {
    expect(duongDanDanhMuc('Tennis & Pickleball')).toEqual({ path: '/home', query: { 'danh-muc': 'tennis-pickleball' } })
    expect(duongDanDanhMuc('Giày chạy bộ')).toEqual({ path: '/home', query: { 'danh-muc': 'giay-chay-bo' } })
    expect(duongDanDanhMuc('')).toEqual({ path: '/home' })
    expect(duongDanDanhMuc(null)).toEqual({ path: '/home' })
  })
  it('tìm danh mục theo slug trên URL', () => {
    const ds = [{ id: 1, name: 'Sneaker' }, { id: 2, name: 'Tennis & Pickleball' }]
    expect(timDanhMuc(ds, 'tennis-pickleball').id).toBe(2)
    expect(timDanhMuc(ds, 'khong-co')).toBeNull()
    expect(timDanhMuc(ds, '')).toBeNull()
    expect(timDanhMuc([{ ten: 'Running' }], 'running', c => c.ten).ten).toBe('Running')
  })
})
