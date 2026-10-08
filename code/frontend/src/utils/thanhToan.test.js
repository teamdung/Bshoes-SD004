import { describe, it, expect } from 'vitest'
import { tachThanhToan, trangThaiThanhToan } from './thanhToan'

describe('tachThanhToan — dòng thanh_toan_hoa_don gửi lên server', () => {
  it('tiền mặt ghi đúng số phải trả, không ghi tiền khách đưa (tiền thừa trả lại)', () => {
    expect(tachThanhToan('Tiền mặt', 450000, 500000)).toEqual([{ maPhuongThuc: 'CASH', soTien: 450000 }])
  })

  it('chuyển khoản / thẻ: một dòng đủ tiền', () => {
    expect(tachThanhToan('Chuyển khoản', 450000)).toEqual([{ maPhuongThuc: 'BANK', soTien: 450000 }])
    expect(tachThanhToan('Thẻ', 450000)).toEqual([{ maPhuongThuc: 'CARD', soTien: 450000 }])
  })

  it('kết hợp: tiền mặt khách đưa + chuyển khoản phần còn lại = 2 dòng', () => {
    expect(tachThanhToan('Tiền mặt + Chuyển khoản', 500000, 200000)).toEqual([
      { maPhuongThuc: 'CASH', soTien: 200000 },
      { maPhuongThuc: 'BANK', soTien: 300000 },
    ])
  })

  it('kết hợp nhưng trả hết bằng một bên thì bỏ dòng 0đ', () => {
    expect(tachThanhToan('Tiền mặt + Chuyển khoản', 500000, 0)).toEqual([{ maPhuongThuc: 'BANK', soTien: 500000 }])
    expect(tachThanhToan('Tiền mặt + Chuyển khoản', 500000, 900000)).toEqual([{ maPhuongThuc: 'CASH', soTien: 500000 }])
  })

  it('tổng các dòng luôn bằng số phải trả', () => {
    for (const [ht, dua] of [['Tiền mặt', 1e6], ['Thẻ', 0], ['Tiền mặt + Chuyển khoản', 123456]]) {
      const tong = tachThanhToan(ht, 777777, dua).reduce((s, d) => s + d.soTien, 0)
      expect(tong).toBe(777777)
    }
  })

  it('hóa đơn 0đ (giảm hết) không có dòng nào', () => {
    expect(tachThanhToan('Tiền mặt', 0)).toEqual([])
  })

  it('nhãn trạng thái dòng thanh toán', () => {
    expect([0, 1, 2, 3].map(trangThaiThanhToan)).toEqual(['Chờ thanh toán', 'Thành công', 'Thất bại', 'Hoàn tiền'])
  })
})
