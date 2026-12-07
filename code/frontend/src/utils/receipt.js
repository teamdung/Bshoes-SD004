// Shared receipt builder + printer — hóa đơn in nhiệt (khổ ~80mm), dùng cho màn Bán tại quầy (phiếu tạm tính /
// in khi thanh toán), danh sách Hóa Đơn và trang Chi tiết hóa đơn (xem trước rồi In / Lưu PDF — #192).
//
// Normalized `receipt` shape (all callers must map into this before calling):
//   {
//     ma: string,                 // invoice code
//     ngay: string,               // display date/time (already formatted) — ngày lập hóa đơn
//     khach: string,              // customer display name
//     sdt?, diaChi?: string,      // #192: SĐT / địa chỉ nhận (đơn giao)
//     loai?: string,              // #192: "Tại quầy" / "Tại quầy - giao hàng" / "Online"
//     hinhThuc: string,           // payment method label
//     items: [{ ten, mota?, sku?, soLuong, donGia, thanhTien }],
//     tamTinh: number,            // tổng tiền hàng trước giảm
//     giamGia: number,
//     phiShip: number,
//     phaiTra: number,
//     daThanhToan?, conLai?: number,  // #192: đã trả / còn phải thu (đơn COD, đơn cọc)
//     paid?: boolean,             // true = "HÓA ĐƠN BÁN HÀNG", false = "PHIẾU TẠM TÍNH" (default true)
//     khachDua?: number,          // cash given (shown only when paid + provided)
//     tienThua?: number,          // change (shown alongside khachDua)
//   }
import { vnd, ngayGio } from './format'
import { CUA_HANG } from '../config/cuaHang'
import { BrowserQRCodeSvgWriter } from '@zxing/browser'
import { loaiHoaDon, tenKhach } from './hoaDonQl'
import { moTaHinhThuc } from './thanhToan'

const esc = (s) => String(s ?? '').replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]))

/** SVG mã QR (nội dung = mã hóa đơn để tra cứu); không tạo được (môi trường không có DOM) → ''. */
export function qrSvg(text, kichThuoc = 96) {
  try { return text ? new BrowserQRCodeSvgWriter().write(String(text), kichThuoc, kichThuoc).outerHTML : '' } catch { return '' }
}

/** #192: HoaDonDto (danh sách / chi tiết hóa đơn) → receipt. */
export function receiptTuHoaDon(c) {
  const giamGia = (Number(c.tienGiamGia) || 0) + (Number(c.tienGiamDiem) || 0)
  const tongTien = Number(c.tongTien) || 0
  const phiShip = Number(c.phiShip) || 0
  return {
    ma: c.ma, ngay: ngayGio(c.ngayTao), khach: tenKhach(c),
    sdt: c.soDienThoai || '', diaChi: c.diaChi || '', loai: loaiHoaDon(c).label,
    hinhThuc: moTaHinhThuc(c.thanhToans) || c.phuongThucThanhToan || '',
    items: (c.chiTiet || []).map(d => ({ ten: d.ten, sku: d.sku, soLuong: d.soLuong, donGia: d.donGia,
      thanhTien: d.thanhTien != null ? d.thanhTien : (d.donGia || 0) * (d.soLuong || 0) })),
    tamTinh: c.tongTienBanDau != null ? Number(c.tongTienBanDau) : tongTien + giamGia - phiShip,
    giamGia, phiShip, phaiTra: tongTien,
    daThanhToan: Number(c.tongTienDaThanhToan) || 0, conLai: Number(c.tienConThieu) || 0,
    paid: true,
  }
}

