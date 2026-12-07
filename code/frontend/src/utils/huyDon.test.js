import { describe, it, expect } from 'vitest'
import { khachHuyDuoc, loiHuy, daThanhToan, LY_DO_HUY } from './huyDon'

describe('khách tự hủy đơn (UC-AD-41)', () => {
  it('chỉ đơn online Chờ xác nhận', () => {
    expect(khachHuyDuoc({ online: true, trangThaiCode: 0 })).toBe(true)
    expect(khachHuyDuoc({ online: true, trangThaiCode: 1 })).toBe(false)
    // #196: đơn thiếu hàng — chờ khách chọn / đợi hàng về vẫn tự hủy được
    expect(khachHuyDuoc({ online: true, trangThaiCode: 10 })).toBe(true)
    expect(khachHuyDuoc({ online: true, trangThaiCode: 11 })).toBe(true)
    expect(khachHuyDuoc({ online: true, trangThaiCode: 2 })).toBe(false)
    expect(khachHuyDuoc({ online: false, trangThaiCode: 0 })).toBe(false)
    expect(khachHuyDuoc(null)).toBe(false)
  })
  it('kiểm tra lý do giống server', () => {
    expect(loiHuy('', '')).toMatch(/Chọn lý do/)
    expect(loiHuy('Tự bịa', '')).toMatch(/Chọn lý do/)
    expect(loiHuy('Khác', '  ')).toMatch(/Ghi rõ/)
    expect(loiHuy('Khác', 'x'.repeat(201))).toMatch(/200/)
    expect(loiHuy('Khác', 'Đặt trùng')).toBe('')
    expect(loiHuy(LY_DO_HUY[0], '')).toBe('')
  })
  it('số tiền đã thanh toán thành công', () => {
    expect(daThanhToan({ thanhToans: [{ trangThai: 1, soTien: 300000 }, { trangThai: 0, soTien: 999 }, { trangThai: 1, soTien: '200000' }] })).toBe(500000)
    expect(daThanhToan({})).toBe(0)
  })
})
