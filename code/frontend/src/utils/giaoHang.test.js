import { describe, it, expect } from 'vitest'
import { LY_DO_GIAO_THAT_BAI, loiGiaoThatBai, seChuyenHoanHang, homNay } from './giaoHang'

describe('giao hàng thất bại (#162)', () => {
  it('6 lý do cố định khớp backend', () => {
    expect(LY_DO_GIAO_THAT_BAI.map(x => x.value)).toEqual(
      ['KHONG_LIEN_LAC_DUOC', 'KHONG_NGHE_MAY', 'HEN_NGAY_KHAC', 'SAI_DIA_CHI', 'TU_CHOI_NHAN', 'KHAC'])
  })

  it('kiểm tra form: thiếu lý do, Khác không ghi chú, ghi chú quá dài, hẹn ngày đã qua', () => {
    expect(loiGiaoThatBai({ lyDo: '' }, '2026-11-16')).toBe('Chọn lý do giao thất bại.')
    expect(loiGiaoThatBai({ lyDo: 'KHAC', ghiChu: '  ' }, '2026-11-16')).toBe('Ghi rõ lý do khác.')
    expect(loiGiaoThatBai({ lyDo: 'KHAC', ghiChu: 'x'.repeat(256) }, '2026-11-16')).toContain('255')
    expect(loiGiaoThatBai({ lyDo: 'HEN_NGAY_KHAC', ngayHenGiaoLai: '2026-11-15' }, '2026-11-16')).toContain('trước hôm nay')
    expect(loiGiaoThatBai({ lyDo: 'HEN_NGAY_KHAC', ngayHenGiaoLai: '2026-11-16' }, '2026-11-16')).toBe('')
    expect(loiGiaoThatBai({ lyDo: 'KHONG_NGHE_MAY' }, '2026-11-16')).toBe('')
  })

  it('lần thất bại thứ 3 hoặc khách từ chối nhận → chuyển hoàn hàng', () => {
    expect(seChuyenHoanHang(0, 'KHONG_NGHE_MAY')).toBe(false)
    expect(seChuyenHoanHang(1, 'KHONG_NGHE_MAY')).toBe(false)
    expect(seChuyenHoanHang(2, 'KHONG_NGHE_MAY')).toBe(true)
    expect(seChuyenHoanHang(0, 'TU_CHOI_NHAN')).toBe(true)
  })

  it('homNay theo giờ máy, dạng yyyy-MM-dd', () => {
    expect(homNay(new Date(2026, 0, 5))).toBe('2026-01-05')
  })
})
