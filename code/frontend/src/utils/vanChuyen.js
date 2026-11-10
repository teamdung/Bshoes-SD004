// Báo giá hãng vận chuyển cho đơn giao tạo tại quầy (UC-AD-91): chọn hãng mặc định, ghép địa chỉ.

/** Hãng phục vụ được, phí thấp nhất (null khi không hãng nào giao được). */
export function reNhat(ds) {
  return (ds || []).filter(h => h.phucVu).reduce((a, b) => (!a || Number(b.phi) < Number(a.phi) ? b : a), null)
}

/** Hãng phục vụ được, ngày giao sớm nhất (cùng ngày thì rẻ hơn). */
export function nhanhNhat(ds) {
  return (ds || []).filter(h => h.phucVu).reduce((a, b) => {
    if (!a) return b
    const sa = String(a.ngayGiaoDuKien || ''), sb = String(b.ngayGiaoDuKien || '')
    return sb < sa || (sb === sa && Number(b.phi) < Number(a.phi)) ? b : a
  }, null)
}

/**
 * Hãng sẽ dùng sau khi có báo giá mới: giữ hãng đang chọn nếu nó vẫn giao được tới địa chỉ,
 * không thì chuyển sang hãng rẻ nhất (null khi không hãng nào giao được).
 */
export function hangSauBaoGia(ds, dangChon) {
  const cu = (ds || []).find(h => h.ma === dangChon && h.phucVu)
  return cu ? cu.ma : reNhat(ds)?.ma ?? null
}

/** "12 Lê Lợi, Phường Sài Gòn, Thành phố Hồ Chí Minh" — bỏ phần trống. */
export function ghepDiaChi(duong, phuong, tinh) {
  return [duong, phuong, tinh].map(x => String(x ?? '').trim()).filter(Boolean).join(', ')
}

/** Tên hiển thị của mã hãng lưu trên hóa đơn (hoa_don.don_vi_van_chuyen). */
export const TEN_HANG_VC = { GHTK: 'Giao Hàng Tiết Kiệm', GHN: 'Giao Hàng Nhanh', GRAB: 'Grab Express', AHAMOVE: 'Ahamove' }
