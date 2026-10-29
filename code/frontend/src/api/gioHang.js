import { http } from './http'

// Token khách gửi tường minh trong header (như api/auth.js); không có token = khách vãng lai.
const asKhach = (token) => (token ? { headers: { 'X-Auth-Token': token } } : undefined)

// Giỏ hàng phía khách: giỏ ở localStorage, chỉ các API này chạm server.
export const gioHangApi = {
  // Khách đã đăng nhập: server gắn đơn vào id khách lấy từ token (UC-MH-01).
  checkout: (req, token) => http.post('/gio-hang/checkout', req, asKhach(token)).then(r => r.data),
  // Đơn của khách đang đăng nhập — tab Đơn hàng ở /tai-khoan (UC-MH-02).
  // UC-AD-49 VNPay: link sang cổng (lần đầu / thanh toán lại), đổi sang COD, kết quả trang quay về.
  vnpayThanhToan: (idHoaDon, soDienThoai) => http.post(`/gio-hang/vnpay/thanh-toan/${idHoaDon}`, null, { params: { soDienThoai } }).then(r => r.data),
  vnpayDoiCod: (idHoaDon, soDienThoai) => http.post(`/gio-hang/vnpay/doi-cod/${idHoaDon}`, null, { params: { soDienThoai } }).then(r => r.data),
  vnpayKetQua: (query) => http.get('/gio-hang/vnpay/ket-qua', { params: query }).then(r => r.data),
  // UC-AD-50 dòng thời gian đơn: theo SĐT (tra cứu) hoặc token khách (tab Đơn hàng).
  dongThoiGian: (idHoaDon, soDienThoai) => http.get(`/gio-hang/don-hang/${idHoaDon}/dong-thoi-gian`, { params: { soDienThoai } }).then(r => r.data),
  dongThoiGianCuaToi: (idHoaDon, token) => http.get(`/gio-hang/don-cua-toi/${idHoaDon}/dong-thoi-gian`, asKhach(token)).then(r => r.data),
  donCuaToi: (token) => http.get('/gio-hang/don-cua-toi', asKhach(token)).then(r => r.data),
  // Kiểm tra mã giảm giá trước khi đặt; lỗi 400 kèm lý do (hết hạn, chưa đủ đơn tối thiểu...).
  // Giá chương trình giảm giá cho các biến thể trong giỏ (UC-AD-25): ?ids=5&ids=9
  giaKhuyenMai: (ids) => http.get('/gio-hang/gia-khuyen-mai', { params: { ids }, paramsSerializer: { indexes: null } }).then(r => r.data),
  // UC-AD-39: báo giá phí ship + ngày giao dự kiến (xem trước; server tính lại lúc đặt).
  phiShip: (diaChi, tamTinh) => http.get('/gio-hang/phi-ship', { params: { diaChi, tamTinh } }).then(r => r.data),
  kiemTraPhieu: (ma, tongTien) => http.get('/gio-hang/phieu-giam-gia', { params: { ma, tongTien } }).then(r => r.data),
  // Mã còn / hết hiệu lực để khách chọn (UC-AD-29): [{ ma, ten, ..., conHieuLuc, lyDo }].
  dsPhieu: () => http.get('/gio-hang/phieu-giam-gia/danh-sach').then(r => r.data),
  // Tra cứu cần SĐT + mã đơn (UC-MH-02). indexes:null → ?ma=HD7&ma=HD9 (Spring đọc được List).
  donHang: (soDienThoai, ma) => http.get('/gio-hang/don-hang', { params: { soDienThoai, ma }, paramsSerializer: { indexes: null } }).then(r => r.data),
  nhanHang: (idHoaDon, soDienThoai) => http.put(`/gio-hang/nhan-hang/${idHoaDon}`, null, { params: { soDienThoai } }).then(r => r.data),
  // UC-AD-48: số liệu trang chính sách (hạn trả hàng, cọc, phí ship...) lấy từ luật đang chạy ở server.
  chinhSach: () => http.get('/gio-hang/chinh-sach').then(r => r.data),
  // UC-AD-43: tồn kho, giá hiện tại của các biến thể trong giỏ: { [id]: { ton, conBan, donGia, giaBan, ten, mau, size, idSanPham } }.
  kiemTra: (ids) => http.get('/gio-hang/kiem-tra', { params: { ids }, paramsSerializer: { indexes: null } }).then(r => r.data),
  // UC-AD-41: khách tự hủy đơn Chờ xác nhận. Có token thì server xét chủ đơn theo phiên, không thì theo SĐT.
  lyDoHuy: () => http.get('/gio-hang/ly-do-huy').then(r => r.data),
  huyDon: (idHoaDon, { soDienThoai, lyDo }, token) => http.put(`/gio-hang/huy-don/${idHoaDon}`, { soDienThoai, lyDo }, asKhach(token)).then(r => r.data),
}
