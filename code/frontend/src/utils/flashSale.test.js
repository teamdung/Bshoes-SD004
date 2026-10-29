import { describe, it, expect } from 'vitest'
import { demNguoc, nhanDemNguoc, trangThaiCt, conLaiMs, lechGio, tienDo, conMuaDuoc } from './flashSale'

describe('đồng hồ đếm ngược (UC-AD-55)', () => {
  it('tách ngày / giờ / phút / giây', () => {
    expect(demNguoc((2 * 86400 + 5 * 3600 + 3 * 60 + 9) * 1000)).toEqual({ ngay: 2, gio: 5, phut: 3, giay: 9 })
    expect(demNguoc(-5000)).toEqual({ ngay: 0, gio: 0, phut: 0, giay: 0 })
  })
  it('nhãn có ngày khi còn từ 1 ngày', () => {
    expect(nhanDemNguoc((5 * 3600 + 3 * 60 + 9) * 1000)).toBe('05:03:09')
    expect(nhanDemNguoc((86400 + 59) * 1000)).toBe('1 ngày 00:00:59')
    expect(nhanDemNguoc(999)).toBe('00:00:00')
  })
})

describe('trạng thái chương trình', () => {
  const ct = { batDau: '2026-10-29T10:00:00Z', ketThuc: '2026-10-29T12:00:00Z' }
  const t = s => Date.parse(`2026-10-29T${s}Z`)
  it('sắp chạy / đang chạy / đã hết', () => {
    expect(trangThaiCt(ct, t('09:59:59'))).toBe('sap')
    expect(trangThaiCt(ct, t('10:00:00'))).toBe('chay')
    expect(trangThaiCt(ct, t('11:59:59'))).toBe('chay')
    expect(trangThaiCt(ct, t('12:00:00'))).toBe('het')
  })
  it('còn lại tính tới mốc kế tiếp', () => {
    expect(conLaiMs(ct, t('09:00:00'))).toBe(3600 * 1000)
    expect(conLaiMs(ct, t('11:30:00'))).toBe(1800 * 1000)
    expect(conLaiMs(ct, t('13:00:00'))).toBe(0)
  })
  it('lệch giờ server', () => {
    expect(lechGio('2026-10-29T10:00:05Z', Date.parse('2026-10-29T10:00:00Z'))).toBe(5000)
    expect(lechGio('rác', 123)).toBe(0)
  })
})

describe('suất flash sale', () => {
  it('thanh tiến độ', () => {
    expect(tienDo(5, 20)).toBe(25)
    expect(tienDo(25, 20)).toBe(100)
    expect(tienDo(3, null)).toBeNull()
    expect(tienDo(0, 0)).toBe(100)
  })
  it('còn mua được khi còn suất và còn tồn', () => {
    expect(conMuaDuoc({ conLai: 2, ton: 1 })).toBe(true)
    expect(conMuaDuoc({ conLai: null, ton: 3 })).toBe(true)
    expect(conMuaDuoc({ conLai: 0, ton: 3 })).toBe(false)
    expect(conMuaDuoc({ conLai: 5, ton: 0 })).toBe(false)
  })
})
