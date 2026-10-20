import { describe, it, expect } from 'vitest'
import { loiDangKy, loiHoSo, loiDoiMatKhau, loiDiaChi, dongDiaChi, loiServer, duongDanQuayLai } from './taiKhoan'

describe('duongDanQuayLai (UC-AD-27)', () => {
  it('returns to the page the customer came from', () => {
    expect(duongDanQuayLai('/san-pham/3')).toBe('/san-pham/3')
  })

  it('falls back to /tai-khoan when there is no redirect', () => {
    expect(duongDanQuayLai(undefined)).toBe('/tai-khoan')
  })

  it('never follows a redirect off the site', () => {
    expect(duongDanQuayLai('//evil.com')).toBe('/tai-khoan')
    expect(duongDanQuayLai('https://evil.com')).toBe('/tai-khoan')
  })
})

const hopLe = { ten: 'An', email: 'an@gmail.com', sdt: '0912345678', matKhau: 'matkhau1', nhapLai: 'matkhau1' }

describe('loiDangKy (UC-TK-01)', () => {
  it('accepts a complete form', () => {
    expect(loiDangKy(hopLe)).toBe('')
  })

  it('needs a name', () => {
    expect(loiDangKy({ ...hopLe, ten: '  ' })).toBe('Nhập họ tên')
  })

  it('needs email or phone, but not both', () => {
    expect(loiDangKy({ ...hopLe, email: '', sdt: '' })).toMatch(/email hoặc số điện thoại/)
    expect(loiDangKy({ ...hopLe, email: '' })).toBe('')
    expect(loiDangKy({ ...hopLe, sdt: '' })).toBe('')
  })

  it('rejects a malformed email or phone', () => {
    expect(loiDangKy({ ...hopLe, email: 'an@' })).toBe('Email không hợp lệ')
    expect(loiDangKy({ ...hopLe, sdt: '912345678' })).toMatch(/Số điện thoại không hợp lệ/)
    expect(loiDangKy({ ...hopLe, sdt: '09123' })).toMatch(/Số điện thoại không hợp lệ/)
  })

  it('needs a 6+ char password typed twice the same', () => {
    expect(loiDangKy({ ...hopLe, matKhau: '12345', nhapLai: '12345' })).toMatch(/ít nhất 6/)
    expect(loiDangKy({ ...hopLe, nhapLai: 'khac123' })).toBe('Mật khẩu nhập lại không khớp')
  })
})

describe('loiHoSo (UC-TK-03)', () => {
  it('keeps at least one login id', () => {
    expect(loiHoSo({ ten: 'An', email: '', sdt: '' })).toMatch(/email hoặc số điện thoại/)
    expect(loiHoSo({ ten: 'An', email: 'an@gmail.com', sdt: '' })).toBe('')
  })
})

describe('loiDoiMatKhau (UC-TK-03)', () => {
  it('requires the current password', () => {
    expect(loiDoiMatKhau({ matKhauCu: '', matKhauMoi: 'matkhau2', nhapLai: 'matkhau2' })).toBe('Nhập mật khẩu hiện tại')
  })

  it('requires a different, confirmed new password', () => {
    expect(loiDoiMatKhau({ matKhauCu: 'matkhau1', matKhauMoi: 'matkhau1', nhapLai: 'matkhau1' })).toMatch(/phải khác/)
    expect(loiDoiMatKhau({ matKhauCu: 'matkhau1', matKhauMoi: 'matkhau2', nhapLai: 'x' })).toMatch(/không khớp/)
    expect(loiDoiMatKhau({ matKhauCu: 'matkhau1', matKhauMoi: 'matkhau2', nhapLai: 'matkhau2' })).toBe('')
  })
})

describe('loiDiaChi / dongDiaChi (UC-TK-04)', () => {
  const a = { diaChiThem: '12 Trần Thái Tông', phuong: 'Cầu Giấy', thanhPho: 'Hà Nội' }

  it('needs street, ward and city', () => {
    expect(loiDiaChi(a)).toBe('')
    expect(loiDiaChi({ ...a, diaChiThem: ' ' })).toBe('Nhập số nhà, tên đường')
    expect(loiDiaChi({ ...a, phuong: '' })).toBe('Nhập phường / xã')
    expect(loiDiaChi({ ...a, thanhPho: null })).toBe('Nhập tỉnh / thành phố')
  })

  it('formats one line and skips blanks', () => {
    expect(dongDiaChi(a)).toBe('12 Trần Thái Tông, Cầu Giấy, Hà Nội')
    expect(dongDiaChi({ ...a, phuong: '' })).toBe('12 Trần Thái Tông, Hà Nội')
    expect(dongDiaChi(null)).toBe('')
  })
})

describe('loiServer', () => {
  it('prefers the server message', () => {
    expect(loiServer({ response: { data: { message: 'Email đã được sử dụng' } } })).toBe('Email đã được sử dụng')
    expect(loiServer(new Error('x'), 'Lỗi')).toBe('Lỗi')
  })
})
