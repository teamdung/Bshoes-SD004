// Báo cáo kinh doanh (UC-AD-65): bảng các phần báo cáo + xuất CSV / Excel. Hàm thuần để test được.

/** Các phần báo cáo dưới dạng { tieuDe, cot, dong } — dùng chung cho CSV và Excel. */
export function bangBaoCao(bc) {
  if (!bc) return []
  const ky = [...(bc.theoKy || []), ...(bc.tong ? [bc.tong] : [])]
  const t = bc.tonKho || {}
  return [
    { tieuDe: `Doanh thu theo kênh (${bc.nhom === 'thang' ? 'tháng' : 'ngày'}) ${bc.tuNgay} → ${bc.denNgay}`,
      cot: ['Kỳ', 'Tại quầy', 'Online', 'Doanh thu thuần', 'Doanh thu Hoàn thành', 'Hoàn trả', 'Đơn tại quầy', 'Đơn online'],
      dong: ky.map(k => [k.ky, k.taiQuay, k.online, k.thuan, k.doanhThu, k.hoanTra, k.soDonTaiQuay, k.soDonOnline]) },
    { tieuDe: 'Tỉ lệ hủy đơn', cot: ['Kênh', 'Số đơn', 'Đã hủy', 'Tỉ lệ (%)'],
      dong: (bc.huy || []).map(h => [h.kenh, h.soDon, h.soHuy, h.tiLe]) },
    { tieuDe: 'Tỉ lệ trả hàng theo sản phẩm', cot: ['Sản phẩm', 'Đã bán', 'Đã trả', 'Tỉ lệ (%)'],
      dong: (bc.traTheoSanPham || []).map(s => [s.tenSanPham, s.daBan, s.daTra, s.tiLe]) },
    { tieuDe: 'Trả hàng theo lý do', cot: ['Lý do', 'Số lượng', 'Số phiếu'],
      dong: (bc.traTheoLyDo || []).map(l => [l.lyDo, l.soLuong, l.soPhieu]) },
    { tieuDe: 'Sản phẩm bán chậm', cot: ['SKU', 'Sản phẩm', 'Màu', 'Size', 'Tồn', 'Bán trong kỳ', 'Bán lần cuối', 'Số ngày chưa bán', 'Giá trị tồn'],
      dong: (bc.banCham || []).map(b => [b.sku, b.tenSanPham, b.mauSac, b.kichCo, b.soLuongTon, b.daBan, b.ngayBanCuoi || 'Chưa bán', b.soNgayChuaBan, b.giaTriTon]) },
    { tieuDe: 'Giá trị tồn kho', cot: ['Số lượng tồn', 'Theo giá bán', 'Theo giá nhập', 'Biến thể thiếu giá nhập'],
      dong: [[t.soLuong ?? 0, t.giaTriGiaBan ?? 0, t.giaTriGiaNhap ?? 0, t.soThieuGiaNhap ?? 0]] },
  ]
}

const oCsv = (v) => {
  const s = String(v ?? '')
  return /[",\r\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s
}

/** CSV UTF-8 có BOM (Excel đọc đúng tiếng Việt), các phần cách nhau một dòng trống. */
export function baoCaoCsv(bc) {
  const phan = bangBaoCao(bc).map(b =>
    [[b.tieuDe], b.cot, ...b.dong].map(r => r.map(oCsv).join(',')).join('\r\n'))
  return '﻿' + phan.join('\r\n\r\n') + '\r\n'
}

const esc = (v) => String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

/** Bảng HTML để Excel mở được (.xls), cùng cách xuất với các khối khác của dashboard. */
export function baoCaoXlsHtml(bc) {
  const bang = bangBaoCao(bc).map(b => `<h4>${esc(b.tieuDe)}</h4><table border=1><tr>${b.cot.map(c => `<th>${esc(c)}</th>`).join('')}</tr>`
    + b.dong.map(r => `<tr>${r.map(v => `<td>${esc(v)}</td>`).join('')}</tr>`).join('') + '</table>').join('<br>')
  return `<html xmlns:x="urn:schemas-microsoft-com:office:excel"><head><meta charset="utf-8"></head><body>
    <h3>BShoes — Báo cáo kinh doanh</h3>${bang}</body></html>`
}