/** Pure: build the printable receipt HTML from a normalized receipt object. `qr` = SVG mã QR (mặc định tự tạo). */
export function buildReceiptHtml(receipt, { qr, inLuc = new Date() } = {}) {
  const r = receipt || {}
  const items = Array.isArray(r.items) ? r.items : []
  const paid = r.paid !== false
  const ma = esc(r.ma)
  const ngay = String(r.ngay || '').split(/[ ,]+/)
  const ngayHd = esc(ngay.find(x => x.includes('/')) || r.ngay || '')
  const gioIn = `${String(inLuc.getHours()).padStart(2, '0')}:${String(inLuc.getMinutes()).padStart(2, '0')}`
  const maQr = qr !== undefined ? qr : qrSvg(r.ma)

  const rows = items.map(it => {
    const thanhTien = it.thanhTien != null ? it.thanhTien : (it.donGia || 0) * (it.soLuong || 0)
    const phu = [it.mota, it.sku].filter(Boolean).map(esc).join(' - ')
    return `
    <tr class="sp">
      <td><b>${esc(it.ten)}</b>${phu ? `<div class="phu">${phu}</div>` : ''}<div class="phu">ĐG: ${vnd(it.donGia || 0)}</div></td>
      <td class="c">${esc(it.soLuong)}</td>
      <td class="r">${vnd(thanhTien)}</td>
    </tr>`
  }).join('')
  const dong = (nhan, giaTri, cls = '') => `<div class="d ${cls}"><span>${nhan}</span><span>${giaTri}</span></div>`

  return `<!doctype html><html><head><meta charset="utf-8"><title>${ma}</title>
    <style>
      *{font-family:'Segoe UI',Arial,sans-serif;box-sizing:border-box}
      body{width:300px;margin:0 auto;padding:14px 10px;color:#111;font-size:11.5px;line-height:1.45}
      h1{font-size:17px;text-align:center;margin:0 0 4px;letter-spacing:.5px;text-transform:uppercase}
      .dc{text-align:center;color:#333}
      .cat{border-top:1px dashed #555;margin:7px 0}
      .tieu{text-align:center;font-weight:700;letter-spacing:.3px}
      .d{display:flex;justify-content:space-between;gap:8px}
      table{width:100%;border-collapse:collapse}
      th{font-weight:700;text-align:left;padding:2px 0}
      td{padding:3px 0;vertical-align:top}
      .c{text-align:center;width:28px}.r{text-align:right;white-space:nowrap}
      .phu{color:#555;font-size:10.5px}
      .tong{font-weight:800;font-size:12.5px;text-transform:uppercase}
      .qr{text-align:center;margin-top:8px}.qr svg{width:96px;height:96px}
      .qr div{font-size:10px;color:#444}
      .cam-on{text-align:center;margin-top:6px}
    </style></head><body>
    <h1>${esc(CUA_HANG.ten)}</h1>
    <div class="dc">${esc(CUA_HANG.diaChi)}</div>
    <div class="dc">Hotline: ${esc(CUA_HANG.hotline)}</div>
    <div class="cat"></div>
    <div class="tieu">${paid ? 'HÓA ĐƠN BÁN HÀNG' : 'PHIẾU TẠM TÍNH'}</div>
    <div class="cat"></div>
    ${dong(`Ngày: ${ngayHd}`, `Số: ${ma}`)}
    ${dong(`In lúc: ${gioIn}`, r.loai ? `Loại: ${esc(r.loai)}` : '')}
    <div style="margin-top:5px">Khách: ${esc(r.khach || 'Khách lẻ')}</div>
    ${r.sdt ? `<div>SĐT: ${esc(r.sdt)}</div>` : ''}
    ${r.diaChi ? `<div>Đ/c: ${esc(r.diaChi)}</div>` : ''}
    <div class="cat"></div>
    <table>
      <thead><tr><th>Tên hàng</th><th class="c">SL</th><th class="r">Tiền</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
    <div class="cat"></div>
    ${dong('Tổng tiền', vnd(r.tamTinh))}
    ${dong('Giảm giá', vnd(r.giamGia || 0))}
    ${dong('Phí vận chuyển', vnd(r.phiShip || 0))}
    <div class="cat"></div>
    ${dong('Tổng thanh toán', vnd(r.phaiTra), 'tong')}
    <div class="cat"></div>
    ${r.hinhThuc ? dong('Thanh toán', esc(r.hinhThuc)) : ''}
    ${Number(r.conLai) > 0 ? dong('Đã thanh toán', vnd(r.daThanhToan || 0)) + dong('<b>Còn phải thu</b>', `<b>${vnd(r.conLai)}</b>`) : ''}
    ${paid && r.khachDua ? dong('Khách đưa', vnd(r.khachDua)) + dong('Tiền thừa', vnd(r.tienThua)) : ''}
    ${maQr ? `<div class="qr">${maQr}<div>Quét để tra cứu: ${ma}</div></div>` : ''}
    <div class="cam-on">Cảm ơn quý khách!</div>
    </body></html>`
}

