import { http } from './http'

// Token khách gửi tường minh trong header; http.js không ghi đè nó bằng token nhân viên.
const asKhach = (token) => ({ headers: { 'X-Auth-Token': token } })

export const authApi = {
  login: (taiKhoan, matKhau) => http.post('/auth/login', { taiKhoan, matKhau }).then(r => r.data),
  // Invalidates the token server-side so a copied token stops working the
  // moment the user logs out, not 8 hours later when it expires.
  logout: () => http.post('/auth/logout').then(r => r.data).catch(() => null),

  // --- Khách hàng (UC-TK-01..04) ---
  khachLogin: (taiKhoan, matKhau) => http.post('/auth/khach/login', { taiKhoan, matKhau }).then(r => r.data),
  khachLogout: (token) => http.post('/auth/khach/logout', null, asKhach(token)).then(r => r.data).catch(() => null),
  khachRegister: (data) => http.post('/auth/khach/register', data).then(r => r.data),
  khachMe: (token) => http.get('/auth/khach/me', asKhach(token)).then(r => r.data),
  // UC-AD-62: đăng nhập Google bằng ID token; trạng thái mật khẩu / liên kết
  khachGoogle: (idToken) => http.post('/auth/khach/google', { idToken }).then(r => r.data),
  khachBaoMat: (token) => http.get('/khach/bao-mat', asKhach(token)).then(r => r.data),
  // UC-AD-70: cấu hình trang đăng nhập (Google / Zalo / SMS thật hay mô phỏng), OTP qua SMS, Zalo
  khachDangNhapCauHinh: () => http.get('/auth/khach/dang-nhap/cau-hinh').then(r => r.data),
  khachOtpGui: (soDienThoai) => http.post('/auth/khach/otp/gui', { soDienThoai }).then(r => r.data),
  khachOtpXacNhan: (soDienThoai, otp) => http.post('/auth/khach/otp/xac-nhan', { soDienThoai, otp }).then(r => r.data),
  khachZalo: (code, codeVerifier) => http.post('/auth/khach/zalo', { code, codeVerifier }).then(r => r.data),
  khachZaloGiaLap: (soDienThoai, ten) => http.post('/auth/khach/zalo/gia-lap', { soDienThoai, ten }).then(r => r.data),
  // #198: xác thực email bằng OTP (điều kiện dùng COD)
  khachGuiMaXacThuc: (token) => http.post('/auth/khach/xac-thuc-email/gui-ma', null, asKhach(token)).then(r => r.data),
  khachXacThucEmail: (token, ma) => http.post('/auth/khach/xac-thuc-email', { ma }, asKhach(token)).then(r => r.data),
  khachUpdateProfile: (token, data) => http.put('/khach/profile', data, asKhach(token)).then(r => r.data),
  khachDoiMatKhau: (token, matKhauCu, matKhauMoi) =>
    http.put('/khach/mat-khau', { matKhauCu, matKhauMoi }, asKhach(token)).then(r => r.data),
  khachDiem: (token) => http.get('/khach/diem', asKhach(token)).then(r => r.data),   // UC-AD-60
  khachGetDiaChi: (token) => http.get('/khach/dia-chi', asKhach(token)).then(r => r.data),
  khachAddDiaChi: (token, data) => http.post('/khach/dia-chi', data, asKhach(token)).then(r => r.data),
  khachUpdateDiaChi: (token, id, data) => http.put('/khach/dia-chi/' + id, data, asKhach(token)).then(r => r.data),
  khachDatMacDinh: (token, id) => http.put('/khach/dia-chi/' + id + '/mac-dinh', null, asKhach(token)).then(r => r.data),
  khachDeleteDiaChi: (token, id) => http.delete('/khach/dia-chi/' + id, asKhach(token)).then(r => r.data),

  // Quên mật khẩu bằng OTP email (UC-AD-46)
  quenMatKhauGuiOtp: (email, loai) => http.post('/auth/quen-mat-khau/gui-otp', { email, loai }).then(r => r.data),
  quenMatKhauDatLai: (email, loai, otp, matKhauMoi) =>
    http.post('/auth/quen-mat-khau/dat-lai-mat-khau', { email, loai, otp, matKhauMoi }).then(r => r.data),
}
