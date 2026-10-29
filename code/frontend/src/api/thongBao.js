import { http } from './http'

// Token khách gửi tường minh trong header (như api/auth.js và api/gioHang.js)
const asKhach = (token) => (token ? { headers: { 'X-Auth-Token': token } } : undefined)

export const thongBaoApi = {
  danhSach: (token) => http.get('/khach/thong-bao', asKhach(token)).then(r => r.data),
  demChuaDoc: (token) => http.get('/khach/thong-bao/chua-doc', asKhach(token)).then(r => r.data),
  docMot: (token, id) => http.put(`/khach/thong-bao/${id}/doc`, null, asKhach(token)).then(r => r.data),
  docHet: (token) => http.put('/khach/thong-bao/doc-het', null, asKhach(token)).then(r => r.data),
}
