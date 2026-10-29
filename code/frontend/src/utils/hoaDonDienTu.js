// Hóa đơn điện tử MÔ PHỎNG (UC-AD-67): kiểm tra thông tin người mua, đọc số tiền bằng chữ,
// HTML để in / lưu PDF qua hộp thoại in của trình duyệt. Hàm thuần để test được.
import { vnd } from './format'

/** Lỗi đầu tiên của form người mua, '' nếu hợp lệ — cùng luật với HoaDonDienTuService. */
export function kiemTraNguoiMua(f) {
  const t = k => String(f?.[k] ?? '').trim()
  if (!t('tenDonVi')) return 'Nhập tên đơn vị.'
  if (!/^\d{10}(-\d{3})?$/.test(t('maSoThue'))) return 'Mã số thuế gồm 10 chữ số, hoặc 10 chữ số - 3 chữ số (chi nhánh).'
  if (!t('diaChi')) return 'Nhập địa chỉ đơn vị.'
  if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(t('email'))) return 'Email nhận hóa đơn không hợp lệ.'
  return ''
}

const SO = ['không', 'một', 'hai', 'ba', 'bốn', 'năm', 'sáu', 'bảy', 'tám', 'chín']

function docBaSo(n, day) {
  const tram = Math.floor(n / 100), chuc = Math.floor(n / 10) % 10, dv = n % 10
  const p = []
  if (day || tram) p.push(SO[tram] + ' trăm')
  if (chuc > 1) p.push(SO[chuc] + ' mươi')
  else if (chuc === 1) p.push('mười')
  else if ((day || tram) && dv) p.push('lẻ')
  if (dv === 1 && chuc > 1) p.push('mốt')
  else if (dv === 5 && chuc >= 1) p.push('lăm')
  else if (dv === 4 && chuc > 1) p.push('tư')
  else if (dv) p.push(SO[dv])
  return p.join(' ')
}

/** 3000000 → "Ba triệu đồng chẵn"; 1445455 → "Một triệu bốn trăm bốn mươi lăm nghìn bốn trăm năm mươi lăm đồng". */
export function docSoTien(soTien) {
  let n = Math.round(Math.abs(Number(soTien) || 0))
  if (n === 0) return 'Không đồng'
  const DV = ['', ' nghìn', ' triệu', ' tỷ']
  const nhom = []
  while (n > 0) { nhom.push(n % 1000); n = Math.floor(n / 1000) }
  const p = []
  for (let i = nhom.length - 1; i >= 0; i--) {
    if (!nhom[i]) continue
    // nhóm tỷ lặp lại cho số lớn hơn nghìn tỷ: 1.000.000.000.000 = "một nghìn tỷ"
    const dv = i >= 4 ? DV[i - 3] + ' tỷ' : DV[i]
    p.push(docBaSo(nhom[i], i < nhom.length - 1) + dv)
  }
  const chu = p.join(' ').replace(/\s+/g, ' ').trim()
  const chan = Math.round(Math.abs(Number(soTien) || 0)) % 1000 === 0 ? ' chẵn' : ''
  return chu.charAt(0).toUpperCase() + chu.slice(1) + ' đồng' + chan
}

const esc = (s) => String(s ?? '').replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]))
const ngay = (iso) => {
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', day: '2-digit', month: '2-digit', year: 'numeric' })
}

