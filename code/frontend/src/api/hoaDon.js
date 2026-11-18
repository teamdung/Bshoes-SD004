import { http } from './http'

export const hoaDonApi = {
  posProducts: () => http.get('/hoa-don/pos-products').then(r => r.data),
  vouchersActive: () => http.get('/hoa-don/vouchers-active').then(r => r.data),
  // UC-AD-60: điểm / hạng của khách đã chọn ở quầy
  diemKhach: (idKhachHang) => http.get(`/hoa-don/diem-khach/${idKhachHang}`).then(r => r.data),
  cart: () => http.get('/hoa-don/cart').then(r => r.data),
  findAll: () => http.get('/hoa-don').then(r => r.data),
  findById: (id) => http.get(`/hoa-don/${id}`).then(r => r.data),
  // #161: đơn COD quá hạn tự hoàn thành mà còn tiền chưa thu
  canDoiSoat: () => http.get('/hoa-don/can-doi-soat').then(r => r.data),
  scanByMa: (ma) => http.get('/san-pham-chi-tiet/by-ma/' + encodeURIComponent(ma)).then(r => r.data),
  // --- POS write flow (server-backed cart + payment) ---
  // UC-AD-91: báo giá hãng vận chuyển (mô phỏng) cho đơn giao tạo tại quầy
  baoGiaVanChuyen: (params) => http.get('/hoa-don/van-chuyen/bao-gia', { params }).then(r => r.data),
  createEmpty: (idNhanVien) => http.post('/hoa-don/create-empty', null, { params: idNhanVien ? { idNhanVien } : {} }).then(r => r.data),
  addItem: (id, body) => http.post(`/hoa-don/${id}/items`, body).then(r => r.data),
  updateItem: (idChiTiet, soLuong) => http.put(`/hoa-don/items/${idChiTiet}`, null, { params: { soLuong } }).then(r => r.data),
  removeItem: (idChiTiet) => http.delete(`/hoa-don/items/${idChiTiet}`).then(r => r.data),
  thanhToan: (id, body) => http.post(`/hoa-don/${id}/thanh-toan`, body).then(r => r.data),
  // #157: QR chuyển khoản tại quầy — tạo dòng chờ đúng số tiền (trả { idThanhToan, soTien, qrGiaLap }) / hủy
  taoQrChuyenKhoan: (id, soTien) => http.post(`/hoa-don/${id}/qr-chuyen-khoan`, null, { params: { soTien } }).then(r => r.data),
  huyQrChuyenKhoan: (id) => http.delete(`/hoa-don/${id}/qr-chuyen-khoan`).then(r => r.data),
  huyHoaDon: (id, idNhanVien) => http.post(`/hoa-don/${id}/huy`, null, { params: idNhanVien ? { idNhanVien } : {} }).then(r => r.data),
  // Chuyển trạng thái (nhân viên thao tác lấy từ phiên đăng nhập phía server)
  // #188: luồng Chờ xác nhận → Đã xác nhận → Đang xử lý → Đang giao → Đã giao → Hoàn thành; ghiChu (tùy chọn) ghi vào lịch sử
  xacNhan: (id, ghiChu) => http.post(`/hoa-don/${id}/xac-nhan`, null, { params: ghiChu ? { ghiChu } : {} }).then(r => r.data),
  xuLy: (id, ghiChu) => http.post(`/hoa-don/${id}/xu-ly`, null, { params: ghiChu ? { ghiChu } : {} }).then(r => r.data),
  dangGiao: (id, ghiChu) => http.post(`/hoa-don/${id}/dang-giao`, null, { params: ghiChu ? { ghiChu } : {} }).then(r => r.data),
  daGiao: (id, ghiChu) => http.post(`/hoa-don/${id}/da-giao`, null, { params: ghiChu ? { ghiChu } : {} }).then(r => r.data),
  hoanThanh: (id, ghiChu) => http.post(`/hoa-don/${id}/hoan-thanh`, null, { params: ghiChu ? { ghiChu } : {} }).then(r => r.data),
  lichSu: (id) => http.get(`/hoa-don/${id}/lich-su`).then(r => r.data),
  // #162 UC-AD-96: shipper báo giao thất bại { lyDo, ghiChu, ngayHenGiaoLai }
  giaoThatBai: (id, body) => http.post(`/hoa-don/${id}/giao-that-bai`, body).then(r => r.data),
  // #164 UC-AD-98: hàng hoàn đã về kho — cộng tồn, trả voucher / suất / điểm
  nhanLaiHang: (id) => http.post(`/hoa-don/${id}/nhan-lai-hang`).then(r => r.data),
  // #165 UC-AD-99: đã hoàn tiền cho khách / khách đến cửa hàng lấy hàng
  xacNhanHoanTien: (id) => http.post(`/hoa-don/${id}/xac-nhan-hoan-tien`).then(r => r.data),
  khachLayHang: (id) => http.post(`/hoa-don/${id}/khach-lay-hang`).then(r => r.data),
  // Chuyển khoản online chờ xác nhận (UC-MH-03)
  xacNhanThanhToan: (idThanhToan, maGiaoDich) => http.post(`/hoa-don/thanh-toan/${idThanhToan}/xac-nhan`, null, { params: maGiaoDich ? { maGiaoDich } : {} }).then(r => r.data),
  thanhToanThatBai: (idThanhToan) => http.post(`/hoa-don/thanh-toan/${idThanhToan}/that-bai`).then(r => r.data),
  traHang: (id, idNhanVien) => http.post(`/hoa-don/${id}/tra-hang`, null, { params: idNhanVien ? { idNhanVien } : {} }).then(r => r.data),
}
