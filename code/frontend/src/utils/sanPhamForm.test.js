import { describe, it, expect } from 'vitest'
import { taoBienThe, nhomTheoMau, apDung, loiSanPham, dtoBienTheMoi, anhCuaMau, ganAnhMau, THUOC_TINH_SP } from './sanPhamForm'
import { traiPhang, locBienThe, nhanBang, trangThaiKhiBat, csvBienThe } from './bienTheQl'
import { tenFileQr } from './qrBienThe'

describe('#172 form sản phẩm', () => {
  it('tạo biến thể tự động: đủ tổ hợp, không trùng dòng đã có, giữ dòng cũ', () => {
    const cu = [{ id: 7, mau: 'Đen', size: '40', ton: 3, gia: 100 }]
    const { ds, soMoi } = taoBienThe(cu, ['Đen', 'Trắng'], ['40', '41'], { ton: 10 })
    expect(soMoi).toBe(3)
    expect(ds[0]).toBe(cu[0])
    expect(ds.map(r => `${r.mau}/${r.size}`)).toEqual(['Đen/40', 'Đen/41', 'Trắng/40', 'Trắng/41'])
    expect(ds[1]).toMatchObject({ ton: 10, gia: '', moi: true })
    expect(taoBienThe(ds, ['Đen'], ['40']).soMoi).toBe(0)
  })

  it('nhóm theo màu giữ thứ tự và vị trí gốc', () => {
    const ds = [{ mau: 'A', size: '1' }, { mau: 'B', size: '1' }, { mau: 'A', size: '2' }]
    const n = nhomTheoMau(ds)
    expect(n.map(g => g.mau)).toEqual(['A', 'B'])
    expect(n[0].dong.map(d => d.i)).toEqual([0, 2])
  })

  it('áp dụng nhóm / tất cả: giá cho mọi dòng, số lượng chỉ dòng mới, ô trống giữ', () => {
    const ds = [{ mau: 'A', size: '1', ton: 3, gia: 100 }, { mau: 'A', size: '2', ton: 10, gia: '', moi: true }, { mau: 'B', size: '1', ton: 10, gia: '', moi: true }]
    const a = apDung(ds, { ton: 5, gia: 200 }, 'A')
    expect(a.map(r => [r.ton, r.gia])).toEqual([[3, 200], [5, 200], [10, '']])
    expect(apDung(ds, { ton: '', gia: 300 }).map(r => r.gia)).toEqual([300, 300, 300])
    expect(apDung(ds, { ton: '', gia: 300 })[1].ton).toBe(10)
  })

  it('kiểm tra form', () => {
    const f = { ten: 'Giày', thoiHanBaoHanh: 12 }
    THUOC_TINH_SP.forEach(t => { f[t.truong] = 'x' })
    const ds = [{ mau: 'A', size: '1', ton: 1, gia: 100, moi: true }]
    expect(loiSanPham(f, ds)).toBe('')
    expect(loiSanPham({ ...f, ten: ' ' }, ds)).toBe('Nhập tên sản phẩm')
    expect(loiSanPham({ ...f, xuatXu: '' }, ds)).toBe('Chọn xuất xứ')
    expect(loiSanPham(f, [])).toContain('Chưa có biến thể')
    expect(loiSanPham(f, [{ ...ds[0], gia: 0 }])).toContain('A / 1')
    expect(loiSanPham(f, [{ ...ds[0], ton: -1 }])).toContain('Số lượng tồn')
  })

  it('DTO biến thể mới để server tự chọn trạng thái', () => {
    expect(dtoBienTheMoi({ mau: 'A', size: '1', ton: '4', gia: '150000', moi: true })).toEqual({ mau: 'A', size: '1', ton: 4, gia: 150000, tonToiThieu: 5, trangThai: null })
  })

  it('ảnh theo màu: đặt / thay / bỏ ảnh đầu của màu, ảnh khác giữ', () => {
    const anh = [{ url: 'chung', mau: '' }, { url: 'd1', mau: 'Đen' }, { url: 'd2', mau: 'Đen' }]
    expect(anhCuaMau(anh, 'Đen')).toBe('d1')
    expect(ganAnhMau(anh, 'Đen', 'moi').map(a => a.url)).toEqual(['chung', 'moi', 'd2'])
    expect(ganAnhMau(anh, 'Trắng', 't')).toContainEqual({ url: 't', mau: 'Trắng' })
    expect(ganAnhMau(anh, 'Đen', '').map(a => a.url)).toEqual(['chung', 'd2'])
    expect(anh[1].url).toBe('d1')
  })
})

