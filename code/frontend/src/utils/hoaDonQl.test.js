import { describe, it, expect } from 'vitest'
import { loaiHoaDon, tenKhach, locHoaDon, tabTrangThai, csvHoaDon } from './hoaDonQl'

const r = (o) => ({ id: 1, ma: 'HD1', khach: 'Nguyễn An', soDienThoai: '0901111222', online: false, diaChi: null,
  ngayTao: '2026-11-18T03:00:00Z', tongTien: 500000, trangThaiCode: 3, trangThai: 'Hoàn thành', nhanVien: 'Lê Bình', maNhanVien: 'NV01', ...o })

describe('#187 quản lý hóa đơn', () => {
  it('loại hóa đơn + khách lẻ', () => {
    expect(loaiHoaDon(r()).label).toBe('Tại quầy')
    expect(loaiHoaDon(r({ diaChi: '1 Ba Đình, Hà Nội' })).label).toBe('Tại quầy - giao hàng')
    expect(loaiHoaDon(r({ online: true, diaChi: 'x' })).label).toBe('Online')
    expect(tenKhach(r({ khach: null }))).toBe('Khách lẻ')
  })
  it('lọc tìm / loại / ngày theo giờ VN', () => {
    const ds = [r(), r({ id: 2, ma: 'HD2', khach: null, soDienThoai: '0988', online: true, ngayTao: '2026-11-17T18:00:00Z' }),
      r({ id: 3, ma: 'HD3', diaChi: 'Hà Nội', ngayTao: '2026-11-16T10:00:00Z' })]
    const ids = l => locHoaDon(ds, l).map(x => x.id)
    expect(ids({ tuKhoa: 'hd2' })).toEqual([2])
    expect(ids({ tuKhoa: 'khách lẻ' })).toEqual([2])
    expect(ids({ tuKhoa: '0901' })).toEqual([1, 3])
    expect(ids({ loai: 'quay-giao' })).toEqual([3])
    expect(ids({ loai: 'online' })).toEqual([2])
    // 17/11 18:00 UTC = 18/11 01:00 giờ VN
    expect(ids({ tu: '2026-11-18', den: '2026-11-18' })).toEqual([1, 2])
    expect(ids({ den: '2026-11-17' })).toEqual([3])
    expect(ids({})).toEqual([1, 2, 3])
  })
  it('tab trạng thái có số đơn', () => {
    const t = tabTrangThai([r(), r({ id: 2, trangThaiCode: 0 }), r({ id: 3 })])
    expect(t[0]).toEqual({ value: '', label: 'Tất cả', so: 3 })
    expect(t.find(x => x.value === 3).so).toBe(2)
    expect(t.find(x => x.value === 4)).toEqual({ value: 4, label: 'Đã hủy', so: 0 })
    expect(t).toHaveLength(9)
  })
  it('CSV', () => {
    const c = csvHoaDon([r({ khach: '' })])
    expect(c.startsWith('﻿"STT"')).toBe(true)
    expect(c).toContain('"1","HD1","Lê Bình","NV01","Khách lẻ","0901111222","Tại quầy"')
    expect(c).toContain('"Hoàn thành"')
  })
})