/** HTML hóa đơn điện tử mô phỏng (một trang A4) từ HoaDonDienTuDto. */
export function hoaDonDienTuHtml(d) {
  const dong = (d.dong || []).map(l => `<tr><td class="c">${l.stt}</td><td>${esc(l.tenHang)}<div class="sku">${esc(l.sku)}</div></td>
    <td class="c">${esc(l.donViTinh)}</td><td class="c">${l.soLuong}</td><td class="r">${vnd(l.donGia)}</td><td class="r">${vnd(l.thanhTien)}</td></tr>`).join('')
  const giam = Number(d.tienGiamGia) > 0 ? `<tr><td colspan="5" class="r">Giảm giá</td><td class="r">−${vnd(d.tienGiamGia)}</td></tr>` : ''
  const ship = Number(d.phiShip) > 0 ? `<tr><td colspan="5" class="r">Phí vận chuyển</td><td class="r">${vnd(d.phiShip)}</td></tr>` : ''
  const canhBao = d.trangThai && d.trangThai !== 'Hợp lệ' ? `<div class="canh-bao">${esc(d.trangThai)}</div>` : ''
  return `<!doctype html><html><head><meta charset="utf-8"><title>Hóa đơn điện tử ${esc(d.kyHieu)} số ${d.soHoaDon}</title><style>
body{font-family:Arial,sans-serif;font-size:13px;margin:24px;color:#111;position:relative}
.wm{position:fixed;top:40%;left:0;right:0;text-align:center;font-size:72px;font-weight:800;color:rgba(200,0,0,.08);transform:rotate(-20deg);pointer-events:none}
h1{font-size:20px;text-align:center;margin:4px 0}.sub{text-align:center;color:#555}
.mp{border:1px dashed #c00;color:#c00;padding:6px;text-align:center;margin:8px 0;font-weight:700}
.canh-bao{border:2px solid #c00;background:#fee;color:#900;padding:8px;margin:8px 0;font-weight:700;text-align:center}
table{width:100%;border-collapse:collapse;margin-top:8px}th,td{border:1px solid #999;padding:4px 6px;vertical-align:top}
.ben td{border:none;padding:2px 0}.c{text-align:center}.r{text-align:right}.sku{color:#666;font-size:11px}
.tong td{font-weight:700}.chu{margin-top:6px;font-style:italic}
</style></head><body>
<div class="wm">MÔ PHỎNG</div>
<h1>HÓA ĐƠN GIÁ TRỊ GIA TĂNG</h1>
<div class="sub">(Hóa đơn điện tử — bản mô phỏng phục vụ đồ án)</div>
<div class="sub">Ký hiệu: <b>${esc(d.kyHieu)}</b> · Số: <b>${String(d.soHoaDon).padStart(7, '0')}</b> · Ngày ${ngay(d.ngayLap)}</div>
<div class="mp">MÔ PHỎNG — không có giá trị pháp lý, không gửi cơ quan thuế</div>
${canhBao}
<table class="ben">
<tr><td><b>Đơn vị bán:</b> ${esc(d.nguoiBan?.ten)} · MST ${esc(d.nguoiBan?.maSoThue)} · ${esc(d.nguoiBan?.diaChi)}</td></tr>
<tr><td><b>Đơn vị mua:</b> ${esc(d.tenDonVi)}</td></tr>
<tr><td><b>Mã số thuế:</b> ${esc(d.maSoThue)}</td></tr>
<tr><td><b>Địa chỉ:</b> ${esc(d.diaChi)}</td></tr>
<tr><td><b>Email nhận hóa đơn:</b> ${esc(d.email)}</td></tr>
<tr><td><b>Hóa đơn bán hàng gốc:</b> ${esc(d.maHoaDon)} · <b>Mã tra cứu:</b> ${esc(d.maTraCuu)}</td></tr>
</table>
<table>
<thead><tr><th>STT</th><th>Tên hàng hóa</th><th>ĐVT</th><th>SL</th><th>Đơn giá</th><th>Thành tiền</th></tr></thead>
<tbody>${dong}
<tr><td colspan="5" class="r">Cộng tiền hàng</td><td class="r">${vnd(d.tongTienHang)}</td></tr>${giam}${ship}
<tr><td colspan="5" class="r">Tiền trước thuế</td><td class="r">${vnd(d.tienTruocThue)}</td></tr>
<tr><td colspan="5" class="r">Thuế GTGT (${d.thueSuat}%)</td><td class="r">${vnd(d.tienThue)}</td></tr>
<tr class="tong"><td colspan="5" class="r">Tổng tiền thanh toán</td><td class="r">${vnd(d.tongThanhToan)}</td></tr>
</tbody></table>
<div class="chu">Số tiền viết bằng chữ: ${docSoTien(d.tongThanhToan)}.</div>
</body></html>`
}
