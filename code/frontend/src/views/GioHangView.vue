<script setup>
// Giỏ hàng + đơn của khách. Trang công khai (khách chưa có đăng nhập) nên
// không dùng AppShell — tự gắn ToastHost như HomeView.
import BrandLogo from '../components/ui/BrandLogo.vue'
import { doiChieu } from '../utils/doiChieuGio'
import { duongDanSanPham } from '../utils/slug'
import HuyDonModal from '../components/ui/HuyDonModal.vue'
import ThieuHangKhach from '../components/ui/ThieuHangKhach.vue'
import XacThucEmail from '../components/ui/XacThucEmail.vue'
import ChonPhuongThuc from '../components/ui/ChonPhuongThuc.vue'
import AppModal from '../components/ui/AppModal.vue'
import OtpThanhToanModal from '../components/ui/OtpThanhToanModal.vue'
import { dongChoThe } from '../utils/lienKet'
import { khachHuyDuoc } from '../utils/huyDon'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { trangThaiChonHet } from '../utils/gioChon'
import { useCart } from '../composables/useCart'
import { useToast } from '../composables/useToast'
import ToastHost from '../components/ui/ToastHost.vue'
import DonHangChiTiet from '../components/ui/DonHangChiTiet.vue'
import ChonDiaChi from '../components/ui/ChonDiaChi.vue'
import DongThoiGian from '../components/DongThoiGian.vue'
import { gioHangApi } from '../api/gioHang'
import { datTruocApi } from '../api/datTruoc'
import { vnd } from '../utils/format'
import { TT, trangThaiTone } from '../utils/hoaDonTrangThai'
import { danhSachMaDon, nhoMaDon, tachMaDon, chonDiaChiMacDinh, dienTuHoSo } from '../utils/donCuaToi'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import { authApi } from '../api/auth'
import { dongDiaChi } from '../utils/taiKhoan'
import { tinhGiamGia, tinhGiamShip, moTaPhieu, laFreeship } from '../utils/voucher'
import { phaiTraCoShip, moTaNgayGiao, goiYMienPhi, taoBaoGiaShip } from '../utils/phiShip'
import { toiDaDung, kepDiem, tienGiamDiem } from '../utils/diemThuong'
import { ngayGio } from '../utils/format'
import { dongChoXacNhan, dongChoVnPay, hanConLai, hanTraHangConLai, trangThaiChuyenKhoan, thongBaoDatDon } from '../utils/thanhToan'
import ThanhToanChuyenKhoan from '../components/ui/ThanhToanChuyenKhoan.vue'
import { tienCocCod } from '../utils/cocCod'
import { useChinhSach } from '../composables/useChinhSach'
import { apGiaKhuyenMai } from '../utils/chuongTrinh'
import { kepSoLuong, xepPhieu, phieuTotNhat, xepPhieuShip, phieuShipTotNhat, goiYMuaThem } from '../utils/gioHang'

const router = useRouter()
const { items, soLuong, setQty, remove, clear, capNhatDong, chon, datChon, boDong } = useCart()

// ---- kiểm tra lại tồn / giá với server (UC-AD-43) ----
// Giỏ ở trình duyệt chỉ có ảnh chụp lúc thêm: mở giỏ và ngay trước khi đặt đều hỏi lại server.
const tinhTrang = ref({})            // id biến thể → { muaDuoc, nhan, datTruocDuoc, ... }
const thongBaoGio = ref([])
async function kiemTraGio() {
  if (!items.value.length) { tinhTrang.value = {}; thongBaoGio.value = []; return { ok: true } }
  try {
    const r = doiChieu(items.value, await gioHangApi.kiemTra(items.value))
    capNhatDong(r.capNhat)
    tinhTrang.value = r.tinhTrang
    thongBaoGio.value = r.thongBao
    return { ok: r.capNhat.length === 0 && r.soDongKhongMua === 0, ...r }
  } catch {
    return { ok: true }              // lỗi mạng: để server chặn lúc đặt như trước
  }
}
const muaDuoc = (i) => tinhTrang.value[i.id]?.muaDuoc !== false
const soDongKhongMua = computed(() => items.value.filter(i => !muaDuoc(i)).length)
// #176: chỉ các dòng khách đã tích (và còn mua được) mới tính tiền / đặt hàng; dòng khác ở lại giỏ
const daTich = (i) => chon.value.includes(i.id)
const itemsMua = computed(() => items.value.filter(i => muaDuoc(i) && daTich(i)))
const soLuongMua = computed(() => itemsMua.value.reduce((t, i) => t + (Number(i.soLuong) || 0), 0))
const idTichDuoc = computed(() => items.value.filter(muaDuoc).map(i => i.id))
const chonHet = computed(() => trangThaiChonHet(idTichDuoc.value, chon.value))
function batChonHet(e) { datChon(idTichDuoc.value, e.target.checked) }
function linkDatTruoc(i) {
  const t = tinhTrang.value[i.id] || {}
  return duongDanSanPham({ idSanPham: t.idSanPham, maSanPham: t.maSanPham, ten: t.ten || i.ten })
}
function xoaHetHang() {
  for (const i of items.value.filter(x => !muaDuoc(x))) remove(i.id)
  kiemTraGio()
}

// Chương trình giảm giá theo sản phẩm (UC-AD-25): giỏ hiện giá sau giảm; server tính lại khi đặt.
// Dòng hết hàng / ngừng bán không tính vào tổng (UC-AD-43).
const kmTheoId = ref({})
const gioKm = computed(() => apGiaKhuyenMai(itemsMua.value, kmTheoId.value))
const tongTien = computed(() => gioKm.value.tong)
const giaBan = (i) => gioKm.value.dong.find(d => d.id === i.id)?.giaBan ?? i.gia
const kmCua = (i) => gioKm.value.dong.find(d => d.id === i.id)?.km
watch(() => items.value.map(i => i.id).join(','), async (ids) => {
  if (!ids) { kmTheoId.value = {}; return }
  try {
    kmTheoId.value = (await gioHangApi.giaKhuyenMai(ids.split(',').map(Number))) || {}
  } catch { kmTheoId.value = {} }
}, { immediate: true })
const { notify } = useToast()

// Khách gõ tay số lượng (UC-AD-35): kẹp về 1…tồn; bỏ dòng thì dùng nút xóa, không gõ 0.
function nhapQty(i, e) {
  const r = kepSoLuong(e.target.value, i.ton)
  setQty(i.id, r.soLuong)
  e.target.value = i.soLuong
  if (r.message) notify(r.message, 'warning')
}

const tab = ref('gio')
onMounted(kiemTraGio)
const PHONE_KEY = 'bshoes_sdt'   // nhớ SĐT để khách khỏi gõ lại mỗi lần tra đơn

// ---- đặt hàng ----
const form = ref({
  tenNguoiNhan: '', soDienThoai: localStorage.getItem(PHONE_KEY) || '', diaChi: '', ghiChu: '',
  hinhThucThanhToan: 'COD',   // 'COD' | 'BANK' (chuyển khoản VietQR, nhân viên xác nhận) | 'VNPAY' (UC-AD-49)
  hinhThucCoc: 'BANK',        // #190: đơn COD vượt ngưỡng cọc bằng 'BANK' | 'VNPAY'
  idLienKet: null,            // #215: hinhThucThanhToan 'CARD' — ngân hàng / thẻ đã liên kết
})
// ---- khách đã đăng nhập (UC-MH-01): điền sẵn từ hồ sơ + chọn địa chỉ đã lưu ----
const { isAuthed, getToken, hetPhien } = useCustomerAuth()

