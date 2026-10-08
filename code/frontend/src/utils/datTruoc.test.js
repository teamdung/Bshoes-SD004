import { describe, it, expect } from 'vitest'
import { nhanDatTruoc, badgeDatTruoc, conMo, TRANG_THAI_CHON_DUOC } from './datTruoc'

describe('trạng thái đặt trước (CSDL mới 0–3)', () => {
  it('đặt nhãn theo mã', () => {
    expect(nhanDatTruoc(0)).toBe('Đang chờ')
    expect(nhanDatTruoc(1)).toBe('Đã thông báo')
    expect(nhanDatTruoc(2)).toBe('Đã chuyển đơn')
    expect(nhanDatTruoc(3)).toBe('Hủy')
    expect(nhanDatTruoc('Chờ hàng')).toBe('—')
  })

  it('badge theo mã', () => {
    expect(badgeDatTruoc(0)).toBe('b-wait')
    expect(badgeDatTruoc(9)).toBe('b-exp')
  })

  it('chỉ Đang chờ / Đã thông báo là còn mở', () => {
    expect([0, 1].every(conMo)).toBe(true)
    expect([2, 3].some(conMo)).toBe(false)
  })

  it('không cho tự chọn Đã chuyển đơn', () => {
    expect(TRANG_THAI_CHON_DUOC.map(x => x.value)).toEqual([0, 1, 3])
  })
})
