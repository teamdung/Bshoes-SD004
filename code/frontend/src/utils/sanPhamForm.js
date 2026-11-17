// #172: trang Thêm / Chi tiết sản phẩm — tạo biến thể tự động, nhóm theo màu, áp giá / số lượng, ảnh theo màu.

/** Thuộc tính bắt buộc của sản phẩm (CSDL: 7 khóa ngoại NOT NULL) theo thứ tự hiện trên form. */
export const THUOC_TINH_SP = [
  { truong: 'loaiSP', nhan: 'Loại sản phẩm', ds: 'loaiSanPhamList', api: 'loai-san-pham' },
  { truong: 'thuongHieu', nhan: 'Thương hiệu', ds: 'thuongHieuList', api: 'thuong-hieu' },
  { truong: 'chatLieu', nhan: 'Chất liệu', ds: 'chatLieuList', api: 'chat-lieu' },
  { truong: 'kieuDang', nhan: 'Kiểu dáng', ds: 'kieuDangList', api: 'kieu-dang' },
  { truong: 'coGiay', nhan: 'Kiểu cổ giày', ds: 'kieuCoGiayList', api: 'kieu-co-giay' },
  { truong: 'dayGiay', nhan: 'Kiểu dây giày', ds: 'kieuDayGiayList', api: 'kieu-day-giay' },
  { truong: 'xuatXu', nhan: 'Xuất xứ', ds: 'xuatXuList', api: 'xuat-su' },
]

const khoa = (mau, size) => `${mau}|${size}`.toLowerCase()

/**
 * Thêm các tổ hợp màu × cỡ còn thiếu vào danh sách (giữ nguyên dòng đã có, kể cả biến thể đã lưu).
 * Dòng mới: { mau, size, ton, gia, moi: true }.
 */
export function taoBienThe(ds, maus, sizes, macDinh = {}) {
  const co = new Set((ds || []).map(r => khoa(r.mau, r.size)))
  const them = []
  for (const mau of maus || []) {
    for (const size of sizes || []) {
      if (co.has(khoa(mau, size))) continue
      co.add(khoa(mau, size))
      them.push({ mau, size, ton: macDinh.ton ?? 10, gia: macDinh.gia ?? '', moi: true })
    }
  }
  return { ds: [...(ds || []), ...them], soMoi: them.length }
}

/** Nhóm theo màu, giữ thứ tự xuất hiện: [{ mau, dong: [{ r, i }] }] (i = vị trí trong ds). */
export function nhomTheoMau(ds) {
  const nhom = new Map()
  ;(ds || []).forEach((r, i) => {
    if (!nhom.has(r.mau)) nhom.set(r.mau, { mau: r.mau, dong: [] })
    nhom.get(r.mau).dong.push({ r, i })
  })
  return [...nhom.values()]
}

/**
 * Áp số lượng / đơn giá cho các dòng (mau = null → tất cả). Ô trống thì giữ.
 * Số lượng chỉ áp cho dòng MỚI — tồn của biến thể đã lưu chỉ đổi qua phiếu nhập.
 */
export function apDung(ds, { ton, gia }, mau = null) {
  const co = v => v !== '' && v != null
  return (ds || []).map(r => (mau != null && r.mau !== mau ? r : {
    ...r,
    ...(co(gia) ? { gia: Number(gia) } : {}),
    ...(co(ton) && r.moi ? { ton: Number(ton) } : {}),
  }))
}

/** Lỗi đầu tiên của form (rỗng = hợp lệ). */
export function loiSanPham(f, ds) {
  if (!(f.ten || '').trim()) return 'Nhập tên sản phẩm'
  const thieu = THUOC_TINH_SP.find(t => !f[t.truong])
  if (thieu) return `Chọn ${thieu.nhan.toLowerCase()}`
  if (f.thoiHanBaoHanh !== '' && f.thoiHanBaoHanh != null && Number(f.thoiHanBaoHanh) < 0) return 'Thời hạn bảo hành không được âm'
  if (!(ds || []).length) return 'Chưa có biến thể — chọn màu, kích cỡ rồi bấm Tạo biến thể tự động'
  const r = ds.find(x => !(Number(x.gia) > 0))
  if (r) return `Đơn giá của ${r.mau} / ${r.size} phải lớn hơn 0`
  const t = ds.find(x => x.moi && !(Number(x.ton) >= 0))
  if (t) return `Số lượng tồn của ${t.mau} / ${t.size} không hợp lệ`
  return ''
}

/** Dòng mới → BienTheDto (trạng thái để server tự chọn theo tồn). */
export function dtoBienTheMoi(r) {
  return { mau: r.mau, size: r.size, ton: Number(r.ton) || 0, gia: Number(r.gia), tonToiThieu: 5, trangThai: null }
}

/** Ảnh theo màu: url ảnh đầu tiên gắn màu đó. */
export function anhCuaMau(anh, mau) {
  return (anh || []).find(a => a && a.mau === mau)?.url || ''
}

/** Đặt / thay / bỏ (url rỗng) ảnh đầu tiên của một màu; ảnh khác giữ nguyên. */
export function ganAnhMau(anh, mau, url) {
  const ds = [...(anh || [])]
  const i = ds.findIndex(a => a && a.mau === mau)
  if (!url) return i < 0 ? ds : ds.filter((_, j) => j !== i)
  if (i < 0) return [...ds, { url, mau }]
  ds[i] = { ...ds[i], url }
  return ds
}