// #166 UC-MH-04 + #198: COD chỉ cho khách đã đăng nhập + email đã xác thực, chưa boom đủ ngưỡng, chưa quá số đơn
// COD đang mở (theo tài khoản / SĐT / địa chỉ). Không được thì khóa COD kèm lý do (server cũng chặn).
const codDuoc = ref(true)
const codLyDo = ref(null)      // null | { lyDo, message }
let henCod = null
async function kiemTraCod() {
  const sdt = form.value.soDienThoai
  const s = /^0\d{9,10}$/.test((sdt || '').trim()) ? sdt.trim() : null
  try {
    const r = await gioHangApi.codDuoc(s, isAuthed.value ? getToken() : null, form.value.diaChi?.trim() || null)
    codDuoc.value = r.codDuoc !== false
    codLyDo.value = codDuoc.value ? null : { lyDo: r.lyDo, message: r.message }
  } catch { codDuoc.value = true; codLyDo.value = null }
  if (!codDuoc.value && form.value.hinhThucThanhToan === 'COD') form.value.hinhThucThanhToan = 'BANK'
}
watch(() => [form.value.soDienThoai, form.value.diaChi, isAuthed.value], () => {
  clearTimeout(henCod)
  henCod = setTimeout(kiemTraCod, 400)
}, { immediate: true })
async function daXacThucEmail() {
  notify('Đã xác thực email — bạn có thể chọn thanh toán khi nhận hàng', 'success')
  await kiemTraCod()
  if (codDuoc.value) form.value.hinhThucThanhToan = 'COD'
}
const diaChiDaLuu = ref([])
const idDiaChiChon = ref('')   // '' = tự nhập địa chỉ mới
function chonDiaChi(id) {
  idDiaChiChon.value = id
  const a = diaChiDaLuu.value.find(x => String(x.id) === String(id))
  if (a) {
    form.value.diaChi = dongDiaChi(a)
    // #184: địa chỉ đã lưu có người nhận / SĐT riêng thì điền luôn
    if (a.tenNguoiNhan) form.value.tenNguoiNhan = a.tenNguoiNhan
    if (a.sdtNguoiNhan) form.value.soDienThoai = a.sdtNguoiNhan
  } else ghepDiaChi()
}
// UC-AD-40: tự nhập thì chọn tỉnh → phường / xã từ danh mục + số nhà, ghép thành một dòng địa chỉ.
const nhapDc = ref({ maTinh: null, maPhuong: null, tinh: '', phuong: '', duong: '' })
const tuNhapDiaChi = computed(() => !diaChiDaLuu.value.some(a => String(a.id) === String(idDiaChiChon.value)))
function ghepDiaChi() {
  const d = nhapDc.value
  form.value.diaChi = [d.duong.trim(), d.phuong, d.tinh].filter(Boolean).join(', ')
}
function doiDvhc({ tinh, phuong }) { nhapDc.value.tinh = tinh; nhapDc.value.phuong = phuong; ghepDiaChi() }
onMounted(async () => {
  if (!isAuthed.value) return
  try {
    const [hoSo, ds] = await Promise.all([authApi.khachMe(getToken()), authApi.khachGetDiaChi(getToken())])
    form.value = dienTuHoSo(form.value, hoSo)
    diaChiDaLuu.value = ds || []
    const md = chonDiaChiMacDinh(diaChiDaLuu.value)
    if (md && !form.value.diaChi.trim()) chonDiaChi(md.id)
  } catch (e) {
    if (e?.response?.status === 401) hetPhien()   // token hết hạn: đặt như khách vãng lai
  }
})
function xemDonCuaToi() {
  if (isAuthed.value) router.push({ path: '/tai-khoan', query: { tab: 'don-hang' } })
  else { tab.value = 'don'; traCuu() }
}

const dangGui = ref(false)
const loi = ref('')
const donVuaTao = ref(null)

// ---- mã giảm giá (UC-MH-01): server kiểm tra hiệu lực, màn hình tính tiền giảm cùng công thức ----
const maGiamGia = ref('')
const phieu = ref(null)
const loiPhieu = ref('')
const tienGiam = computed(() => tinhGiamGia(tongTien.value, phieu.value))
// UC-AD-39: phí ship theo địa chỉ + tạm tính, đổi địa chỉ là báo giá lại.
const baoGia = ref(null)
const baoGiaShip = taoBaoGiaShip(gioHangApi.phiShip, v => { baoGia.value = v })
watch(() => [form.value.diaChi, tongTien.value], ([dc, tt]) => baoGiaShip(dc, tt), { immediate: true })
// UC-AD-60: khách đăng nhập dùng điểm, tối đa min(điểm có, 50% tiền hàng sau voucher); server kiểm tra lại.
const diemKhach = ref(null)
const diemNhap = ref(0)
async function taiDiem() {
  if (!isAuthed.value) { diemKhach.value = null; return }
  try { diemKhach.value = await authApi.khachDiem(getToken()) } catch { diemKhach.value = null }
}
onMounted(taiDiem)
const toiDaDiem = computed(() => toiDaDung(Math.max(0, tongTien.value - tienGiam.value), diemKhach.value))
const diemDung = computed(() => kepDiem(diemNhap.value, toiDaDiem.value))
const tienDiem = computed(() => tienGiamDiem(diemDung.value, diemKhach.value))
// UC-AD-54: mã miễn phí vận chuyển — tối đa 1 mã, dùng cùng 1 mã giảm giá; giảm vào phí ship.
const phieuShip = ref(null)
const tienGiamShip = computed(() => tinhGiamShip(tongTien.value, baoGia.value?.phiShip, phieuShip.value))
const tongCong = computed(() => phaiTraCoShip(tongTien.value, tienGiam.value + tienDiem.value,
  Math.max(0, (Number(baoGia.value?.phiShip) || 0) - tienGiamShip.value)))
// #190: COD trên ngưỡng (8 triệu) phải cọc trước (20%) — server tính lại, đây chỉ để hiện cho khách
const { chinhSach } = useChinhSach()
const tienCoc = computed(() => form.value.hinhThucThanhToan === 'COD' ? tienCocCod(tongCong.value, chinhSach.value) : 0)
const vndNguongCoc = computed(() => vnd(chinhSach.value?.cocCodNguong || 0))
// Khách tự chọn / bỏ mã thì thôi tự áp mã tốt nhất cho loại mã đó.
const tuChonMa = ref(false)
const tuChonShip = ref(false)
// `tay` truthy (bấm Áp dụng / Enter): khách tự nhập mã → thôi tự áp mã tốt nhất.
async function apDungMa(tay) {
  loiPhieu.value = ''
  phieu.value = null
  const ma = maGiamGia.value.trim()
  if (!ma) return
  try {
    const p = await gioHangApi.kiemTraPhieu(ma, tongTien.value, isAuthed.value ? getToken() : null)
    if (laFreeship(p)) {       // mã freeship gõ vào ô mã → dùng ở mục phí vận chuyển
      phieuShip.value = { ...p, conHieuLuc: true }
      tuChonShip.value = true
      maGiamGia.value = ''
      if (!tuChonMa.value && totNhat.value) { maGiamGia.value = totNhat.value.ma; await apDungMa() }
      return
    }
    phieu.value = p
    if (tay) tuChonMa.value = true
  } catch (e) { loiPhieu.value = e?.response?.data?.message || 'Không kiểm tra được mã giảm giá.' }
}
function boMa() { maGiamGia.value = ''; phieu.value = null; loiPhieu.value = ''; tuChonMa.value = true }
function boMaShip() { phieuShip.value = null; tuChonShip.value = true }
function chonPhieuShip(p) { if (p.conHieuLuc) { phieuShip.value = p; tuChonShip.value = true } }

// Khách không có chỗ nào khác để biết mã (UC-AD-29): hiện cả mã còn và hết hiệu lực.
const dsPhieu = ref([])
onMounted(async () => {
  try { dsPhieu.value = (await gioHangApi.dsPhieu(isAuthed.value ? getToken() : null)) || [] } catch { dsPhieu.value = [] }   // #186: + phiếu cá nhân
})
// UC-AD-35: phần mã thu gọn 1 dòng, bấm mới mở; mã giảm nhiều nhất cho giỏ hiện tại đứng đầu.
const moPhieu = ref(false)
const dsPhieuXep = computed(() => xepPhieu(dsPhieu.value, tongTien.value))
const totNhat = computed(() => phieuTotNhat(dsPhieu.value, tongTien.value))
const soPhieuDung = computed(() => dsPhieu.value.filter(p => p.conHieuLuc).length)
const dsPhieuShipXep = computed(() => xepPhieuShip(dsPhieu.value, tongTien.value, baoGia.value?.phiShip))
const totNhatShip = computed(() => phieuShipTotNhat(dsPhieu.value, tongTien.value, baoGia.value?.phiShip))
const muaThem = computed(() => goiYMuaThem(dsPhieuXep.value, tienGiam.value))
async function chonPhieu(p) {
  if (!p.conHieuLuc) return
  tuChonMa.value = true
  maGiamGia.value = p.ma
  await apDungMa()
  if (phieu.value) moPhieu.value = false
}
// UC-AD-54: tự áp mã giảm nhiều nhất (và mã freeship tốt nhất) khi giỏ / phí ship đổi, trừ khi
// khách đã tự chọn. Mã đang dùng không còn đủ điều kiện thì đổi sang mã khác hoặc bỏ.
watch(totNhat, async (t) => {
  if (tuChonMa.value || dangGui.value) return
  if (!t) { if (phieu.value && tienGiam.value === 0) { maGiamGia.value = ''; phieu.value = null } return }
  if (phieu.value?.ma === t.ma) return
  maGiamGia.value = t.ma
  await apDungMa()
})
watch(totNhatShip, (t) => {
  if (tuChonShip.value) return
  phieuShip.value = t || null
})

