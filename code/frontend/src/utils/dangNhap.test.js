import { describe, it, expect } from 'vitest'
import { chuanSdt, chuanOtp, taoVerifier, base64Url, taoChallenge, linkZalo, taiKhoanDaDung, nhoTaiKhoan } from './dangNhap'

describe('đăng nhập SĐT / Google / Zalo (UC-AD-70)', () => {
  it('chuẩn hóa SĐT và ô OTP', () => {
    expect(chuanSdt('+84 912 345 678')).toBe('0912345678')
    expect(chuanSdt('0912.345.678')).toBe('0912345678')
    expect(chuanSdt('12345')).toBe('')
    expect(chuanOtp('12a3 4567')).toBe('123456')
  })
  it('PKCE: verifier 43 ký tự hợp lệ; challenge = base64url(SHA-256) đúng ví dụ RFC 7636', async () => {
    expect(taoVerifier()).toMatch(/^[A-Za-z0-9\-._~]{43}$/)
    expect(base64Url(new Uint8Array([251, 255]))).toBe('-_8')
    expect(await taoChallenge('dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk')).toBe('E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM')
  })
  it('link cấp quyền Zalo v4 đủ tham số', () => {
    const u = new URL(linkZalo('123', 'http://localhost:5173/dang-nhap/zalo', 'abc', 'xyz'))
    expect(u.origin + u.pathname).toBe('https://oauth.zaloapp.com/v4/permission')
    expect(Object.fromEntries(u.searchParams)).toEqual({ app_id: '123', redirect_uri: 'http://localhost:5173/dang-nhap/zalo', code_challenge: 'abc', state: 'xyz' })
  })
  it('nhớ tài khoản đã dùng (mới nhất đứng đầu, không trùng, tối đa 5)', () => {
    const m = {}
    const s = { getItem: k => m[k] ?? null, setItem: (k, v) => { m[k] = v } }
    nhoTaiKhoan('google', { id: 'a@gmail.com', ten: 'A' }, s)
    nhoTaiKhoan('google', { id: 'b@gmail.com', ten: 'B' }, s)
    nhoTaiKhoan('google', { id: 'a@gmail.com', ten: 'A' }, s)
    expect(taiKhoanDaDung('google', s).map(x => x.id)).toEqual(['a@gmail.com', 'b@gmail.com'])
    expect(taiKhoanDaDung('zalo', s)).toEqual([])
  })
})
