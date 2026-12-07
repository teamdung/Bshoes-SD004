import { describe, it, expect } from 'vitest'
import { toiDaDung, kepDiem, tienGiamDiem, tenLoaiDiem, phanTramLenHang } from './diemThuong'

const dt = {
  diem: 300, giaTriDiem: 1000, toiDaPhanTramDon: 50, maHang: 'BAC', hangKe: 'Vàng', chiTieu12Thang: 10000000,
  cacHang: [{ ma: 'DONG', ten: 'Đồng', tuChiTieu: 0 }, { ma: 'BAC', ten: 'Bạc', tuChiTieu: 5000000 }, { ma: 'VANG', ten: 'Vàng', tuChiTieu: 15000000 }],
}

describe('toiDaDung (UC-AD-60)', () => {
  it('is capped by points owned and by 50% of the goods', () => {
    expect(toiDaDung(1000000, dt)).toBe(300)          // 50% = 500 điểm nhưng chỉ có 300
    expect(toiDaDung(200000, dt)).toBe(100)           // 50% của 200.000 = 100 điểm
    expect(toiDaDung(0, dt)).toBe(0)
    expect(toiDaDung(1000000, null)).toBe(0)
  })
})

describe('kepDiem / tienGiamDiem (UC-AD-60)', () => {
  it('clamps typed points to 0…max and never goes negative', () => {
    expect(kepDiem('150', 100)).toBe(100)
    expect(kepDiem('-5', 100)).toBe(0)
    expect(kepDiem('abc', 100)).toBe(0)
    expect(kepDiem('12.7', 100)).toBe(12)
  })

  it('turns points into money', () => {
    expect(tienGiamDiem(250, dt)).toBe(250000)
  })
})

describe('tenLoaiDiem / phanTramLenHang (UC-AD-60)', () => {
  it('labels history rows in Vietnamese', () => {
    expect(tenLoaiDiem('TICH')).toBe('Tích điểm')
    expect(tenLoaiDiem('TRU_TICH')).toBe('Thu hồi điểm')
  })

  it('shows progress from the current tier to the next', () => {
    expect(phanTramLenHang(dt)).toBe(50)              // 10tr: giữa Bạc (5tr) và Vàng (15tr)
    expect(phanTramLenHang({ ...dt, hangKe: null })).toBe(100)
  })
})

import { tenLoaiDiem as tenLoai221, soNgayConLai, phanTramDoi, csvThanhVien, loiCauHinhDiem, LOAI_DIEM } from './diemThuong'

describe('#221 quản lý điểm thưởng', () => {
  it('tên loại mới + danh sách loại', () => {
    expect(tenLoai221('DIEU_CHINH')).toBe('Điều chỉnh')
    expect(tenLoai221('SINH_NHAT')).toBe('Quà sinh nhật')
    expect(tenLoai221('HET_HAN')).toBe('Hết hạn')
    expect(LOAI_DIEM).toContain('HET_HAN')
  })

  it('soNgayConLai + phanTramDoi', () => {
    const now = new Date('2026-11-30T00:00:00Z')
    expect(soNgayConLai(null, now)).toBeNull()
    expect(soNgayConLai('2026-12-15T00:00:00Z', now)).toBe(15)
    expect(soNgayConLai('2026-11-29T00:00:00Z', now)).toBe(-1)
    expect(phanTramDoi(150, 100)).toBe(50)
    expect(phanTramDoi(50, 100)).toBe(-50)
    expect(phanTramDoi(10, 0)).toBeNull()
  })

  it('csvThanhVien có BOM, tiêu đề và dòng', () => {
    const csv = csvThanhVien([{ ma: 'KH1', ten: 'A "B"', soDienThoai: '09', email: 'a@x', tenHang: 'Vàng', chiTieu12Thang: 1.5e7, diem: 10, hangKe: null, conThieuLenHang: 0, hanDiem: null }])
    expect(csv.startsWith('﻿"STT"')).toBe(true)
    expect(csv).toContain('"A ""B"""')
    expect(csv.split('\r\n')).toHaveLength(2)
  })

  it('loiCauHinhDiem', () => {
    const c = { phanTramTich: 1, giaTriDiem: 1000, toiDaPhanTramDon: 50, nguongBac: 5e6, nguongVang: 1.5e7, heSoDong: 1, heSoBac: 1.5, heSoVang: 2, thangHetHan: 12, ngayBaoTruoc: 30 }
    expect(loiCauHinhDiem(c)).toBeNull()
    expect(loiCauHinhDiem({ ...c, nguongVang: 5e6 })).toContain('Vàng')
    expect(loiCauHinhDiem({ ...c, heSoBac: 0.5 })).toContain('Hệ số')
    expect(loiCauHinhDiem({ ...c, thangHetHan: 0 })).toContain('Thời hạn')
  })
})
