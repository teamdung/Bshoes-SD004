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

// UC-AD-52: lý do trả hàng chọn sẵn (khớp TraHangRules.LY_DO_TRA); "Khác" gửi "Khác: <mô tả>".
export const LY_DO_TRA = ['Sai size', 'Lỗi sản phẩm', 'Giao sai mẫu / màu', 'Không giống mô tả', 'Khác']
export const TOI_DA_ANH = 5
const KIEU_ANH = ['image/jpeg', 'image/png', 'image/webp']
const KIEU_VIDEO = ['video/mp4', 'video/webm', 'video/quicktime']
export const VIDEO_TOI_DA_BYTE = 15 * 1024 * 1024
export const VIDEO_TOI_DA_GIAY = 60

/** Tệp bằng chứng khách chọn: 'anh' | 'video', hoặc { loi } khi sai định dạng / quá lớn. */
export function loaiTepBangChung(file) {
  if (!file) return { loi: 'Chưa chọn tệp.' }
  if (KIEU_ANH.includes(file.type)) return file.size > 10 * 1024 * 1024 ? { loi: 'Ảnh quá lớn (tối đa 10MB).' } : 'anh'
  if (KIEU_VIDEO.includes(file.type)) return file.size > VIDEO_TOI_DA_BYTE ? { loi: 'Video tối đa 15MB.' } : 'video'
  return { loi: 'Chỉ nhận ảnh JPG / PNG / WebP hoặc video MP4 / WebM / MOV.' }
}

/**
 * Dựng body POST /tra-hang/khach/phieu từ trạng thái form.
 * chon: { [idHoaDonChiTiet]: { chon, soLuong, lyDo, khac } } — trả hàng: lyDo là một mục của
 * LY_DO_TRA, "Khác" lấy mô tả ở `khac`; bảo hành: lyDo gõ tự do.
 * Trả hàng bắt buộc ≥ 1 ảnh và không gửi được dòng đã quá hạn trả.
 * → { ok: true, req } | { ok: false, message }
 */
export function dungYeuCau({ maHoaDon, soDienThoai, loaiPhieu, dong, chon, anh = [], video = [], now = new Date() }) {
  if (loaiPhieu !== 0 && loaiPhieu !== 1) return { ok: false, message: 'Chọn loại yêu cầu.' }
  const lines = []
  for (const d of dong || []) {
    const c = chon?.[d.idHoaDonChiTiet]
    if (!c?.chon) continue
    const sl = Number(c.soLuong)
    if (!Number.isInteger(sl) || sl < 1 || sl > d.conLai) {
      return { ok: false, message: `${d.sku}: số lượng phải từ 1 đến ${d.conLai}.` }
    }
    let lyDo = String(c.lyDo || '').trim()
    if (loaiPhieu === 0) {
      if (quaHan(d, 0, now)) return { ok: false, message: `${d.sku}: đã quá hạn đổi trả, không gửi được yêu cầu trả hàng.` }
      if (!LY_DO_TRA.includes(lyDo)) return { ok: false, message: `${d.sku}: chọn lý do trả hàng.` }
      if (lyDo === 'Khác') {
        const khac = String(c.khac || '').trim()
        if (!khac) return { ok: false, message: `${d.sku}: ghi rõ lý do khác.` }
        lyDo = `Khác: ${khac}`
      }
    }
    if (!lyDo) return { ok: false, message: `${d.sku}: nhập lý do.` }
    lines.push({ idHoaDonChiTiet: d.idHoaDonChiTiet, soLuong: sl, lyDo })
  }
  if (!lines.length) return { ok: false, message: 'Chọn ít nhất một sản phẩm.' }
  if (loaiPhieu === 0 && !anh.length) return { ok: false, message: 'Thêm ít nhất 1 ảnh chụp sản phẩm để gửi yêu cầu trả hàng.' }
  if (anh.length > TOI_DA_ANH) return { ok: false, message: `Tối đa ${TOI_DA_ANH} ảnh.` }
  if (video.length > 1) return { ok: false, message: 'Tối đa 1 video.' }
  return {
    ok: true,
    req: { maHoaDon: String(maHoaDon).trim(), soDienThoai: String(soDienThoai).trim(), loaiPhieu, dong: lines, anh, video },
  }
}

/**
 * Tiến độ khách thấy (UC-AD-52): Gửi yêu cầu → Chờ duyệt / Đã duyệt / Từ chối → (trả hàng) Đã
 * nhận hàng trả → Đã hoàn tiền / Đã đổi hàng mới / Đã xử lý. Mỗi bước { label, state, ngay, ghiChu },
 * state: done | current | fail | todo.
 */
export function tienDoKhach(p) {
  const tt = Number(p?.trangThai)
  const traHang = Number(p?.loaiPhieu) === 0
  const buoc = [{ label: 'Đã gửi yêu cầu', state: 'done', ngay: p?.ngayYeuCau }]
  if (tt === 3) {
    buoc.push({ label: 'Từ chối', state: 'fail', ngay: p?.ngayDuyet, ghiChu: p?.ghiChuDuyet })
    return buoc
  }
  const daDuyet = tt === 2 || tt === 4
  buoc.push(daDuyet
    ? { label: 'Đã duyệt', state: 'done', ngay: p?.ngayDuyet }
    : { label: 'Chờ duyệt', state: 'current' })
  if (traHang) {
    buoc.push(p?.ngayNhanHangTra
      ? { label: 'Đã nhận hàng trả', state: 'done', ngay: p.ngayNhanHangTra }
      : { label: 'Nhận hàng trả', state: daDuyet ? 'current' : 'todo', ghiChu: daDuyet ? 'Gửi sản phẩm về cửa hàng để được xử lý.' : '' })
  }
  const ketQua = { 2: 'Đã hoàn tiền', 1: 'Đã đổi hàng mới', 0: traHang ? 'Đã trả lại hàng' : 'Đã bảo hành xong' }
  buoc.push(tt === 4
    ? { label: ketQua[p?.hinhThucXuLy] || 'Đã xử lý', state: 'done', ngay: p?.ngayXuLy }
    : { label: traHang ? 'Hoàn tiền / đổi hàng' : 'Xử lý', state: daDuyet && (!traHang || p?.ngayNhanHangTra) ? 'current' : 'todo' })
  return buoc
}
