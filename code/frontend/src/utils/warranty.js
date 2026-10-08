// Pure builder for the printable warranty slip HTML, used by the "In phiếu bảo hành"
// action on BaoHanhView.vue. Mirrors the visual style of receipt.js's slip.
// Input is a phiếu trả hàng / bảo hành (PhieuTraHangDto) from /api/bao-hanh.
import { vnd } from './format'

function fmtDate(s) { return s ? String(s).slice(0, 10) : '—' }

function esc(s) {
  return String(s ?? '').replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]))
}

/** Pure: build the printable warranty slip HTML from a phiếu bảo hành. */
export function buildWarrantyHtml(phieu) {
  const p = phieu || {}
  const dong = (p.dong || []).map(l => `
      <div><span>${esc(l.tenSanPham)} (${esc(l.sku)}) × ${esc(l.soLuong)}</span><span>${vnd(l.donGia)}</span></div>
      <div class="ly-do">Lỗi: ${esc(l.lyDo || '—')}</div>`).join('')

  return `<!doctype html><html><head><meta charset="utf-8"><title>${esc(p.ma)}</title>
    <style>
      *{font-family:'Segoe UI',Arial,sans-serif;box-sizing:border-box}
      body{width:320px;margin:0 auto;padding:12px;color:#111}
      h1{font-size:18px;text-align:center;margin:0 0 2px}
      .sub{text-align:center;font-size:11px;color:#555;margin-bottom:8px}
      .tag{text-align:center;margin:6px 0;font-weight:700;color:#0B895A}
      .meta{font-size:12px;margin-bottom:8px;border-bottom:1px dashed #999;padding-bottom:6px}
      .meta div{display:flex;justify-content:space-between;padding:1px 0;gap:8px}
      .meta .ly-do{color:#555;font-style:italic}
      .grp{font-weight:700;font-size:12px;margin:8px 0 4px;color:#0B895A;text-transform:uppercase}
      .thanks{text-align:center;font-size:11px;margin-top:10px;color:#555}
    </style></head><body>
    <h1>BShoes</h1>
    <div class="sub">Cửa hàng giày dép BShoes</div>
    <div class="tag">PHIẾU BẢO HÀNH</div>
    <div class="meta">
      <div><span>Mã phiếu</span><span><b>${esc(p.ma)}</b></span></div>
      <div><span>Hóa đơn</span><span>${esc(p.maHoaDon)}</span></div>
      <div><span>Khách hàng</span><span>${esc(p.tenKhach)}</span></div>
      <div><span>SĐT</span><span>${esc(p.soDienThoai)}</span></div>
      <div><span>Ngày tiếp nhận</span><span>${fmtDate(p.ngayYeuCau)}</span></div>
    </div>
    <div class="grp">Sản phẩm</div>
    <div class="meta">${dong || '<div>—</div>'}</div>
    <div class="grp">Xử lý</div>
    <div class="meta">
      <div><span>Trạng thái</span><span>${esc(p.trangThaiText)}</span></div>
      <div><span>Kiểm tra</span><span>${esc(p.ghiChuKiemTra || '—')}</span></div>
      <div><span>Hình thức</span><span>${esc(p.hinhThucXuLyText || '—')}</span></div>
    </div>
    <div class="thanks">Vui lòng giữ phiếu khi nhận lại sản phẩm. Cảm ơn quý khách!</div>
    </body></html>`
}
