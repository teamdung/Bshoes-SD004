// Báo cáo tồn kho (UC-AD-23): lọc + xuất Excel cho khối "Tồn kho" ở dashboard.

/** Lọc theo từ khóa (SKU / tên / màu / size) và tùy chọn chỉ hàng sắp hết. */
export function locTonKho(rows, { keyword = '', chiSapHet = false } = {}) {
  const k = keyword.trim().toLowerCase()
  return (rows || []).filter(r =>
    (!chiSapHet || r.sapHet) &&
    (!k || [r.sku, r.tenSanPham, r.mauSac, r.kichCo].some(v => String(v ?? '').toLowerCase().includes(k))))
}

const esc = (v) => String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

/** Bảng HTML để Excel mở được (.xls), cùng cách xuất với KPI dashboard. */
export function tonKhoXlsHtml(rows, nguong) {
  const body = (rows || []).map((r, i) => `<tr><td>${i + 1}</td><td>${esc(r.sku)}</td><td>${esc(r.tenSanPham)}</td>`
    + `<td>${esc(r.mauSac)}</td><td>${esc(r.kichCo)}</td><td>${Number(r.soLuongTon) || 0}</td>`
    + `<td>${Number(r.daBan30Ngay) || 0}</td><td>${Number(r.donGia) || 0}</td><td>${Number(r.giaTriTon) || 0}</td>`
    + `<td>${r.sapHet ? 'Sắp hết' : ''}</td></tr>`).join('')
  return `<html xmlns:x="urn:schemas-microsoft-com:office:excel"><head><meta charset="utf-8"></head><body>
    <h3>BShoes — Báo cáo tồn kho (ngưỡng sắp hết: ${Number(nguong) || 0})</h3>
    <table border=1><tr><th>#</th><th>SKU</th><th>Sản phẩm</th><th>Màu</th><th>Size</th><th>Tồn</th>`
    + `<th>Bán 30 ngày</th><th>Đơn giá</th><th>Giá trị tồn</th><th>Cảnh báo</th></tr>${body}</table></body></html>`
}
