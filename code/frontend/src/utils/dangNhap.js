// Đăng nhập khách bằng SĐT + OTP, Google, Zalo (UC-AD-70) — hàm thuần cho giao diện.

/** "+84 912 345 678" / "0912.345.678" → "0912345678"; sai thì ''. */
export function chuanSdt(s) {
  let sdt = String(s || '').replace(/[\s.\-()]/g, '')
  if (sdt.startsWith('+84')) sdt = '0' + sdt.slice(3)
  return /^(0[35789]\d{8}|02\d{9})$/.test(sdt) ? sdt : ''
}

/** Ô OTP: chỉ giữ chữ số, tối đa 6. */
export function chuanOtp(s) {
  return String(s || '').replace(/\D/g, '').slice(0, 6)
}

const KY_TU = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~'

/** PKCE code_verifier 43 ký tự ngẫu nhiên (RFC 7636). */
export function taoVerifier(rand = n => crypto.getRandomValues(new Uint8Array(n))) {
  return Array.from(rand(43), b => KY_TU[b % KY_TU.length]).join('')
}

/** base64url không padding. */
export function base64Url(bytes) {
  let s = ''
  new Uint8Array(bytes).forEach(b => { s += String.fromCharCode(b) })
  return btoa(s).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
}

/** PKCE code_challenge = base64url(SHA-256(verifier)). */
export async function taoChallenge(verifier) {
  const h = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier))
  return base64Url(h)
}

/** Link trang cấp quyền Zalo OAuth v4. */
export function linkZalo(appId, redirectUri, challenge, state) {
  const q = new URLSearchParams({ app_id: appId, redirect_uri: redirectUri, code_challenge: challenge, state })
  return `https://oauth.zaloapp.com/v4/permission?${q}`
}

// Tài khoản Google / Zalo đã dùng ở chế độ mô phỏng — để hộp "chọn tài khoản" giống thật.
const KEY_DA_DUNG = 'bshoes_dn_mo_phong'
export function taiKhoanDaDung(loai, storage = globalThis.localStorage) {
  try { return (JSON.parse(storage?.getItem(KEY_DA_DUNG) || '{}')[loai] || []).slice(0, 5) } catch { return [] }
}
export function nhoTaiKhoan(loai, tk, storage = globalThis.localStorage) {
  try {
    const all = JSON.parse(storage?.getItem(KEY_DA_DUNG) || '{}')
    const ds = (all[loai] || []).filter(x => x.id !== tk.id)
    all[loai] = [tk, ...ds].slice(0, 5)
    storage?.setItem(KEY_DA_DUNG, JSON.stringify(all))
  } catch { /* private mode */ }
}
