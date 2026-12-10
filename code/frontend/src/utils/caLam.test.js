import { describe, it, expect } from 'vitest'
import { tuanCua, thangCua, congNgay, ngayVN, tenThu, chongGio, tongMenhGia, loiCa, csvCa, csvLich, gioPhut, loiPhieu, nhanCaBanHang, csvChamCong, csvCaBanHang, gioVN } from './caLam'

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
  // #253
  it('giờ làm: phút → giờ phút', () => {
    expect(gioPhut(0)).toBe('0 giờ')
    expect(gioPhut(45)).toBe('45 phút')
    expect(gioPhut(480)).toBe('8 giờ')
    expect(gioPhut(217)).toBe('3 giờ 37 phút')
    expect(gioPhut(null)).toBe('0 giờ')
    expect(gioVN('2026-12-01T01:03:00Z')).toBe('08:03')
    expect(gioVN(null)).toBe('')
  })
  it('kiểm tra phiếu thu chi', () => {
    expect(loiPhieu({ soTien: 1000, hinhThuc: 'TIEN_MAT' })).toMatch(/loại/)
    expect(loiPhieu({ idLoai: 1, soTien: 0, hinhThuc: 'TIEN_MAT' })).toMatch(/lớn hơn 0/)
    expect(loiPhieu({ idLoai: 1, soTien: 10.5, hinhThuc: 'TIEN_MAT' })).toMatch(/số nguyên/)
    expect(loiPhieu({ idLoai: 1, soTien: 1000, hinhThuc: 'THE' })).toMatch(/chuyển khoản/)
    expect(loiPhieu({ idLoai: 1, soTien: '150000', hinhThuc: 'CHUYEN_KHOAN' })).toBeNull()
  })
  it('nhãn ca bán hàng', () => {
    expect(nhanCaBanHang({ trangThai: 0 })).toBe('Đang mở')
    expect(nhanCaBanHang({ trangThai: 1, chenhLech: 0 })).toBe('Đã chốt')
    expect(nhanCaBanHang({ trangThai: 1, chenhLech: -50000 })).toMatch(/lệch/)
  })
  it('CSV có BOM, xuống dòng CRLF, thoát dấu nháy', () => {
    const c = csvCa([{ tenCa: 'Ca "A"', gioBatDau: '08:00', gioKetThuc: '12:00', moTa: '', trangThai: true }])
    expect(c.startsWith('﻿')).toBe(true)
    expect(c).toContain('\r\n')
    expect(c).toContain('"Ca ""A"""')
    expect(csvLich([{ ngayLam: '2026-12-01', maNhanVien: 'NV3', tenNhanVien: 'A', tenCa: 'Sáng', gioBatDau: '08:00', gioKetThuc: '12:00', trangThai: 'VANG' }]))
      .toContain('"Vắng"')
    expect(csvChamCong([{ maNhanVien: 'NV3', tenNhanVien: 'A', soCaXep: 2, soCaLam: 1, soVang: 1, soMuon: 0, soVeSom: 0, soChuaRa: 0, phutLich: 480, phutLam: 210 }]))
      .toContain('"3 giờ 30 phút"')
    expect(csvCaBanHang([{ maCa: 'CBH261201-01', trangThai: 1, doanhThu: 650000.4, chenhLech: 0, soDon: 2 }]))
      .toContain('"650000"')
  })
})

describe('#272 ca gãy (2 khoảng giờ)', async () => {
  const { khungGio, gioCacKhoang, loiCa } = await import('./caLam')
  it('khung giờ hiển thị 1 / 2 khoảng', () => {
    expect(khungGio({ gioBatDau: '08:00', gioKetThuc: '12:00' })).toBe('08:00–12:00')
    expect(khungGio({ gioBatDau: '08:00', gioKetThuc: '12:00', gioBatDau2: '17:00', gioKetThuc2: '21:00' })).toBe('08:00–12:00, 17:00–21:00')
    expect(khungGio({ khungGio: 'sẵn' })).toBe('sẵn')
  })
  it('giờ vào / ra từng khoảng; khoảng chưa chấm hiện —', () => {
    const l = { khoang: [{ gioVao: '2030-06-03T00:58:00Z' }, { gioVao: null }] }
    expect(gioCacKhoang(l, 'gioVao')).toBe('07:58 · —')
    expect(gioCacKhoang({ khoang: [{}, {}] }, 'gioRa')).toBe('')
    expect(gioCacKhoang({ gioVao: '2030-06-03T01:00:00Z', khoang: [{}] }, 'gioVao')).toBe('08:00')
  })
  it('form ca gãy: khoảng 2 phải sau khoảng 1 và có giờ kết thúc sau giờ bắt đầu', () => {
    const f = { tenCa: 'Gãy', gioBatDau: '08:00', gioKetThuc: '12:00', caGay: true, gioBatDau2: '17:00', gioKetThuc2: '21:00' }
    expect(loiCa(f)).toBeNull()
    expect(loiCa({ ...f, gioBatDau2: '11:00' })).toMatch(/sau khi khoảng 1 kết thúc/)
    expect(loiCa({ ...f, gioKetThuc2: '16:00' })).toMatch(/khoảng 2/)
    expect(loiCa({ ...f, caGay: false, gioBatDau2: '' })).toBeNull()
  })
})
