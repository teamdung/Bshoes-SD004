import { describe, it, expect } from 'vitest'
import { LY_DO_GIAO_THAT_BAI, loiGiaoThatBai, seChuyenHoanHang, homNay, tachDiaChi, loiCapNhatGiaoLai } from './giaoHang'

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

  // #163 UC-AD-97: khách tự cập nhật — giữ tỉnh / thành nên phí ship không đổi
  it('tách địa chỉ: phần cụ thể + tỉnh / thành (sau dấu phẩy cuối)', () => {
    expect(tachDiaChi('1 Tây Sơn, Phường Kim Liên, Thành phố Hà Nội')).toEqual({ cuThe: '1 Tây Sơn, Phường Kim Liên', tinh: 'Thành phố Hà Nội' })
    expect(tachDiaChi('Hà Nội')).toEqual({ cuThe: '', tinh: '' })
    expect(tachDiaChi(null)).toEqual({ cuThe: '', tinh: '' })
  })

  it('kiểm tra form khách cập nhật: SĐT sai, địa chỉ trống, ngày hẹn đã qua, không đổi gì', () => {
    const don = { soDienThoai: '0911630163', diaChi: '1 Tây Sơn, Phường Kim Liên, Thành phố Hà Nội' }
    const f = { soDienThoai: '0911630163', diaChiCuThe: '1 Tây Sơn, Phường Kim Liên', ngayHen: '' }
    expect(loiCapNhatGiaoLai(don, f, '2026-11-16')).toBe('Bạn chưa thay đổi thông tin nào.')
    expect(loiCapNhatGiaoLai(don, { ...f, soDienThoai: '123' }, '2026-11-16')).toBe('Số điện thoại không hợp lệ.')
    expect(loiCapNhatGiaoLai(don, { ...f, diaChiCuThe: '  ' }, '2026-11-16')).toBe('Nhập số nhà, tên đường, phường / xã.')
    expect(loiCapNhatGiaoLai(don, { ...f, ngayHen: '2026-11-15' }, '2026-11-16')).toContain('trước hôm nay')
    expect(loiCapNhatGiaoLai(don, { ...f, ngayHen: '2026-11-17' }, '2026-11-16')).toBe('')
    expect(loiCapNhatGiaoLai(don, { ...f, soDienThoai: '0912345678' }, '2026-11-16')).toBe('')
  })
})

describe('#174 hạn xác nhận COD', async () => {
  const { hanXacNhanCod } = await import('./giaoHang')
  const goc = Date.parse('2026-11-17T10:00:00Z')
  const sau = (gio) => new Date(goc + gio * 3600000).toISOString()
  it('còn nhiều giờ / sắp hết / dưới 1 giờ / quá hạn / không có hạn', () => {
    expect(hanXacNhanCod(sau(47.5), goc)).toEqual({ nhan: 'Còn 47 giờ để xác nhận', sapHet: false })
    expect(hanXacNhanCod(sau(5), goc)).toEqual({ nhan: 'Còn 5 giờ để xác nhận', sapHet: true })
    expect(hanXacNhanCod(sau(0.25), goc)).toEqual({ nhan: 'Còn 15 phút để xác nhận', sapHet: true })
    expect(hanXacNhanCod(sau(-1), goc)).toEqual({ nhan: 'Quá hạn xác nhận', sapHet: true })
    expect(hanXacNhanCod(null)).toBeNull()
  })
})
