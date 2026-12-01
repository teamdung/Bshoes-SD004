// #235: phím Enter để xác nhận trên toàn hệ thống (một bộ lắng nghe ở document, gắn trong main.js).
// - Trong hộp thoại (.modal.show): Enter = nút xác nhận chính CUỐI CÙNG ở chân hộp thoại (bỏ Hủy / Đóng / nút phụ).
// - Ngoài hộp thoại: Enter khi đang gõ trong 1 ô = nút chính DUY NHẤT của khung chứa ô đó (.card / [data-enter-form] / …);
//   khung có từ 2 nút chính trở lên thì không làm gì (tránh bấm nhầm).
// Không bao giờ ăn Enter: ô nhiều dòng, ô chọn, ô đã có Enter riêng ([data-enter-rieng]), ô trong <form> (form tự gửi),
// đang gõ bộ gõ tiếng Việt, vùng [data-khong-enter] (bán tại quầy, đặt hàng, thanh toán), nút Xóa / Hủy / Đăng xuất / Đóng.

/** Nút "chính" theo màu Bootstrap: nền đặc primary / success / danger / dark / warning / info (không tính outline, link, secondary). */
const MAU_CHINH = /(^|\s)btn-(primary|success|danger|dark|warning|info)(\s|$)/
/** Form trang: nút có chữ này không bấm bằng Enter (tránh xóa / hủy nhầm khi đang gõ). */
const CHU_CAM = /(x[oó]a|xoá|h[uủ]y|huỷ|đăng xuất|đóng|từ chối)/i
/** Hộp thoại: chỉ bỏ nút thoát đúng nghĩa ("Hủy", "Đóng"…); "Xoá", "Hủy đơn", "Đăng xuất" là nút đồng ý của hộp xác nhận. */
const CHU_THOAT = /^(h[uủ]y( bỏ)?|huỷ( bỏ)?|đóng|thoát|quay lại|không)$/i

/** nut: { cls, chu, tat (disabled), an (đang ẩn), khongEnter }; hopThoai = đang ở chân hộp thoại. */
export function laNutChinh(nut, hopThoai = false) {
  if (!nut || nut.tat || nut.an || nut.khongEnter || !MAU_CHINH.test(nut.cls || '')) return false
  const chu = (nut.chu || '').trim()
  return hopThoai ? !CHU_THOAT.test(chu) : !CHU_CAM.test(chu)
}

/** Hộp thoại: nút chính cuối cùng ở chân; trả về chỉ số hoặc -1. */
export function chonNutHopThoai(dsNut) {
  for (let i = dsNut.length - 1; i >= 0; i--) if (laNutChinh(dsNut[i], true)) return i
  return -1
}

/** Khung form ngoài hộp thoại: chỉ khi có đúng 1 nút chính; trả về chỉ số hoặc -1. */
export function chonNutKhung(dsNut) {
  const ds = dsNut.map((n, i) => (laNutChinh(n) ? i : -1)).filter(i => i >= 0)
  return ds.length === 1 ? ds[0] : -1
}

const KHUNG = '[data-enter-form], .card, .tq, .bb-khung, .cl-card, .card-x'
const moTa = (b) => ({ cls: b.className, chu: b.textContent, tat: b.disabled, an: b.offsetParent === null, khongEnter: b.hasAttribute('data-khong-enter') })

export function xuLyEnter(e) {
  if (e.key !== 'Enter' || e.defaultPrevented || e.isComposing || e.keyCode === 229) return
  if (e.shiftKey || e.ctrlKey || e.altKey || e.metaKey) return
  const t = e.target
  if (!t || typeof t.closest !== 'function') return
  if (t.closest('[data-khong-enter], [data-enter-rieng], textarea, select, [contenteditable=""], [contenteditable="true"]')) return
  if (t.closest('button, a, [role="button"], summary, label')) return   // Enter trên nút / link: để trình duyệt tự bấm
  if (t.tagName === 'INPUT' && t.form) return                          // ô trong <form>: form tự gửi
  let nut = null
  const modal = t.closest('.modal.show')
  if (modal) {
    const ds = [...(modal.querySelector('.modal-footer')?.querySelectorAll('button') || [])]
    const i = chonNutHopThoai(ds.map(moTa))
    nut = i >= 0 ? ds[i] : null
  } else {
    if (t.tagName !== 'INPUT') return
    const khung = t.closest(KHUNG)
    if (!khung) return
    const ds = [...khung.querySelectorAll('button')].filter(b => !b.closest('.modal'))
    const i = chonNutKhung(ds.map(moTa))
    nut = i >= 0 ? ds[i] : null
  }
  if (!nut) return
  e.preventDefault()
  nut.click()
}

let daCai = false
export function caiPhimEnter(doc = document) {
  if (daCai) return
  daCai = true
  doc.addEventListener('keydown', xuLyEnter)
}
