// Hỗ trợ khách (UC-AD-61): kênh liên hệ của nút nổi và nội dung trang Hỏi đáp.
// Số liệu Hỏi đáp lấy từ /api/gio-hang/chinh-sach (UC-AD-48) để luôn khớp trang chính sách.
import { tien, mienPhiThapNhat, moTaVung } from './chinhSach'
import { boDau } from './timKiem'

/** Các nút trong menu hỗ trợ — kênh nào chưa cấu hình (rỗng) thì bỏ. */
export function kenhHoTro(ht) {
  if (!ht) return []
  return [
    ht.zalo && { ma: 'zalo', nhan: 'Chat Zalo', href: ht.zalo, icon: 'bi-chat-dots-fill', ngoai: true },
    ht.messenger && { ma: 'messenger', nhan: 'Chat Messenger', href: ht.messenger, icon: 'bi-messenger', ngoai: true },
    ht.hotline && { ma: 'hotline', nhan: `Gọi ${dinhDangSo(ht.hotline)}`, href: `tel:${ht.hotlineTel || ht.hotline}`, icon: 'bi-telephone-fill' },
  ].filter(Boolean)
}

/** "0901000000" → "0901 000 000". */
export function dinhDangSo(so) {
  const s = String(so || '')
  return /^0\d{9}$/.test(s) ? `${s.slice(0, 4)} ${s.slice(4, 7)} ${s.slice(7)}` : s
}

/** Ô nhập ở màn Hệ thống: lỗi hiện ngay trước khi gửi (server kiểm tra lại). */
export function loiCauHinhHoTro(f) {
  const so = String(f?.hotline || '').replace(/[\s.\-()]/g, '')
  if (so && !/^(0|\+84)\d{8,10}$/.test(so)) return 'Hotline không hợp lệ (vd 0901 000 000).'
  if (f?.zalo && !/^https:\/\/(zalo\.me|oa\.zalo\.me)\/\S+$/.test(f.zalo.trim())) return 'Link Zalo phải dạng https://zalo.me/<số hoặc mã OA>.'
  if (f?.messenger && !/^https:\/\/(m\.me|www\.messenger\.com|messenger\.com)\/\S+$/.test(f.messenger.trim())) return 'Link Messenger phải dạng https://m.me/<tên trang>.'
  return ''
}

/**
 * Danh sách Hỏi đáp theo chủ đề. `cs` là tham số chính sách (null khi chưa tải được — câu trả lời
 * vẫn đọc được, chỉ thiếu con số). Mỗi câu: { hoi, dap, link? }.
 */
