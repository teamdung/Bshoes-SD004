import { describe, it, expect } from 'vitest'
import { boDau, locTheoTen } from './diaChiHanhChinh'

const PHUONG = [
  { ma: 4, ten: 'Phường Ba Đình' },
  { ma: 166, ten: 'Phường Cầu Giấy' },
  { ma: 167, ten: 'Phường Nghĩa Đô' },
  { ma: 9, ten: 'Phường Đống Đa' },
  { ma: 300, ten: 'Xã Ba Vì' },
]

describe('boDau (UC-AD-40)', () => {
  it('strips Vietnamese marks, đ, case and extra spaces', () => {
    expect(boDau('  Phường  Đống Đa ')).toBe('phuong dong da')
    expect(boDau('Thành phố Hồ Chí Minh')).toBe('thanh pho ho chi minh')
    expect(boDau(null)).toBe('')
  })
})

describe('locTheoTen (UC-AD-40)', () => {
  it('finds names typed without diacritics', () => {
    expect(locTheoTen(PHUONG, 'cau giay').map(p => p.ma)).toEqual([166])
    expect(locTheoTen(PHUONG, 'dong da').map(p => p.ma)).toEqual([9])
  })

  it('needs every typed word, in any order', () => {
    expect(locTheoTen(PHUONG, 'giay cau').map(p => p.ma)).toEqual([166])
    expect(locTheoTen(PHUONG, 'ba xyz')).toEqual([])
  })

  it('puts names that start with the query (after Phường / Xã) first', () => {
    expect(locTheoTen(PHUONG, 'ba').map(p => p.ma)).toEqual([4, 300])
    expect(locTheoTen(PHUONG, 'Ba Vì').map(p => p.ma)).toEqual([300])
  })

  it('returns the list (capped) when nothing is typed', () => {
    expect(locTheoTen(PHUONG, '')).toHaveLength(5)
    expect(locTheoTen(PHUONG, '  ', 2)).toHaveLength(2)
  })
})
