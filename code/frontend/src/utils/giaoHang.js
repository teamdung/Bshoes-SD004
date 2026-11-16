// #162 UC-AD-96: giao hàng thất bại — lý do cố định (khớp GiaoHangLyDo.java / CK_lgh_ly_do) và kiểm tra form.

export const LY_DO_GIAO_THAT_BAI = [
  { value: 'KHONG_LIEN_LAC_DUOC', label: 'Không liên lạc được' },
  { value: 'KHONG_NGHE_MAY', label: 'Không nghe máy' },
  { value: 'HEN_NGAY_KHAC', label: 'Khách hẹn ngày khác' },
  { value: 'SAI_DIA_CHI', label: 'Sai địa chỉ' },
  { value: 'TU_CHOI_NHAN', label: 'Khách từ chối nhận' },
  { value: 'KHAC', label: 'Khác' },
]

/** Tối đa số lần giao; lần thất bại thứ 3 thì chuyển hoàn hàng. */
export const TOI_DA_LAN_GIAO = 3

/** Ngày hôm nay dạng yyyy-MM-dd theo giờ máy (so với ô input type="date"). */
export function homNay(d = new Date()) {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

/** Lỗi đầu tiên của form ghi giao thất bại, '' nếu hợp lệ. f = { lyDo, ghiChu, ngayHenGiaoLai }. */
export function loiGiaoThatBai(f, hom = homNay()) {
  if (!LY_DO_GIAO_THAT_BAI.some(x => x.value === f.lyDo)) return 'Chọn lý do giao thất bại.'
  const gc = (f.ghiChu || '').trim()
  if (f.lyDo === 'KHAC' && !gc) return 'Ghi rõ lý do khác.'
  if (gc.length > 255) return 'Ghi chú tối đa 255 ký tự.'
  if (f.ngayHenGiaoLai && f.ngayHenGiaoLai < hom) return 'Ngày hẹn giao lại không được trước hôm nay.'
  return ''
}

/**
 * Lần thất bại sắp ghi có làm đơn chuyển hoàn hàng không (để hỏi lại trước khi gửi):
 * đã thất bại 2 lần (lần này là lần 3) hoặc khách từ chối nhận.
 */
export function seChuyenHoanHang(soLanThatBai, lyDo) {
  return (Number(soLanThatBai) || 0) + 1 >= TOI_DA_LAN_GIAO || lyDo === 'TU_CHOI_NHAN'
}
