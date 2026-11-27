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
  DANG_XU_LY: 8,       // #188: đóng gói, sắp giao
  DA_GIAO: 9,          // #188: shipper giao xong (đã thu COD), chờ Hoàn thành
  CHO_KHACH_CHON: 10,  // #196: xác nhận lúc thiếu hàng — chờ khách chọn Hủy / Đợi hàng về (48 giờ)
  DOI_HANG_VE: 11,     // #196: khách chọn đợi; hàng về đủ thì quay về Chờ xác nhận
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
  8: 'Đang xử lý',
  9: 'Đã giao',
  10: 'Thiếu hàng - chờ khách chọn',
  11: 'Đợi hàng về',
})

/** #188: thứ tự hiển thị (tab, bộ lọc) theo luồng đơn, rồi các nhánh. */
export const THU_TU_TT = Object.freeze([0, 1, 8, 2, 9, 3, 4, 5, 6, 7, 10, 11])

/** #188: 6 bước chính của đơn giao (thanh tiến trình). */
export const BUOC_GIAO = Object.freeze([0, 1, 8, 2, 9, 3])

// Mức màu cho StatusBadge / badge-soft: warning = đang chờ xử lý, info = đang chạy, success, danger.
export function trangThaiTone(code) {
  return { 0: 'warning', 1: 'info', 8: 'info', 2: 'info', 9: 'success', 3: 'success', 4: 'danger', 5: 'warning', 7: 'warning', 10: 'danger', 11: 'warning' }[code] || 'secondary'
}

// Thao tác nhân viên được phép trên một hóa đơn (khớp điều kiện ở HoaDonServiceImpl).
// `online` = loai_hoa_don (true = đơn online). Hóa đơn chờ ở quầy xử lý ở màn Bán hàng, không ở đây.
export function thaoTac(code, online) {
  return {
    xacNhan: online === true && code === TT.CHO_XAC_NHAN,
    xuLy: code === TT.DA_XAC_NHAN,             // #188
    dangGiao: code === TT.DANG_XU_LY,
    daGiao: code === TT.DANG_GIAO,
    hoanThanh: code === TT.DA_GIAO,            // #188
    huy: (online === true && code === TT.CHO_XAC_NHAN) || code === TT.DA_XAC_NHAN || code === TT.DANG_XU_LY
      || code === TT.CHO_KHACH_CHON || code === TT.DOI_HANG_VE,   // #196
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
