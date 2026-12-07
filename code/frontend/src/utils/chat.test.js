import { describe, it, expect } from 'vitest'
import { khoaChat, gopTin, idCuoi, moTaTrangThai, tenNguoiGui, gioPhut, loiAnh, chuCaiDau, mauAvatar, thoiGianNgan, laCuaMinh, nhomTin, mocThoiGian, locCuocChat, EMOJI } from './chat'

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

describe('#211 giao diện chat kiểu Messenger', () => {
  const bayGio = new Date(2026, 10, 30, 15, 0, 0)

  it('loiAnh: chỉ JPG / PNG / WEBP ≤ 5 MB', () => {
    expect(loiAnh(null)).toBeTruthy()
    expect(loiAnh({ type: 'image/png', size: 1000 })).toBeNull()
    expect(loiAnh({ type: 'image/webp', size: 5 * 1024 * 1024 })).toBeNull()
    expect(loiAnh({ type: 'image/gif', size: 10 })).toContain('JPG')
    expect(loiAnh({ type: 'image/jpeg', size: 5 * 1024 * 1024 + 1 })).toContain('5 MB')
  })

  it('chuCaiDau + mauAvatar cố định', () => {
    expect(chuCaiDau('Nguyễn Văn An')).toBe('NA')
    expect(chuCaiDau('Khách #12')).toBe('K')
    expect(chuCaiDau('')).toBe('?')
    expect(mauAvatar(12)).toBe(mauAvatar(12))
    expect(mauAvatar(12)).toMatch(/^#[0-9A-F]{6}$/)
    expect(EMOJI.length).toBeGreaterThan(30)
  })

  it('thoiGianNgan: hôm nay / hôm qua / thứ / ngày', () => {
    expect(thoiGianNgan('2026-11-30T09:05:00', bayGio)).toBe('09:05')
    expect(thoiGianNgan('2026-11-29T22:00:00', bayGio)).toBe('Hôm qua')
    expect(thoiGianNgan('2026-11-26T10:00:00', bayGio)).toBe('T5')
    expect(thoiGianNgan('2026-11-10T10:00:00', bayGio)).toBe('10/11')
    expect(mocThoiGian('2026-11-30T09:05:00', bayGio)).toBe('09:05')
    expect(mocThoiGian('2026-11-27T09:05:00', bayGio)).toBe('09:05, 27/11')
  })

  it('laCuaMinh theo phía', () => {
    expect(laCuaMinh({ nguoiGui: 'KHACH' }, 'khach')).toBe(true)
    expect(laCuaMinh({ nguoiGui: 'AI' }, 'khach')).toBe(false)
    expect(laCuaMinh({ nguoiGui: 'AI' }, 'nv')).toBe(true)
    expect(laCuaMinh({ nguoiGui: 'NHAN_VIEN' }, 'nv')).toBe(true)
    expect(laCuaMinh({ nguoiGui: 'KHACH' }, 'nv')).toBe(false)
  })

  it('nhomTin: gom tin liền nhau cùng người, mốc thời gian khi cách ≥ 15 phút', () => {
    const tin = [
      { id: 1, nguoiGui: 'KHACH', thoiGian: '2026-11-30T10:00:00' },
      { id: 2, nguoiGui: 'KHACH', thoiGian: '2026-11-30T10:01:00' },
      { id: 3, nguoiGui: 'AI', thoiGian: '2026-11-30T10:01:05' },
      { id: 4, nguoiGui: 'HE_THONG', thoiGian: '2026-11-30T10:02:00' },
      { id: 5, nguoiGui: 'KHACH', thoiGian: '2026-11-30T10:30:00' },
    ]
    const n = nhomTin(tin, bayGio)
    expect(n.map(x => [x.dauNhom, x.cuoiNhom])).toEqual([[true, false], [false, true], [true, true], [true, true], [true, true]])
    expect(n[0].moc).toBe('10:00')
    expect(n[1].moc).toBeNull()
    expect(n[4].moc).toBe('10:30')
  })

  it('locCuocChat: tab + tìm không dấu', () => {
    const ds = [
      { id: 1, tenKhach: 'Nguyễn Hùng', tinCuoi: 'size 41', soChuaDoc: 2, canNhanVien: true, trangThai: 'AI' },
      { id: 2, tenKhach: 'Khách #2', tinCuoi: 'giày đá bóng', soChuaDoc: 0, canNhanVien: false, trangThai: 'NHAN_VIEN' },
      { id: 3, tenKhach: 'Lan', tinCuoi: 'cảm ơn', soChuaDoc: 0, canNhanVien: false, trangThai: 'DONG' },
    ]
    expect(locCuocChat(ds, 'tat-ca', '').map(c => c.id)).toEqual([1, 2])
    expect(locCuocChat(ds, 'chua-doc', '').map(c => c.id)).toEqual([1])
    expect(locCuocChat(ds, 'can-nv', '').map(c => c.id)).toEqual([1])
    expect(locCuocChat(ds, 'da-dong', '').map(c => c.id)).toEqual([3])
    expect(locCuocChat(ds, 'tat-ca', 'hung').map(c => c.id)).toEqual([1])
    expect(locCuocChat(ds, 'tat-ca', 'da bong').map(c => c.id)).toEqual([2])
  })
})
