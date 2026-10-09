import { http } from './http'

export const authApi = {
  login: (taiKhoan, matKhau) => http.post('/auth/login', { taiKhoan, matKhau }).then(r => r.data),
  // Invalidates the token server-side so a copied token stops working the
  // moment the user logs out, not 8 hours later when it expires.
  logout: () => http.post('/auth/logout').then(r => r.data).catch(() => null),
  me: () => http.get('/auth/me').then(r => r.data),
  
  // Khach Hang
  khachLogin: (taiKhoan, matKhau) => http.post('/auth/khach/login', { taiKhoan, matKhau }).then(r => r.data),
  khachLogout: (token) => http.post('/auth/khach/logout', null, { headers: { 'X-Auth-Token': token } }).then(r => r.data).catch(() => null),
  khachRegister: (data) => http.post('/auth/khach/register', data).then(r => r.data),
  khachMe: (token) => http.get('/auth/khach/me', { headers: { 'X-Auth-Token': token } }).then(r => r.data),
  khachUpdateProfile: (token, data) => http.put('/khach/profile', data, { headers: { 'X-Auth-Token': token } }).then(r => r.data),
  khachGetDiaChi: (token) => http.get('/khach/dia-chi', { headers: { 'X-Auth-Token': token } }).then(r => r.data),
  khachAddDiaChi: (token, data) => http.post('/khach/dia-chi', data, { headers: { 'X-Auth-Token': token } }).then(r => r.data),
  khachUpdateDiaChi: (token, id, data) => http.put('/khach/dia-chi/' + id, data, { headers: { 'X-Auth-Token': token } }).then(r => r.data),
  khachDeleteDiaChi: (token, id) => http.delete('/khach/dia-chi/' + id, { headers: { 'X-Auth-Token': token } }).then(r => r.data),
}
