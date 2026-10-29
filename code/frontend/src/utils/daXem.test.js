import { describe, it, expect } from 'vitest'
import { themDaXem, docDaXem, ghiDaXem, locDaXem, DA_XEM_KEY } from './daXem'

const sp = id => ({ id, ten: 'Giày ' + id, thuongHieu: 'Nike', imageUrl: `/i/${id}.png`, giaTu: id * 1000, bienThe: [1, 2] })

describe('đã xem gần đây (UC-AD-59)', () => {
  it('mới xem lên đầu, chỉ lưu trường cần hiển thị', () => {
    const ds = themDaXem(themDaXem([], sp(1)), sp(2))
    expect(ds.map(x => x.id)).toEqual([2, 1])
    expect(ds[0]).toEqual({ id: 2, ma: '', ten: 'Giày 2', thuongHieu: 'Nike', imageUrl: '/i/2.png', giaTu: 2000 })
  })
  it('xem lại thì chuyển lên đầu, không trùng', () => {
    let ds = []
    for (const i of [1, 2, 3, 1]) ds = themDaXem(ds, sp(i))
    expect(ds.map(x => x.id)).toEqual([1, 3, 2])
  })
  it('tối đa 12', () => {
    let ds = []
    for (let i = 1; i <= 15; i++) ds = themDaXem(ds, sp(i))
    expect(ds).toHaveLength(12)
    expect(ds[0].id).toBe(15)
    expect(ds[11].id).toBe(4)
  })
  it('bỏ qua sản phẩm thiếu id', () => {
    expect(themDaXem([sp(1)], null)).toHaveLength(1)
    expect(themDaXem([sp(1)], { ten: 'x' })).toHaveLength(1)
  })
  it('lọc: bỏ sản phẩm đang xem và sản phẩm không còn bán, cập nhật giá mới', () => {
    const ds = [sp(1), sp(2), sp(3)].map(x => themDaXem([], x)[0])
    const conBan = new Map([[1, { giaTu: 999 }], [3, {}]])
    expect(locDaXem(ds, conBan, 3).map(x => [x.id, x.giaTu])).toEqual([[1, 999]])
    expect(locDaXem(ds, null, 2).map(x => x.id)).toEqual([1, 3])
  })
  it('đọc / ghi an toàn khi storage hỏng', () => {
    const mem = { v: {}, getItem(k) { return this.v[k] ?? null }, setItem(k, x) { this.v[k] = x } }
    ghiDaXem([{ id: 1 }], mem)
    expect(docDaXem(mem)).toEqual([{ id: 1 }])
    mem.v[DA_XEM_KEY] = 'hỏng'
    expect(docDaXem(mem)).toEqual([])
    const loi = { getItem() { throw new Error('x') }, setItem() { throw new Error('x') } }
    expect(docDaXem(loi)).toEqual([])
    expect(() => ghiDaXem([], loi)).not.toThrow()
  })
})
