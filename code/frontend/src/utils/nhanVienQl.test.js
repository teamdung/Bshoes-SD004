import { describe, it, expect } from 'vitest'
import { viTat, locNhanVien, ghepDiaChi, tachDiaChi, docQrCccd, csvNhanVien } from './nhanVienQl'

const dvhc = [
  { ma: 1, ten: 'Thành phố Hà Nội', phuong: [{ ma: 4, ten: 'Phường Ba Đình' }, { ma: 5, ten: 'Phường Kim Liên' }] },
  { ma: 2, ten: 'Tỉnh Thanh Hóa', phuong: [{ ma: 9, ten: 'Xã Trung Sơn' }] },
]

describe('#182 nhân viên', () => {
  it('chữ viết tắt', () => {
    expect(viTat('Admin TBT')).toBe('AT')
    expect(viTat('Nguyễn Đình Dũng')).toBe('ND')
    expect(viTat('Hoa')).toBe('HO')
    expect(viTat('')).toBe('NV')
  })
  it('lọc theo từ khóa không dấu, chức vụ, trạng thái', () => {
    const ds = [
      { id: 1, ma: 'NV1', ten: 'Nguyễn Đình Dũng', email: 'dung@x.vn', sdt: '0911', idVaiTro: 1, trangThai: true },
      { id: 2, ma: 'NV2', ten: 'Lê Thu', email: 'thu@x.vn', sdt: '0922', idVaiTro: 3, trangThai: false },
    ]
    const ids = l => locNhanVien(ds, l).map(n => n.id)
    expect(ids({ tuKhoa: 'dung' })).toEqual([1])
    expect(ids({ tuKhoa: '0922' })).toEqual([2])
    expect(ids({ idVaiTro: '3' })).toEqual([2])
    expect(ids({ trangThai: 'lam' })).toEqual([1])
    expect(ids({ trangThai: 'nghi' })).toEqual([2])
    expect(ids({})).toEqual([1, 2])
  })
  it('ghép / tách địa chỉ theo danh mục; địa chỉ cũ không khớp → để nguyên ở ô đường', () => {
    expect(ghepDiaChi('1 Tây Sơn', 'Phường Kim Liên', 'Thành phố Hà Nội')).toBe('1 Tây Sơn, Phường Kim Liên, Thành phố Hà Nội')
    expect(ghepDiaChi('', null, 'Tỉnh Thanh Hóa')).toBe('Tỉnh Thanh Hóa')
    expect(tachDiaChi('1 Tây Sơn, Phường Kim Liên, Thành phố Hà Nội', dvhc)).toEqual({ maTinh: 1, maPhuong: 5, duong: '1 Tây Sơn' })
    expect(tachDiaChi('Hà Nội', dvhc)).toEqual({ maTinh: 1, maPhuong: null, duong: '' })
    expect(tachDiaChi('Số 3, Thôn 2, Xã Trung Sơn, Tỉnh Thanh Hóa', dvhc)).toEqual({ maTinh: 2, maPhuong: 9, duong: 'Số 3, Thôn 2' })
    expect(tachDiaChi('Bắc Ninh', dvhc)).toEqual({ maTinh: null, maPhuong: null, duong: 'Bắc Ninh' })
    expect(tachDiaChi('', dvhc)).toEqual({ maTinh: null, maPhuong: null, duong: '' })
  })
  it('đọc QR CCCD', () => {
    expect(docQrCccd('001095012345|123456789|Nguyễn Đình Dũng|10011995|Nam|Số 1, Phường Kim Liên, Thành phố Hà Nội|01012022'))
      .toEqual({ cccd: '001095012345', ten: 'Nguyễn Đình Dũng', ngaySinh: '1995-01-10', gioiTinh: 'Nam', diaChi: 'Số 1, Phường Kim Liên, Thành phố Hà Nội' })
    expect(docQrCccd('SPCT001-RED-40')).toBeNull()
    expect(docQrCccd('abc|x|y|z|w|v')).toBeNull()
  })
  it('CSV', () => {
    const s = csvNhanVien([{ ma: 'NV1', ten: 'A', email: 'a@x', sdt: '09', diaChi: 'HN', vaiTro: 'Admin', trangThai: false }])
    expect(s.startsWith('﻿')).toBe(true)
    expect(s).toContain('"1","NV1","A","a@x","09","HN","Admin","Đã nghỉ"')
  })
})
