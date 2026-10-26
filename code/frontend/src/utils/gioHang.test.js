import { describe, it, expect } from 'vitest'
import { kepSoLuong, xepPhieu, phieuTotNhat, locDonTheoTrangThai, demTheoTrangThai } from './gioHang'

describe('kepSoLuong — số lượng gõ tay', () => {
  it('giữ số hợp lệ', () => {
    expect(kepSoLuong('3', 10)).toEqual({ soLuong: 3, message: '' })
  })
  it('rỗng, chữ, 0, số âm về 1 kèm thông báo', () => {
    for (const v of ['', 'abc', '0', '-2', null]) {
      const r = kepSoLuong(v, 10)
      expect(r.soLuong).toBe(1)
      expect(r.message).not.toBe('')
    }
  })
  it('vượt tồn thì kẹp về tồn', () => {
    expect(kepSoLuong('99', 5)).toEqual({ soLuong: 5, message: 'Chỉ còn 5 sản phẩm trong kho.' })
  })
  it('số lẻ làm tròn xuống, không có tồn thì không giới hạn', () => {
    expect(kepSoLuong('2.7', null).soLuong).toBe(2)
    expect(kepSoLuong('500', undefined).soLuong).toBe(500)
  })
})

describe('xepPhieu — mã tốt nhất lên đầu', () => {
  const ds = [
    { ma: 'HET', conHieuLuc: false, loai: 1, giaTri: 999999 },
    { ma: 'P10', conHieuLuc: true, loai: 0, giaTri: 10 },                 // 10% của 1tr = 100k
    { ma: 'F50', conHieuLuc: true, loai: 1, giaTri: 50000 },
    { ma: 'F300', conHieuLuc: true, loai: 1, giaTri: 300000, donToiThieu: 2000000 }, // chưa đủ đơn
  ]
  it('xếp theo tiền giảm thực tế, mã hết hiệu lực xuống cuối', () => {
    expect(xepPhieu(ds, 1000000).map(p => p.ma)).toEqual(['P10', 'F50', 'F300', 'HET'])
  })
  it('ghi số tiền còn thiếu khi chưa đủ đơn tối thiểu', () => {
    const f300 = xepPhieu(ds, 1000000).find(p => p.ma === 'F300')
    expect(f300.tienGiam).toBe(0)
    expect(f300.thieu).toBe(1000000)
  })
  it('đủ đơn thì mã lớn lên đầu', () => {
    expect(phieuTotNhat(ds, 2000000).ma).toBe('F300')
  })
  it('không mã nào giảm được thì không có mã tốt nhất', () => {
    expect(phieuTotNhat([ds[0]], 1000000)).toBeNull()
    expect(phieuTotNhat([], 1000000)).toBeNull()
  })
})

describe('lọc đơn của khách theo trạng thái', () => {
  const dons = [{ trangThaiCode: 0 }, { trangThaiCode: 2 }, { trangThaiCode: 2 }, { trangThaiCode: 4 }]
  it('null là tất cả', () => {
    expect(locDonTheoTrangThai(dons, null)).toHaveLength(4)
  })
  it('lọc đúng mã, kể cả mã 0', () => {
    expect(locDonTheoTrangThai(dons, 2)).toHaveLength(2)
    expect(locDonTheoTrangThai(dons, 0)).toHaveLength(1)
  })
  it('đếm theo trạng thái', () => {
    expect(demTheoTrangThai(dons)).toEqual({ tatCa: 4, 0: 1, 2: 2, 4: 1 })
  })
})
