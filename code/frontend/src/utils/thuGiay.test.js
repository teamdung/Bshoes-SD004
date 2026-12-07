import { describe, it, expect } from 'vitest'
import { moTaLuot, tinTam, thayTinTam } from './thuGiay'

describe('#245 thử giày — lượt', () => {
  it('còn tin / ảnh (ảnh không vượt số tin còn lại)', () => {
    expect(moTaLuot({ conTin: 18, conAnh: 4 })).toBe('Hôm nay còn 18 tin · 4 ảnh')
    expect(moTaLuot({ conTin: 2, conAnh: 5 })).toBe('Hôm nay còn 2 tin · 2 ảnh')
    expect(moTaLuot({ conTin: 0, conAnh: 3 })).toMatch(/hết lượt/)
    expect(moTaLuot(null)).toBe('')
    // #247: số ảnh thử chỉ hiện khi bật tạo ảnh
    expect(moTaLuot({ conTin: 18, conAnh: 4, toiDaTaoAnh: 3, conTaoAnh: 2 }, true)).toBe('Hôm nay còn 18 tin · 4 ảnh · 2 ảnh thử')
    expect(moTaLuot({ conTin: 18, conAnh: 4, toiDaTaoAnh: 3, conTaoAnh: 2 }, false)).toBe('Hôm nay còn 18 tin · 4 ảnh')
  })
})

describe('#245 thử giày — tin tạm', () => {
  it('tin tạm hiện ngay rồi được thay bằng tin thật', () => {
    const ds = [{ id: 1, nguoiGui: 'AI' }, tinTam('xin chào', 'blob:x', -5)]
    expect(ds[1]).toMatchObject({ id: -5, nguoiGui: 'KHACH', anh: 'blob:x', tam: true })
    const kq = thayTinTam(ds, [{ id: 2, nguoiGui: 'KHACH' }, { id: 3, nguoiGui: 'AI' }, { id: 1, nguoiGui: 'AI' }])
    expect(kq.map(t => t.id)).toEqual([1, 2, 3])
  })
})
