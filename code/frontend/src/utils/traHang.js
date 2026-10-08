// Logic thuần của màn đổi trả / bảo hành — tách khỏi view để test bằng vitest.
// Bộ mã khớp TraHangCodes.java / sqlBshoes.sql.

export const LOAI_PHIEU = [
  { value: 0, label: 'Trả hàng' },
  { value: 1, label: 'Bảo hành' },
]

const PHONE_RE = /^0\d{8,10}$/

// phieu_tra_hang.trang_thai: 0 Chờ kiểm tra, 1 Chờ duyệt, 2 Hợp lệ, 3 Từ chối, 4 Hoàn tất
const BUOC = ['Gửi yêu cầu', 'Kiểm tra', 'Duyệt', 'Xử lý']

/**
 * Thanh tiến trình của một phiếu: mỗi bước có state done | current | fail | todo.
 * Từ chối (3) dừng ở bước Duyệt, bước Xử lý không bao giờ tới.
 */
export function tienTrinh(trangThai) {
  const tt = Number(trangThai)
  if (tt === 3) return BUOC.map((label, i) => ({ label, state: i < 2 ? 'done' : i === 2 ? 'fail' : 'todo' }))
  const xong = tt === 4 ? 4 : tt + 1          // số bước đã xong
  return BUOC.map((label, i) => ({ label, state: i < xong ? 'done' : i === xong ? 'current' : 'todo' }))
}

/** Bước nhân viên làm tiếp theo cho phiếu ở trạng thái này (M-21), null khi phiếu đã đóng. */
export function buocTiepTheo(trangThai) {
  return { 0: 'kiem-tra', 1: 'duyet', 2: 'xu-ly' }[trangThai] || null
}

// phieu_tra_hang.hinh_thuc_xu_ly
export const HINH_THUC = [
  { value: 0, label: 'Trả lại khách', moTa: 'Không đổi kho, không hoàn tiền (vd. bảo hành sửa xong trả khách).' },
  { value: 1, label: 'Đổi mới', moTa: 'Đổi đúng biến thể đã mua, trừ kho; hàng cũ chuyển vào Sản phẩm trả về.' },
  { value: 2, label: 'Hoàn tiền', moTa: 'Hoàn đơn giá × số lượng; hàng cũ chuyển vào Sản phẩm trả về.' },
]

/** Tổng tiền hoàn nếu chọn hoàn tiền: đơn giá × số lượng từng dòng. */
export function tienHoanDuKien(phieu) {
  return (phieu?.dong || []).reduce((s, l) => s + Number(l.donGia) * Number(l.soLuong), 0)
}

/** Lớp màu huy hiệu theo trạng thái phiếu (cùng bảng màu b-* của storefront). */
export function badgeTrangThai(trangThai) {
  return { 0: 'b-wait', 1: 'b-wait', 2: 'b-done', 3: 'b-fail', 4: 'b-done' }[trangThai] || 'b-exp'
}

/** Kiểm tra ô tra cứu trước khi gọi API. Trả về thông báo lỗi hoặc ''. */
export function loiTraCuu(ma, sdt) {
  if (!String(ma || '').trim()) return 'Nhập mã hóa đơn (ví dụ HD001).'
  if (!PHONE_RE.test(String(sdt || '').replace(/\D/g, ''))) return 'Số điện thoại không hợp lệ.'
  return ''
}

/** Dòng đã quá hạn theo loại phiếu đang chọn (hạn trả 30 ngày / hạn bảo hành theo sản phẩm). */
export function quaHan(dong, loaiPhieu, now = new Date()) {
  const han = loaiPhieu === 1 ? dong.hanBaoHanh : dong.hanTraHang
  return !!han && new Date(han) < now
}

/**
 * Dựng body POST /tra-hang/khach/phieu từ trạng thái form.
 * chon: { [idHoaDonChiTiet]: { chon, soLuong, lyDo } }
 * → { ok: true, req } | { ok: false, message }
 */
export function dungYeuCau({ maHoaDon, soDienThoai, loaiPhieu, dong, chon }) {
  if (loaiPhieu !== 0 && loaiPhieu !== 1) return { ok: false, message: 'Chọn loại yêu cầu.' }
  const lines = []
  for (const d of dong || []) {
    const c = chon?.[d.idHoaDonChiTiet]
    if (!c?.chon) continue
    const sl = Number(c.soLuong)
    if (!Number.isInteger(sl) || sl < 1 || sl > d.conLai) {
      return { ok: false, message: `${d.sku}: số lượng phải từ 1 đến ${d.conLai}.` }
    }
    const lyDo = String(c.lyDo || '').trim()
    if (!lyDo) return { ok: false, message: `${d.sku}: nhập lý do.` }
    lines.push({ idHoaDonChiTiet: d.idHoaDonChiTiet, soLuong: sl, lyDo })
  }
  if (!lines.length) return { ok: false, message: 'Chọn ít nhất một sản phẩm.' }
  return {
    ok: true,
    req: { maHoaDon: String(maHoaDon).trim(), soDienThoai: String(soDienThoai).trim(), loaiPhieu, dong: lines },
  }
}
