// UC-AD-64: xử lý nhiều đơn giao một lúc và in phiếu giao hàng. Hàm thuần để test được.
import { vnd } from './format'

/**
 * Chạy {@code thaoTac} cho từng đơn, LẦN LƯỢT, đơn lỗi không làm dừng các đơn còn lại.
 * @returns {Promise<{ ok: string[], loi: { ma: string, lyDo: string }[] }>}
 */
export async function chayHangLoat(dons, thaoTac) {
  const kq = { ok: [], loi: [] }
  for (const d of dons) {
    try {
      await thaoTac(d)
      kq.ok.push(d.ma)
    } catch (e) {
      kq.loi.push({ ma: d.ma, lyDo: e?.response?.data?.message || e?.message || 'Lỗi không rõ' })
    }
  }
  return kq
}

/** Câu thông báo cho người dùng sau một lô: số đơn xong và từng đơn lỗi kèm lý do. */
export function moTaKetQua(tenViec, kq) {
  const phan = [`${tenViec}: ${kq.ok.length} đơn xong`]
  if (kq.loi.length) phan.push(`${kq.loi.length} đơn lỗi — ` + kq.loi.map(l => `${l.ma}: ${l.lyDo}`).join('; '))
  return phan.join(', ')
}

/** Tiền thu hộ COD trên phiếu = số còn thiếu của đơn (đã trả trước / cọc thì không thu lại). */
export function tienThuHo(don) {
  return Math.max(0, Number(don?.tienConThieu) || 0)
}

const esc = (s) => String(s ?? '').replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]))

/**
 * HTML in phiếu giao hàng, mỗi đơn một trang: mã đơn + QR, người nhận, SĐT, địa chỉ, tiền thu
 * hộ, danh sách sản phẩm. {@code taoQr(text)} trả chuỗi SVG (app dùng zxing; test truyền bản giả).
 */
export function phieuGiaoHtml(dons, taoQr = () => '') {
  const trang = dons.map(d => {
    const cod = tienThuHo(d)
    const dong = (d.chiTiet || []).map(c =>
      `<tr><td>${esc(c.ten)}</td><td class="c">${esc(c.soLuong)}</td></tr>`).join('')
    return `<section class="phieu">
  <div class="dau"><div><div class="shop">BShoes — PHIẾU GIAO HÀNG</div>
    <div class="ma">${esc(d.ma)}</div></div><div class="qr">${taoQr(d.ma)}</div></div>
  <table class="tt">
    <tr><th>Người nhận</th><td>${esc(d.tenNguoiNhan || d.khach || '')}</td></tr>
    <tr><th>Điện thoại</th><td>${esc(d.soDienThoai || '')}</td></tr>
    <tr><th>Địa chỉ</th><td>${esc(d.diaChi || '')}</td></tr>
    ${d.ghiChu ? `<tr><th>Ghi chú</th><td>${esc(d.ghiChu)}</td></tr>` : ''}
  </table>
  <div class="cod">Thu hộ (COD): <b>${vnd(cod)}</b>${cod === 0 ? ' — đã thanh toán' : ''}</div>
  <table class="sp"><thead><tr><th>Sản phẩm</th><th class="c">SL</th></tr></thead><tbody>${dong}</tbody></table>
</section>`
  }).join('\n')
  return `<!doctype html><html><head><meta charset="utf-8"><title>Phiếu giao hàng</title><style>
body{font-family:Arial,sans-serif;font-size:13px;margin:0}
.phieu{padding:14px 18px;page-break-after:always;max-width:560px}
.dau{display:flex;justify-content:space-between;align-items:center;border-bottom:2px solid #000;padding-bottom:6px}
.shop{font-weight:700}.ma{font-size:22px;font-weight:800;letter-spacing:1px}.qr svg{width:96px;height:96px}
table{width:100%;border-collapse:collapse;margin-top:8px}.tt th{text-align:left;width:90px;vertical-align:top;padding:2px 0}
.cod{margin-top:8px;font-size:15px;border:1px dashed #000;padding:6px}.sp th,.sp td{border-bottom:1px solid #ccc;padding:3px 0}.c{text-align:center;width:40px}
</style></head><body>${trang}</body></html>`
}
