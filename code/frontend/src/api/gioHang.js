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
  // #282: cổng giả lập (máy chưa có khóa VNPay) — khách bấm Thanh toán / Hủy, trả link quay về trang kết quả.
  vnpayGiaLap: (thamSo, thanhToan) => http.post('/gio-hang/vnpay/gia-lap', { thamSo, thanhToan }).then(r => r.data),
  // UC-AD-50 dòng thời gian đơn: theo SĐT (tra cứu) hoặc token khách (tab Đơn hàng).
  dongThoiGian: (idHoaDon, soDienThoai) => http.get(`/gio-hang/don-hang/${idHoaDon}/dong-thoi-gian`, { params: { soDienThoai } }).then(r => r.data),
  dongThoiGianCuaToi: (idHoaDon, token) => http.get(`/gio-hang/don-cua-toi/${idHoaDon}/dong-thoi-gian`, asKhach(token)).then(r => r.data),
  donCuaToi: (token) => http.get('/gio-hang/don-cua-toi', asKhach(token)).then(r => r.data),
  // Kiểm tra mã giảm giá trước khi đặt; lỗi 400 kèm lý do (hết hạn, chưa đủ đơn tối thiểu...).
  // Giá chương trình giảm giá cho các biến thể trong giỏ (UC-AD-25): ?ids=5&ids=9
  giaKhuyenMai: (ids) => http.get('/gio-hang/gia-khuyen-mai', { params: { ids }, paramsSerializer: { indexes: null } }).then(r => r.data),
  // UC-AD-39: báo giá phí ship + ngày giao dự kiến (xem trước; server tính lại lúc đặt).
  phiShip: (diaChi, tamTinh) => http.get('/gio-hang/phi-ship', { params: { diaChi, tamTinh } }).then(r => r.data),
  // Tham số trang chính sách: bảng phí ship, hạn đổi trả, cọc… (UC-AD-48)
  chinhSach: () => http.get('/gio-hang/chinh-sach').then(r => r.data),
  // Kênh hỗ trợ khách: hotline, Zalo, Messenger (UC-AD-61)
  hoTro: () => http.get('/gio-hang/ho-tro').then(r => r.data),
  // UC-AD-69: QR thanh toán mô phỏng — cấu hình (bật / IP LAN), xem và thanh toán theo đường dẫn trong QR
  qrGiaLapCauHinh: () => http.get('/gio-hang/thanh-toan-gia-lap/cau-hinh').then(r => r.data),
  qrGiaLapXem: (duongDan) => http.get('/gio-hang' + duongDan).then(r => r.data),
  qrGiaLapThanhToan: (duongDan) => http.post('/gio-hang' + duongDan).then(r => r.data),
  // #186: token khách (online) hoặc idKhachHang (quầy, kèm token nhân viên) → phiếu cá nhân của khách đó
  kiemTraPhieu: (ma, tongTien, token, idKhachHang) => http.get('/gio-hang/phieu-giam-gia', { params: { ma, tongTien, ...(idKhachHang ? { idKhachHang } : {}) }, ...(asKhach(token) || {}) }).then(r => r.data),
  // Mã còn / hết hiệu lực để khách chọn (UC-AD-29): [{ ma, ten, ..., conHieuLuc, lyDo }].
  dsPhieu: (token, idKhachHang) => http.get('/gio-hang/phieu-giam-gia/danh-sach', { params: idKhachHang ? { idKhachHang } : {}, ...(asKhach(token) || {}) }).then(r => r.data),
  // Tra cứu cần SĐT + mã đơn (UC-MH-02). indexes:null → ?ma=HD7&ma=HD9 (Spring đọc được List).
  donHang: (soDienThoai, ma) => http.get('/gio-hang/don-hang', { params: { soDienThoai, ma }, paramsSerializer: { indexes: null } }).then(r => r.data),
  // Giỏ lưu trên server của khách đã đăng nhập (UC-AD-57)
  gioCuaToi: (token) => http.get('/gio-hang/cua-toi', asKhach(token)).then(r => r.data),
  luuGio: (dong, token) => http.put('/gio-hang/cua-toi', dong, asKhach(token)).then(r => r.data),
  gopGio: (dong, token) => http.post('/gio-hang/cua-toi/gop', dong, asKhach(token)).then(r => r.data),
  // Kiểm tra lại tồn / giá / còn bán của các dòng trong giỏ (UC-AD-43)
  kiemTra: (items) => http.post('/gio-hang/kiem-tra', items.map(i => ({ idSanPhamChiTiet: i.id, soLuong: i.soLuong }))).then(r => r.data),
  // #163 UC-AD-97: khách cập nhật SĐT / địa chỉ cụ thể / ngày hẹn cho đơn đang giao lại (token hoặc SĐT đơn)
  capNhatGiaoLai: (idHoaDon, body, soDienThoai, token) => http.put(`/gio-hang/giao-lai/${idHoaDon}`, body,
    { params: soDienThoai ? { soDienThoai } : {}, ...(asKhach(token) || {}) }).then(r => r.data),
  // #166 UC-MH-04 + #198: còn được chọn COD không → { codDuoc, lyDo: BOOM | DANG_NHAP | XAC_THUC | DON_MO, message }
  codDuoc: (soDienThoai, token, diaChi) => http.get('/gio-hang/cod-duoc', {
    params: { ...(soDienThoai ? { soDienThoai } : {}), ...(diaChi ? { diaChi } : {}) }, ...(asKhach(token) || {}) }).then(r => r.data),
  nhanHang: (idHoaDon, soDienThoai) => http.put(`/gio-hang/nhan-hang/${idHoaDon}`, null, { params: { soDienThoai } }).then(r => r.data),
  // Khách tự hủy đơn còn Chờ xác nhận (UC-AD-41): đã đăng nhập gửi token, chưa đăng nhập gửi SĐT đặt hàng.
  // #196: đơn thiếu hàng — khách chọn đợi hàng về
  doiHang: (idHoaDon, soDienThoai, token) => http.put(`/gio-hang/doi-hang/${idHoaDon}`, null,
    { params: soDienThoai ? { soDienThoai } : {}, ...(asKhach(token) || {}) }).then(r => r.data),
  huyDon: (idHoaDon, body, soDienThoai, token) => http.put(`/gio-hang/huy-don/${idHoaDon}`, body,
    { params: soDienThoai ? { soDienThoai } : {}, ...(asKhach(token) || {}) }).then(r => r.data),
}