export function hoiDap(cs) {
  const han = cs?.hanTraHangNgay ?? 30
  const mp = mienPhiThapNhat(cs?.phiShip)
  const vung = (cs?.phiShip || []).map(v => `${v.tenVung}: ${moTaVung(v)}`)
  const coc = cs?.tyLeCocPhanTram ?? 15
  const baoHanh = cs?.baoHanhMacDinhThang ?? 12
  const ck = cs?.hanChuyenKhoanPhut ?? 60
  const tuHt = cs?.soNgayTuHoanThanh ?? 7
  return [
    { ma: 'size', ten: 'Chọn size', icon: 'bi-rulers', cau: [
      { hoi: 'Làm sao chọn đúng size giày?', dap: 'Đo chiều dài bàn chân (gót đến ngón dài nhất) vào buổi chiều, cộng thêm khoảng 0,5–1 cm rồi đối chiếu bảng "Hướng dẫn chọn size" ở trang sản phẩm. Chân bè hoặc mu cao nên chọn tăng nửa size.' },
      { hoi: 'Mua về bị sai size thì sao?', dap: `Bạn được đổi trả trong ${han} ngày kể từ khi đơn hoàn thành — chọn lý do "Sai size" khi gửi yêu cầu, kèm ảnh sản phẩm còn mới, đủ hộp và tem.`, link: { to: '/doi-tra', nhan: 'Gửi yêu cầu đổi trả' } },
    ] },
    { ma: 'giao-hang', ten: 'Thời gian giao hàng', icon: 'bi-truck', cau: [
      { hoi: 'Bao lâu thì nhận được hàng, phí ship bao nhiêu?', dap: vung.length ? vung.join('. ') + '.' : 'Phí ship và thời gian giao tính theo địa chỉ, hiện ở giỏ hàng khi bạn nhập địa chỉ.', link: { to: '/chinh-sach/van-chuyen', nhan: 'Chính sách vận chuyển' } },
      { hoi: 'Đơn bao nhiêu thì được miễn phí vận chuyển?', dap: mp ? `Đơn từ ${tien(mp)} được miễn phí vận chuyển. Ngoài ra có thể dùng mã freeship trong Ví voucher.` : 'Có thể dùng mã freeship trong Ví voucher để giảm phí vận chuyển.' },
      { hoi: 'Khi nào đơn được tính là hoàn thành?', dap: `Khi bạn bấm "Đã nhận hàng"; nếu không, đơn tự chuyển Hoàn thành sau ${tuHt} ngày đang giao nếu bạn không khiếu nại.` },
    ] },
    { ma: 'doi-tra', ten: 'Đổi trả', icon: 'bi-arrow-return-left', cau: [
      { hoi: 'Tôi được đổi trả trong bao lâu?', dap: `Trong ${han} ngày kể từ khi đơn hoàn thành. Quá hạn thì không gửi được yêu cầu trả hàng.`, link: { to: '/chinh-sach/doi-tra', nhan: 'Chính sách đổi trả' } },
      { hoi: 'Cần chuẩn bị gì khi gửi yêu cầu trả hàng?', dap: 'Chọn lý do (sai size, lỗi sản phẩm, giao sai mẫu / màu, không giống mô tả, khác), kèm ít nhất 1 ảnh — tối đa 5 ảnh và 1 video ngắn.' },
      { hoi: 'Theo dõi yêu cầu và hoàn tiền ở đâu?', dap: 'Mở trang Đổi trả bằng mã đơn + số điện thoại: tiến độ đi qua Chờ duyệt → Đã duyệt → Đã nhận hàng trả → Đã hoàn tiền; nếu bị từ chối sẽ ghi rõ lý do.', link: { to: '/doi-tra', nhan: 'Đổi trả & bảo hành' } },
    ] },
    { ma: 'thanh-toan', ten: 'Thanh toán', icon: 'bi-credit-card', cau: [
      { hoi: 'Có những cách thanh toán nào?', dap: (cs?.thanhToanOnline?.length ? `Đặt online: ${cs.thanhToanOnline.join(', ')}.` : 'Đặt online: thanh toán khi nhận hàng (COD), chuyển khoản VietQR, VNPay.') + (cs?.thanhToanTaiQuay?.length ? ` Tại cửa hàng: ${cs.thanhToanTaiQuay.join(', ')}.` : ''), link: { to: '/chinh-sach/thanh-toan', nhan: 'Chính sách thanh toán' } },
      { hoi: 'Chuyển khoản rồi nhưng đơn chưa xác nhận?', dap: `Nội dung chuyển khoản ghi đúng mã đơn; cửa hàng xác nhận trong giờ làm việc. Mã QR và đồng hồ đếm ngược có trong chi tiết đơn hàng; đơn chuyển khoản / VNPay chưa thanh toán sau ${ck} phút sẽ tự hủy để trả hàng về kho.` },
    ] },
    { ma: 'dat-truoc', ten: 'Đặt trước', icon: 'bi-bookmark-star', cau: [
      { hoi: 'Đặt trước hàng sắp về như thế nào?', dap: `Chọn mẫu ở mục "Hàng đặt trước", đặt cọc tối thiểu ${coc}% giá trị sản phẩm để giữ hàng; phần còn lại thanh toán khi nhận hàng.` },
      { hoi: 'Hết hàng có đặt trước được không?', dap: 'Mẫu cho phép đặt trước sẽ hiện nút "Đặt trước" thay cho "Thêm vào giỏ"; cửa hàng báo khi hàng về.' },
    ] },
    { ma: 'bao-hanh', ten: 'Bảo hành', icon: 'bi-shield-check', cau: [
      { hoi: 'Giày được bảo hành bao lâu?', dap: `Theo thời hạn của từng sản phẩm (mặc định ${baoHanh} tháng), ghi ở trang chi tiết sản phẩm và hóa đơn.`, link: { to: '/chinh-sach/bao-hanh', nhan: 'Chính sách bảo hành' } },
      { hoi: 'Gửi bảo hành ở đâu?', dap: 'Gửi yêu cầu bảo hành online ở trang Đổi trả & bảo hành (chọn loại "Bảo hành") hoặc mang giày tới cửa hàng.', link: { to: '/doi-tra', nhan: 'Gửi yêu cầu bảo hành' } },
    ] },
  ]
}

/** Lọc Hỏi đáp theo từ khóa (không dấu); bỏ chủ đề không còn câu nào. */
export function locHoiDap(ds, kw) {
  const k = boDau(String(kw || '').trim())
  if (!k) return ds
  return ds.map(c => ({ ...c, cau: c.cau.filter(q => boDau(`${c.ten} ${q.hoi} ${q.dap}`).includes(k)) }))
    .filter(c => c.cau.length)
}
