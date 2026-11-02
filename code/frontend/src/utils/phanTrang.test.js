import { describe, it, expect } from 'vitest'
import { tongTrang, kepTrang, catTrang, khoangHienThi, dsNutTrang, docTrang } from './phanTrang'

const ds = Array.from({ length: 23 }, (_, i) => i + 1)

describe('phân trang (UC-AD-75)', () => {
  it('tổng trang, tối thiểu 1', () => {
    expect(tongTrang(23, 10)).toBe(3)
    expect(tongTrang(20, 10)).toBe(2)
    expect(tongTrang(0, 5)).toBe(1)
  })
  it('kẹp trang vào khoảng hợp lệ', () => {
    expect(kepTrang(9, 23, 10)).toBe(3)
    expect(kepTrang(0, 23, 10)).toBe(1)
    expect(kepTrang('abc', 23, 10)).toBe(1)
  })
  it('cắt đúng mục của trang; trang cuối thiếu mục', () => {
    expect(catTrang(ds, 1, 10)).toEqual([1, 2, 3, 4, 5, 6, 7, 8, 9, 10])
    expect(catTrang(ds, 3, 10)).toEqual([21, 22, 23])
    expect(catTrang(ds, 99, 5)).toEqual([21, 22, 23])
    expect(catTrang([], 1, 5)).toEqual([])
  })
  it('khoảng hiển thị', () => {
    expect(khoangHienThi(2, 23, 10)).toEqual({ tu: 11, den: 20, tong: 23 })
    expect(khoangHienThi(3, 23, 10)).toEqual({ tu: 21, den: 23, tong: 23 })
    expect(khoangHienThi(1, 0, 10)).toEqual({ tu: 0, den: 0, tong: 0 })
  })
  it('nút số trang có rút gọn "…"', () => {
    expect(dsNutTrang(1, 3)).toEqual([1, 2, 3])
    expect(dsNutTrang(6, 12)).toEqual([1, '…', 5, 6, 7, '…', 12])
    expect(dsNutTrang(1, 12)).toEqual([1, 2, '…', 12])
    expect(dsNutTrang(3, 12)).toEqual([1, 2, 3, 4, '…', 12])   // '…' chỉ thay 1 trang → hiện số
    expect(dsNutTrang(1, 1)).toEqual([1])
  })
  it('đọc ?trang= trên URL', () => {
    expect(docTrang('3')).toBe(3)
    expect(docTrang(['2'])).toBe(2)
    expect(docTrang('0')).toBe(1)
    expect(docTrang('-2')).toBe(1)
    expect(docTrang('1.5')).toBe(1)
    expect(docTrang(undefined)).toBe(1)
  })
})
