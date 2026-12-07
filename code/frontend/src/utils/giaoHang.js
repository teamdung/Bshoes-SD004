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

/** #163 UC-AD-97: "số nhà, phường, Tỉnh" → { cuThe, tinh } (tỉnh = phần sau dấu phẩy cuối, giữ cố định). */
export function tachDiaChi(diaChi) {
  const s = String(diaChi || '')
  const i = s.lastIndexOf(',')
  if (i < 0) return { cuThe: '', tinh: '' }
  return { cuThe: s.slice(0, i).trim(), tinh: s.slice(i + 1).trim() }
}

/** Lỗi đầu tiên của form khách cập nhật giao lại, '' nếu hợp lệ. f = { soDienThoai, diaChiCuThe, ngayHen }. */
export function loiCapNhatGiaoLai(don, f, hom = homNay()) {
  const sdt = (f.soDienThoai || '').trim()
  if (!/^0\d{9,10}$/.test(sdt)) return 'Số điện thoại không hợp lệ.'
  const cuThe = (f.diaChiCuThe || '').trim()
  if (!cuThe) return 'Nhập số nhà, tên đường, phường / xã.'
  if (f.ngayHen && f.ngayHen < hom) return 'Ngày hẹn giao lại không được trước hôm nay.'
  const doiSdt = sdt !== don.soDienThoai
  const doiDiaChi = cuThe !== tachDiaChi(don.diaChi).cuThe
  if (!doiSdt && !doiDiaChi && !f.ngayHen) return 'Bạn chưa thay đổi thông tin nào.'
  return ''
}

/** #174: số giờ trước hạn xác nhận COD thì tô đỏ "sắp quá hạn". */
export const GIO_SAP_QUA_HAN = 6

/**
 * #174: nhãn hạn xác nhận đơn COD. han = ISO; trả { nhan, sapHet } hoặc null khi không có hạn.
 * Còn ≥ 1 giờ: "Còn n giờ"; dưới 1 giờ: "Còn n phút"; đã qua: "Quá hạn" (hệ thống sẽ tự hủy trong lần quét tới).
 */
export function hanXacNhanCod(han, bayGio = Date.now()) {
  if (!han) return null
  const ms = new Date(han).getTime() - bayGio
  if (Number.isNaN(ms)) return null
  if (ms <= 0) return { nhan: 'Quá hạn xác nhận', sapHet: true }
  const phut = Math.floor(ms / 60000)
  const nhan = phut >= 60 ? `Còn ${Math.floor(phut / 60)} giờ để xác nhận` : `Còn ${Math.max(phut, 1)} phút để xác nhận`
  return { nhan, sapHet: ms < GIO_SAP_QUA_HAN * 3600000 }
}
