import { describe, it, expect } from 'vitest'
import { toLocalInput, fromLocalInput, mucGiam, apGiaKhuyenMai, nhomSanPham, chonDuoc, trangThaiNhom } from './chuongTrinh'

const vnd = (v) => `${Number(v).toLocaleString('vi-VN')} ₫`

describe('chuongTrinh utils (UC-AD-25)', () => {
  it('datetime-local đi về ISO và quay lại không lệch', () => {
    const local = '2026-10-01T08:30'
    expect(toLocalInput(fromLocalInput(local))).toBe(local)
    expect(toLocalInput('')).toBe('')
    expect(fromLocalInput('')).toBeNull()
  })

  it('nhãn mức giảm', () => {
    expect(mucGiam({ loai: 0, giaTri: 10, giamToiDa: 500000 }, vnd)).toContain('10%')
    expect(mucGiam({ loai: 0, giaTri: 10, giamToiDa: 500000 }, vnd)).toContain('tối đa')
    expect(mucGiam({ loai: 1, giaTri: 300000 }, vnd)).toBe(vnd(300000))
  })

  it('giỏ hàng dùng giá sau giảm cho biến thể có chương trình', () => {
    const items = [{ id: 5, gia: 3190000, soLuong: 2 }, { id: 9, gia: 1000000, soLuong: 1 }]
    const { dong, tong } = apGiaKhuyenMai(items, { 5: { giaGoc: 3190000, giaSauGiam: 2871000, tenChuongTrinh: 'Giảm 10%' } })
    expect(dong[0].giaBan).toBe(2871000)
    expect(dong[0].km.tenChuongTrinh).toBe('Giảm 10%')
    expect(dong[1].giaBan).toBe(1000000)
    expect(dong[1].km).toBeNull()
    expect(tong).toBe(2871000 * 2 + 1000000)
  })

  it('không có dữ liệu khuyến mãi thì giữ giá thường', () => {
    expect(apGiaKhuyenMai([{ id: 1, gia: 500, soLuong: 3 }], null).tong).toBe(1500)
  })
})

describe('#284 hộp gán sản phẩm', () => {
  const rows = [
    { id: 1, ma: 'SP001-TR-40', idSanPham: 10, maSanPham: 'SP001', ten: 'Nike Air Force 1', thuongHieu: 'Nike', mau: 'Trắng', size: '40', ton: 5, giaGoc: 2500000 },
    { id: 2, ma: 'SP001-TR-41', idSanPham: 10, maSanPham: 'SP001', ten: 'Nike Air Force 1', thuongHieu: 'Nike', mau: 'Trắng', size: '41', ton: 3, giaGoc: 2500000 },
    { id: 3, ma: 'SP001-DE-40', idSanPham: 10, maSanPham: 'SP001', ten: 'Nike Air Force 1', thuongHieu: 'Nike', mau: 'Đen', size: '40', ton: 0, giaGoc: 2500000, chuongTrinh: 'Tết' },
    { id: 4, ma: 'SP002-XA-42', idSanPham: 11, maSanPham: 'SP002', ten: 'Bitis Hunter', thuongHieu: "Biti's", mau: 'Xanh', size: '42', ton: 7, gia: 900000 },
  ]
  it('nhóm theo sản phẩm, đánh dấu đã gán, chương trình khác', () => {
    const g = nhomSanPham(rows, '', new Set([2]))
    expect(g.map(x => [x.ma, x.bienThes.length])).toEqual([['SP001', 3], ['SP002', 1]])
    expect(g[0].bienThes.find(b => b.id === 2).daGan).toBe(true)
    expect(g[0].bienThes.find(b => b.id === 3).chuongTrinhKhac).toBe('Tết')
    expect(g[1].bienThes[0].giaGoc).toBe(900000)
  })
  it('tìm không dấu, nhiều từ: khớp sản phẩm → hết biến thể; khớp màu/size → chỉ biến thể đó', () => {
    expect(nhomSanPham(rows, 'nike air').map(x => x.bienThes.length)).toEqual([3])
    expect(nhomSanPham(rows, 'nike den').flatMap(x => x.bienThes.map(b => b.id))).toEqual([3])
    expect(nhomSanPham(rows, 'force 40').flatMap(x => x.bienThes.map(b => b.id))).toEqual([1, 3])
    expect(nhomSanPham(rows, 'sp002').map(x => x.ma)).toEqual(['SP002'])
    expect(nhomSanPham(rows, 'adidas')).toEqual([])
  })
  it('chọn được + trạng thái ô tích nhóm', () => {
    const g = nhomSanPham(rows, '', new Set([2]))
    expect(chonDuoc(g[0])).toEqual([1, 3])
    expect(chonDuoc(g)).toEqual([1, 3, 4])
    expect(trangThaiNhom(g[0], new Set())).toBe('khong')
    expect(trangThaiNhom(g[0], new Set([1]))).toBe('mot-phan')
    expect(trangThaiNhom(g[0], new Set([1, 3]))).toBe('het')
    expect(trangThaiNhom(nhomSanPham(rows, '', new Set([4]))[1], new Set([4]))).toBe('khong')   // hết chỗ chọn
  })
})
