// Màn quản lý sản phẩm: tóm tắt sản phẩm cha từ các biến thể.
import { vnd } from './format'
import { conBayBan } from './bienThe'

// Giá của sản phẩm cha là KHOẢNG giá của các biến thể (backend trả giaTu/giaDen).
// Trước đây cột giá lấy bienThe[0] nên sản phẩm nhiều biến thể hiển thị sai.
//
// Khi backend offline, useCrud rơi về mock data vốn không có các trường tổng hợp —
// nên tự tính lại từ bienThe để màn demo vẫn hiển thị đúng thay vì "chưa có biến thể".
export function rollup(p) {
  const bt = p?.bienThe || []
  if (p?.soBienThe != null) {
    return { soBienThe: p.soBienThe, giaTu: p.giaTu, giaDen: p.giaDen, tongTon: p.tongTon, dangBan: p.dangBan }
  }
  const gias = bt.map(v => v.gia).filter(g => g != null)
  return {
    soBienThe: bt.length,
    giaTu: gias.length ? Math.min(...gias) : null,
    giaDen: gias.length ? Math.max(...gias) : null,
    tongTon: bt.reduce((s, v) => s + (Number(v.ton) || 0), 0),
    dangBan: bt.some(v => conBayBan(v.trangThai)),
  }
}

export function khoangGia(p) {
  const r = rollup(p)
  if (!r.soBienThe) return 'Chưa có biến thể'
  if (r.giaTu == null) return '—'
  return r.giaTu === r.giaDen ? vnd(r.giaTu) : `${vnd(r.giaTu)} – ${vnd(r.giaDen)}`
}
