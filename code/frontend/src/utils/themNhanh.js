// #178: thêm vào giỏ nhanh từ thẻ sản phẩm ở trang chủ — chọn màu / size trong hộp nhỏ.
import { choPhepMua } from './bienThe'

/** Các biến thể mua được ngay (còn hàng, không ngừng bán, không chỉ đặt trước). */
export function bienTheMuaDuoc(bienThe) {
  return (bienThe || []).filter(choPhepMua)
}

/** Chỉ đúng 1 biến thể mua được → thêm thẳng, không cần hỏi màu / size. */
export function themThangDuoc(bienThe) {
  const ds = bienTheMuaDuoc(bienThe)
  return ds.length === 1 ? ds[0] : null
}

/** Biến thể mua được khớp màu + size đang chọn (chiều nào null thì bỏ qua); không có → null. */
export function timBienThe(bienThe, mau, size) {
  return bienTheMuaDuoc(bienThe).find(b => (mau == null || b.mau === mau) && (size == null || b.size === size)) || null
}

/**
 * Đổi màu: giữ size đang chọn nếu màu mới còn size đó, không thì lấy size mua được đầu tiên của màu mới.
 * Trả về { mau, size }.
 */
export function doiMau(bienThe, mau, sizeCu) {
  if (timBienThe(bienThe, mau, sizeCu)) return { mau, size: sizeCu }
  return { mau, size: timBienThe(bienThe, mau, null)?.size ?? null }
}
