// Bộ mã hoa_don.trang_thai theo CSDL mới — khớp backend service/HoaDonTrangThai.java.
// Doanh thu chỉ tính HOAN_THANH. Không còn trạng thái "Trả hàng": trả cả hóa đơn đưa về DA_HUY.
export const TT = Object.freeze({
  CHO_XAC_NHAN: 0,
  DA_XAC_NHAN: 1,
  DANG_GIAO: 2,
  HOAN_THANH: 3,
  DA_HUY: 4,
  DANG_HOAN_HANG: 5,   // #162 UC-AD-96: giao thất bại, hàng đang về kho
  DA_HOAN_HANG: 6,     // #164 UC-AD-98: đã nhận lại hàng, cộng tồn
  CHO_KHACH_LAY: 7,    // #165 UC-AD-99: đơn quầy giao thất bại, hàng giữ ở cửa hàng
})

export const TT_LABEL = Object.freeze({
  0: 'Chờ xác nhận',
  1: 'Đã xác nhận',
  2: 'Đang giao',
  3: 'Hoàn thành',
  4: 'Đã hủy',
  5: 'Đang hoàn hàng',
  6: 'Đã hoàn hàng',
  7: 'Chờ khách lấy',
})

// Mức màu cho StatusBadge / badge-soft: warning = đang chờ xử lý, info = đang chạy, success, danger.
export function trangThaiTone(code) {
  return { 0: 'warning', 1: 'info', 2: 'info', 3: 'success', 4: 'danger', 5: 'warning', 7: 'warning' }[code] || 'secondary'
}

// Thao tác nhân viên được phép trên một hóa đơn (khớp điều kiện ở HoaDonServiceImpl).
// `online` = loai_hoa_don (true = đơn online). Hóa đơn chờ ở quầy xử lý ở màn Bán hàng, không ở đây.
export function thaoTac(code, online) {
  return {
    xacNhan: online === true && code === TT.CHO_XAC_NHAN,
    dangGiao: code === TT.DA_XAC_NHAN,
    daGiao: code === TT.DA_XAC_NHAN || code === TT.DANG_GIAO,
    huy: (online === true && code === TT.CHO_XAC_NHAN) || code === TT.DA_XAC_NHAN,
    traHang: code === TT.HOAN_THANH,
    giaoThatBai: code === TT.DANG_GIAO,   // #162: shipper báo giao thất bại (giao lại tối đa 3 lần)
    nhanLaiHang: code === TT.DANG_HOAN_HANG,   // #164: hàng hoàn đã về kho
    khachLayHang: code === TT.CHO_KHACH_LAY,   // #165: khách đến cửa hàng lấy hàng
  }
}

/** #165 UC-AD-99: đơn trả trước đã hoàn hàng, còn chờ nhân viên hoàn tiền cho khách. */
export function choHoanTien(r) {
  return r?.trangThaiCode === TT.DA_HOAN_HANG && Number(r.tienHoan) > 0 && !r.ngayHoanTien
}

// Hóa đơn chờ ở quầy (giỏ tạm) — không phải đơn, ẩn khỏi màn Giao hàng / Lịch sử.
export function laHoaDonChoQuay(r) {
  return r?.trangThaiCode === TT.CHO_XAC_NHAN && r?.online !== true
}
