import { describe, it, expect } from 'vitest'
import { tenKy, kyHienTai, kyTruoc, thamSoKy, thangInput, tuThangInput, phanTramSo, tienGon } from './thongKeKy'

describe('#229 thống kê theo kỳ', () => {
  it('kỳ hiện tại + nhãn', () => {
    const d = new Date(2026, 11, 1)
    expect(kyHienTai('THANG', d)).toEqual({ kieu: 'THANG', nam: 2026, thang: 12 })
    expect(kyHienTai('QUY', d)).toEqual({ kieu: 'QUY', nam: 2026, quy: 4 })
    expect(tenKy({ kieu: 'THANG', nam: 2026, thang: 4 })).toBe('tháng 04/2026')
    expect(tenKy({ kieu: 'QUY', nam: 2026, quy: 2 })).toBe('Q2/2026')
    expect(tenKy({ kieu: 'NAM', nam: 2026 })).toBe('năm 2026')
  })
  it('kỳ trước: qua năm khi ở tháng 1 / quý 1', () => {
    expect(kyTruoc({ kieu: 'THANG', nam: 2026, thang: 1 })).toEqual({ kieu: 'THANG', nam: 2025, thang: 12 })
    expect(kyTruoc({ kieu: 'QUY', nam: 2026, quy: 1 })).toEqual({ kieu: 'QUY', nam: 2025, quy: 4 })
    expect(kyTruoc({ kieu: 'QUY', nam: 2026, quy: 3 })).toEqual({ kieu: 'QUY', nam: 2026, quy: 2 })
    expect(kyTruoc({ kieu: 'NAM', nam: 2026 })).toEqual({ kieu: 'NAM', nam: 2025 })
  })
  it('tham số API + input tháng', () => {
    expect(thamSoKy({ kieu: 'QUY', nam: 2026, quy: 2, thang: 5 })).toEqual({ kieu: 'QUY', nam: 2026, thang: undefined, quy: 2 })
    expect(thangInput({ kieu: 'THANG', nam: 2026, thang: 4 })).toBe('2026-04')
    expect(tuThangInput('2026-04')).toEqual({ kieu: 'THANG', nam: 2026, thang: 4 })
    expect(tuThangInput('')).toBeNull()
  })
  it('% so sánh + rút gọn tiền', () => {
    expect(phanTramSo(150, 100)).toBe(50)
    expect(phanTramSo(50, 0)).toBeNull()
    expect(tienGon(25_000_000)).toBe('25tr')
    expect(tienGon(1_500_000_000)).toBe('1,5 tỷ')
    expect(tienGon(-2_500_000)).toBe('-2,5tr')
    expect(tienGon(0)).toBe('0')
  })
})
