import { http } from './http'

// Ví voucher của khách (UC-AD-54). Token khách gửi tường minh như api/gioHang.js.
const asKhach = (token) => (token ? { headers: { 'X-Auth-Token': token } } : undefined)

export const viVoucherApi = {
  lay: (token) => http.get('/khach/vi-voucher', asKhach(token)).then(r => r.data),
  luu: (idPhieu, token) => http.post(`/khach/vi-voucher/${idPhieu}`, null, asKhach(token)).then(r => r.data),
  bo: (idPhieu, token) => http.delete(`/khach/vi-voucher/${idPhieu}`, asKhach(token)).then(r => r.data),
}
