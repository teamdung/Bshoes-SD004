// Thư viện ảnh sản phẩm (UC-AD-47). Mỗi ảnh: { url, mau } — mau null/'' là ảnh chung.

/**
 * Bộ ảnh hiện ở trang chi tiết cho màu đang chọn: ảnh riêng của màu đó trước, rồi ảnh chung.
 * Màu không có ảnh riêng thì chỉ ảnh chung; sản phẩm cũ chưa có thư viện thì dùng ảnh dự phòng
 * (ảnh biến thể / ảnh đại diện) để vẫn hiện được.
 * @param {Array<{url: string, mau?: string|null}>} anh
 * @param {string|null} mau
 * @param {Array<string|null|undefined>} duPhong
 * @returns {string[]} danh sách url, không trùng
 */
export function anhTheoMau(anh, mau, duPhong = []) {
  const ds = (anh || []).filter(a => a && a.url)
  const rieng = mau ? ds.filter(a => a.mau === mau) : []
  const chung = ds.filter(a => !a.mau)
  let urls = [...rieng, ...chung].map(a => a.url)
  // Chưa chọn màu và không có ảnh chung: hiện toàn bộ thư viện thay vì để trống.
  if (!urls.length && !mau) urls = ds.map(a => a.url)
  if (!urls.length) urls = duPhong.filter(Boolean)
  return [...new Set(urls)]
}

/** Đổi vị trí ảnh i sang i + buoc (−1 lên trước, +1 ra sau); ngoài biên thì giữ nguyên. */
export function doiCho(anh, i, buoc) {
  const j = i + buoc
  if (i < 0 || i >= anh.length || j < 0 || j >= anh.length) return [...anh]
  const kq = [...anh]
  ;[kq[i], kq[j]] = [kq[j], kq[i]]
  return kq
}

export const TOI_DA_ANH = 12
