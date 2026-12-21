import { http } from './http'

// Chương trình giảm giá theo sản phẩm (UC-AD-25) — tab ở màn Khuyến mãi.
export const chuongTrinhGiamGiaApi = {
  findAll: () => http.get('/chuong-trinh-giam-gia').then(r => r.data),
  findById: (id) => http.get(`/chuong-trinh-giam-gia/${id}`).then(r => r.data),
  create: (e) => http.post('/chuong-trinh-giam-gia', e).then(r => r.data),
  update: (id, e) => http.put(`/chuong-trinh-giam-gia/${id}`, e).then(r => r.data),
  remove: (id) => http.delete(`/chuong-trinh-giam-gia/${id}`).then(r => r.data),
  ganBienThe: (id, idSanPhamChiTiet, gioiHanSoLuong) =>
    http.post(`/chuong-trinh-giam-gia/${id}/bien-the`, null, {
      params: gioiHanSoLuong ? { idSanPhamChiTiet, gioiHanSoLuong } : { idSanPhamChiTiet },
    }).then(r => r.data),
  // #284: gán nhiều biến thể 1 lần, giới hạn suất chung (null = không giới hạn)
  ganNhieu: (id, idSanPhamChiTiets, gioiHanSoLuong) =>
    http.post(`/chuong-trinh-giam-gia/${id}/bien-the/nhieu`, { idSanPhamChiTiets, gioiHanSoLuong }).then(r => r.data),
  boBienThe: (idChuongTrinhSpct) => http.delete(`/chuong-trinh-giam-gia/bien-the/${idChuongTrinhSpct}`).then(r => r.data),
}
