import { describe, it, expect } from 'vitest'
import { vnd, ngayGio, nhomSo, docSo, viTriSauSo } from './format'

// vnd() renders every money figure in the app — cart, POS, invoices, receipts,
// dashboard. A NaN or "undefined ₫" leaking through it is visible to customers.
describe('vnd', () => {
  it('groups thousands the Vietnamese way and appends the đồng sign', () => {
    expect(vnd(1500000)).toBe('1.500.000 ₫')
  })

  it('renders zero', () => {
    expect(vnd(0)).toBe('0 ₫')
  })

  it('renders null / undefined / NaN as 0 rather than leaking them to the screen', () => {
    expect(vnd(null)).toBe('0 ₫')
    expect(vnd(undefined)).toBe('0 ₫')
    expect(vnd(NaN)).toBe('0 ₫')
  })

  it('accepts a numeric string', () => {
    expect(vnd('250000')).toBe('250.000 ₫')
  })

  it('renders a negative amount with its sign', () => {
    expect(vnd(-50000)).toBe('-50.000 ₫')
  })
})

describe('ngayGio', () => {
  it('đổi Instant UTC sang giờ Việt Nam, không còn chuỗi ISO thô', () => {
    const s = ngayGio('2026-10-10T02:26:50.960Z')
    expect(s).toContain('09:26')
    expect(s).toContain('10/10/2026')
    expect(s).not.toContain('T02')
  })
  it('rỗng → chuỗi rỗng; không phải ngày → giữ nguyên', () => {
    expect(ngayGio(null)).toBe('')
    expect(ngayGio('')).toBe('')
    expect(ngayGio('không rõ')).toBe('không rõ')
  })
})

// #158: ô nhập tiền hiện dấu chấm khi gõ (2.000.000), v-model vẫn là số.
describe('nhomSo / docSo / viTriSauSo (#158)', () => {
  it('nhóm 3 chữ số bằng dấu chấm', () => {
    expect(nhomSo(2000000)).toBe('2.000.000')
    expect(nhomSo(3500000)).toBe('3.500.000')
    expect(nhomSo('250000')).toBe('250.000')
    expect(nhomSo(999)).toBe('999')
    expect(nhomSo(0)).toBe('0')
  })
  it('ô trống / không phải số → chuỗi rỗng', () => {
    expect(nhomSo('')).toBe('')
    expect(nhomSo(null)).toBe('')
    expect(nhomSo(undefined)).toBe('')
    expect(nhomSo('abc')).toBe('')
  })
  it('đọc chuỗi đã có dấu chấm / gõ lẫn chữ → số; trống → ""', () => {
    expect(docSo('2.000.000')).toBe(2000000)
    expect(docSo('3.5a00.000')).toBe(3500000)
    expect(docSo('000123')).toBe(123)
    expect(docSo('')).toBe('')
    expect(docSo('đ')).toBe('')
  })
  it('vị trí con trỏ sau n chữ số trong chuỗi đã định dạng', () => {
    expect(viTriSauSo('2.000.000', 0)).toBe(0)
    expect(viTriSauSo('2.000.000', 1)).toBe(1)
    expect(viTriSauSo('2.000.000', 2)).toBe(3)
    expect(viTriSauSo('2.000.000', 7)).toBe(9)
  })
})
