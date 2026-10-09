import { http } from './http'

// Giỏ hàng phía khách: giỏ ở localStorage, chỉ 3 API này chạm server.
export const gioHangApi = {
  checkout: (req) => http.post('/gio-hang/checkout', req).then(r => r.data),
  // Kiểm tra mã giảm giá trước khi đặt; lỗi 400 kèm lý do (hết hạn, chưa đủ đơn tối thiểu...).
  kiemTraPhieu: (ma, tongTien) => http.get('/gio-hang/phieu-giam-gia', { params: { ma, tongTien } }).then(r => r.data),
  // Tra cứu cần SĐT + mã đơn (UC-MH-02). indexes:null → ?ma=HD7&ma=HD9 (Spring đọc được List).
  donHang: (soDienThoai, ma) => http.get('/gio-hang/don-hang', { params: { soDienThoai, ma }, paramsSerializer: { indexes: null } }).then(r => r.data),
  nhanHang: (idHoaDon, soDienThoai) => http.put(`/gio-hang/nhan-hang/${idHoaDon}`, null, { params: { soDienThoai } }).then(r => r.data),
}