// ---- VNPay (UC-AD-49): sang cổng thanh toán / thanh toán lại / đổi sang COD ----
const dangVnPay = ref(false)
function sdtCuaDon(don) { return don?.soDienThoai || tra.value.sdt.trim() || localStorage.getItem(PHONE_KEY) || '' }
async function sangVnPay(don) {
  dangVnPay.value = true
  try {
    const { url } = await gioHangApi.vnpayThanhToan(don.id, sdtCuaDon(don))
    window.location.assign(url)
  } catch (e) {
    notify(e?.response?.data?.message || 'Không mở được cổng VNPay, vui lòng thử lại hoặc đổi sang COD.', 'warning')
  } finally {
    dangVnPay.value = false
  }
}
async function doiCod(don) {
  if (!confirm(`Đổi ${don.ma} sang thanh toán khi nhận hàng (COD)?`)) return
  try {
    const moi = await gioHangApi.vnpayDoiCod(don.id, sdtCuaDon(don))
    if (donVuaTao.value?.id === moi.id) donVuaTao.value = moi
    const i = tra.value.dons.findIndex(x => x.id === moi.id)
    if (i >= 0) tra.value.dons[i] = moi
    notify(`${moi.ma}: đã đổi sang thanh toán khi nhận hàng`, 'success')
  } catch (e) {
    notify(e?.response?.data?.message || 'Không đổi được hình thức thanh toán.', 'warning')
  }
}

async function datHang() {
  loi.value = ''
  if (!items.value.length) { loi.value = 'Giỏ hàng đang trống.'; return }
  // Hỏi lại server ngay trước khi đặt: có gì thay đổi thì dừng để khách xem lại (UC-AD-43).
  if (!itemsMua.value.length) { loi.value = 'Chọn (tích) sản phẩm muốn thanh toán.'; return }
  const tichTruoc = itemsMua.value.map(i => i.id)
  const kt = await kiemTraGio()
  // #176: chỉ dừng khi thay đổi chạm tới dòng đã tích (dòng không tích không ảnh hưởng đơn này)
  const doiDongTich = (kt.capNhat || []).some(c => tichTruoc.includes(c.id))
  const tichHetMua = tichTruoc.some(id => tinhTrang.value[id]?.muaDuoc === false)
  if (tichHetMua || doiDongTich) {
    loi.value = tichHetMua
      ? 'Có sản phẩm đã tích không còn mua được — bỏ tích, xóa hoặc chuyển sang đặt trước rồi đặt lại.'
      : 'Giỏ hàng vừa được cập nhật theo tồn kho / giá mới — kiểm tra lại rồi bấm Đặt hàng.'
    return
  }
  if (!form.value.tenNguoiNhan.trim()) { loi.value = 'Nhập tên người nhận.'; return }
  if (!/^0\d{8,10}$/.test(form.value.soDienThoai.trim())) { loi.value = 'Số điện thoại không hợp lệ.'; return }
  if (tuNhapDiaChi.value) {
    if (nhapDc.value.maTinh == null) { loi.value = 'Chọn tỉnh / thành phố nhận hàng.'; return }
    if (nhapDc.value.maPhuong == null) { loi.value = 'Chọn phường / xã nhận hàng.'; return }
    if (!nhapDc.value.duong.trim()) { loi.value = 'Nhập số nhà, tên đường.'; return }
  }
  if (!form.value.diaChi.trim()) { loi.value = 'Nhập địa chỉ nhận hàng.'; return }
  if (form.value.hinhThucThanhToan === 'CARD' && !form.value.idLienKet) { loi.value = 'Chọn ngân hàng / thẻ để thanh toán.'; return }
  // #236: hỏi lại khách trước khi gửi đơn — mọi phương thức thanh toán
  xacNhan.value = { tichTruoc, dong: itemsMua.value.map(i => ({ id: i.id, ten: i.ten, mauSize: i.mauSize, img: i.img, soLuong: i.soLuong, gia: giaBan(i) })) }
}

// #236: cửa sổ xác nhận đặt hàng
const xacNhan = ref(null)
const TEN_PHUONG_THUC = { COD: 'Thanh toán khi nhận hàng (COD)', BANK: 'Chuyển khoản (mã QR)', VNPAY: 'Cổng VNPay', CARD: 'Ngân hàng / thẻ liên kết' }
async function guiDon() {
  const tichTruoc = xacNhan.value?.tichTruoc || itemsMua.value.map(i => i.id)
  xacNhan.value = null
  dangGui.value = true
  try {
    const don = await gioHangApi.checkout({
      ...form.value,
      maPhieuGiamGia: phieu.value ? phieu.value.ma : null,
      maPhieuFreeship: phieuShip.value && tienGiamShip.value > 0 ? phieuShip.value.ma : null,
      diemSuDung: diemDung.value > 0 ? diemDung.value : null,
      items: itemsMua.value.map(i => ({ idSanPhamChiTiet: i.id, soLuong: i.soLuong })),
    }, isAuthed.value ? getToken() : null)
    donVuaTao.value = don
    nhoMaDon(don.ma)
    localStorage.setItem(PHONE_KEY, form.value.soDienThoai.trim())
    tra.value.sdt = form.value.soDienThoai.trim()
    boDong(tichTruoc)              // #176: chỉ bỏ các dòng vừa mua; dòng chưa tích ở lại giỏ
    boMa()
    phieuShip.value = null
    tuChonMa.value = false
    tuChonShip.value = false
    diemNhap.value = 0
    taiDiem()
    const tb = thongBaoDatDon(don)   // #206: đơn còn chờ thanh toán thì nhắc thanh toán, chưa báo thành công
    notify(tb.text, tb.tone)
    if (dongChoVnPay(don)) await sangVnPay(don)        // UC-AD-49: sang cổng VNPay ngay
    if (dongChoThe(don)) donOtp.value = don             // #215: ngân hàng / thẻ liên kết — nhập OTP ngay
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Đặt hàng thất bại, vui lòng thử lại.'
  } finally {
    dangGui.value = false
  }
}

// #215: hộp nhập OTP thanh toán bằng ngân hàng / thẻ liên kết
const donOtp = ref(null)
function daThanhToanThe(kq) {
  donOtp.value = null
  if (donVuaTao.value?.id === kq.id) donVuaTao.value = kq
  const i = tra.value.dons.findIndex(x => x.id === kq.id)
  if (i >= 0) tra.value.dons[i] = kq
  notify(`Thanh toán thành công — ${kq.ma}`, 'success')
}

// ---- đơn của tôi ----
// Tra cứu cần SĐT + mã đơn: mã đơn đặt trên máy này được nhớ sẵn, khách nhập thêm mã khác nếu cần.
const tra = ref({ sdt: localStorage.getItem(PHONE_KEY) || '', ma: '', dons: [], preorders: [], daTra: false, dangTra: false })
const maDaNho = ref(danhSachMaDon())
const donMo = ref(null)   // id đơn đang mở chi tiết (UC-AD-36)

async function traCuu() {
  if (!/^0\d{8,10}$/.test(tra.value.sdt.trim())) { notify('Số điện thoại không hợp lệ.', 'warning'); return }
  const mas = [...new Set([...tachMaDon(tra.value.ma), ...danhSachMaDon()])]
  if (!mas.length) { notify('Nhập mã đơn (in trên xác nhận đặt hàng, vd. HD12).', 'warning'); return }
  tra.value.dangTra = true
  try {
    const sdt = tra.value.sdt.trim()
    localStorage.setItem(PHONE_KEY, sdt)
    tra.value.dons = await gioHangApi.donHang(sdt, mas)
    // Mã khách tự nhập mà tra ra đơn thật thì nhớ lại cho lần sau.
    tra.value.dons.forEach(d => nhoMaDon(d.ma))
    maDaNho.value = danhSachMaDon()
    const all = await datTruocApi.findAll().catch(() => [])
    tra.value.preorders = all.filter(p => p.soDienThoai === sdt)
    tra.value.daTra = true
  } catch (e) {
    notify('Không tra cứu được đơn (backend offline?)', 'warning')
  } finally {
    tra.value.dangTra = false
  }
}

