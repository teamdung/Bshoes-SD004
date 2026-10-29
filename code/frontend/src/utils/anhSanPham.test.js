import { describe, it, expect } from 'vitest'
import { anhTheoMau, doiCho } from './anhSanPham'
import { BANG_SIZE, goiYSize, soEu, ghiChuHang, soVN } from './bangSize'

describe('anhTheoMau — bộ ảnh theo màu (UC-AD-47)', () => {
  const anh = [
    { url: '/chung1.png', mau: null },
    { url: '/den1.png', mau: 'Đen' },
    { url: '/trang1.png', mau: 'Trắng' },
    { url: '/den2.png', mau: 'Đen' },
    { url: '/chung2.png', mau: '' },
  ]
  it('ảnh riêng của màu trước, rồi ảnh chung', () => {
    expect(anhTheoMau(anh, 'Đen')).toEqual(['/den1.png', '/den2.png', '/chung1.png', '/chung2.png'])
  })
  it('màu không có ảnh riêng thì chỉ ảnh chung', () => {
    expect(anhTheoMau(anh, 'Đỏ')).toEqual(['/chung1.png', '/chung2.png'])
  })
  it('chỉ có ảnh theo màu, chưa chọn màu: hiện cả thư viện', () => {
    expect(anhTheoMau([{ url: '/a.png', mau: 'Đen' }, { url: '/b.png', mau: 'Trắng' }], null)).toEqual(['/a.png', '/b.png'])
  })
  it('sản phẩm cũ chưa có thư viện: dùng ảnh dự phòng (ảnh biến thể)', () => {
    expect(anhTheoMau([], 'Đen', ['/bien-the.png', null])).toEqual(['/bien-the.png'])
    expect(anhTheoMau(undefined, null, [undefined, '/dai-dien.png'])).toEqual(['/dai-dien.png'])
  })
  it('màu không có ảnh nào kể cả ảnh chung thì về ảnh dự phòng', () => {
    expect(anhTheoMau([{ url: '/den.png', mau: 'Đen' }], 'Đỏ', ['/do.png'])).toEqual(['/do.png'])
  })
  it('bỏ url trùng và mục rỗng', () => {
    expect(anhTheoMau([{ url: '/a.png' }, { url: '/a.png' }, { url: '' }, null], null)).toEqual(['/a.png'])
  })
})

describe('doiCho — sắp xếp ảnh trong màn quản trị', () => {
  it('đổi chỗ với ảnh bên cạnh', () => {
    expect(doiCho(['a', 'b', 'c'], 1, -1)).toEqual(['b', 'a', 'c'])
    expect(doiCho(['a', 'b', 'c'], 1, 1)).toEqual(['a', 'c', 'b'])
  })
  it('ngoài biên thì giữ nguyên và không sửa mảng gốc', () => {
    const goc = ['a', 'b']
    expect(doiCho(goc, 0, -1)).toEqual(['a', 'b'])
    expect(doiCho(goc, 1, 1)).toEqual(['a', 'b'])
    expect(doiCho(goc, 0, 1)).not.toBe(goc)
  })
})

describe('bảng quy đổi size', () => {
  it('bảng có đủ size 36–45, chiều dài tăng dần', () => {
    expect(BANG_SIZE.map(r => r.eu)).toEqual([36, 37, 38, 39, 40, 41, 42, 43, 44, 45])
    for (let i = 1; i < BANG_SIZE.length; i++) expect(BANG_SIZE[i].cm).toBeGreaterThan(BANG_SIZE[i - 1].cm)
  })
  it('gợi ý size nhỏ nhất vừa chân', () => {
    expect(goiYSize(25)).toBe(40)
    expect(goiYSize('25,2')).toBe(41)
    expect(goiYSize(22)).toBe(36)
  })
  it('chân quá dài hoặc số không hợp lệ thì null', () => {
    expect(goiYSize(29.5)).toBeNull()
    expect(goiYSize('abc')).toBeNull()
    expect(goiYSize('')).toBeNull()
    expect(goiYSize(-3)).toBeNull()
  })
  it('đọc size "42" và "Size 42"', () => {
    expect(soEu('42')).toBe(42)
    expect(soEu('Size 41')).toBe(41)
    expect(soEu('XS')).toBeNull()
  })
  it('ghi chú theo hãng, không phân biệt hoa thường', () => {
    expect(ghiChuHang('Converse')).toMatch(/giảm/)
    expect(ghiChuHang('NEW BALANCE')).toMatch(/đúng size/)
    expect(ghiChuHang('Hãng lạ')).toBe('')
  })
  it('số kiểu Việt Nam', () => {
    expect(soVN(3.5)).toBe('3,5')
  })
})
