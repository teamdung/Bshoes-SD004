// Trang chính sách storefront (UC-AD-48). Số liệu thật lấy từ GET /api/gio-hang/chinh-sach
// (hằng số / cấu hình backend); MAC_DINH chỉ dùng khi server offline và PHẢI khớp các giá trị
// mặc định ở backend: TraHangCodes.HAN_TRA_HANG_NGAY, bshoes.don.tu-hoan-thanh-ngay,
// bshoes.don.han-chuyen-khoan-gio, DatCocRules.TY_LE, bảng bang_phi_ship trong sqlBshoes.sql.
import { vnd } from './format'

export const TRANG_CHINH_SACH = Object.freeze([
  { slug: 'doi-tra', ten: 'Chính sách đổi trả', icon: 'bi-arrow-return-left' },
  { slug: 'bao-hanh', ten: 'Chính sách bảo hành', icon: 'bi-shield-check' },
  { slug: 'van-chuyen', ten: 'Chính sách vận chuyển', icon: 'bi-truck' },
  { slug: 'thanh-toan', ten: 'Chính sách thanh toán', icon: 'bi-credit-card' },
  { slug: 'bao-mat', ten: 'Bảo mật thông tin', icon: 'bi-lock' },
  { slug: 'dieu-khoan', ten: 'Điều khoản sử dụng', icon: 'bi-file-text' },
  { slug: 'lien-he', ten: 'Liên hệ', icon: 'bi-telephone' },
])

export const MAC_DINH = Object.freeze({
  hanTraHangNgay: 30,
  tuHoanThanhNgay: 7,
  hanChuyenKhoanGio: 24,
  tyLeCoc: 0.15,
  phiShip: [
    { tenVung: 'Nội thành Hà Nội', phiShip: 20000, mienPhiTu: 3000000, soNgayGiao: 1 },
    { tenVung: 'Ngoại thành Hà Nội', phiShip: 30000, mienPhiTu: 3000000, soNgayGiao: 2 },
    { tenVung: 'Tỉnh / thành khác', phiShip: 40000, mienPhiTu: 3000000, soNgayGiao: 4 },
  ],
})

/** Gộp số liệu server lên mặc định; trường thiếu / sai kiểu giữ giá trị mặc định. */
export function soLieuChinhSach(tuServer) {
  const s = tuServer || {}
  const so = (v, md) => (Number.isFinite(Number(v)) && v !== null && v !== '' ? Number(v) : md)
  return {
    hanTraHangNgay: so(s.hanTraHangNgay, MAC_DINH.hanTraHangNgay),
    tuHoanThanhNgay: so(s.tuHoanThanhNgay, MAC_DINH.tuHoanThanhNgay),
    hanChuyenKhoanGio: so(s.hanChuyenKhoanGio, MAC_DINH.hanChuyenKhoanGio),
    tyLeCoc: so(s.tyLeCoc, MAC_DINH.tyLeCoc),
    phiShip: Array.isArray(s.phiShip) && s.phiShip.length ? s.phiShip : MAC_DINH.phiShip,
  }
}

/** "20.000 ₫ · miễn phí cho đơn từ 3.000.000 ₫ · giao 1 ngày" */
export function moTaVungShip(v) {
  const phi = Number(v.phiShip) > 0 ? vnd(v.phiShip) : 'Miễn phí'
  const mienPhi = Number(v.mienPhiTu) > 0 ? ` · miễn phí cho đơn từ ${vnd(v.mienPhiTu)}` : ''
  const ngay = Number(v.soNgayGiao) > 0 ? ` · giao dự kiến ${v.soNgayGiao} ngày` : ''
  return phi + mienPhi + ngay
}

/** Ngưỡng miễn phí ship thấp nhất (null nếu không vùng nào miễn phí) — dùng ở footer. */
export function nguongMienPhiShip(phiShip) {
  const ds = (phiShip || []).map(v => Number(v.mienPhiTu)).filter(n => n > 0)
  return ds.length ? Math.min(...ds) : null
}
