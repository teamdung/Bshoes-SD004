// Dữ liệu cho phần chiến dịch trang chủ (UC-AD-72): ô cam kết trên header, các slide banner trượt —
// suy ra từ chính sách và dữ liệu đã tải. Lưới / xu hướng / thẻ khuyến mãi do server xếp (UC-AD-78).

/** 3 ô cam kết trên header — số lấy từ chính sách (UC-AD-48), thiếu thì dùng mặc định cửa hàng. */
export function oCamKet(cs) {
  return [
    { so: String(cs?.hanTraHangNgay || 30).padStart(2, '0'), don: 'NGÀY', nhan: 'đổi trả dễ dàng' },
    { so: String(cs?.baoHanhMacDinhThang || 12).padStart(2, '0'), don: 'THÁNG', nhan: 'bảo hành' },
    { so: '100', don: '%', nhan: 'chính hãng' },
  ]
}

/**
 * Slide banner trượt. `datTruoc`: vài thẻ hàng đặt trước (lấy ảnh), `soDatTruoc`: tổng số mẫu sắp về. Mỗi slide: { ma, mau, nhan, dong1, dong2, nhanManh, moTa, nut, den, img, tab: { ten, phu } }
 * `den`: { hash } cuộn trong trang, { danhMuc } lọc danh mục, { path } sang trang khác.
 */
export function slideTrangChu({ flash, danhMuc = [], soMau = () => 0, anhDanhMuc = () => null, datTruoc = [], soDatTruoc = datTruoc.length, cs, camKet = '', anhMacDinh }) {
  const s = []
  s.push(flash
    ? { ma: 'flash', mau: 'sapphire', nhan: `FLASH SALE · ${flash.ten}`, dong1: 'Giày chính hãng', dong2: 'giảm đến', nhanManh: `${flash.phanTramToiDa}%`,
        moTa: camKet, nut: 'Săn sale ngay', den: { hash: 'flash-sale' }, img: anhMacDinh, tab: { ten: 'Flash sale', phu: `Giảm đến ${flash.phanTramToiDa}%` } }
    : { ma: 'chinh-hang', mau: 'sapphire', nhan: 'HÀNG CHÍNH HÃNG', dong1: 'Giày chính hãng', dong2: 'giá tốt', nhanManh: 'mỗi ngày',
        moTa: camKet, nut: 'Mua ngay', den: { hash: 'products' }, img: anhMacDinh, tab: { ten: 'Chính hãng', phu: 'Giá tốt mỗi ngày' } })
  const top = [...danhMuc].map(c => ({ c, n: soMau(c.id) })).filter(x => x.n > 0).sort((a, b) => b.n - a.n).slice(0, 2)
  top.forEach(({ c, n }, i) => s.push({
    ma: `dm-${c.id}`, mau: i ? 'troi' : 'vang', nhan: 'BỘ SƯU TẬP', dong1: c.name, dong2: 'êm chân,', nhanManh: 'bền dáng',
    moTa: `${n} mẫu đang bán tại BShoes`, nut: 'Xem bộ sưu tập', den: { danhMuc: c.id }, img: anhDanhMuc(c.id) || c.img,
    tab: { ten: c.name, phu: `${n} mẫu` },
  }))
  if (soDatTruoc > 0) {
    s.push({ ma: 'dat-truoc', mau: 'dem', nhan: 'SẮP RA MẮT', dong1: 'Đặt trước mẫu mới', dong2: 'chỉ cọc', nhanManh: `${cs?.tyLeCocPhanTram || 15}%`,
      moTa: `${soDatTruoc} mẫu sắp về — giữ hàng trước khi mở bán`, nut: 'Đặt trước', den: { hash: 'dat-truoc' }, img: datTruoc[0]?.img || anhMacDinh,
      tab: { ten: 'Đặt trước', phu: `Cọc ${cs?.tyLeCocPhanTram || 15}%` } })
  }
  const ngay = cs?.hanTraHangNgay || 30, thang = cs?.baoHanhMacDinhThang || 12
  s.push({ ma: 'cam-ket', mau: 'dem', nhan: 'CAM KẾT BSHOES', dong1: `Đổi trả ${ngay} ngày`, dong2: 'bảo hành', nhanManh: `${thang} tháng`,
    moTa: 'Hàng chính hãng, hoàn tiền nếu phát hiện hàng giả', nut: 'Xem chính sách', den: { path: '/chinh-sach/doi-tra' }, img: anhMacDinh,
    tab: { ten: 'Cam kết', phu: `Đổi trả ${ngay} ngày` } })
  return s
}
