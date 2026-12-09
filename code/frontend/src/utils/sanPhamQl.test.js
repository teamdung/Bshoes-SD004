import { describe, it, expect } from 'vitest'
import { rollup, khoangGia } from './sanPhamQl'

describe('rollup / khoangGia (màn quản lý sản phẩm)', () => {
  it('dùng số tổng hợp của server khi có', () => {
    const p = { soBienThe: 3, giaTu: 100000, giaDen: 200000, tongTon: 9, dangBan: true, bienThe: [] }
    expect(rollup(p)).toEqual({ soBienThe: 3, giaTu: 100000, giaDen: 200000, tongTon: 9, dangBan: true })
    expect(khoangGia(p)).toMatch(/100\.000.*–.*200\.000/)
  })
  it('dữ liệu demo không có tổng hợp → tự tính từ biến thể', () => {
    const p = { bienThe: [{ gia: 300000, ton: 2, trangThai: 1 }, { gia: 300000, ton: 0, trangThai: 2 }] }
    expect(rollup(p)).toMatchObject({ soBienThe: 2, giaTu: 300000, giaDen: 300000, tongTon: 2 })
    expect(khoangGia(p)).not.toContain('–')
  })
  it('chưa có biến thể', () => {
    expect(khoangGia({ bienThe: [] })).toBe('Chưa có biến thể')
    expect(rollup(null).soBienThe).toBe(0)
  })
})

describe('#170 bộ lọc danh sách sản phẩm', async () => {
  const { locSanPham, giaToiDa, timTheoMaQuet, csvSanPham } = await import('./sanPhamQl')
  const ds = [
    { id: 1, ma: 'SP001', ten: 'Nike Air', thuongHieu: 'Nike', loaiSP: 'Sneaker', soBienThe: 2, giaTu: 1000000, giaDen: 2000000, tongTon: 30, dangBan: true, bienThe: [{ ma: 'SPCT1-RED-40' }] },
    { id: 2, ma: 'SP002', ten: 'Adidas Run', thuongHieu: 'Adidas', loaiSP: 'Chạy bộ', soBienThe: 1, giaTu: 3000000, giaDen: 3000000, tongTon: 0, dangBan: false },
    { id: 3, ma: 'SP003', ten: 'Mới', thuongHieu: 'Nike', loaiSP: 'Sneaker', soBienThe: 0, giaTu: null, giaDen: null, tongTon: 0, dangBan: false },
    { id: 4, ma: 'SP004', ten: 'Boot', thuongHieu: 'Dr', loaiSP: 'Boot', soBienThe: 1, giaTu: 500000, giaDen: 500000, tongTon: 80, dangBan: true },
  ]
  const ids = loc => locSanPham(ds, loc).map(p => p.id)
  it('không lọc gì → đủ cả', () => expect(ids({ giaTu: 0, giaDen: 3000000, giaMax: 3000000 })).toEqual([1, 2, 3, 4]))
  it('từ khóa theo mã / tên, thương hiệu, loại', () => {
    expect(ids({ tuKhoa: 'sp002' })).toEqual([2])
    expect(ids({ tuKhoa: 'nike' })).toEqual([1])
    expect(ids({ thuongHieu: 'Nike' })).toEqual([1, 3])
    expect(ids({ loai: 'Sneaker', thuongHieu: 'Nike', tuKhoa: 'air' })).toEqual([1])
  })
  it('số lượng + trạng thái còn / hết hàng', () => {
    expect(ids({ soLuong: 'het' })).toEqual([2, 3])
    expect(ids({ soLuong: '11-50' })).toEqual([1])
    expect(ids({ soLuong: '>50' })).toEqual([4])
    expect(ids({ trangThai: 'con' })).toEqual([1, 4])
    expect(ids({ trangThai: 'het' })).toEqual([2, 3])
  })
  it('khoảng giá: giao nhau với khoảng giá biến thể; chưa có giá bị loại khi đang lọc giá', () => {
    expect(ids({ giaTu: 1500000, giaDen: 3000000, giaMax: 3000000 })).toEqual([1, 2])
    expect(ids({ giaTu: 0, giaDen: 800000, giaMax: 3000000 })).toEqual([4])
    expect(giaToiDa(ds)).toBe(3000000)
  })
  it('quét mã SP hoặc mã biến thể', () => {
    expect(timTheoMaQuet(ds, ' sp004 ').id).toBe(4)
    expect(timTheoMaQuet(ds, 'SPCT1-RED-40').id).toBe(1)
    expect(timTheoMaQuet(ds, 'KHONG')).toBeNull()
  })
  it('CSV: BOM, tiêu đề, trạng thái', () => {
    const s = csvSanPham(ds.slice(0, 2))
    expect(s.startsWith('﻿')).toBe(true)
    expect(s).toContain('"STT","Mã sản phẩm","Tên sản phẩm"')
    expect(s).toContain('"2","SP002","Adidas Run","Chạy bộ","Adidas","0"')
    expect(s).toContain('Hết hàng')
  })
})

describe('#265 lựa chọn ô lọc màn quản lý', async () => {
  const { luaChonLoc } = await import('./sanPhamQl')
  it('loại đang hoạt động chưa có sản phẩm vẫn có trong ô lọc', () => {
    expect(luaChonLoc(['Football', 'Badminton', 'Casual'], ['Football', 'Casual', 'Football'])).toEqual(['Badminton', 'Casual', 'Football'])
  })
  it('thuộc tính đã tắt nhưng sản phẩm còn dùng vẫn lọc được; bỏ rỗng / trùng', () => {
    expect(luaChonLoc(['Đen'], ['Trắng', '', null, 'Đen'])).toEqual(['Đen', 'Trắng'])
  })
  it('size xếp theo số', () => {
    expect(luaChonLoc(['40', '39', '41.5', '9'], [])).toEqual(['9', '39', '40', '41.5'])
  })
})
