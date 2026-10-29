import { describe, it, expect, vi } from 'vitest'
import { phaiTraCoShip, moTaNgayGiao, goiYMienPhi, taoBaoGiaShip } from './phiShip'

describe('phiShip — phí vận chuyển (UC-AD-39)', () => {
  it('phải trả = tạm tính − giảm giá + phí ship, giảm quá tạm tính không làm âm phần hàng', () => {
    expect(phaiTraCoShip(1500000, 100000, 30000)).toBe(1430000)
    expect(phaiTraCoShip(100000, 200000, 30000)).toBe(30000)
    expect(phaiTraCoShip('1500000', null, undefined)).toBe(1500000)
  })

  it('ngày giao dự kiến kèm thứ', () => {
    expect(moTaNgayGiao('2026-10-31')).toBe('Thứ Bảy, 31/10/2026')
    expect(moTaNgayGiao('2026-11-02')).toBe('Thứ Hai, 02/11/2026')
    expect(moTaNgayGiao(null)).toBe('')
  })

  it('gợi ý miễn phí ship', () => {
    expect(goiYMienPhi({ mienPhi: true, mienPhiTu: 3000000 }, 3000000)).toBe('Miễn phí vận chuyển (đơn từ 3.000.000 ₫)')
    expect(goiYMienPhi({ mienPhi: false, mienPhiTu: 3000000 }, 1500000)).toBe('Mua thêm 1.500.000 ₫ để được miễn phí vận chuyển')
    expect(goiYMienPhi({ mienPhi: false, mienPhiTu: null }, 1)).toBe('')
    expect(goiYMienPhi(null, 1)).toBe('')
  })

  it('đổi địa chỉ liên tục: chỉ gọi lần cuối, phản hồi cũ về muộn không ghi đè; địa chỉ rỗng → null', async () => {
    vi.useFakeTimers()
    const kq = []
    const goi = vi.fn(async (dc) => ({ dc }))
    const bao = taoBaoGiaShip(goi, v => kq.push(v), 400)
    bao('Cầu', 100); bao('Cầu Giấy', 100); bao('Cầu Giấy, Hà Nội', 100)
    await vi.advanceTimersByTimeAsync(500)
    expect(goi).toHaveBeenCalledTimes(1)
    expect(goi).toHaveBeenCalledWith('Cầu Giấy, Hà Nội', 100)
    expect(kq).toEqual([{ dc: 'Cầu Giấy, Hà Nội' }])
    bao('   ', 100)
    expect(kq.at(-1)).toBeNull()
    vi.useRealTimers()
  })
})
