import { describe, it, expect } from 'vitest'
import { LOAI_THUOC_TINH, loaiTheoSlug, locThuocTinh, csvThuocTinh, docCsvThuocTinh } from './thuocTinh'
import { parseCsv } from './csv'
import { ATTR_TYPES } from '../api/catalog'

describe('#168 thuộc tính', () => {
  it('gồm Danh mục + đủ các loại thuộc tính cũ, slug không trùng', () => {
    const slug = LOAI_THUOC_TINH.map(l => l.slug)
    expect(new Set(slug).size).toBe(slug.length)
    expect(loaiTheoSlug('danh-muc').api).toBe('loai-san-pham')
    for (const t of ATTR_TYPES) expect(LOAI_THUOC_TINH.some(l => l.api === t.key), t.key).toBe(true)
    expect(loaiTheoSlug('khong-co')).toBeNull()
  })

  it('lọc theo mã / tên, mới nhất lên đầu', () => {
    const ds = [{ id: 1, ma: 'KC01', ten: '38' }, { id: 3, ma: 'KC03', ten: '40' }, { id: 2, ma: 'KC02', ten: '39' }]
    expect(locThuocTinh(ds, '').map(r => r.id)).toEqual([3, 2, 1])
    expect(locThuocTinh(ds, 'kc02').map(r => r.id)).toEqual([2])
    expect(locThuocTinh(ds, '40').map(r => r.id)).toEqual([3])
    expect(ds[0].id).toBe(1)   // không đổi mảng gốc
  })

  it('CSV có BOM, tiêu đề theo loại, trạng thái bằng chữ', () => {
    const s = csvThuocTinh([{ ma: 'TH1', ten: 'Nike "Air"', moTa: 'Mỹ', trangThai: false }], loaiTheoSlug('thuong-hieu'))
    expect(s.startsWith('﻿')).toBe(true)
    expect(s).toContain('"STT","Mã","Thương hiệu","Mô tả","Trạng thái"')
    expect(s).toContain('"1","TH1","Nike ""Air""","Mỹ","Ngừng hoạt động"')
    expect(csvThuocTinh([], loaiTheoSlug('kich-co'))).not.toContain('Mô tả')
  })
})

describe('#261 nhập CSV thuộc tính', () => {
  const mau = loaiTheoSlug('mau-sac')
  const dm = loaiTheoSlug('danh-muc')
  const ds = [{ id: 1, ma: 'MS01', ten: 'Đen', trangThai: true }, { id: 2, ma: 'MS02', ten: 'Trắng', trangThai: false }]

  it('xuất rồi nhập lại chính file đó: không thêm gì', () => {
    const r = docCsvThuocTinh(parseCsv(csvThuocTinh(ds, mau)), mau, ds)
    expect(r.loi).toBeNull()
    expect(r.them).toEqual([])
    expect(r.boQua).toBe(2)
  })

  it('thêm tên mới, bỏ tên trùng (hoa thường / khoảng trắng) và dòng lặp trong file', () => {
    const csv = '"Danh mục","Mô tả","Trạng thái"\r\n"Giày chạy bộ","Chạy","Hoạt động"\r\n" giày  CHẠY bộ ","",""\r\n"Sneaker","","Ngừng hoạt động"\r\n"","",""'
    const r = docCsvThuocTinh(parseCsv(csv), dm, [{ id: 9, ten: 'sneaker' }])
    expect(r.loi).toBeNull()
    expect(r.them).toEqual([{ id: null, ten: 'Giày chạy bộ', moTa: 'Chạy', trangThai: true }])
    expect(r.boQua).toBe(3)
  })

  it('file sai định dạng: báo lỗi, không nhập gì', () => {
    expect(docCsvThuocTinh(parseCsv('"abc","xyz"\r\n"1","2"'), dm, []).loi).toMatch(/không đúng mẫu/)
    expect(docCsvThuocTinh(parseCsv(''), dm, []).loi).toMatch(/rỗng/)
    expect(docCsvThuocTinh(parseCsv('{"json": true}'), dm, []).loi).toBeTruthy()
  })
})
