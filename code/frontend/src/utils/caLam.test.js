import { describe, it, expect } from 'vitest'
import { tuanCua, thangCua, congNgay, ngayVN, tenThu, chongGio, tongMenhGia, loiCa, nhanPhien, csvCa, csvLich, csvPhien } from './caLam'

describe('#226 ca bán hàng — tiện ích', () => {
  it('tuần chứa một ngày: thứ 2 → CN (kể cả khi ngày là CN / qua tháng)', () => {
    expect(tuanCua('2026-12-02')).toEqual(['2026-11-30', '2026-12-01', '2026-12-02', '2026-12-03', '2026-12-04', '2026-12-05', '2026-12-06'])
    expect(tuanCua('2026-12-06')[0]).toBe('2026-11-30')
    expect(tuanCua('2026-11-30')[6]).toBe('2026-12-06')
  })
  it('tháng, cộng ngày, định dạng, thứ', () => {
    expect(thangCua('2026-02-10')).toHaveLength(28)
    expect(thangCua('2028-02-10')).toHaveLength(29)
    expect(congNgay('2026-12-31', 1)).toBe('2027-01-01')
    expect(ngayVN('2026-12-01')).toBe('01/12/2026')
    expect(tenThu('2026-12-06')).toBe('CN')
    expect(tenThu('2026-11-30')).toBe('Thứ 2')
  })
  it('chồng giờ: nửa mở — 08–12 và 12–16 không chồng', () => {
    expect(chongGio({ gioBatDau: '08:00', gioKetThuc: '12:00' }, { gioBatDau: '12:00', gioKetThuc: '16:00' })).toBe(false)
    expect(chongGio({ gioBatDau: '08:00', gioKetThuc: '17:00' }, { gioBatDau: '13:00', gioKetThuc: '17:00' })).toBe(true)
  })
  it('đếm mệnh giá', () => {
    expect(tongMenhGia({ 500000: 2, 10000: 3, 1000: '4' })).toBe(1034000)
    expect(tongMenhGia({ 200000: -1, 50000: 1.9 })).toBe(50000)
    expect(tongMenhGia(null)).toBe(0)
  })
  it('kiểm tra form ca', () => {
    expect(loiCa({ tenCa: ' ', gioBatDau: '08:00', gioKetThuc: '12:00' })).toMatch(/tên ca/)
    expect(loiCa({ tenCa: 'A', gioBatDau: '12:00', gioKetThuc: '08:00' })).toMatch(/sau giờ bắt đầu/)
    expect(loiCa({ tenCa: 'A', gioBatDau: '08:00', gioKetThuc: '12:00' })).toBeNull()
  })
  it('nhãn phiên ca', () => {
    expect(nhanPhien({ trangThai: 0, quaGio: true })).toMatch(/Quá giờ/)
    expect(nhanPhien({ trangThai: 2 })).toMatch(/chờ xác nhận/)
  })
  it('CSV có BOM, xuống dòng CRLF, thoát dấu nháy', () => {
    const c = csvCa([{ tenCa: 'Ca "A"', gioBatDau: '08:00', gioKetThuc: '12:00', moTa: '', trangThai: true }])
    expect(c.startsWith('﻿')).toBe(true)
    expect(c).toContain('\r\n')
    expect(c).toContain('"Ca ""A"""')
    expect(csvLich([{ ngayLam: '2026-12-01', maNhanVien: 'NV3', tenNhanVien: 'A', tenCa: 'Sáng', gioBatDau: '08:00', gioKetThuc: '12:00', trangThai: 'VANG' }]))
      .toContain('"Vắng"')
    expect(csvPhien([{ ngayLam: '2026-12-01', tenCa: 'Sáng', gioBatDau: '08:00', gioKetThuc: '12:00', trangThai: 1, doanhThu: 650000.4, chenhLech: 0 }]))
      .toContain('"650000"')
  })
})
