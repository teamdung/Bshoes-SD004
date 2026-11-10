import { http } from './http'

export const nhanVienApi = {
  findAll: () => http.get('/nhan-vien').then(r => r.data),
  create: (e) => http.post('/nhan-vien', e).then(r => r.data),
  update: (e) => http.put('/nhan-vien', e).then(r => r.data),
  remove: (id) => http.delete(`/nhan-vien/${id}`),

  // --- phân quyền (chỉ xem): quyền cố định theo vai trò, UC-AD-17 ---
  bangQuyen: () => http.get('/nhan-vien/quyen').then(r => r.data),
}