/**
 * Inject an already-built HTML document into a hidden iframe and print it.
 * Hardened vs. the original inline version: no silent empty catch (failures are
 * logged and reported to the caller via the return value), and printing waits for
 * the iframe document to actually be ready (onload + readyState + rAF) instead of
 * firing after a bare 300ms timer.
 *
 * Returns true if printing was triggered, false on any failure (nothing to print,
 * or the iframe/document could not be prepared). Callers should notify the user
 * on a falsy return.
 */
export function printHtml(html) {
  if (!html) {
    console.error('printHtml: nothing to print (empty html)')
    return false
  }

  const iframe = document.createElement('iframe')
  iframe.setAttribute('aria-hidden', 'true')
  iframe.style.cssText = 'position:fixed;right:0;bottom:0;width:0;height:0;border:0'
  document.body.appendChild(iframe)

  const cleanup = () => { if (iframe.parentNode) iframe.remove() }

  try {
    const doc = iframe.contentWindow.document
    doc.open()
    doc.write(html)
    doc.close()
  } catch (e) {
    console.error('printHtml: failed to write document into iframe', e)
    cleanup()
    return false
  }

  let fired = false
  const fire = () => {
    if (fired) return
    fired = true
    try {
      iframe.contentWindow.focus()
      iframe.contentWindow.print()
    } catch (e) {
      console.error('printHtml: window.print() failed', e)
    } finally {
      setTimeout(cleanup, 1000)
    }
  }

  // Wait for the iframe document to actually be ready rather than guessing a
  // fixed delay: poll readyState (bounded) and confirm with requestAnimationFrame,
  // with iframe.onload as a second, independent trigger.
  let attempts = 0
  const MAX_ATTEMPTS = 50 // ~1.5s at 30ms/attempt, generous upper bound
  const waitReady = () => {
    attempts++
    let ready = false
    try {
      ready = iframe.contentWindow.document.readyState === 'complete'
    } catch (e) {
      console.error('printHtml: readiness check failed', e)
      fire()
      return
    }
    if (ready) {
      requestAnimationFrame(fire)
    } else if (attempts >= MAX_ATTEMPTS) {
      console.error('printHtml: gave up waiting for iframe readiness, printing anyway')
      fire()
    } else {
      setTimeout(waitReady, 30)
    }
  }
  iframe.onload = () => requestAnimationFrame(fire)
  waitReady()

  return true
}

/**
 * Build the receipt HTML and print it via printHtml(). See printHtml() for the
 * hardened iframe/print behavior. Returns false without touching the DOM if the
 * receipt has no items or fails to build.
 */
export function printReceipt(receipt) {
  const items = receipt && Array.isArray(receipt.items) ? receipt.items : []
  if (!receipt || items.length === 0) {
    console.error('printReceipt: nothing to print (no items)', receipt)
    return false
  }

  let html
  try {
    html = buildReceiptHtml(receipt)
  } catch (e) {
    console.error('printReceipt: failed to build receipt HTML', e)
    return false
  }

  return printHtml(html)
}
