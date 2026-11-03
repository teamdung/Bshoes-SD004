import { describe, it, expect, vi, afterEach } from 'vitest'
import { boDau, khopTuKhoa, goiY, themLichSu, docLichSu, ghiLichSu, debounce, LICH_SU_KEY } from './timKiem'

describe('boDau — bỏ dấu tiếng Việt (UC-AD-53)', () => {
  it('bỏ mọi dấu thanh và dấu mũ, chữ thường', () => {
    expect(boDau('Giày Thể Thao Ưu Đãi')).toBe('giay the thao uu dai')
    expect(boDau('ơ ư ă â ê ô ỹ ậ')).toBe('o u a a e o y a')
  })
  it('đ và Đ thành d', () => {
    expect(boDau('Đen đỏ')).toBe('den do')
  })
  it('gộp khoảng trắng, null/undefined thành chuỗi rỗng', () => {
    expect(boDau('  Nike   Air  ')).toBe('nike air')
    expect(boDau(null)).toBe('')
    expect(boDau(undefined)).toBe('')
  })
})

describe('khopTuKhoa — khớp theo từng từ', () => {
  const p = { ten: 'Giày thể thao Nike Air Zoom', brand: 'Nike', ma: 'SPCT006', mau: 'Đen', size: '42' }
  it('"giay nike" khớp dù hai từ không liền nhau', () => {
    expect(khopTuKhoa(p, 'giay nike')).toBe(true)
  })
  it('tìm theo mã, màu, size, không phân biệt hoa thường', () => {
    expect(khopTuKhoa(p, 'spct006')).toBe(true)
    expect(khopTuKhoa(p, 'den 42')).toBe(true)
  })
  it('thiếu một từ thì không khớp', () => {
    expect(khopTuKhoa(p, 'giay adidas')).toBe(false)
  })
  it('từ khóa rỗng khớp tất cả', () => {
    expect(khopTuKhoa(p, '   ')).toBe(true)
  })
})

describe('goiY — gợi ý khi gõ', () => {
  const ds = [
    { id: 1, idSanPham: 10, ten: 'Nike Air Force 1', brand: 'Nike', gia: 2500000, img: 'a.png' },
    { id: 2, idSanPham: 10, ten: 'Nike Air Force 1', brand: 'Nike', gia: 2300000, img: 'a.png' },
    { id: 3, idSanPham: 11, ten: 'Giày chạy Nike Pegasus', brand: 'Nike', gia: 3000000, giaBan: 2700000 },
    { id: 4, idSanPham: 12, ten: 'Adidas Samba', brand: 'Adidas', gia: 2000000 },
  ]
  it('cần ít nhất 2 ký tự', () => {
    expect(goiY(ds, 'n')).toEqual([])
  })
  it('gom biến thể theo sản phẩm, giá là giá thấp nhất (tính cả giá khuyến mãi)', () => {
    const r = goiY(ds, 'nike')
    expect(r.map(x => x.idSanPham)).toEqual([10, 11])
    expect(r[0].gia).toBe(2300000)
    expect(r[1].gia).toBe(2700000)
  })
  it('tên bắt đầu bằng từ khóa xếp trước', () => {
    expect(goiY(ds, 'giay')[0].idSanPham).toBe(11)
  })
  it('giới hạn số dòng', () => {
    expect(goiY(ds, 'ni', 1)).toHaveLength(1)
  })
})

describe('lịch sử tìm kiếm', () => {
  it('mới nhất lên đầu, bỏ trùng không dấu, tối đa 5', () => {
    let ds = []
    for (const k of ['a1', 'a2', 'a3', 'a4', 'a5', 'a6']) ds = themLichSu(ds, k)
    expect(ds).toEqual(['a6', 'a5', 'a4', 'a3', 'a2'])
    expect(themLichSu(['Giày Nike', 'x'], 'giay nike')).toEqual(['giay nike', 'x'])
  })
  it('bỏ qua từ khóa rỗng', () => {
    expect(themLichSu(['x'], '  ')).toEqual(['x'])
  })
  it('đọc / ghi an toàn khi storage hỏng', () => {
    const mem = { v: {}, getItem(k) { return this.v[k] ?? null }, setItem(k, x) { this.v[k] = x } }
    ghiLichSu(['nike'], mem)
    expect(docLichSu(mem)).toEqual(['nike'])
    mem.v[LICH_SU_KEY] = '{hỏng'
    expect(docLichSu(mem)).toEqual([])
    const loi = { getItem() { throw new Error('blocked') }, setItem() { throw new Error('blocked') } }
    expect(docLichSu(loi)).toEqual([])
    expect(() => ghiLichSu(['x'], loi)).not.toThrow()
  })
})

describe('debounce — gõ nhanh chỉ tính lần cuối', () => {
  afterEach(() => vi.useRealTimers())
  it('gọi một lần với tham số cuối sau khi ngừng gõ', () => {
    vi.useFakeTimers()
    const fn = vi.fn()
    const d = debounce(fn, 250)
    d('n'); d('ni'); d('nik'); d('nike')
    vi.advanceTimersByTime(249)
    expect(fn).not.toHaveBeenCalled()
    vi.advanceTimersByTime(1)
    expect(fn).toHaveBeenCalledTimes(1)
    expect(fn).toHaveBeenCalledWith('nike')
  })
  it('cancel hủy lần gọi đang chờ', () => {
    vi.useFakeTimers()
    const fn = vi.fn()
    const d = debounce(fn, 100)
    d('x'); d.cancel()
    vi.advanceTimersByTime(200)
    expect(fn).not.toHaveBeenCalled()
  })
})

describe('doanKhop (UC-AD-81)', () => {
  it('tô đậm không dấu nhưng giữ chữ có dấu', async () => {
    const { doanKhop } = await import('./timKiem')
    expect(doanKhop('Giày Đen Nike', 'den')).toEqual([{ chu: 'Giày ', khop: false }, { chu: 'Đen', khop: true }, { chu: ' Nike', khop: false }])
  })
  it('nhiều từ, nhiều chỗ; không khớp → một đoạn', async () => {
    const { doanKhop } = await import('./timKiem')
    expect(doanKhop('Nike Air Nike', 'nike').filter(d => d.khop).map(d => d.chu)).toEqual(['Nike', 'Nike'])
    expect(doanKhop('Biti\'s Hunter', 'biti hun').filter(d => d.khop).map(d => d.chu)).toEqual(['Biti', 'Hun'])
    expect(doanKhop('Vans', 'xyz')).toEqual([{ chu: 'Vans', khop: false }])
    expect(doanKhop('', 'a')).toEqual([])
  })
})