// UC-AD-68: khối chuyển khoản hỏi lại đơn (đăng nhập: đơn của tôi; vãng lai: SĐT + mã đơn)
async function taiLaiDon(don) {
  if (isAuthed.value) return (await gioHangApi.donCuaToi(getToken())).find(d => d.id === don.id)
  return (await gioHangApi.donHang(don.soDienThoai || tra.value.sdt.trim(), [don.ma]))[0]
}
function capNhatDonTraCuu(moi) {
  tra.value.dons = tra.value.dons.map(d => (d.id === moi.id ? moi : d))
}
const ttDonVuaTao = computed(() => (donVuaTao.value ? trangThaiChuyenKhoan(donVuaTao.value) : null))

// Khách tự hủy đơn còn Chờ xác nhận (UC-AD-41), xác thực bằng SĐT đã tra cứu
const donHuy = ref(null)
async function daHuy(kq) {
  notify(`${kq.ma}: đã hủy đơn`, 'success')
  donHuy.value = null
  await traCuu()
}
async function daNhan(don) {
  if (!confirm(`Xác nhận đã nhận ${don.ma}?`)) return
  try {
    await gioHangApi.nhanHang(don.id, tra.value.sdt.trim())
    notify(`${don.ma}: đã nhận hàng`, 'success')
    await traCuu()
  } catch (e) {
    notify(e?.response?.data?.message || 'Không cập nhật được', 'warning')
  }
}

// Khách chỉ xác nhận "đã nhận" khi đơn đang được giao (server cũng chặn trạng thái khác).
const dangGiao = computed(() => tra.value.dons.filter(d => d.trangThaiCode === TT.DANG_GIAO))
function badge(code) {
  return { warning: 'b-wait', info: 'b-wait', success: 'b-done', danger: 'b-fail' }[trangThaiTone(code)] || 'b-exp'
}
function d(s) { return s ? String(s).slice(0, 10) : '' }
</script>

