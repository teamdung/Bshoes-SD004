import { describe, it, expect } from 'vitest'
import { filterByCategory, filterByKeyword, filterByAttrs, uniqueValues, giaHienThi, phanTramGiam } from './catalog'

describe('filterByKeyword', () => {
  const products = [
    { ten: 'Giày thể thao Nike', brand: 'Nike', mauSize: 'Đen / 42' },
    { ten: 'Giày da Adidas', brand: 'Adidas', mauSize: 'Nâu / 40' },
    { ten: 'Sandal Puma', brand: 'Puma', mauSize: 'Trắng / 41' },
  ]

  it('returns everything for a blank or whitespace keyword', () => {
    expect(filterByKeyword(products, '')).toHaveLength(3)
    expect(filterByKeyword(products, '   ')).toHaveLength(3)
    expect(filterByKeyword(products, null)).toHaveLength(3)
  })

  it('matches the product name, case-insensitively', () => {
    expect(filterByKeyword(products, 'sandal')).toEqual([products[2]])
  })

  it('matches the brand', () => {
    expect(filterByKeyword(products, 'adidas')).toEqual([products[1]])
  })

  it('matches the màu/size label', () => {
    expect(filterByKeyword(products, '42')).toEqual([products[0]])
  })

  it('ignores Vietnamese diacritics both ways', () => {
    expect(filterByKeyword(products, 'giay')).toHaveLength(2)
    expect(filterByKeyword(products, 'Giày')).toHaveLength(2)
    expect(filterByKeyword(products, 'den')).toEqual([products[0]])
  })

  it('returns [] when nothing matches', () => {
    expect(filterByKeyword(products, 'zzz')).toEqual([])
  })
})

const products = [
  { id: 1, ten: 'Giay A', idLoaiSanPham: 1 },
  { id: 2, ten: 'Giay B', idLoaiSanPham: 2 },
  { id: 3, ten: 'Giay C', idLoaiSanPham: 1 },
  { id: 4, ten: 'Giay D', idLoaiSanPham: null },
]

describe('filterByCategory', () => {
  it('returns all products when catId is falsy (null/undefined/0)', () => {
    expect(filterByCategory(products, null)).toEqual(products)
    expect(filterByCategory(products, undefined)).toEqual(products)
    expect(filterByCategory(products, 0)).toEqual(products)
  })

  it('returns only products matching the given category id', () => {
    const result = filterByCategory(products, 1)
    expect(result).toEqual([
      { id: 1, ten: 'Giay A', idLoaiSanPham: 1 },
      { id: 3, ten: 'Giay C', idLoaiSanPham: 1 },
    ])
  })

  it('returns an empty array when no product matches the category id', () => {
    expect(filterByCategory(products, 999)).toEqual([])
  })
})

describe('filterByAttrs (UC-SP-02)', () => {
  const ds = [
    { ten: 'Nike Air', brand: 'Nike', mau: 'Đen', size: '42', gia: 500000 },
    { ten: 'Nike Run', brand: 'Nike', mau: 'Trắng', size: '40', gia: 900000 },
    { ten: 'Adidas Boost', brand: 'Adidas', mau: 'Đen', size: '40', gia: 1200000 },
  ]
  const ten = a => a.map(p => p.ten)

  it('không có điều kiện thì giữ nguyên', () => {
    expect(filterByAttrs(ds, {})).toHaveLength(3)
    expect(filterByAttrs(ds, { thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' })).toHaveLength(3)
  })

  it('lọc từng điều kiện', () => {
    expect(ten(filterByAttrs(ds, { thuongHieu: 'Nike' }))).toEqual(['Nike Air', 'Nike Run'])
    expect(ten(filterByAttrs(ds, { mau: 'Đen' }))).toEqual(['Nike Air', 'Adidas Boost'])
    expect(ten(filterByAttrs(ds, { size: 40 }))).toEqual(['Nike Run', 'Adidas Boost'])
  })

  it('khoảng giá tính cả hai đầu, nhận chuỗi từ ô nhập', () => {
    expect(ten(filterByAttrs(ds, { giaMin: '500000', giaMax: '900000' }))).toEqual(['Nike Air', 'Nike Run'])
    expect(ten(filterByAttrs(ds, { giaMin: 1000000 }))).toEqual(['Adidas Boost'])
    expect(filterByAttrs(ds, { giaMax: 'abc' })).toHaveLength(3)
  })

  it('kết hợp nhiều điều kiện và với tìm kiếm', () => {
    expect(ten(filterByAttrs(ds, { mau: 'Đen', size: '40' }))).toEqual(['Adidas Boost'])
    expect(ten(filterByAttrs(filterByKeyword(ds, 'nike'), { giaMax: 600000 }))).toEqual(['Nike Air'])
  })
})

describe('uniqueValues', () => {
  it('bỏ trùng, bỏ rỗng, size sắp theo số', () => {
    expect(uniqueValues([{ size: '42' }, { size: '40' }, { size: '42' }, { size: '' }, {}], 'size')).toEqual(['40', '42'])
    expect(uniqueValues([{ mau: 'Trắng' }, { mau: 'Đen' }], 'mau')).toEqual(['Đen', 'Trắng'])
  })
})

describe('giá sau giảm (UC-SP-05)', () => {
  it('giá hiển thị là giá sau giảm nếu có', () => {
    expect(giaHienThi({ gia: 1000, giaBan: 800 })).toBe(800)
    expect(giaHienThi({ gia: 1000 })).toBe(1000)
  })

  it('lọc khoảng giá theo giá sau giảm', () => {
    const ds = [{ ten: 'A', gia: 1000, giaBan: 800 }, { ten: 'B', gia: 900 }]
    expect(filterByAttrs(ds, { giaMax: 850 }).map(p => p.ten)).toEqual(['A'])
  })

  it('% giảm làm tròn, không giảm thì 0', () => {
    expect(phanTramGiam(2890000, 2601000)).toBe(10)
    expect(phanTramGiam(1000, 1000)).toBe(0)
    expect(phanTramGiam(1000, 1200)).toBe(0)
    expect(phanTramGiam(0, 0)).toBe(0)
  })
})
