import { http } from './http'

export const datTruocApi = {
  findAll: () => http.get('/dat-truoc').then(r => r.data),
  findById: (id) => http.get(`/dat-truoc/${id}`).then(r => r.data),
  // Phải đăng nhập (UC-AD-31): gửi token khách tường minh, server lấy id khách từ phiên.
  dangKy: (e, token) => http.post('/dat-truoc', e, { headers: { 'X-Auth-Token': token } }).then(r => r.data),
  xacNhanCoc: (id) => http.put(`/dat-truoc/${id}/xac-nhan-coc`).then(r => r.data),
  demChoHang: (idSanPhamChiTiet) => http.get('/dat-truoc/dem', { params: { idSanPhamChiTiet } }).then(r => r.data),
  capNhatTrangThai: (id, trangThai) => http.put(`/dat-truoc/${id}/trang-thai`, null, { params: { trangThai } }).then(r => r.data),
  chuyenDon: (id, idNhanVien) => http.post(`/dat-truoc/${id}/chuyen-don`, null, { params: idNhanVien ? { idNhanVien } : {} }).then(r => r.data),
  remove: (id) => http.delete(`/dat-truoc/${id}`).then(r => r.data),
}
