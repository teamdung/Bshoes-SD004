import { describe, it, expect } from 'vitest'
import { docYeuThich, ghiYeuThich, batTat, nhanSoNguoi, YEU_THICH_KEY } from './yeuThich'

function boNho(gt = {}) {
  const m = { ...gt }
  return { getItem: k => m[k] ?? null, setItem: (k, v) => { m[k] = v }, m }
}

describe('sản phẩm yêu thích (UC-AD-56)', () => {
  it('bấm tim: thêm lên đầu, bấm lại thì bỏ', () => {
    expect(batTat([], 3)).toEqual([3])
    expect(batTat([3, 1], 2)).toEqual([2, 3, 1])
    expect(batTat([2, 3, 1], 3)).toEqual([2, 1])
    expect(batTat(null, 5)).toEqual([5])
  })
  it('đọc / ghi trên máy, bỏ id hỏng và trùng', () => {
    const s = boNho({ [YEU_THICH_KEY]: JSON.stringify([4, '2', 4, null, 'x', -1]) })
    expect(docYeuThich(s)).toEqual([4, 2])
    ghiYeuThich([7, 8], s)
    expect(docYeuThich(s)).toEqual([7, 8])
    expect(docYeuThich(boNho({ [YEU_THICH_KEY]: '{hỏng' }))).toEqual([])
  })
  it('nhãn số người yêu thích', () => {
    expect(nhanSoNguoi(0)).toBe('')
    expect(nhanSoNguoi(5)).toBe('5 người yêu thích')
    expect(nhanSoNguoi(1250)).toBe('1,3 nghìn người yêu thích')
    expect(nhanSoNguoi(2000)).toBe('2 nghìn người yêu thích')
  })
})