<template>
  <div class="store">
    <ToastHost />
    <header class="shop-head py-3"><div class="container d-flex align-items-center gap-4">
      <router-link to="/home" class="brand text-nowrap"><BrandLogo :size="36" /></router-link>
      <div class="flex-grow-1"></div>
      <template v-if="isAuthed">
        <router-link :to="{ path: '/tai-khoan', query: { tab: 'don-hang' } }" class="small text-nowrap text-success d-none d-md-inline"><i class="bi bi-receipt"></i> Đơn hàng của tôi</router-link>
        <router-link :to="{ path: '/tai-khoan', query: { tab: 'dia-chi' } }" class="small text-nowrap text-success d-none d-md-inline"><i class="bi bi-geo-alt"></i> Địa chỉ của tôi</router-link>
        <!-- #217: lối tắt sang trang tài khoản -->
        <router-link to="/tai-khoan" class="btn btn-sm btn-outline-secondary text-nowrap" data-testid="gh-tai-khoan"><i class="bi bi-person-circle"></i> Tài khoản của tôi</router-link>
      </template>
      <router-link to="/home" class="btn btn-sm btn-outline-primary"><i class="bi bi-arrow-left"></i> Tiếp tục mua sắm</router-link>
    </div></header>

    <div class="container py-4" style="max-width:1000px">
      <div class="gh-tabs mb-3">
        <button class="gh-tab" :class="{ active: tab === 'gio' }" @click="tab = 'gio'">
          Giỏ hàng<span class="n">{{ soLuong }}</span>
        </button>
        <button class="gh-tab" :class="{ active: tab === 'don' }" @click="tab = 'don'; !tra.daTra && tra.sdt && traCuu()">
          Đơn của tôi
        </button>
      </div>

      <!-- ============ GIỎ HÀNG ============ -->
      <div v-if="tab === 'gio'">
        <div v-if="donVuaTao" class="sec p-4 mb-3 text-center">
          <!-- UC-AD-68: chuyển khoản chưa trả → "chờ thanh toán"; chỉ báo thành công khi tiền về -->
          <template v-if="ttDonVuaTao === 'cho'">
            <i class="bi bi-hourglass-split" style="font-size:44px;color:#E8A317"></i>
            <h5 class="fw-bold mt-2 mb-1">Đơn đang chờ thanh toán</h5>
          </template>
          <template v-else-if="ttDonVuaTao === 'da-huy'">
            <i class="bi bi-x-circle-fill" style="font-size:44px;color:#B42318"></i>
            <h5 class="fw-bold mt-2 mb-1">Đơn hàng đã hủy</h5>
          </template>
          <template v-else>
            <i class="bi bi-check-circle-fill" style="font-size:44px;color:#0F52BA"></i>
            <h5 class="fw-bold mt-2 mb-1">Đặt hàng thành công!</h5>
          </template>
          <p class="text-muted mb-1">Mã đơn: <b style="color:#0F52BA">{{ donVuaTao.ma }}</b> — {{ vnd(donVuaTao.tongTien) }}</p>
          <p v-if="Number(donVuaTao.tienCoc) > 0" class="small mb-1" data-testid="don-coc">Tiền cọc <b>{{ vnd(donVuaTao.tienCoc) }}</b> · trả khi nhận hàng <b>{{ vnd(donVuaTao.tongTien - donVuaTao.tienCoc) }}</b></p>
          <template v-if="ttDonVuaTao">
            <ThanhToanChuyenKhoan :don="donVuaTao" :tai-lai="() => taiLaiDon(donVuaTao)" class="my-3 mx-auto" style="max-width:560px"
                                  @cap-nhat="d => (donVuaTao = d)" />
            <p v-if="ttDonVuaTao === 'cho'" class="small text-muted mb-3">Mã QR này luôn có trong chi tiết đơn hàng — bạn có thể thanh toán sau, trước khi hết giờ.</p>
          </template>
          <template v-else-if="dongChoVnPay(donVuaTao)">
            <p class="small mb-2">Chưa thanh toán VNPay <b>{{ vnd(dongChoVnPay(donVuaTao).soTien) }}</b>.</p>
            <p v-if="donVuaTao.hetHangThanhToan" class="small text-danger mb-2" data-testid="het-hang-vnpay"><i class="bi bi-exclamation-octagon"></i> {{ donVuaTao.hetHangThanhToan }}</p>
            <p v-if="hanConLai(donVuaTao)" class="small text-warning mb-2"><i class="bi bi-clock"></i> {{ hanConLai(donVuaTao).text.replace('chuyển khoản', 'thanh toán') }}</p>
            <div class="mb-3">
              <button class="btn btn-sm btn-cart me-2" :disabled="dangVnPay" @click="sangVnPay(donVuaTao)">Thanh toán VNPay</button>
              <button class="btn btn-sm btn-outline-secondary" @click="doiCod(donVuaTao)">Đổi sang COD</button>
            </div>
          </template>
          <p v-else class="text-muted small mb-3">Thanh toán khi nhận hàng (COD). Cửa hàng sẽ liên hệ số {{ donVuaTao.soDienThoai }} để giao.</p>
          <button class="btn btn-cart px-4 me-2" @click="xemDonCuaToi">Xem đơn của tôi</button>
          <button class="btn btn-outline-secondary px-4" @click="donVuaTao = null; router.push('/home')">Mua tiếp</button>
        </div>

        <div v-else-if="!items.length" class="sec p-5 text-center text-muted">
          <i class="bi bi-cart-x d-block" style="font-size:44px"></i>
          <div class="mt-2 mb-3">Giỏ hàng của bạn đang trống.</div>
          <router-link to="/home" class="btn btn-cart px-4">Mua sắm ngay</router-link>
        </div>

        <div v-else class="gh-grid">
          <div class="sec p-3">
            <div v-if="thongBaoGio.length" class="alert alert-info py-2 small" role="status">
              <div class="fw-semibold mb-1"><i class="bi bi-arrow-repeat"></i> Giỏ hàng đã được cập nhật theo tồn kho / giá mới:</div>
              <ul class="mb-0 ps-3"><li v-for="t in thongBaoGio" :key="t">{{ t }}</li></ul>
            </div>
            <table class="table align-middle mb-0">
              <thead><tr class="small text-muted">
                <th style="width:34px"><input type="checkbox" class="form-check-input" aria-label="Chọn tất cả"
                       :checked="chonHet === 'het'" :indeterminate.prop="chonHet === 'mot-phan'" :disabled="!idTichDuoc.length"
                       data-testid="gh-chon-het" @change="batChonHet"></th>
                <th>Sản phẩm <span class="fw-normal">(chọn sản phẩm muốn thanh toán)</span></th><th class="text-end">Đơn giá</th><th class="text-center" style="width:130px">Số lượng</th>
                <th class="text-end">Thành tiền</th><th></th>
              </tr></thead>
              <tbody>
                <tr v-for="i in items" :key="i.id" :class="{ 'gh-khong-mua': !muaDuoc(i), 'gh-tich': muaDuoc(i) && daTich(i) }" data-testid="gh-dong">
                  <td><input type="checkbox" class="form-check-input" :aria-label="`Chọn ${i.ten}`" :checked="muaDuoc(i) && daTich(i)"
                             :disabled="!muaDuoc(i)" :title="muaDuoc(i) ? '' : 'Sản phẩm không còn mua được'"
                             data-testid="gh-chon" @change="datChon(i.id, $event.target.checked)"></td>
                  <td>
                    <div class="d-flex align-items-center gap-2">
                      <img :src="i.img" class="gh-img" :alt="i.ten">
                      <div>
                        <div class="fw-semibold" style="font-size:13.5px">{{ i.ten }}</div>
                        <div class="text-muted small" v-if="i.mauSize">{{ i.mauSize }}</div>
                        <div v-if="!muaDuoc(i)" class="d-flex align-items-center gap-2 mt-1">
                          <span class="badge text-bg-danger">{{ tinhTrang[i.id].nhan }}</span>
                          <router-link v-if="tinhTrang[i.id].datTruocDuoc" :to="linkDatTruoc(i)" class="small">Đặt trước</router-link>
                        </div>
                      </div>
                    </div>
                  </td>
                  <td class="text-end">
                    <template v-if="kmCua(i)"><div class="text-muted small text-decoration-line-through">{{ vnd(i.gia) }}</div>{{ vnd(giaBan(i)) }}</template>
                    <template v-else>{{ vnd(i.gia) }}</template>
                  </td>
                  <td>
                    <div class="input-group input-group-sm">
                      <button class="btn btn-outline-secondary" @click="setQty(i.id, i.soLuong - 1)">−</button>
                      <input type="number" min="1" :max="i.ton" inputmode="numeric" class="form-control text-center qty-input"
                             aria-label="Số lượng" :value="i.soLuong" @change="nhapQty(i, $event)">
                      <button class="btn btn-outline-secondary"
                              @click="() => { const r = setQty(i.id, i.soLuong + 1); if (!r.ok) notify(r.message, 'warning') }">+</button>
                    </div>
                  </td>
                  <td class="text-end fw-bold" style="color:#0F52BA"><template v-if="muaDuoc(i)">{{ vnd(giaBan(i) * i.soLuong) }}</template><span v-else class="text-muted fw-normal small">Không tính</span></td>
                  <td class="text-end">
                    <button class="btn btn-sm btn-outline-danger py-0 px-2" @click="remove(i.id)"><i class="bi bi-trash"></i></button>
                  </td>
                </tr>
              </tbody>
            </table>
            <div class="text-end mt-2">
              <button class="btn btn-sm btn-outline-secondary" @click="clear()">Xoá hết giỏ</button>
            </div>
          </div>

          <!-- form đặt hàng -->
          <div class="sec p-3">
            <h6 class="fw-bold mb-3">Thông tin nhận hàng</h6>
            <label class="lbl">Người nhận <span class="text-danger">*</span></label>
            <input class="form-control form-control-sm mb-2" v-model="form.tenNguoiNhan" placeholder="Nguyễn Văn A">
            <label class="lbl">Số điện thoại <span class="text-danger">*</span></label>
            <input class="form-control form-control-sm mb-2" v-model="form.soDienThoai" placeholder="09xxxxxxxx">
            <label class="lbl">Địa chỉ <span class="text-danger">*</span></label>
            <select v-if="diaChiDaLuu.length" class="form-select form-select-sm mb-1" :value="idDiaChiChon"
                    aria-label="Chọn địa chỉ đã lưu" @change="chonDiaChi($event.target.value)">
              <option v-for="a in diaChiDaLuu" :key="a.id" :value="a.id">{{ dongDiaChi(a) }}{{ a.diaChiMacDinh ? ' (mặc định)' : '' }}</option>
              <option value="">+ Nhập địa chỉ khác</option>
            </select>
            <div v-if="tuNhapDiaChi" class="mb-2">
              <ChonDiaChi id-prefix="gh-dc" size="sm" v-model:ma-tinh="nhapDc.maTinh" v-model:ma-phuong="nhapDc.maPhuong" @doi="doiDvhc" />
              <input id="gh-dc-duong" class="form-control form-control-sm mt-2" v-model="nhapDc.duong" @input="ghepDiaChi"
                     placeholder="Số nhà, tên đường" aria-label="Số nhà, tên đường">
            </div>
            <div v-else class="small text-muted mb-2">{{ form.diaChi }}</div>
            <label class="lbl">Ghi chú</label>
            <textarea rows="2" class="form-control form-control-sm mb-3" v-model="form.ghiChu" placeholder="Giao giờ hành chính..."></textarea>

            <label class="lbl">Mã giảm giá</label>
            <button type="button" class="phieu-gon mb-2" :class="{ mo: moPhieu }" :aria-expanded="moPhieu" @click="moPhieu = !moPhieu">
              <i class="bi bi-ticket-perforated"></i>
              <span v-if="phieu" class="flex-grow-1 text-truncate"><b>{{ phieu.ma }}</b> <span class="text-danger">−{{ vnd(tienGiam) }}</span></span>
              <span v-else-if="totNhat" class="flex-grow-1 text-truncate">Tốt nhất: <b>{{ totNhat.ma }}</b> <span class="text-danger">−{{ vnd(totNhat.tienGiam) }}</span></span>
              <span v-else class="flex-grow-1 text-truncate text-muted">{{ soPhieuDung ? `${soPhieuDung} mã có thể dùng` : 'Nhập hoặc chọn mã' }}</span>
              <span v-if="phieuShip && tienGiamShip > 0" class="badge text-bg-primary ship-badge"><i class="bi bi-truck"></i> {{ phieuShip.ma }}</span>
              <i class="bi" :class="moPhieu ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
            </button>
            <div v-if="muaThem" class="small text-warning-emphasis mb-2 goi-y-ma">
              <i class="bi bi-lightbulb"></i> Mua thêm {{ vnd(muaThem.thieu) }} để dùng mã <b>{{ muaThem.ma }}</b> (giảm {{ vnd(muaThem.giam) }})
            </div>
            <div v-if="loiPhieu && !moPhieu" class="text-danger small mb-2">{{ loiPhieu }}</div>
            <div v-if="moPhieu" class="mb-2">
              <div class="input-group input-group-sm mb-1">
                <input class="form-control" v-model="maGiamGia" placeholder="VD: SALE10" :disabled="!!phieu" data-enter-rieng @keyup.enter="apDungMa">
                <button v-if="!phieu" class="btn btn-outline-primary" :disabled="!maGiamGia.trim()" @click="apDungMa">Áp dụng</button>
                <button v-else class="btn btn-outline-secondary" @click="boMa">Bỏ mã</button>
              </div>
              <div v-if="loiPhieu" class="text-danger small mb-1">{{ loiPhieu }}</div>
              <div v-else-if="phieu" class="text-success small mb-1"><i class="bi bi-ticket-perforated"></i> {{ phieu.ten }}</div>
              <div v-if="dsPhieuXep.length" class="ds-phieu">
                <div v-for="p in dsPhieuXep" :key="p.id" class="phieu-dong" :class="{ het: !p.conHieuLuc, chon: phieu && phieu.ma === p.ma }">
                  <div class="flex-grow-1 small">
                    <div><b>{{ p.ma }}</b> · {{ p.ten }}
                      <span v-if="totNhat && totNhat.ma === p.ma" class="badge text-bg-success ms-1">Tốt nhất</span></div>
                    <div class="text-muted">{{ moTaPhieu(p) }}<span v-if="p.ketThuc"> · HSD {{ ngayGio(p.ketThuc) }}</span></div>
                    <div v-if="p.tienGiam > 0" class="text-success">Giảm {{ vnd(p.tienGiam) }} cho giỏ này</div>
                    <div v-else-if="p.thieu > 0" class="text-warning">Mua thêm {{ vnd(p.thieu) }} để dùng</div>
                    <div v-if="!p.conHieuLuc" class="text-danger">{{ p.lyDo }}</div>
                  </div>
                  <span v-if="phieu && phieu.ma === p.ma" class="badge text-bg-success">Đang dùng</span>
                  <button v-else-if="p.conHieuLuc" class="btn btn-sm btn-outline-primary" @click="chonPhieu(p)">Dùng</button>
                  <span v-else class="badge text-bg-secondary">Hết hiệu lực</span>
                </div>
              </div>
              <div v-if="dsPhieuShipXep.length" class="small fw-semibold mt-2 mb-1"><i class="bi bi-truck"></i> Mã miễn phí vận chuyển</div>
              <div v-if="dsPhieuShipXep.length" class="ds-phieu ds-phieu-ship">
                <div v-for="p in dsPhieuShipXep" :key="p.id" class="phieu-dong" :class="{ het: !p.conHieuLuc, chon: phieuShip && phieuShip.ma === p.ma }">
                  <div class="flex-grow-1 small">
                    <div><b>{{ p.ma }}</b> · {{ p.ten }}
                      <span v-if="totNhatShip && totNhatShip.ma === p.ma" class="badge text-bg-primary ms-1">Tốt nhất</span></div>
                    <div class="text-muted">{{ moTaPhieu(p) }}<span v-if="p.ketThuc"> · HSD {{ ngayGio(p.ketThuc) }}</span><span v-if="p.soLuong != null"> · còn {{ p.soLuong }} lượt</span></div>
                    <div v-if="p.tienGiam > 0" class="text-success">Giảm {{ vnd(p.tienGiam) }} phí ship</div>
                    <div v-else-if="p.thieu > 0" class="text-warning">Mua thêm {{ vnd(p.thieu) }} để dùng</div>
                    <div v-else-if="p.conHieuLuc && !baoGia" class="text-muted">Nhập địa chỉ để tính phí ship</div>
                    <div v-if="!p.conHieuLuc" class="text-danger">{{ p.lyDo }}</div>
                  </div>
                  <template v-if="phieuShip && phieuShip.ma === p.ma">
                    <button class="btn btn-sm btn-outline-secondary" @click="boMaShip">Bỏ</button>
                  </template>
                  <button v-else-if="p.conHieuLuc" class="btn btn-sm btn-outline-primary" :disabled="!p.tienGiam" @click="chonPhieuShip(p)">Dùng</button>
                  <span v-else class="badge text-bg-secondary">Hết hiệu lực</span>
                </div>
              </div>
            </div>

            <div class="d-flex justify-content-between mb-1 small"><span class="text-muted">Tạm tính ({{ soLuongMua }} sp)</span><span>{{ vnd(tongTien) }}</span></div>
            <div v-if="phieu" class="d-flex justify-content-between mb-1 small"><span class="text-muted">Giảm giá ({{ phieu.ma }})</span><span class="text-danger">−{{ vnd(tienGiam) }}</span></div>
            <div v-if="diemKhach && diemKhach.diem > 0" class="diem-gio mb-2">
              <div class="d-flex justify-content-between align-items-center small mb-1">
                <span class="text-muted"><i class="bi bi-coin"></i> Dùng điểm (có {{ diemKhach.diem }}, tối đa {{ toiDaDiem }})</span>
                <span v-if="tienDiem" class="text-danger">−{{ vnd(tienDiem) }}</span>
              </div>
              <div class="input-group input-group-sm">
                <input id="gh-diem" type="number" min="0" :max="toiDaDiem" class="form-control text-end" v-model.number="diemNhap"
                       :disabled="!toiDaDiem" aria-label="Số điểm dùng">
                <button type="button" class="btn btn-outline-primary" :disabled="!toiDaDiem" @click="diemNhap = toiDaDiem">Dùng tối đa</button>
              </div>
            </div>
            <div class="d-flex justify-content-between mb-1 small phi-ship"><span class="text-muted">Phí vận chuyển<span v-if="baoGia?.tenVung"> ({{ baoGia.tenVung }})</span></span><span>{{ baoGia ? vnd(baoGia.phiShip) : 'Nhập địa chỉ để tính' }}</span></div>
            <div v-if="phieuShip && tienGiamShip > 0" class="d-flex justify-content-between mb-1 small giam-ship">
              <span class="text-muted">Giảm phí vận chuyển ({{ phieuShip.ma }})</span><span class="text-danger">−{{ vnd(tienGiamShip) }}</span>
            </div>
            <div v-if="goiYMienPhi(baoGia, tongTien)" class="small text-success mb-1 goi-y-ship">{{ goiYMienPhi(baoGia, tongTien) }}</div>
            <div v-if="baoGia" class="small text-muted mb-1 ngay-giao"><i class="bi bi-truck"></i> Giao dự kiến: {{ moTaNgayGiao(baoGia.ngayGiaoDuKien) }}</div>
            <div class="d-flex justify-content-between fw-bold mb-3" style="font-size:16px">
              <span>Tổng cộng</span><span style="color:#0F52BA">{{ vnd(tongCong) }}</span>
            </div>
            <label class="lbl">Phương thức thanh toán</label>
            <!-- #215: kiểu Shopee — COD / chuyển khoản / VNPay / ngân hàng liên kết / thẻ (2 mục cuối cho khách đăng nhập) -->
            <ChonPhuongThuc v-model="form.hinhThucThanhToan" v-model:id-lien-ket="form.idLienKet" :cod-duoc="codDuoc" class="mb-3" />
            <div v-if="codLyDo" class="alert alert-light border py-2 px-3 small mb-3" data-testid="cod-bi-chan">
              <div><i class="bi bi-info-circle"></i> {{ codLyDo.message }}</div>
              <router-link v-if="codLyDo.lyDo === 'DANG_NHAP'" class="btn btn-sm btn-outline-primary mt-2" data-testid="cod-dang-nhap"
                           :to="{ path: '/dang-nhap', query: { redirect: '/gio-hang' } }">Đăng nhập / Đăng ký</router-link>
              <XacThucEmail v-else-if="codLyDo.lyDo === 'XAC_THUC'" class="mt-2" @xong="daXacThucEmail" />
            </div>
            <div v-if="tienCoc > 0" class="alert alert-warning py-2 px-3 small coc-cod" data-testid="coc-cod">
              <div class="fw-semibold mb-1"><i class="bi bi-shield-lock"></i> Đơn trên {{ vndNguongCoc }} thanh toán khi nhận hàng cần cọc trước {{ chinhSach?.cocCodTyLe }}%</div>
              <div class="d-flex justify-content-between"><span>Cọc trước</span><b data-testid="coc-cod-tien">{{ vnd(tienCoc) }}</b></div>
              <div class="d-flex justify-content-between mb-1"><span>Trả khi nhận hàng</span><b>{{ vnd(tongCong - tienCoc) }}</b></div>
              <div class="d-flex flex-wrap gap-3 align-items-center">
                <span>Cọc bằng:</span>
                <label class="form-check-label d-flex align-items-center gap-1"><input type="radio" class="form-check-input" value="BANK" v-model="form.hinhThucCoc" data-testid="coc-bank"> Chuyển khoản (QR)</label>
                <label class="form-check-label d-flex align-items-center gap-1"><input type="radio" class="form-check-input" value="VNPAY" v-model="form.hinhThucCoc" data-testid="coc-vnpay"> VNPay</label>
              </div>
              <div class="text-muted mt-1">Chưa cọc trong {{ chinhSach?.hanChuyenKhoanPhut || 10 }} phút đơn tự hủy. Hủy trước khi giao được hoàn đủ cọc.</div>
            </div>
            <div class="alert alert-danger py-1 px-2 small" v-if="loi">{{ loi }}</div>
            <p class="small text-muted mb-2 text-center">Bấm đặt hàng là bạn đồng ý với
              <router-link to="/chinh-sach/dieu-khoan" target="_blank">Điều khoản</router-link> và
              <router-link to="/chinh-sach/doi-tra" target="_blank">Chính sách đổi trả</router-link> của BShoes.</p>
            <div v-if="soDongKhongMua" class="alert alert-warning py-2 small mb-2">
              Có {{ soDongKhongMua }} sản phẩm không còn mua được.
              <button type="button" class="btn btn-sm btn-link p-0 align-baseline" @click="xoaHetHang">Xóa khỏi giỏ</button>
            </div>
            <div v-if="!itemsMua.length" class="small text-muted text-center mb-2" data-testid="gh-chua-chon">Tích chọn sản phẩm ở giỏ hàng để thanh toán.</div>
            <button class="btn btn-cart w-100" data-cta data-khong-enter :disabled="dangGui || !itemsMua.length" @click="datHang">
              <i class="bi bi-bag-check"></i> {{ dangGui ? 'Đang gửi...' : tienCoc > 0 ? `Đặt hàng & cọc ${vnd(tienCoc)}` : ({ BANK: 'Đặt hàng & chuyển khoản', VNPAY: 'Đặt hàng & thanh toán VNPay', CARD: 'Đặt hàng & thanh toán' }[form.hinhThucThanhToan] || 'Đặt hàng (COD)') }}
            </button>
            <div class="text-muted small mt-2 text-center">{{ {
              BANK: 'Mã QR hiện sau khi đặt; cửa hàng xác nhận khi nhận được tiền.',
              VNPAY: 'Chuyển sang cổng VNPay sau khi đặt; thanh toán xong đơn tự xác nhận.',
              CARD: 'Nhập mã OTP ngân hàng sau khi đặt — thanh toán xong ngay (mô phỏng).',
            }[form.hinhThucThanhToan] || (tienCoc > 0 ? 'Cọc trước, phần còn lại trả khi nhận hàng.' : 'Thanh toán khi nhận hàng — chưa cần trả trước.') }}</div>
          </div>
        </div>
      </div>

      <!-- ============ ĐƠN CỦA TÔI ============ -->
      <div v-else>
        <div class="sec p-3 mb-3">
          <label class="lbl">Tra cứu đơn bằng số điện thoại và mã đơn đã đặt</label>
          <div class="input-group input-group-sm" style="max-width:520px">
            <input class="form-control" v-model="tra.sdt" placeholder="SĐT: 09xxxxxxxx" data-enter-rieng @keyup.enter="traCuu">
            <input class="form-control" v-model="tra.ma" placeholder="Mã đơn: HD12112026-1126 (nhiều mã cách nhau dấu phẩy)" data-enter-rieng @keyup.enter="traCuu">
            <button class="btn btn-primary" :disabled="tra.dangTra" @click="traCuu">
              <i class="bi bi-search"></i> {{ tra.dangTra ? 'Đang tra...' : 'Tra cứu' }}
            </button>
          </div>
          <div v-if="maDaNho.length" class="small text-muted mt-1">Đơn đã đặt trên máy này: {{ maDaNho.join(', ') }} (tự tra cùng)</div>
        </div>

        <div v-if="tra.daTra">
          <div class="sec p-3 mb-3" v-if="dangGiao.length">
            <h6 class="fw-bold mb-2"><i class="bi bi-truck"></i> Đang giao ({{ dangGiao.length }})</h6>
            <div v-for="o in dangGiao" :key="o.id" class="d-flex justify-content-between align-items-center border-top py-2">
              <div>
                <b>{{ o.ma }}</b> <span class="text-muted small">· {{ d(o.ngayTao) }}</span>
                <div class="text-muted small">{{ o.diaChi }}</div>
              </div>
              <div class="text-end">
                <div class="fw-bold" style="color:#0F52BA">{{ vnd(o.tongTien) }}</div>
                <button class="btn btn-sm btn-primary py-0 px-2 mt-1" @click="daNhan(o)">Đã nhận hàng</button>
              </div>
            </div>
          </div>

          <div class="sec p-3 mb-3">
            <h6 class="fw-bold mb-2">Tất cả đơn ({{ tra.dons.length }})</h6>
            <div v-if="!tra.dons.length" class="text-muted small py-2">Không có đơn nào khớp số điện thoại và mã đơn này.</div>
            <table v-else class="table table-sm align-middle mb-0">
              <thead><tr class="small text-muted"><th>Mã</th><th>Ngày</th><th>Sản phẩm</th><th class="text-end">Tổng</th><th>Trạng thái</th><th></th></tr></thead>
              <tbody>
                <template v-for="o in tra.dons" :key="o.id">
                  <tr>
                    <td class="fw-semibold">{{ o.ma }}</td>
                    <td class="small">{{ d(o.ngayTao) }}</td>
                    <td class="small">{{ (o.chiTiet || []).map(c => c.ten).join(', ') || '—' }}</td>
                    <td class="text-end">{{ vnd(o.tongTien) }}</td>
                    <td><span class="badge-soft" :class="badge(o.trangThaiCode)">{{ o.trangThai }}</span>
                      <div v-if="dongChoXacNhan(o)" class="small text-warning">Chờ xác nhận chuyển khoản</div>
                      <div v-if="hanConLai(o)" class="small" :class="hanConLai(o).quaHan ? 'text-danger' : 'text-muted'">{{ hanConLai(o).text }}</div>
                      <div v-if="hanTraHangConLai(o)" class="small" :class="hanTraHangConLai(o).het ? 'text-muted' : 'text-success'">{{ hanTraHangConLai(o).text }}</div>
                      <div v-if="dongChoVnPay(o)" class="mt-1">
                        <button class="btn btn-sm btn-cart py-0 me-1" :disabled="dangVnPay" @click="sangVnPay(o)">Thanh toán VNPay</button>
                        <button class="btn btn-sm btn-outline-secondary py-0" @click="doiCod(o)">Đổi sang COD</button>
                      </div>
                      <ThieuHangKhach :don="o" :so-dien-thoai="tra.sdt.trim()" @cap-nhat="traCuu" /></td>
                    <td class="text-end">
                      <button class="btn btn-sm btn-outline-primary py-0 px-2 text-nowrap" :aria-expanded="donMo === o.id" @click="donMo = donMo === o.id ? null : o.id">
                        <i class="bi" :class="donMo === o.id ? 'bi-eye-slash' : 'bi-eye'"></i> Chi tiết
                      </button>
                      <button v-if="khachHuyDuoc(o)" class="btn btn-sm btn-outline-danger py-0 px-2 mt-1 text-nowrap" @click="donHuy = o">
                        <i class="bi bi-x-circle"></i> Hủy đơn
                      </button>
                    </td>
                  </tr>
                  <tr v-if="donMo === o.id"><td colspan="6" class="bg-light"><DonHangChiTiet :don="o" :tai-lai="() => taiLaiDon(o)" @cap-nhat="capNhatDonTraCuu" />
                    <DongThoiGian :id-hoa-don="o.id" :so-dien-thoai="tra.sdt.trim()" /></td></tr>
                </template>
              </tbody>
            </table>
          </div>

          <div class="sec p-3" v-if="tra.preorders.length">
            <h6 class="fw-bold mb-2"><i class="bi bi-bookmark-star"></i> Phiếu đặt trước ({{ tra.preorders.length }})</h6>
            <table class="table table-sm align-middle mb-0">
              <thead><tr class="small text-muted"><th>Mã</th><th>Sản phẩm</th><th class="text-center">SL</th><th>Dự kiến</th><th>Trạng thái</th></tr></thead>
              <tbody>
                <tr v-for="p in tra.preorders" :key="p.id">
                  <td class="fw-semibold">{{ p.ma }}</td>
                  <td class="small">{{ p.tenSanPham }} <span class="text-muted">{{ p.mauSize }}</span></td>
                  <td class="text-center">{{ p.soLuong }}</td>
                  <td class="small">{{ d(p.ngayDuKien) }}</td>
                  <td><span class="badge-soft b-wait">{{ p.tenTrangThai }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
    <HuyDonModal :don="donHuy" :so-dien-thoai="tra.sdt.trim()" @close="donHuy = null" @done="daHuy" />
    <OtpThanhToanModal :don="donOtp" @close="donOtp = null" @xong="daThanhToanThe" />
    <!-- #236: xác nhận trước khi gửi đơn (không bấm bằng Enter — tránh chốt nhầm) -->
    <AppModal data-khong-enter :open="!!xacNhan" title="Xác nhận đặt hàng" size="lg" @update:open="v => { if (!v) xacNhan = null }">
      <div v-if="xacNhan" data-testid="xac-nhan-dat-hang">
        <div class="xn-sp mb-3">
          <div v-for="d in xacNhan.dong" :key="d.id" class="d-flex align-items-center gap-2 py-2 border-bottom">
            <img :src="d.img" class="gh-img" :alt="d.ten">
            <div class="flex-grow-1 min-w-0"><div class="fw-semibold small">{{ d.ten }}</div><div v-if="d.mauSize" class="text-muted small">{{ d.mauSize }}</div></div>
            <div class="small text-nowrap">{{ d.soLuong }} × {{ vnd(d.gia) }}</div>
            <div class="fw-semibold small text-nowrap" style="min-width:96px;text-align:right">{{ vnd(d.soLuong * d.gia) }}</div>
          </div>
        </div>
        <div class="row g-3">
          <div class="col-md-6">
            <div class="xn-o h-100">
              <div class="fw-semibold mb-1"><i class="bi bi-geo-alt"></i> Người nhận</div>
              <div class="small">{{ form.tenNguoiNhan }} · {{ form.soDienThoai }}</div>
              <div class="small text-muted">{{ form.diaChi }}</div>
              <div v-if="form.ghiChu" class="small text-muted mt-1">Ghi chú: {{ form.ghiChu }}</div>
              <div class="fw-semibold mt-2 mb-1"><i class="bi bi-credit-card"></i> Thanh toán</div>
              <div class="small" data-testid="xn-phuong-thuc">{{ TEN_PHUONG_THUC[form.hinhThucThanhToan] || form.hinhThucThanhToan }}</div>
              <div v-if="baoGia" class="small text-muted mt-1"><i class="bi bi-truck"></i> Giao dự kiến: {{ moTaNgayGiao(baoGia.ngayGiaoDuKien) }}</div>
            </div>
          </div>
          <div class="col-md-6">
            <div class="xn-o h-100 small">
              <div class="d-flex justify-content-between"><span class="text-muted">Tạm tính ({{ soLuongMua }} sp)</span><span>{{ vnd(tongTien) }}</span></div>
              <div v-if="phieu" class="d-flex justify-content-between"><span class="text-muted">Giảm giá ({{ phieu.ma }})</span><span class="text-danger">−{{ vnd(tienGiam) }}</span></div>
              <div v-if="tienDiem" class="d-flex justify-content-between"><span class="text-muted">Dùng điểm</span><span class="text-danger">−{{ vnd(tienDiem) }}</span></div>
              <div class="d-flex justify-content-between"><span class="text-muted">Phí vận chuyển</span><span>{{ baoGia ? vnd(baoGia.phiShip) : '—' }}</span></div>
              <div v-if="phieuShip && tienGiamShip > 0" class="d-flex justify-content-between"><span class="text-muted">Giảm phí vận chuyển</span><span class="text-danger">−{{ vnd(tienGiamShip) }}</span></div>
              <div class="d-flex justify-content-between fw-bold border-top pt-2 mt-2" style="font-size:16px"><span>Tổng thanh toán</span><span style="color:#0F52BA" data-testid="xn-tong">{{ vnd(tongCong) }}</span></div>
              <template v-if="tienCoc > 0">
                <div class="d-flex justify-content-between text-warning-emphasis mt-1"><span>Cọc trước ({{ form.hinhThucCoc === 'VNPAY' ? 'VNPay' : 'chuyển khoản' }})</span><b>{{ vnd(tienCoc) }}</b></div>
                <div class="d-flex justify-content-between"><span class="text-muted">Trả khi nhận hàng</span><span>{{ vnd(tongCong - tienCoc) }}</span></div>
              </template>
            </div>
          </div>
        </div>
        <div class="small text-muted mt-3">Kiểm tra kỹ sản phẩm, địa chỉ và cách thanh toán. Bấm <b>Xác nhận đặt hàng</b> để gửi đơn.</div>
      </div>
      <template #footer>
        <button type="button" class="btn btn-outline-secondary" data-testid="xn-quay-lai" @click="xacNhan = null">Quay lại</button>
        <button type="button" class="btn btn-cart" data-testid="xn-dat-hang" :disabled="dangGui" @click="guiDon"><i class="bi bi-bag-check"></i> Xác nhận đặt hàng</button>
      </template>
    </AppModal>
    <StoreFooter />
  </div>
</template>

<style scoped>
.store { background: var(--bg-store); min-height:100vh; }
.store a { text-decoration:none; }
.shop-head { background:#fff; border-bottom:1px solid #e5e9ef; }
.brand { color:#0F52BA; font-weight:800; font-size:24px; }
.sec { background:rgba(255,255,255,.86); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); border-radius:12px; box-shadow:0 1px 2px rgba(16,24,40,.06); }
.gh-tabs { display:flex; gap:4px; }
.gh-tab { border:1px solid #e5e9ef; background:#eef1f4; color:#6b7280; border-radius:8px; padding:6px 16px; font-size:13px; font-weight:600; cursor:pointer; }
.gh-tab .n { display:inline-block; min-width:18px; padding:0 5px; margin-left:6px; border-radius:999px; background:#d5dbe2; color:#374151; font-size:11px; }
.gh-tab.active { background:#0F52BA; color:#fff; border-color:#0F52BA; }
.gh-tab.active .n { background:#fff; color:#0F52BA; }
.gh-tich > td { background: #F5F9FF; }
.gh-grid { display:grid; grid-template-columns:minmax(0,1fr) 340px; gap:16px; align-items:start; }
.gh-img { width:52px; height:52px; object-fit:contain; background:#f7f9fb; border-radius:8px; }
.lbl { font-size:12px; font-weight:600; color:#6b7280; margin-bottom:2px; }
.ds-phieu { max-height: 220px; overflow-y: auto; border: 1px solid #e5e7eb; border-radius: 8px; }
.phieu-dong { display: flex; align-items: center; gap: 8px; padding: 6px 8px; border-bottom: 1px dashed #e5e7eb; }
.phieu-dong:last-child { border-bottom: 0; }
.phieu-dong.het { opacity: .6; }
.phieu-dong.chon { background: #E8F0FC; }
.ds-phieu-ship .phieu-dong.chon { background: #E7F1FB; }
.ship-badge { font-weight: 600; }
.phieu-gon { display: flex; align-items: center; gap: 8px; width: 100%; padding: 6px 10px; border: 1px dashed #0F52BA; border-radius: 8px; background: #F3F7FE; color: #1f2937; font-size: 13px; text-align: left; }
.phieu-gon:hover, .phieu-gon.mo { background: #E8F0FC; }
.phieu-gon > .bi-ticket-perforated { color: #0F52BA; }
.qty-input { -moz-appearance: textfield; }
.qty-input::-webkit-outer-spin-button, .qty-input::-webkit-inner-spin-button { -webkit-appearance: none; margin: 0; }
.btn-cart { background:#0F52BA; color:#fff; border-radius:8px; font-size:13px; font-weight:600; }
.btn-cart:hover { background:#0C4399; color:#fff; }
.btn-cart:disabled { background:#8FAEDF; }
.badge-soft { font-weight:600; font-size:11px; padding:4px 8px; border-radius:999px; white-space:nowrap; }
.b-wait { background:#FFF4E0; color:#9A6700; } .b-done { background:#E6F4EA; color:#157347; }
.b-fail { background:#FDECEA; color:#B42318; } .b-exp { background:#eceff3; color:#556; }
@media (max-width: 992px) { .gh-grid { grid-template-columns:1fr; } }
.gh-khong-mua td { background:#fff7f7; }
.gh-khong-mua .gh-img { filter:grayscale(.8); opacity:.7; }
.xn-sp { max-height:280px; overflow:auto; }
.xn-o { background:#F7F9FC; border:1px solid #E4E7EC; border-radius:10px; padding:10px 12px; }
</style>
