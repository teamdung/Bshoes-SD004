import { http } from './http'

export const phieuGiamGiaApi = {
  findAll: () => http.get('/phieu-giam-gia').then(r => r.data),
  findById: (id) => http.get(`/phieu-giam-gia/${id}`).then(r => r.data),
  // #186: công tắc bật / tắt; bảng chọn khách nhận phiếu cá nhân (số đơn / tiền trong kỳ tu–den)
  doiTrangThai: (id, bat) => http.put(`/phieu-giam-gia/${id}/trang-thai`, null, { params: { bat } }).then(r => r.data),
  khachChon: (tu, den) => http.get('/phieu-giam-gia/khach-chon', { params: tu && den ? { tu, den } : {} }).then(r => r.data),
  create: (e) => http.post('/phieu-giam-gia', e).then(r => r.data),
  update: (e) => http.put('/phieu-giam-gia', e).then(r => r.data),
  remove: (id) => http.delete(`/phieu-giam-gia/${id}`),
}
