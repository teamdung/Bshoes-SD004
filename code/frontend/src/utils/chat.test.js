import { describe, it, expect } from 'vitest'
import { khoaChat, gopTin, idCuoi, moTaTrangThai, tenNguoiGui, gioPhut } from './chat'

function bo() {
  const m = new Map()
  return { getItem: k => m.get(k) ?? null, setItem: (k, v) => m.set(k, v) }
}

describe('#203 box chat', () => {
  it('khoaChat sinh một lần rồi dùng lại; khóa hỏng thì sinh mới', () => {
    const s = bo()
    const a = khoaChat(s)
    expect(a).toMatch(/^[A-Za-z0-9-]{16,64}$/)
    expect(khoaChat(s)).toBe(a)
    s.setItem('bshoes_chat_khoa', 'x')
    expect(khoaChat(s)).not.toBe('x')
  })

  it('gopTin bỏ trùng, giữ thứ tự id', () => {
    const cu = [{ id: 1 }, { id: 2 }]
    expect(gopTin(cu, [])).toBe(cu)
    expect(gopTin(cu, [{ id: 2 }, { id: 4 }, { id: 3 }]).map(t => t.id)).toEqual([1, 2, 3, 4])
    expect(idCuoi([])).toBe(0)
    expect(idCuoi(cu)).toBe(2)
  })

  it('moTaTrangThai theo trạng thái cuộc chat', () => {
    expect(moTaTrangThai({ trangThai: 'AI' })).toBe('Trợ lý AI đang hỗ trợ')
    expect(moTaTrangThai({ trangThai: 'NHAN_VIEN', tenNhanVien: 'Lan' })).toBe('Nhân viên Lan đang hỗ trợ bạn')
    expect(moTaTrangThai({ trangThai: 'AI', canNhanVien: true, nhanVienOnline: false })).toContain('chưa trực tuyến')
    expect(moTaTrangThai({ trangThai: 'AI', canNhanVien: true, nhanVienOnline: true })).toContain('Đang chờ nhân viên')
  })

  it('tenNguoiGui + gioPhut', () => {
    expect(tenNguoiGui({ nguoiGui: 'KHACH' })).toBe('Bạn')
    expect(tenNguoiGui({ nguoiGui: 'KHACH' }, true)).toBe('Khách')
    expect(tenNguoiGui({ nguoiGui: 'AI' })).toBe('Trợ lý AI')
    expect(tenNguoiGui({ nguoiGui: 'NHAN_VIEN', tenNhanVien: 'Lan' })).toBe('Lan')
    expect(gioPhut('2026-11-27T09:05:33')).toBe('09:05')
    expect(gioPhut(null)).toBe('')
  })
})
