import { http } from './http'

// #203: box chat khách ↔ cửa hàng. Khách: khóa trình duyệt giữ (+ token nếu đã đăng nhập). Nhân viên: quyền màn "chat".
const asKhach = (token) => (token ? { headers: { 'X-Auth-Token': token } } : undefined)

export const chatApi = {
  mo: (khoa, token) => http.post('/chat/khach/mo', { khoa }, asKhach(token)).then(r => r.data),
  tinKhach: (khoa, sau) => http.get('/chat/khach/tin', { params: { khoa, sau } }).then(r => r.data),
  khachGui: (khoa, noiDung) => http.post('/chat/khach/gui', { khoa, noiDung }).then(r => r.data),
  goiNhanVien: (khoa) => http.post('/chat/khach/goi-nhan-vien', { khoa }).then(r => r.data),

  danhSach: (caDaDong) => http.get('/chat/nv/cuoc', { params: { caDaDong } }).then(r => r.data),
  dem: () => http.get('/chat/nv/dem').then(r => r.data),
  tinNv: (id, sau) => http.get(`/chat/nv/cuoc/${id}/tin`, { params: { sau } }).then(r => r.data),
  nhan: (id) => http.post(`/chat/nv/cuoc/${id}/nhan`).then(r => r.data),
  nvGui: (id, noiDung) => http.post(`/chat/nv/cuoc/${id}/gui`, { noiDung }).then(r => r.data),
  traAi: (id) => http.post(`/chat/nv/cuoc/${id}/tra-ai`).then(r => r.data),
  dong: (id) => http.post(`/chat/nv/cuoc/${id}/dong`).then(r => r.data),
}
