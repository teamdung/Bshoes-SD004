// Logic thuần của màn đổi trả / bảo hành — tách khỏi view để test bằng vitest.
// Bộ mã khớp TraHangCodes.java / sqlBshoes.sql.

export const LOAI_PHIEU = [
  { value: 0, label: 'Trả hàng' },
  { value: 1, label: 'Bảo hành' },
]

const PHONE_RE = /^0\d{8,10}$/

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
