import { describe, it, expect } from 'vitest'
import { toiDaDung, kepDiem, tienGiamDiem, tenLoaiDiem, phanTramLenHang } from './diemThuong'

const dt = {
  diem: 300, giaTriDiem: 1000, toiDaPhanTramDon: 50, maHang: 'BAC', hangKe: 'Vàng', chiTieu12Thang: 10000000,
  cacHang: [{ ma: 'DONG', ten: 'Đồng', tuChiTieu: 0 }, { ma: 'BAC', ten: 'Bạc', tuChiTieu: 5000000 }, { ma: 'VANG', ten: 'Vàng', tuChiTieu: 15000000 }],
}

describe('toiDaDung (UC-AD-60)', () => {
  it('is capped by points owned and by 50% of the goods', () => {
    expect(toiDaDung(1000000, dt)).toBe(300)          // 50% = 500 điểm nhưng chỉ có 300
    expect(toiDaDung(200000, dt)).toBe(100)           // 50% của 200.000 = 100 điểm
    expect(toiDaDung(0, dt)).toBe(0)
    expect(toiDaDung(1000000, null)).toBe(0)
  })
})

describe('kepDiem / tienGiamDiem (UC-AD-60)', () => {
  it('clamps typed points to 0…max and never goes negative', () => {
    expect(kepDiem('150', 100)).toBe(100)
    expect(kepDiem('-5', 100)).toBe(0)
    expect(kepDiem('abc', 100)).toBe(0)
    expect(kepDiem('12.7', 100)).toBe(12)
  })

  it('turns points into money', () => {
    expect(tienGiamDiem(250, dt)).toBe(250000)
  })
})

describe('tenLoaiDiem / phanTramLenHang (UC-AD-60)', () => {
  it('labels history rows in Vietnamese', () => {
    expect(tenLoaiDiem('TICH')).toBe('Tích điểm')
    expect(tenLoaiDiem('TRU_TICH')).toBe('Thu hồi điểm')
  })

  it('shows progress from the current tier to the next', () => {
    expect(phanTramLenHang(dt)).toBe(50)              // 10tr: giữa Bạc (5tr) và Vàng (15tr)
    expect(phanTramLenHang({ ...dt, hangKe: null })).toBe(100)
  })
})
