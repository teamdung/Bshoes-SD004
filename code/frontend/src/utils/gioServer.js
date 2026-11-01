// Giỏ hàng lưu trên server cho khách đã đăng nhập (UC-AD-57) — các hàm thuần cho useCart.

/** Dòng giỏ server (GioHangKhachService.DongGio) → dòng giỏ trên trình duyệt. */
export function tuServer(d) {
  return {
    id: d.id, ten: d.ten, gia: Number(d.gia) || 0, img: d.img || '/images/shoes/img_shoe_10001.png',
    mauSize: d.mauSize || '', ton: d.ton, trangThai: d.trangThai, soLuong: d.soLuong,
    idSanPham: d.idSanPham, maSanPham: d.maSanPham,
  }
}

/** Dòng gửi lên server: chỉ id biến thể + số lượng. */
export function lenServer(items) {
  return (items || []).map(i => ({ idSanPhamChiTiet: i.id, soLuong: Number(i.soLuong) || 0 })).filter(d => d.soLuong > 0)
}

/**
 * Khi có phiên khách: giỏ trên máy thuộc đúng khách này (đã đồng bộ trước đó) thì chỉ cần đọc lại
 * giỏ server ('doc'); giỏ của khách vãng lai / người khác thì gộp vào giỏ server ('gop') —
 * nhờ vậy tải lại trang không cộng trùng số lượng.
 */
export function cachDongBo(chuGioTrenMay, idKhach) {
  return chuGioTrenMay != null && String(chuGioTrenMay) === String(idKhach) ? 'doc' : 'gop'
}
