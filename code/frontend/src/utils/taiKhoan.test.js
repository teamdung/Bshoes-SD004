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

  it('checks name length and characters, accepting Vietnamese', () => {
    expect(loiDangKy({ ...hopLe, ten: 'Nguyễn Thị Ánh Tuyết' })).toBe('')
    expect(loiDangKy({ ...hopLe, ten: "Đặng O'Neil-Trần" })).toBe('')
    expect(loiDangKy({ ...hopLe, ten: 'A'.repeat(101) })).toMatch(/tối đa 100/)
    expect(loiDangKy({ ...hopLe, ten: 'Nguyễn 123' })).toMatch(/chỉ gồm chữ cái/)
    expect(loiDangKy({ ...hopLe, ten: '<script>' })).toMatch(/chỉ gồm chữ cái/)
  })

  it('only takes Nam / Nữ as gender', () => {
    expect(loiDangKy({ ...hopLe, gioiTinh: 'Nữ' })).toBe('')
    expect(loiDangKy({ ...hopLe, gioiTinh: '' })).toBe('')
    expect(loiDangKy({ ...hopLe, gioiTinh: 'abc' })).toMatch(/Nam hoặc Nữ/)
  })

  it('rejects odd emails and over-long ones', () => {
    expect(loiDangKy({ ...hopLe, email: 'a@b.c' })).toBe('Email không hợp lệ')
    expect(loiDangKy({ ...hopLe, email: 'a..b@gmail.com' })).toBe('Email không hợp lệ')
    expect(loiDangKy({ ...hopLe, email: '.a@gmail.com' })).toBe('Email không hợp lệ')
    expect(loiDangKy({ ...hopLe, email: 'a'.repeat(95) + '@x.com' })).toMatch(/tối đa 100/)
    expect(loiDangKy({ ...hopLe, email: 'ten.ho+shop@mail.com.vn' })).toBe('')
  })

  it('only takes real Vietnamese phone prefixes', () => {
    expect(loiDangKy({ ...hopLe, sdt: '0381234567' })).toBe('')
    expect(loiDangKy({ ...hopLe, sdt: '02438123456' })).toBe('')
    expect(loiDangKy({ ...hopLe, sdt: '0000000000' })).toMatch(/Số điện thoại không hợp lệ/)
    expect(loiDangKy({ ...hopLe, sdt: '01234567890' })).toMatch(/Số điện thoại không hợp lệ/)
  })

  it('rejects a blank-only or over-72-byte password', () => {
    expect(loiDangKy({ ...hopLe, matKhau: '      ', nhapLai: '      ' })).toMatch(/dấu cách/)
    const dai = 'x'.repeat(73)
    expect(loiDangKy({ ...hopLe, matKhau: dai, nhapLai: dai })).toMatch(/quá dài/)
  })
})

describe('loiHoSo (UC-TK-03)', () => {
  it('keeps at least one login id', () => {
    expect(loiHoSo({ ten: 'An', email: '', sdt: '' })).toMatch(/email hoặc số điện thoại/)
    expect(loiHoSo({ ten: 'An', email: 'an@gmail.com', sdt: '' })).toBe('')
  })
})

describe('loiDoiMatKhau (UC-TK-03)', () => {
  it('UC-AD-62: tài khoản tạo bằng Google (chưa có mật khẩu) đặt mới không cần mật khẩu hiện tại', () => {
    expect(loiDoiMatKhau({ matKhauCu: '', matKhauMoi: 'matkhau2', nhapLai: 'matkhau2' }, false)).toBe('')
    expect(loiDoiMatKhau({ matKhauCu: '', matKhauMoi: 'matkhau2', nhapLai: 'khac1234' }, false)).not.toBe('')
  })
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
  const a = { diaChiThem: '12 Trần Thái Tông', phuong: 'Cầu Giấy', thanhPho: 'Hà Nội', maTinh: 1, maPhuong: 166 }

  it('needs street, and province + ward picked from the list (UC-AD-40)', () => {
    expect(loiDiaChi(a)).toBe('')
    expect(loiDiaChi({ ...a, diaChiThem: ' ' })).toBe('Nhập số nhà, tên đường')
    expect(loiDiaChi({ ...a, maTinh: null })).toBe('Chọn tỉnh / thành phố')
    expect(loiDiaChi({ ...a, maPhuong: null })).toBe('Chọn phường / xã')
    // địa chỉ cũ có tên nhưng chưa có mã: phải chọn lại
    expect(loiDiaChi({ diaChiThem: 'A', phuong: 'Cầu Giấy', thanhPho: 'Hà Nội' })).toBe('Chọn tỉnh / thành phố')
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
