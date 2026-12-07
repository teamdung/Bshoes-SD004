import { http } from './http'

// Trang chủ cửa hàng (UC-AD-78): server lọc, gom mẫu, sắp xếp, phân trang — chỉ tải đúng trang đang xem.
export const cuaHangApi = {
  // { noiDung: [thẻ mẫu], tong, trang, moiTrang }
  mau: (params) => http.get('/cua-hang/mau', { params }).then(r => r.data),
  // số mẫu theo danh mục, lựa chọn bộ lọc của lưới và của khối đặt trước
  tongQuan: () => http.get('/cua-hang/tong-quan').then(r => r.data),
  goiY: (q) => http.get('/cua-hang/goi-y', { params: { q } }).then(r => r.data),
  // thẻ của các mẫu đã xem gần đây còn bán
  theoId: (ids) => http.get('/cua-hang/mau/theo-id', { params: { ids: ids.join(',') } }).then(r => r.data),
}
