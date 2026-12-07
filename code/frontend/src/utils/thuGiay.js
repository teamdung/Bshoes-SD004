// #245: Thử giày cùng BShoes — phần logic thuần của khung chat (dễ test).

/** Câu gợi ý nhanh khi chưa có tin nào. anh = true → mở chọn ảnh trước. */
export const GOI_Y = [
  { chu: 'Gợi ý giày hợp với bộ đồ của tôi', anh: true, icon: 'bi-person-standing' },
  { chu: 'Tôi muốn thử một mẫu giày lên chân', anh: true, icon: 'bi-camera' },   // #247: AI gợi ý mẫu → bấm Thử lên ảnh
  { chu: 'Đi làm văn phòng nên chọn giày nào?', anh: false, icon: 'bi-briefcase' },
]

/** "Hôm nay còn 18 tin · 4 ảnh · 3 ảnh thử" (ảnh thử chỉ khi bật tạo ảnh, #247). */
export function moTaLuot(l, taoAnhBat = false) {
  if (!l) return ''
  if (l.conTin <= 0) return 'Hôm nay đã hết lượt nhắn — quay lại vào ngày mai nhé'
  const thu = l.toiDaTaoAnh > 0 && taoAnhBat ? ` · ${l.conTaoAnh} ảnh thử` : ''
  return `Hôm nay còn ${l.conTin} tin · ${Math.min(l.conAnh, l.conTin)} ảnh${thu}`
}

/** Tin tạm hiện ngay khi khách bấm gửi (id âm), thay bằng tin thật khi server trả về. */
export function tinTam(noiDung, anhUrl, id = -Date.now()) {
  return { id, nguoiGui: 'KHACH', noiDung: noiDung || '', anh: anhUrl || null, sanPham: [], thoiGian: new Date().toISOString().slice(0, 19), tam: true }
}

/** Bỏ tin tạm, thêm tin thật (không trùng id). */
export function thayTinTam(ds, moi) {
  const co = new Set(ds.filter(t => !t.tam).map(t => t.id))
  return [...ds.filter(t => !t.tam), ...moi.filter(t => t && !co.has(t.id))]
}
