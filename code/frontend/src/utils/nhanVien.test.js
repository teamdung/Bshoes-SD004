import { describe, it, expect } from 'vitest'
import { loiNhanVien } from './nhanVien'

const hopLe = () => ({ ten: 'Trịnh Minh Hiếu', taiKhoan: 'hieu.tm', email: 'hieu@bshoes.vn', sdt: '0901234567', cccd: '001234567890', idVaiTro: 3, matKhau: 'abc123' })

describe('loiNhanVien', () => {
  it('form hợp lệ thì không lỗi; sửa mà để trống mật khẩu cũng được', () => {
    expect(loiNhanVien(hopLe(), { batBuocMatKhau: true })).toBe('')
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
  ])('%s = %j bị chặn', (truong, giaTri, loi) => {
    expect(loiNhanVien({ ...hopLe(), [truong]: giaTri }, { batBuocMatKhau: true })).toContain(loi)
  })

  it('tạo mới thì bắt buộc mật khẩu', () => {
    expect(loiNhanVien({ ...hopLe(), matKhau: '' }, { batBuocMatKhau: true })).toContain('Nhập mật khẩu')
  })
})
