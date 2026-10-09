import { describe, it, expect } from 'vitest'
import { locTonKho, tonKhoXlsHtml } from './tonKho'

const rows = [
  { sku: 'AJ1-BLK-41', tenSanPham: 'Nike Air Jordan 1', mauSac: 'Đen', kichCo: '41', soLuongTon: 3, daBan30Ngay: 2, donGia: 4290000, giaTriTon: 12870000, sapHet: true },
  { sku: 'DUNK-42', tenSanPham: 'Nike Dunk Low Panda', mauSac: 'Đen', kichCo: '42', soLuongTon: 10, daBan30Ngay: 0, donGia: 3190000, giaTriTon: 31900000, sapHet: false },
]

describe('locTonKho', () => {
  it('không lọc thì trả đủ', () => {
    expect(locTonKho(rows)).toHaveLength(2)
  })
  it('chỉ sắp hết', () => {
    expect(locTonKho(rows, { chiSapHet: true }).map(r => r.sku)).toEqual(['AJ1-BLK-41'])
  })
  it('tìm theo SKU / tên / size, không phân biệt hoa thường', () => {
    expect(locTonKho(rows, { keyword: 'dunk' }).map(r => r.sku)).toEqual(['DUNK-42'])
    expect(locTonKho(rows, { keyword: '41' }).map(r => r.sku)).toEqual(['AJ1-BLK-41'])
  })
})

describe('tonKhoXlsHtml', () => {
  it('có đủ dòng và đánh dấu sắp hết', () => {
    const html = tonKhoXlsHtml(rows, 5)
    expect((html.match(/<tr>/g) || []).length).toBe(3)
    expect(html).toContain('Sắp hết')
    expect(html).toContain('ngưỡng sắp hết: 5')
  })
  it('thoát ký tự HTML trong tên sản phẩm', () => {
    expect(tonKhoXlsHtml([{ tenSanPham: 'A<b>' }], 5)).toContain('A&lt;b&gt;')
  })
})
