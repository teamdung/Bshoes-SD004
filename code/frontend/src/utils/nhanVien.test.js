import { describe, it, expect } from 'vitest'
import { loiNhanVien } from './nhanVien'

const hopLe = () => ({ ten: 'Trịnh Minh Hiếu', taiKhoan: 'hieu.tm', email: 'hieu@bshoes.vn', sdt: '0901234567', cccd: '001234567890', idVaiTro: 3, matKhau: 'abc123' })

describe('loiNhanVien', () => {
  it('form hợp lệ thì không lỗi; sửa mà để trống mật khẩu cũng được', () => {
    expect(loiNhanVien(hopLe())).toBe('')
    expect(loiNhanVien({ ...hopLe(), matKhau: '' })).toBe('')
  })

  it.each([
    ['ten', '  ', 'Nhập tên'],
    ['ten', 'Hiếu 123', 'chữ cái'],
    ['taiKhoan', '', 'Nhập tài khoản'],
    ['taiKhoan', 'hiếu', 'không dấu'],
    ['taiKhoan', 'ab', '3–50'],
    ['email', 'khong-phai-email', 'Email không hợp lệ'],
    ['sdt', '123', 'Số điện thoại không hợp lệ'],
    ['cccd', 'abc', 'CCCD'],
    ['idVaiTro', null, 'vai trò'],
    ['matKhau', '1', 'ít nhất 6'],
    ['matKhau', '      ', 'dấu cách'],
    ['matKhau', 'a'.repeat(73), 'quá dài'],
  ])('sửa: %s = %j bị chặn', (truong, giaTri, loi) => {
    expect(loiNhanVien({ ...hopLe(), [truong]: giaTri })).toContain(loi)
  })

  // #159: tạo mới — tài khoản + mật khẩu do hệ thống sinh, email bắt buộc
  it('tạo mới: không cần tài khoản / mật khẩu (tự sinh)', () => {
    expect(loiNhanVien({ ...hopLe(), taiKhoan: '', matKhau: '' }, { taoMoi: true })).toBe('')
    expect(loiNhanVien({ ...hopLe(), taiKhoan: 'hiếu có dấu', matKhau: '1' }, { taoMoi: true })).toBe('')
  })

  it('tạo mới: email bắt buộc; sửa nhân viên cũ thì email vẫn được để trống', () => {
    expect(loiNhanVien({ ...hopLe(), email: ' ' }, { taoMoi: true })).toBe('Nhập email nhân viên')
    expect(loiNhanVien({ ...hopLe(), email: 'sai' }, { taoMoi: true })).toContain('Email không hợp lệ')
    expect(loiNhanVien({ ...hopLe(), email: '' })).toBe('')
  })
})