describe('#173 danh sách biến thể', () => {
  const sps = [
    { id: 1, ma: 'SP001', ten: 'Nike', anh: [{ url: 'den.jpg', mau: 'Đen' }], bienThe: [
      { id: 11, ma: 'SPCT011-BK-40', mau: 'Đen', size: '40', ton: 5, gia: 1000000, trangThai: 1 },
      { id: 12, ma: 'SPCT012-WH-41', mau: 'Trắng', size: '41', ton: 0, gia: 2000000, trangThai: 2 },
      { id: 13, ma: 'SPCT013-WH-42', mau: 'Trắng', size: '42', ton: 60, gia: 3000000, trangThai: 0 },
    ] },
    { id: 2, ma: 'SP002', ten: 'Adidas', bienThe: [{ id: 21, ma: 'SPCT021-RD-40', mau: 'Đỏ', size: '40', ton: 0, gia: 500000, trangThai: 3 }] },
  ]
  const ds = traiPhang(sps)
  const ids = loc => locBienThe(ds, loc).map(r => r.idSpct)

  it('trải phẳng kèm mã SP, ảnh theo màu', () => {
    expect(ds).toHaveLength(4)
    expect(ds[0]).toMatchObject({ maSP: 'SP001', tenSP: 'Nike', anh: 'den.jpg' })
  })
  it('mặc định ẩn Ngừng bán; hiển thị đầy đủ thì hiện', () => {
    expect(ids({})).toEqual([11, 12, 21])
    expect(ids({ dayDu: true })).toEqual([11, 12, 13, 21])
  })
  it('lọc từ khóa (mã SP / mã biến thể / tên / màu / cỡ), màu, cỡ, số lượng, còn / hết, sản phẩm, giá', () => {
    expect(ids({ tuKhoa: 'sp002' })).toEqual([21])
    expect(ids({ tuKhoa: 'wh-41' })).toEqual([12])
    expect(ids({ mau: 'Trắng', dayDu: true })).toEqual([12, 13])
    expect(ids({ size: '40' })).toEqual([11, 21])
    expect(ids({ soLuong: '>50', dayDu: true })).toEqual([13])
    expect(ids({ trangThai: 'het' })).toEqual([12, 21])
    expect(ids({ idSanPham: 1 })).toEqual([11, 12])
    expect(ids({ giaTu: 600000, giaDen: 2000000, giaMax: 3000000 })).toEqual([11, 12])
  })
  it('nhãn trạng thái + công tắc', () => {
    expect(ds.map(r => nhanBang(r).nhan)).toEqual(['Còn hàng', 'Hết hàng', 'Ngừng bán', 'Đặt trước'])
    expect(trangThaiKhiBat(ds[0], false)).toBe(0)
    expect(trangThaiKhiBat(ds[2], true)).toBe(1)
    expect(trangThaiKhiBat({ ton: 0 }, true)).toBe(2)
  })
  it('CSV + tên file QR', () => {
    const s = csvBienThe(ds.slice(0, 1))
    expect(s.startsWith('﻿')).toBe(true)
    expect(s).toContain('"1","SP001","Nike","SPCT011-BK-40","Đen","40","5"')
    expect(tenFileQr('SPCT011-BK-40')).toBe('QR-SPCT011-BK-40.png')
    expect(tenFileQr('a b/c')).toBe('QR-a_b_c.png')
  })
})
