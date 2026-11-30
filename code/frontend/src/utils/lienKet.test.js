import { describe, it, expect } from 'vitest'
import { luhn, loaiThe, dinhDangSoThe, dinhDangHetHan, tenIn, loiThemLienKet, moTaLienKet, dongChoThe } from './lienKet'

describe('#215 ngân hàng / thẻ liên kết', () => {
  const nov2026 = new Date(2026, 10, 30)

  it('Luhn + loại thẻ theo đầu số', () => {
    expect(luhn('4111111111111111')).toBe(true)
    expect(luhn('4111111111111112')).toBe(false)
    expect(loaiThe('4111 1111 1111 1111')).toBe('VISA')
    expect(loaiThe('5555555555554444')).toBe('MASTERCARD')
    expect(loaiThe('2221000000000009')).toBe('MASTERCARD')
    expect(loaiThe('3530111333300000')).toBe('JCB')
    expect(loaiThe('378282246310005')).toBeNull()
  })

  it('định dạng số thẻ / hạn / tên in', () => {
    expect(dinhDangSoThe('4111111111111111')).toBe('4111 1111 1111 1111')
    expect(dinhDangSoThe('41a11')).toBe('4111')
    expect(dinhDangHetHan('1228')).toBe('12/28')
    expect(dinhDangHetHan('1')).toBe('1')
    expect(tenIn('nguyễn văn đức')).toBe('NGUYEN VAN DUC')
  })

  it('loiThemLienKet', () => {
    const nh = { loai: 'NGAN_HANG', maNganHang: 'VCB', soTaiKhoan: '0011002345678', chuTaiKhoan: 'Nguyễn Văn A' }
    expect(loiThemLienKet(nh, nov2026)).toBeNull()
    expect(loiThemLienKet({ ...nh, maNganHang: '' }, nov2026)).toContain('Chọn ngân hàng')
    expect(loiThemLienKet({ ...nh, soTaiKhoan: '123' }, nov2026)).toContain('8–19')
    expect(loiThemLienKet({ ...nh, chuTaiKhoan: '' }, nov2026)).toContain('tên chủ')
    const the = { loai: 'THE', soTaiKhoan: '4111 1111 1111 1111', hetHan: '12/28', cvv: '123', chuTaiKhoan: 'Tran B' }
    expect(loiThemLienKet(the, nov2026)).toBeNull()
    expect(loiThemLienKet({ ...the, soTaiKhoan: '4111111111111112' }, nov2026)).toContain('Số thẻ không hợp lệ')
    expect(loiThemLienKet({ ...the, soTaiKhoan: '378282246310005' }, nov2026)).toContain('Visa')
    expect(loiThemLienKet({ ...the, hetHan: '10/26' }, nov2026)).toContain('hết hạn')
    expect(loiThemLienKet({ ...the, hetHan: '11/26' }, nov2026)).toBeNull()
    expect(loiThemLienKet({ ...the, hetHan: '13/28' }, nov2026)).toContain('MM/YY')
    expect(loiThemLienKet({ ...the, cvv: '12' }, nov2026)).toContain('CVV')
  })

  it('moTaLienKet + dongChoThe', () => {
    expect(moTaLienKet({ tenNganHang: 'Visa', soCuoi: '1111' })).toBe('Visa •••• 1111')
    expect(dongChoThe({ thanhToans: [{ trangThai: 0, maPhuongThuc: 'BANK' }] })).toBeNull()
    expect(dongChoThe({ thanhToans: [{ trangThai: 0, maPhuongThuc: 'CARD', id: 5 }] }).id).toBe(5)
    expect(dongChoThe({ thanhToans: [{ trangThai: 1, maPhuongThuc: 'CARD' }] })).toBeNull()
  })
})
