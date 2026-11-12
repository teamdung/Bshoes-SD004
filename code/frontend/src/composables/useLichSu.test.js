import { describe, it, expect } from 'vitest'
import { moiNhatTruoc } from './useLichSu'

describe('moiNhatTruoc (#155)', () => {
  it('hóa đơn mới nhất lên đầu, cũ nhất xuống cuối', () => {
    const ds = [
      { id: 1, ngayTao: '2026-11-02T17:48:30.140Z' },
      { id: 21, ngayTao: '2026-11-12T16:18:34.120Z' },
      { id: 10, ngayTao: '2026-11-03T03:15:56.797Z' },
    ]
    expect(moiNhatTruoc(ds).map(r => r.id)).toEqual([21, 10, 1])
  })

  it('cùng thời điểm → id lớn (tạo sau) lên trước; thiếu ngày xuống cuối', () => {
    const ds = [
      { id: 1, ngayTao: '2026-11-02T17:48:30.140Z' },
      { id: 7, ngayTao: null },
      { id: 2, ngayTao: '2026-11-02T17:48:30.140Z' },
    ]
    expect(moiNhatTruoc(ds).map(r => r.id)).toEqual([2, 1, 7])
  })

  it('không sửa mảng gốc', () => {
    const ds = [{ id: 1, ngayTao: '2026-01-01' }, { id: 2, ngayTao: '2026-02-01' }]
    moiNhatTruoc(ds)
    expect(ds.map(r => r.id)).toEqual([1, 2])
  })
})
