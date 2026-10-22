// Màn Khuyến mãi › Phiếu giảm giá (UC-AD-15). API trả thời gian dạng Instant
// ("2026-01-01T00:00:00Z") — ô <input type="date"> chỉ nhận "yyyy-MM-dd".

/** Instant / chuỗi ngày → "yyyy-MM-dd" cho ô nhập ngày; không hợp lệ → ''. */
export function ngayInput(s) {
  const m = /^(\d{4}-\d{2}-\d{2})/.exec(String(s ?? ''))
  return m ? m[1] : ''
}

/** Instant / chuỗi ngày → "dd/MM/yyyy" để hiển thị trong bảng. */
export function ngayHienThi(s) {
  const d = ngayInput(s)
  return d ? d.split('-').reverse().join('/') : ''
}

/** Kiểm tra form trước khi gửi, cùng luật với PhieuGiamGiaServiceImpl.validate. '' = hợp lệ. */
export function loiPhieu(f) {
  if (!String(f?.ten ?? '').trim()) return 'Nhập tên phiếu giảm giá.'
  const giaTri = Number(f.giaTri)
  if (!(giaTri > 0)) return 'Giá trị giảm phải lớn hơn 0.'
  if (Number(f.loai) === 0 && giaTri > 100) return 'Giảm theo phần trăm không được quá 100%.'
  const bd = ngayInput(f.batDau), kt = ngayInput(f.ketThuc)
  if (!bd || !kt) return 'Nhập đủ ngày bắt đầu và ngày kết thúc.'
  if (kt <= bd) return 'Ngày kết thúc phải sau ngày bắt đầu.'
  if (Number(f.soLuong) < 0) return 'Số lượng không được âm.'
  return ''
}
