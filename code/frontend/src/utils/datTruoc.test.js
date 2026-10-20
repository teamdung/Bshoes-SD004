import { describe, it, expect } from 'vitest'
import { nhanDatTruoc, badgeDatTruoc, conMo, TRANG_THAI_CHON_DUOC, nhanCoc, tienCocToiThieu } from './datTruoc'

describe('trạng thái đặt trước (CSDL mới 0–3)', () => {
  it('đặt nhãn theo mã', () => {
    expect(nhanDatTruoc(0)).toBe('Chờ hàng về')
    expect(nhanDatTruoc(1)).toBe('Đã báo khách')
    expect(nhanDatTruoc(2)).toBe('Đã tạo đơn')
    expect(nhanDatTruoc(3)).toBe('Đã hủy')
    expect(nhanDatTruoc('Chờ hàng')).toBe('—')
  })

  it('badge theo mã', () => {
    expect(badgeDatTruoc(0)).toBe('b-wait')
    expect(badgeDatTruoc(9)).toBe('b-exp')
  })

  it('chỉ Chờ hàng về / Đã báo khách là còn mở', () => {
    expect([0, 1].every(conMo)).toBe(true)
    expect([2, 3].some(conMo)).toBe(false)
  })

  it('không cho tự chọn Đã tạo đơn', () => {
    expect(TRANG_THAI_CHON_DUOC.map(x => x.value)).toEqual([0, 1, 3])
  })
})

describe('tiền cọc đặt trước (UC-AD-31)', () => {
  it('15% làm tròn lên 1.000đ, giống DatCocRules', () => {
    expect(tienCocToiThieu(2990000)).toBe(449000)
    expect(tienCocToiThieu(900000)).toBe(135000)
    expect(tienCocToiThieu(4590000, 2)).toBe(1377000)
  })

  it('không có giá thì không cọc', () => {
    expect(tienCocToiThieu(0)).toBe(0)
    expect(tienCocToiThieu(undefined)).toBe(0)
  })

  it('nhãn trạng thái cọc', () => {
    expect(nhanCoc(0)).toBe('Chưa nhận cọc')
    expect(nhanCoc(1)).toBe('Đã nhận cọc')
    expect(nhanCoc(2)).toBe('Đã hoàn cọc')
  })
})
