<script setup>
// M-19 /tai-khoan: tab Thông tin (UC-TK-03), tab Địa chỉ (UC-TK-04) và tab Đơn hàng
// (UC-MH-02) của khách đang đăng nhập. Mọi API gửi token khách; server lấy id khách từ token, không từ client.
import BrandLogo from '../components/ui/BrandLogo.vue'
import HuyDonModal from '../components/ui/HuyDonModal.vue'
import ThieuHangKhach from '../components/ui/ThieuHangKhach.vue'
import { khachHuyDuoc } from '../utils/huyDon'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { authApi } from '../api/auth'
import { gioHangApi } from '../api/gioHang'
import { vnd } from '../utils/format'
import { useYeuThich } from '../composables/useYeuThich'
import { useViVoucher } from '../composables/useViVoucher'
import DanhGiaModal from '../components/ui/DanhGiaModal.vue'
import SaoDiem from '../components/ui/SaoDiem.vue'
import { danhGiaApi } from '../api/danhGia'
import { moTaPhieu, dieuKienPhieu, laFreeship } from '../utils/voucher'
import { duongDanSanPham } from '../utils/slug'
import { tenLoaiDiem, phanTramLenHang, soNgayConLai } from '../utils/diemThuong'
import DonHangChiTiet from '../components/ui/DonHangChiTiet.vue'
import DongThoiGian from '../components/DongThoiGian.vue'
import { TT, TT_LABEL, THU_TU_TT, trangThaiTone } from '../utils/hoaDonTrangThai'
import { locDonTheoTrangThai, demTheoTrangThai } from '../utils/gioHang'
import { dongChoXacNhan, hanConLai, hanTraHangConLai, trangThaiChuyenKhoan } from '../utils/thanhToan'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import { useCart } from '../composables/useCart'
import { useToast } from '../composables/useToast'
import ToastHost from '../components/ui/ToastHost.vue'
import PasswordInput from '../components/ui/PasswordInput.vue'
import XacThucEmail from '../components/ui/XacThucEmail.vue'
import NganHangTheKhach from '../components/ui/NganHangTheKhach.vue'
import TheQua from '../components/vong-quay/TheQua.vue'
import TraHangTaiKhoanModal from '../components/ui/TraHangTaiKhoanModal.vue'
import PhieuTraHangCard from '../components/ui/PhieuTraHangCard.vue'
import { traHangTaiKhoanApi } from '../api/traHang'
import { huyDuoc } from '../utils/traHang'
import { vongQuayKhachApi } from '../api/vongQuay'
import ChonDiaChi from '../components/ui/ChonDiaChi.vue'
import { loiHoSo, loiDoiMatKhau, loiDiaChi, dongDiaChi, loiServer, MAT_KHAU_TOI_THIEU } from '../utils/taiKhoan'

const router = useRouter()
const { customer, isAuthed, getToken, logout, capNhatTen, hetPhien } = useCustomerAuth()
// #230: quà vòng quay may mắn của tôi
const quaVq = ref([])
async function taiQuaVq() { try { quaVq.value = await vongQuayKhachApi.qua(null, getToken()) } catch { quaVq.value = [] } }
function capNhatQuaVq(l) { quaVq.value = quaVq.value.map(x => (x.id === l.id ? { ...x, ...l } : x)) }
const { notify } = useToast()
const { soLuong: soLuongGio } = useCart()   // #217: số sản phẩm trên nút Giỏ hàng

const route = useRoute()
const TABS = ['thong-tin', 'dia-chi', 'don-hang', 'tra-hang', 'yeu-thich', 'vi-voucher', 'diem', 'qua', 'ngan-hang']   // #241: + Trả hàng   // #230: + Quà của tôi   // #215: + Ngân hàng / Thẻ
const tab = ref(TABS.includes(route.query.tab) ? route.query.tab : 'thong-tin')
watch(() => tab.value, (t) => { if (t === 'qua') taiQuaVq() }, { immediate: true })
// #241: trả hàng từ tài khoản — yêu cầu của tôi, gửi mới (cửa sổ), tự hủy khi cửa hàng chưa duyệt
const phieuTra = ref([])
const maTraHang = ref('')
async function taiPhieuTra() { try { phieuTra.value = await traHangTaiKhoanApi.danhSach(getToken()) } catch { phieuTra.value = [] } }
const phieuCuaDon = (o) => phieuTra.value.filter(p => p.maHoaDon === o.ma && p.trangThai !== 5)
const traDuoc = (o) => o.trangThaiCode === TT.HOAN_THANH && hanTraHangConLai(o) && !hanTraHangConLai(o).het
function daGuiTra() { maTraHang.value = ''; taiPhieuTra(); tab.value = 'tra-hang' }
async function huyTra(p) {
  if (!confirm(`Hủy yêu cầu trả hàng ${p.ma}?`)) return
  try { await traHangTaiKhoanApi.huy(p.ma, getToken()); notify(`Đã hủy yêu cầu ${p.ma}`, 'success'); await taiPhieuTra() }
  catch (e) { notify(e?.response?.data?.message || 'Không hủy được yêu cầu', 'warning') }
}
watch(() => tab.value, (t) => { if (t === 'tra-hang' || t === 'don-hang') taiPhieuTra() }, { immediate: true })
// Link "Đơn hàng của tôi" / "Địa chỉ của tôi" ở header đổi ?tab= khi đang đứng ở /tai-khoan (UC-AD-36).
watch(() => route.query.tab, (t) => { if (TABS.includes(t)) tab.value = t })
const dangTai = ref(true)

// 401 = token hết hạn / server khởi động lại: xóa phiên và mời đăng nhập lại.
function xuLyLoi(e, macDinh) {
  if (e?.response?.status === 401) {
    hetPhien()
    router.push({ name: 'dang-nhap', query: { redirect: '/tai-khoan' } })
    return
  }
  notify(loiServer(e, macDinh), 'warning')
}

// ---------- Thông tin ----------
const hoSo = ref({ ma: '', ten: '', gioiTinh: '', email: '', sdt: '' })
const emailDaLuu = ref('')          // #198: email đang lưu trên server + đã xác thực chưa
const emailDaXacThuc = ref(false)
const loiForm = ref('')
const dangLuuHoSo = ref(false)

async function taiHoSo() {
  const p = await authApi.khachMe(getToken())
  hoSo.value = { ma: p.ma, ten: p.ten || '', gioiTinh: p.gioiTinh || '', email: p.email || '', sdt: p.sdt || '' }
  emailDaLuu.value = p.email || ''
  emailDaXacThuc.value = p.emailDaXacThuc === true
}
async function xongXacThucEmail() {
  emailDaXacThuc.value = true
  notify('Đã xác thực email', 'success')
}

async function luuHoSo() {
  loiForm.value = loiHoSo(hoSo.value)
  if (loiForm.value) return
  dangLuuHoSo.value = true
  try {
    const { ten, gioiTinh, email, sdt } = hoSo.value
    const p = await authApi.khachUpdateProfile(getToken(), { ten, gioiTinh, email, sdt })
    capNhatTen(p.ten)
    emailDaLuu.value = p.email || ''
    emailDaXacThuc.value = p.emailDaXacThuc === true
    notify('Đã lưu thông tin cá nhân', 'success')
  } catch (e) {
    xuLyLoi(e, 'Lưu thông tin thất bại')
  } finally {
    dangLuuHoSo.value = false
  }
}

const mk = ref({ matKhauCu: '', matKhauMoi: '', nhapLai: '' })
const loiMk = ref('')
// UC-AD-62: tài khoản tạo bằng Google chưa có mật khẩu → form "Đặt mật khẩu" (không hỏi mật khẩu cũ)
const baoMat = ref({ coMatKhau: true, lienKetGoogle: false })
async function taiBaoMat() {
  try { baoMat.value = await authApi.khachBaoMat(getToken()) } catch (e) { if (e?.response?.status === 401) throw e }
}
async function doiMatKhau() {
  loiMk.value = loiDoiMatKhau(mk.value, baoMat.value.coMatKhau)
  if (loiMk.value) return
  try {
    await authApi.khachDoiMatKhau(getToken(), baoMat.value.coMatKhau ? mk.value.matKhauCu : null, mk.value.matKhauMoi)
    mk.value = { matKhauCu: '', matKhauMoi: '', nhapLai: '' }
    notify(baoMat.value.coMatKhau ? 'Đã đổi mật khẩu' : 'Đã đặt mật khẩu — giờ bạn đăng nhập được bằng email + mật khẩu', 'success')
    baoMat.value = { ...baoMat.value, coMatKhau: true }
  } catch (e) {
    if (e?.response?.status === 400) loiMk.value = loiServer(e)
    else xuLyLoi(e, 'Đổi mật khẩu thất bại')
  }
}

// ---------- Địa chỉ ----------
const diaChis = ref([])
const blankAddr = () => ({ id: null, diaChiThem: '', maTinh: null, maPhuong: null, diaChiMacDinh: false })
const addrForm = ref(null)     // null = form đóng
const loiAddr = ref('')

// Radio "mặc định": một giá trị cho cả danh sách nên chỉ chọn được một địa chỉ (UC-AD-36).
const idMacDinh = ref(null)
async function taiDiaChi() {
  diaChis.value = await authApi.khachGetDiaChi(getToken())
  idMacDinh.value = diaChis.value.find(d => d.diaChiMacDinh)?.id ?? null
}
function moThem() { addrForm.value = blankAddr(); loiAddr.value = '' }
function moSua(a) { addrForm.value = { ...a }; loiAddr.value = '' }
function dongForm() { addrForm.value = null }

async function luuDiaChi() {
  loiAddr.value = loiDiaChi(addrForm.value)
  if (loiAddr.value) return
  // Server điền tên tỉnh / phường theo mã (UC-AD-40), nên chỉ gửi mã.
  const { id, diaChiThem, maTinh, maPhuong, diaChiMacDinh } = addrForm.value
  const body = { diaChiThem, maTinh, maPhuong, diaChiMacDinh }
  try {
    if (id) await authApi.khachUpdateDiaChi(getToken(), id, body)
    else await authApi.khachAddDiaChi(getToken(), body)
    notify(id ? 'Đã cập nhật địa chỉ' : 'Đã thêm địa chỉ', 'success')
    addrForm.value = null
    await taiDiaChi()
  } catch (e) {
    xuLyLoi(e, 'Lưu địa chỉ thất bại')
  }
}

async function datMacDinh(a) {
  try {
    await authApi.khachDatMacDinh(getToken(), a.id)
    await taiDiaChi()
  } catch (e) {
    xuLyLoi(e, 'Không đặt được địa chỉ mặc định')
    // radio đã nhảy sang dòng mới — đưa nó về đúng địa chỉ mặc định thật
    idMacDinh.value = diaChis.value.find(d => d.diaChiMacDinh)?.id ?? null
  }
}

async function xoaDiaChi(a) {
  if (!confirm(`Xóa địa chỉ "${dongDiaChi(a)}"?`)) return
  try {
    await authApi.khachDeleteDiaChi(getToken(), a.id)
    if (addrForm.value?.id === a.id) addrForm.value = null
    notify('Đã xóa địa chỉ', 'success')
    await taiDiaChi()
  } catch (e) {
    xuLyLoi(e, 'Xóa địa chỉ thất bại')
  }
}

// ---------- Điểm thưởng & hạng thành viên (UC-AD-60) ----------
const diem = ref(null)
async function taiDiem() {
  try { diem.value = await authApi.khachDiem(getToken()) } catch (e) { if (e?.response?.status === 401) throw e; diem.value = null }
}
const HANG_MAU = { DONG: '#b0793d', BAC: '#8a96a3', VANG: '#d4a017' }

// ---------- Đơn hàng (UC-MH-02) ----------
// Server lấy id khách từ token, nên chỉ thấy đơn của chính mình (không cần SĐT + mã đơn).
const donHangs = ref([])
async function taiDonHang() {
  donHangs.value = await gioHangApi.donCuaToi(getToken())
}
// UC-AD-68: khối chuyển khoản trong chi tiết đơn hỏi lại đơn để biết đã thanh toán / đã hủy
async function taiLaiDon(id) {
  return (await gioHangApi.donCuaToi(getToken())).find(d => d.id === id)
}
function capNhatDon(moi) {
  const cu = donHangs.value.find(d => d.id === moi.id)
  donHangs.value = donHangs.value.map(d => (d.id === moi.id ? moi : d))
  if (cu && trangThaiChuyenKhoan(cu) === 'cho' && trangThaiChuyenKhoan(moi) === 'da-tra') notify(`${moi.ma}: Đặt hàng thành công`, 'success')
  if (cu && trangThaiChuyenKhoan(cu) === 'cho' && trangThaiChuyenKhoan(moi) === 'da-huy') notify(`${moi.ma}: Đơn hàng đã hủy vì quá hạn thanh toán`, 'warning')
}
// Khách tự hủy đơn còn Chờ xác nhận (UC-AD-41)
const donHuy = ref(null)
async function daHuy(kq) {
  notify(`${kq.ma}: đã hủy đơn`, 'success')
  donHuy.value = null
  await taiDonHang()
}
async function daNhan(o) {
  if (!confirm(`Xác nhận đã nhận ${o.ma}?`)) return
  try {
    await gioHangApi.nhanHang(o.id, o.soDienThoai)
    notify(`${o.ma}: đã nhận hàng`, 'success')
    await taiDonHang()
  } catch (e) {
    xuLyLoi(e, 'Không cập nhật được đơn hàng')
  }
}
// UC-AD-35: lọc theo trạng thái (null = tất cả) và mở từng đơn xem đủ chi tiết.
// #238: khách không thấy ô lọc trạng thái nội bộ của shop (Chờ khách lấy, Thiếu hàng - chờ khách chọn, Đang / Đã hoàn hàng); đơn vẫn có trong "Tất cả"
const AN_PHIA_KHACH = [TT.CHO_KHACH_LAY, TT.CHO_KHACH_CHON, TT.DANG_HOAN_HANG, TT.DA_HOAN_HANG]
const LOC_DON = [{ code: null, ten: 'Tất cả' }, ...THU_TU_TT.filter(code => !AN_PHIA_KHACH.includes(code)).map(code => ({ code, ten: TT_LABEL[code] }))]
const locDon = ref(null)
const donLoc = computed(() => locDonTheoTrangThai(donHangs.value, locDon.value))
const demDon = computed(() => demTheoTrangThai(donHangs.value))
const donMo = ref(null)        // id đơn đang mở chi tiết
const moDon = (o) => { donMo.value = donMo.value === o.id ? null : o.id }
const BADGE = { warning: 'text-bg-warning', info: 'text-bg-info', success: 'text-bg-success', danger: 'text-bg-danger' }
const badgeDon = (code) => BADGE[trangThaiTone(code)] || 'text-bg-secondary'
const ngay = (s) => (s ? String(s).slice(0, 10) : '')

async function dangXuat() {
  await logout()
  router.push('/home')
}

// ---- sản phẩm yêu thích (UC-AD-56) ----
const { danhSach: yeuThichDs, taiDanhSach: taiYeuThich, batTatThich } = useYeuThich()
async function boThich(p) {
  try {
    await batTatThich(p.id)
    notify(`Đã bỏ ${p.ten} khỏi Yêu thích`, 'success')
  } catch (e) {
    xuLyLoi(e, 'Không bỏ được sản phẩm khỏi Yêu thích')
  }
}

// ---- ví voucher (UC-AD-54): mã còn dùng được / đã hết hạn - hết lượt ----
const { dsVi, taiVi, bo: boKhoiVi } = useViVoucher()
const viConDung = computed(() => dsVi.value.filter(p => p.conHieuLuc))
const viHetHan = computed(() => dsVi.value.filter(p => !p.conHieuLuc))
async function boVoucher(p) {
  try {
    await boKhoiVi(p.id)
    notify(`Đã bỏ mã ${p.ma} khỏi ví`, 'success')
  } catch (e) {
    xuLyLoi(e, 'Không bỏ được mã khỏi ví')
  }
}

// ---- đánh giá sản phẩm (UC-AD-44): dòng hàng của đơn Hoàn thành ----
const dongDanhGia = ref([])
const dongDangDanhGia = ref(null)
async function taiDanhGia() {
  try { dongDanhGia.value = (await danhGiaApi.cuaToi(getToken())) || [] } catch (e) { if (e?.response?.status === 401) throw e; dongDanhGia.value = [] }
}
function dongCuaDon(o) { return dongDanhGia.value.filter(d => d.idHoaDon === o.id) }
function daGuiDanhGia() {
  dongDangDanhGia.value = null
  notify('Cảm ơn bạn đã đánh giá!', 'success')
  taiDanhGia()
}

onMounted(async () => {
  if (!isAuthed.value) {
    router.replace({ name: 'dang-nhap', query: { redirect: '/tai-khoan' } })
    return
  }
  try {
    await Promise.all([taiHoSo(), taiDiaChi(), taiDonHang(), taiDiem(), taiYeuThich(), taiVi(), taiDanhGia(), taiBaoMat()])
  } catch (e) {
    xuLyLoi(e, 'Không tải được tài khoản (backend offline?)')
  } finally {
    dangTai.value = false
  }
})
</script>

<template>
  <div class="tk-page">
    <DanhGiaModal :dong="dongDangDanhGia" :token="getToken()" @close="dongDangDanhGia = null" @done="daGuiDanhGia" />
    <ToastHost />
    <header class="tk-head"><div class="container d-flex align-items-center gap-3 py-3">
      <router-link to="/home" class="brand"><BrandLogo :size="36" /></router-link>
      <span class="ms-auto small text-muted d-none d-sm-inline"><i class="bi bi-person-circle"></i> {{ customer?.ten }}</span>
      <!-- #217: lối tắt về giỏ hàng -->
      <router-link to="/gio-hang" class="btn btn-sm btn-outline-primary position-relative text-nowrap" data-testid="tk-gio-hang">
        <i class="bi bi-cart3"></i> Giỏ hàng
        <span v-if="soLuongGio" class="badge rounded-pill text-bg-danger ms-1" data-testid="tk-gio-hang-dem">{{ soLuongGio }}</span>
      </router-link>
      <button class="btn btn-sm btn-outline-secondary" @click="dangXuat"><i class="bi bi-box-arrow-right"></i> Đăng xuất</button>
    </div></header>

    <div class="container py-4" style="max-width: 860px">
      <h4 class="fw-bold mb-3">Tài khoản của tôi</h4>
      <div class="tk-tabs mb-3" role="tablist">
        <button class="tk-tab" role="tab" :aria-selected="tab === 'thong-tin'" :class="{ active: tab === 'thong-tin' }" @click="tab = 'thong-tin'">
          <i class="bi bi-person"></i> Thông tin
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'dia-chi'" :class="{ active: tab === 'dia-chi' }" @click="tab = 'dia-chi'">
          <i class="bi bi-geo-alt"></i> Địa chỉ của tôi ({{ diaChis.length }})
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'don-hang'" :class="{ active: tab === 'don-hang' }" @click="tab = 'don-hang'">
          <i class="bi bi-receipt"></i> Đơn hàng của tôi ({{ donHangs.length }})
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'tra-hang'" :class="{ active: tab === 'tra-hang' }" data-testid="tab-tra-hang" @click="tab = 'tra-hang'">
          <i class="bi bi-arrow-return-left"></i> Trả hàng
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'yeu-thich'" :class="{ active: tab === 'yeu-thich' }" @click="tab = 'yeu-thich'">
          <i class="bi bi-heart"></i> Yêu thích ({{ yeuThichDs.length }})
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'vi-voucher'" :class="{ active: tab === 'vi-voucher' }" @click="tab = 'vi-voucher'">
          <i class="bi bi-ticket-perforated"></i> Ví voucher ({{ viConDung.length }})
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'diem'" :class="{ active: tab === 'diem' }" @click="tab = 'diem'">
          <i class="bi bi-coin"></i> Điểm thưởng ({{ diem ? diem.diem : 0 }})
        </button>
 <button class="tk-tab" role="tab" :aria-selected="tab === 'qua'" :class="{ active: tab === 'qua' }" data-testid="tab-qua" @click="tab = 'qua'">
          <i class="bi bi-gift"></i> Quà của tôi
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'ngan-hang'" :class="{ active: tab === 'ngan-hang' }" data-testid="tab-ngan-hang" @click="tab = 'ngan-hang'">
          <i class="bi bi-credit-card"></i> Ngân hàng / Thẻ
        </button>
      </div>

      <div v-if="dangTai" class="text-muted py-5 text-center">Đang tải...</div>

      <!-- ===== Thông tin ===== -->
      <div v-else-if="tab === 'thong-tin'" class="row g-3">
        <div class="col-md-7"><div class="card"><div class="card-body">
          <h6 class="fw-bold mb-3">Thông tin cá nhân</h6>
          <form @submit.prevent="luuHoSo" novalidate>
            <div class="mb-2 small text-muted">Mã khách hàng: <b>{{ hoSo.ma }}</b></div>
            <div class="mb-2">
              <label class="form-label small mb-1" for="tk-ten">Họ tên</label>
              <input id="tk-ten" class="form-control" v-model="hoSo.ten" />
            </div>
            <div class="mb-2">
              <label class="form-label small mb-1" for="tk-gt">Giới tính</label>
              <select id="tk-gt" class="form-select" v-model="hoSo.gioiTinh">
                <option value="">— Không chọn —</option><option>Nam</option><option>Nữ</option>
              </select>
            </div>
            <div class="mb-2">
              <label class="form-label small mb-1" for="tk-email">Email</label>
              <input id="tk-email" type="email" class="form-control" v-model="hoSo.email" />
              <!-- #198: chỉ email đã lưu mới xác thực được; đổi email phải xác thực lại -->
              <div v-if="emailDaLuu && hoSo.email.trim() === emailDaLuu" class="mt-1 small">
                <span v-if="emailDaXacThuc" class="text-success" data-testid="email-da-xac-thuc"><i class="bi bi-patch-check-fill"></i> Email đã xác thực</span>
                <div v-else data-testid="email-chua-xac-thuc">
                  <span class="text-warning"><i class="bi bi-exclamation-circle"></i> Email chưa xác thực — cần xác thực để dùng thanh toán khi nhận hàng (COD).</span>
                  <XacThucEmail class="mt-1" @xong="xongXacThucEmail" />
                </div>
              </div>
            </div>
            <div class="mb-3">
              <label class="form-label small mb-1" for="tk-sdt">Số điện thoại</label>
              <input id="tk-sdt" type="tel" class="form-control" v-model="hoSo.sdt" />
              <div class="form-text">Email và số điện thoại là tên đăng nhập — cần giữ ít nhất một.</div>
            </div>
            <div v-if="loiForm" class="alert alert-danger py-2 small">{{ loiForm }}</div>
            <button class="btn btn-brand" :disabled="dangLuuHoSo">{{ dangLuuHoSo ? 'Đang lưu...' : 'Lưu thông tin' }}</button>
          </form>
        </div></div></div>

        <div class="col-md-5"><div class="card"><div class="card-body">
          <h6 class="fw-bold mb-1">{{ baoMat.coMatKhau ? 'Đổi mật khẩu' : 'Đặt mật khẩu' }}</h6>
          <div v-if="baoMat.lienKetGoogle" class="small text-muted mb-1"><i class="bi bi-google"></i> Đã liên kết tài khoản Google</div>
          <div v-if="baoMat.lienKetZalo" class="small text-muted mb-1"><i class="bi bi-chat-dots"></i> Đã liên kết tài khoản Zalo</div>
          <div v-if="!baoMat.coMatKhau" class="small text-muted mb-2 dat-mk">
            Tài khoản tạo bằng Google / Zalo / SMS chưa có mật khẩu. Đặt mật khẩu để đăng nhập thêm bằng email / số điện thoại + mật khẩu.
          </div>
          <form @submit.prevent="doiMatKhau" novalidate class="mt-2">
            <div v-if="baoMat.coMatKhau" class="mb-2">
              <label class="form-label small mb-1" for="tk-mk-cu">Mật khẩu hiện tại</label>
              <PasswordInput id="tk-mk-cu" v-model="mk.matKhauCu" autocomplete="current-password" />
            </div>
            <div class="mb-2">
              <label class="form-label small mb-1" for="tk-mk-moi">Mật khẩu mới</label>
              <PasswordInput id="tk-mk-moi" v-model="mk.matKhauMoi" autocomplete="new-password" />
              <div class="form-text">Ít nhất {{ MAT_KHAU_TOI_THIEU }} ký tự.</div>
            </div>
            <div class="mb-3">
              <label class="form-label small mb-1" for="tk-mk-2">Nhập lại mật khẩu mới</label>
              <PasswordInput id="tk-mk-2" v-model="mk.nhapLai" autocomplete="new-password" />
            </div>
            <div v-if="loiMk" class="alert alert-danger py-2 small">{{ loiMk }}</div>
            <button class="btn btn-outline-primary w-100">{{ baoMat.coMatKhau ? 'Đổi mật khẩu' : 'Đặt mật khẩu' }}</button>
          </form>
        </div></div></div>
      </div>

      <!-- ===== Điểm thưởng (UC-AD-60) ===== -->
      <!-- ===== #215 Ngân hàng / Thẻ ===== -->
      <NganHangTheKhach v-else-if="tab === 'ngan-hang'" />
      <div v-else-if="tab === 'tra-hang'" data-testid="tk-tra-hang">
        <h6 class="fw-bold mb-1"><i class="bi bi-arrow-return-left text-warning"></i> Yêu cầu trả hàng</h6>
        <div class="small text-muted mb-3">Gửi yêu cầu ở nút <b>Trả hàng</b> trên đơn đã hoàn thành (trong 30 ngày). Yêu cầu chưa được cửa hàng duyệt thì bạn tự hủy được.</div>
        <div v-if="!phieuTra.length" class="text-muted small py-4 text-center">Bạn chưa có yêu cầu trả hàng nào.</div>
        <div v-else class="d-flex flex-column gap-3">
          <div v-for="p in phieuTra" :key="p.id" :data-testid="'phieu-tra-' + p.ma">
            <PhieuTraHangCard :phieu="p" />
            <div v-if="huyDuoc(p)" class="text-end mt-1">
              <button class="btn btn-sm btn-outline-danger" :data-testid="'huy-tra-' + p.ma" @click="huyTra(p)"><i class="bi bi-x-circle"></i> Hủy yêu cầu</button>
            </div>
          </div>
        </div>
      </div>
      <div v-else-if="tab === 'qua'" data-testid="tk-qua">
        <h6 class="fw-bold mb-1"><i class="bi bi-gift text-danger"></i> Quà vòng quay may mắn</h6>
        <div class="small text-muted mb-3">Quà gắn với số điện thoại của tài khoản. Quà hiện vật: chọn đến cửa hàng lấy, gửi kèm đơn tiếp theo hoặc shop gửi ship.</div>
        <div v-if="!quaVq.length" class="text-muted small py-4 text-center">Bạn chưa trúng quà nào — mua sắm để nhận lượt quay ở bong bóng "Quay thưởng Tết".</div>
        <div v-else class="d-flex flex-column gap-2">
          <TheQua v-for="l in quaVq" :key="l.id" :luot="l" :token="getToken() || ''" @doi="capNhatQuaVq" />
        </div>
      </div>

      <div v-else-if="tab === 'diem'">
        <div v-if="!diem" class="text-center text-muted py-5 card">Không tải được điểm thưởng.</div>
        <template v-else>
          <div class="row g-3 mb-3">
            <div class="col-md-5"><div class="card h-100"><div class="card-body">
              <div class="small text-muted">Điểm hiện có</div>
              <div class="diem-so">{{ diem.diem }} <span class="fs-6 fw-normal text-muted">điểm ≈ {{ vnd(diem.diem * diem.giaTriDiem) }}</span></div>
              <div class="small text-muted mt-1">1 điểm = {{ vnd(diem.giaTriDiem) }} khi đặt hàng, dùng tối đa {{ diem.toiDaPhanTramDon }}% tiền hàng mỗi đơn.</div>
              <!-- #221: cả ví hết hạn nếu lâu không có đơn hoàn thành -->
              <div v-if="diem.hanDiem" class="small mt-2" :class="soNgayConLai(diem.hanDiem) <= 30 ? 'text-danger fw-semibold' : 'text-muted'" data-testid="han-diem">
                <i class="bi bi-hourglass-split"></i> Điểm hết hạn ngày {{ ngay(diem.hanDiem) }} nếu không có đơn hàng hoàn thành mới
                (ví điểm hết hạn sau {{ diem.thangHetHan }} tháng không mua).</div>
            </div></div></div>
            <div class="col-md-7"><div class="card h-100"><div class="card-body">
              <div class="d-flex align-items-center gap-2 mb-1">
                <span class="hang-badge" :style="{ background: HANG_MAU[diem.maHang] }"><i class="bi bi-award"></i> Hạng {{ diem.tenHang }}</span>
                <span class="small text-muted">tích điểm ×{{ diem.heSoTich }}</span>
              </div>
              <div class="small mb-2">Chi tiêu 12 tháng: <b>{{ vnd(diem.chiTieu12Thang) }}</b></div>
              <div class="progress mb-1" style="height:8px" role="progressbar" :aria-valuenow="phanTramLenHang(diem)" aria-valuemin="0" aria-valuemax="100">
                <div class="progress-bar bg-success" :style="{ width: phanTramLenHang(diem) + '%' }"></div>
              </div>
              <div class="small text-muted">
                <template v-if="diem.hangKe">Mua thêm {{ vnd(diem.conThieuLenHang) }} để lên hạng {{ diem.hangKe }}.</template>
                <template v-else>Bạn đang ở hạng cao nhất.</template>
              </div>
              <div class="d-flex gap-2 flex-wrap mt-2">
                <span v-for="h in diem.cacHang" :key="h.ma" class="badge text-bg-light border small" :class="{ 'border-primary': h.ma === diem.maHang }">
                  {{ h.ten }}: từ {{ vnd(h.tuChiTieu) }}, tích {{ diem.phanTramTich * h.heSoTich }}%
                </span>
              </div>
            </div></div></div>
          </div>
          <div class="card"><div class="card-body">
            <h6 class="fw-bold mb-2">Lịch sử điểm</h6>
            <div v-if="!diem.lichSu.length" class="text-muted small py-3 text-center">Chưa có lần cộng / trừ điểm nào. Đơn hoàn thành sẽ được cộng điểm.</div>
            <table v-else class="table table-sm align-middle mb-0">
              <thead><tr class="small text-muted"><th>Ngày</th><th>Loại</th><th>Đơn</th><th>Ghi chú</th><th class="text-end">Điểm</th></tr></thead>
              <tbody>
                <tr v-for="(l, i) in diem.lichSu" :key="i">
                  <td class="small">{{ ngay(l.ngayTao) }}</td>
                  <td class="small">{{ tenLoaiDiem(l.loai) }}</td>
                  <td class="small">{{ l.maHoaDon || '—' }}</td>
                  <td class="small text-muted">{{ l.ghiChu }}</td>
                  <td class="text-end fw-semibold" :class="l.soDiem > 0 ? 'text-success' : 'text-danger'">{{ l.soDiem > 0 ? '+' : '' }}{{ l.soDiem }}</td>
                </tr>
              </tbody>
            </table>
          </div></div>
        </template>
      </div>

      <!-- ===== Ví voucher (UC-AD-54) ===== -->
      <div v-else-if="tab === 'vi-voucher'">
        <div v-if="!dsVi.length" class="text-center text-muted py-5 card">
          <i class="bi bi-ticket-perforated fs-2 d-block mb-2 opacity-50"></i>
          Ví voucher trống. Bấm <b>Lưu</b> ở mục "Mã giảm giá" trên trang chủ để giữ mã dùng sau.
          <div class="mt-3"><router-link to="/home" class="btn btn-sm btn-primary">Tìm mã giảm giá</router-link></div>
        </div>
        <template v-else>
          <h6 class="fw-bold mb-2">Có thể dùng ({{ viConDung.length }})</h6>
          <div v-if="!viConDung.length" class="text-muted small mb-3">Không còn mã nào dùng được.</div>
          <div class="row row-cols-1 row-cols-md-2 g-2 mb-4">
            <div class="col" v-for="p in viConDung" :key="p.id">
              <div class="vv-card" :class="{ ship: laFreeship(p) }">
                <div class="vv-stub"><i class="bi" :class="laFreeship(p) ? 'bi-truck' : 'bi-percent'"></i></div>
                <div class="vv-body">
                  <div class="fw-bold">{{ moTaPhieu(p) }}</div>
                  <div class="small"><b>{{ p.ma }}</b> · {{ p.ten }}</div>
                  <div class="small text-muted">{{ dieuKienPhieu(p).join(' · ') }}</div>
                  <div class="d-flex gap-2 mt-1">
                    <router-link to="/gio-hang" class="btn btn-sm btn-primary">Dùng ngay</router-link>
                    <button type="button" class="btn btn-sm btn-link text-muted p-0 ms-auto" @click="boVoucher(p)">Bỏ khỏi ví</button>
                  </div>
                </div>
              </div>
            </div>
          </div>
          <template v-if="viHetHan.length">
            <h6 class="fw-bold mb-2 text-muted">Đã hết hạn / hết lượt ({{ viHetHan.length }})</h6>
            <div class="row row-cols-1 row-cols-md-2 g-2">
              <div class="col" v-for="p in viHetHan" :key="p.id">
                <div class="vv-card het">
                  <div class="vv-stub"><i class="bi bi-clock-history"></i></div>
                  <div class="vv-body">
                    <div class="fw-bold">{{ moTaPhieu(p) }}</div>
                    <div class="small"><b>{{ p.ma }}</b> · {{ p.ten }}</div>
                    <div class="small text-danger">{{ p.lyDo }}</div>
                    <button type="button" class="btn btn-sm btn-link text-muted p-0 align-self-end" @click="boVoucher(p)">Xóa</button>
                  </div>
                </div>
              </div>
            </div>
          </template>
        </template>
      </div>

      <!-- ===== Yêu thích (UC-AD-56) ===== -->
      <div v-else-if="tab === 'yeu-thich'">
        <div v-if="!yeuThichDs.length" class="text-center text-muted py-5 card">
          <i class="bi bi-heart fs-2 d-block mb-2 opacity-50"></i>
          Chưa có sản phẩm yêu thích. Bấm <i class="bi bi-heart"></i> ở sản phẩm để lưu lại xem sau.
          <div class="mt-3"><router-link to="/home" class="btn btn-sm btn-primary">Xem sản phẩm</router-link></div>
        </div>
        <div v-else class="row row-cols-2 row-cols-md-3 g-3">
          <div class="col" v-for="p in yeuThichDs" :key="p.id">
            <div class="yt-card h-100">
              <router-link :to="duongDanSanPham(p)" class="yt-thumb">
                <img :src="p.imageUrl || '/images/shoes/img_shoe_10001.png'" :alt="p.ten" loading="lazy">
              </router-link>
              <button type="button" class="yt-bo" :aria-label="`Bỏ ${p.ten} khỏi Yêu thích`" title="Bỏ yêu thích" @click="boThich(p)">
                <i class="bi bi-heart-fill"></i>
              </button>
              <div class="p-2">
                <div class="small text-muted">{{ p.thuongHieu }}</div>
                <router-link :to="duongDanSanPham(p)" class="yt-ten d-block text-truncate" :title="p.ten">{{ p.ten }}</router-link>
                <div class="yt-gia" v-if="p.giaTu != null">
                  <span v-if="p.giaDen != null && Number(p.giaDen) > Number(p.giaTu)" class="small fw-normal text-muted">Từ </span>{{ vnd(p.giaTu) }}
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- ===== Đơn hàng (UC-MH-02) ===== -->
      <div v-else-if="tab === 'don-hang'">
        <div v-if="!donHangs.length" class="text-center text-muted py-5 card">
          <i class="bi bi-receipt fs-2 d-block mb-2 opacity-50"></i>
          Bạn chưa có đơn hàng nào.
          <div class="mt-3"><router-link to="/home" class="btn btn-sm btn-primary">Mua sắm ngay</router-link></div>
        </div>
        <template v-else>
          <div class="loc-don mb-2" role="group" aria-label="Lọc đơn theo trạng thái">
            <button v-for="l in LOC_DON" :key="String(l.code)" class="loc-btn" :class="{ active: locDon === l.code }"
                    :aria-pressed="locDon === l.code" @click="locDon = l.code; donMo = null">
              {{ l.ten }} <span class="n">{{ l.code == null ? demDon.tatCa : (demDon[l.code] || 0) }}</span>
            </button>
          </div>
          <div v-if="!donLoc.length" class="text-center text-muted py-4 card small">Không có đơn nào ở trạng thái này.</div>
        </template>
        <div v-for="o in donLoc" :key="o.id" class="card mb-2 don">
          <div class="card-body py-2">
            <div class="d-flex align-items-center gap-2 flex-wrap don-dau" role="button" :aria-expanded="donMo === o.id" @click="moDon(o)">
              <b class="don-ma">{{ o.ma }}</b>
              <span class="small text-muted">{{ ngay(o.ngayTao) }}</span>
              <span class="badge" :class="badgeDon(o.trangThaiCode)">{{ o.trangThai }}</span>
              <span v-if="dongChoXacNhan(o)" class="small text-warning">Chờ xác nhận chuyển khoản</span>
              <span v-if="hanConLai(o)" class="small" :class="hanConLai(o).quaHan ? 'text-danger' : 'text-muted'"><i class="bi bi-clock"></i> {{ hanConLai(o).text }}</span>
              <span v-if="hanTraHangConLai(o)" class="small" :class="hanTraHangConLai(o).het ? 'text-muted' : 'text-success'"><i class="bi bi-arrow-return-left"></i> {{ hanTraHangConLai(o).text }}</span>
              <b class="ms-auto">{{ vnd(o.tongTien) }}</b>
              <i class="bi text-muted" :class="donMo === o.id ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
            </div>
            <div v-if="donMo !== o.id" class="small text-muted mt-1">{{ (o.chiTiet || []).map(c => `${c.ten} ×${c.soLuong}`).join(', ') || '—' }}</div>
            <template v-else>
              <DonHangChiTiet :don="o" class="mt-2" :tai-lai="() => taiLaiDon(o.id)" @cap-nhat="capNhatDon" />
              <DongThoiGian :id-hoa-don="o.id" :token="getToken()" />
            </template>
            <div class="d-flex gap-2 mt-2">
              <button class="btn btn-sm btn-outline-primary" @click="moDon(o)">
                <i class="bi" :class="donMo === o.id ? 'bi-eye-slash' : 'bi-eye'"></i> {{ donMo === o.id ? 'Ẩn chi tiết' : 'Xem chi tiết' }}
              </button>
              <button v-if="o.trangThaiCode === TT.DANG_GIAO || o.trangThaiCode === TT.DA_GIAO" class="btn btn-sm btn-primary" @click="daNhan(o)">Đã nhận hàng</button>
              <button v-if="khachHuyDuoc(o)" class="btn btn-sm btn-outline-danger" @click="donHuy = o"><i class="bi bi-x-circle"></i> Hủy đơn</button>
              <button v-if="traDuoc(o)" class="btn btn-sm btn-outline-warning" :data-testid="'tra-hang-' + o.ma" @click="maTraHang = o.ma"><i class="bi bi-arrow-return-left"></i> Trả hàng</button>
            </div>
            <div v-if="phieuCuaDon(o).length" class="small mt-1" data-testid="co-yeu-cau-tra">
              <a href="#" class="text-decoration-none" @click.prevent="tab = 'tra-hang'"><i class="bi bi-arrow-return-left"></i> Có yêu cầu trả hàng:
                {{ phieuCuaDon(o).map(p => p.ma).join(', ') }}</a>
            </div>
            <ThieuHangKhach :don="o" :token="getToken()" @cap-nhat="taiDonHang" />
            <div v-if="o.trangThaiCode === TT.HOAN_THANH && dongCuaDon(o).length" class="dg-don mt-2">
              <div v-for="d in dongCuaDon(o)" :key="d.idHoaDonChiTiet" class="dg-dong">
                <div class="small flex-grow-1 text-truncate">
                  <span class="fw-semibold">{{ d.tenSanPham }}</span><span v-if="d.phanLoai" class="text-muted"> · {{ d.phanLoai }}</span>
                  <div v-if="d.danhGia" class="text-muted text-truncate">
                    <SaoDiem :diem="d.danhGia.soSao" co="12px" /> {{ d.danhGia.noiDung || '' }}
                    <span v-if="d.danhGia.an" class="badge text-bg-secondary ms-1">Đã bị ẩn</span>
                  </div>
                  <div v-if="d.danhGia?.traLoi" class="text-success text-truncate"><i class="bi bi-reply"></i> Shop: {{ d.danhGia.traLoi }}</div>
                </div>
                <button v-if="!d.danhGia" class="btn btn-sm btn-warning flex-shrink-0" @click="dongDangDanhGia = d"><i class="bi bi-star"></i> Đánh giá</button>
                <span v-else class="badge text-bg-light border flex-shrink-0"><i class="bi bi-check2"></i> Đã đánh giá</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- ===== Địa chỉ ===== -->
      <div v-else>
        <div class="d-flex mb-2">
          <button class="btn btn-brand btn-sm ms-auto" @click="moThem"><i class="bi bi-plus-lg"></i> Thêm địa chỉ</button>
        </div>

        <div v-if="addrForm" class="card mb-3"><div class="card-body">
          <h6 class="fw-bold mb-3">{{ addrForm.id ? 'Sửa địa chỉ' : 'Thêm địa chỉ' }}</h6>
          <form @submit.prevent="luuDiaChi" novalidate>
            <div v-if="addrForm.id && addrForm.maTinh == null" class="alert alert-warning py-2 small">
              Địa chỉ cũ "{{ dongDiaChi(addrForm) }}" nhập tay theo đơn vị hành chính trước 2025 — chọn lại tỉnh và phường / xã.
            </div>
            <div class="mb-2">
              <ChonDiaChi id-prefix="dc" v-model:ma-tinh="addrForm.maTinh" v-model:ma-phuong="addrForm.maPhuong" />
            </div>
            <div class="mb-2">
              <label class="form-label small mb-1" for="dc-duong">Số nhà, tên đường <span class="text-danger">*</span></label>
              <input id="dc-duong" class="form-control" v-model="addrForm.diaChiThem" placeholder="vd: 12 Trần Thái Tông" />
            </div>
            <div class="form-check mb-3">
              <input id="dc-md" class="form-check-input" type="checkbox" v-model="addrForm.diaChiMacDinh"
                     :disabled="addrForm.id && diaChis.find(d => d.id === addrForm.id)?.diaChiMacDinh" />
              <label class="form-check-label" for="dc-md">Đặt làm địa chỉ mặc định</label>
            </div>
            <div v-if="loiAddr" class="alert alert-danger py-2 small">{{ loiAddr }}</div>
            <div class="d-flex gap-2">
              <button class="btn btn-brand">Lưu</button>
              <button type="button" class="btn btn-outline-secondary" @click="dongForm">Hủy</button>
            </div>
          </form>
        </div></div>

        <div v-if="!diaChis.length && !addrForm" class="text-center text-muted py-5 card">
          <i class="bi bi-geo-alt fs-2 d-block mb-2 opacity-50"></i>
          Chưa có địa chỉ giao hàng nào.
        </div>
        <div v-if="diaChis.length" class="small text-muted mb-2">Chọn ô tròn để đặt địa chỉ giao hàng mặc định — mỗi tài khoản chỉ có một địa chỉ mặc định.</div>
        <!-- Server cũng bỏ cờ mặc định ở các địa chỉ còn lại. -->
        <div v-for="a in diaChis" :key="a.id" class="card mb-2 addr" :class="{ md: a.diaChiMacDinh }">
          <div class="card-body py-2 d-flex align-items-center gap-2 flex-wrap">
            <input :id="`md-${a.id}`" class="form-check-input mt-0" type="radio" name="dia-chi-mac-dinh"
                   :value="a.id" v-model="idMacDinh" :aria-label="`Đặt ${dongDiaChi(a)} làm mặc định`"
                   @change="datMacDinh(a)" />
            <label class="me-auto" :for="`md-${a.id}`" style="cursor:pointer">
              <div>{{ dongDiaChi(a) }}</div>
              <span v-if="a.diaChiMacDinh" class="badge badge-md">Mặc định</span>
            </label>
            <button class="btn btn-sm btn-outline-secondary" @click="moSua(a)" title="Sửa"><i class="bi bi-pencil"></i></button>
            <button class="btn btn-sm btn-outline-danger" @click="xoaDiaChi(a)" title="Xóa"><i class="bi bi-trash"></i></button>
          </div>
        </div>
      </div>
    </div>
    <HuyDonModal :don="donHuy" :token="getToken()" @close="donHuy = null" @done="daHuy" />
    <StoreFooter />
    <TraHangTaiKhoanModal :ma-hoa-don="maTraHang" :token="getToken() || ''" @dong="maTraHang = ''" @xong="daGuiTra" />   <!-- #241 -->
  </div>
</template>

<style scoped>
.diem-so { font-size: 30px; font-weight: 800; color: #0F52BA; }
.hang-badge { color: #fff; font-weight: 700; font-size: 13px; padding: 3px 10px; border-radius: 999px; }
.tk-page { min-height: 100vh; background: var(--bg-store); }
.tk-head { background: #fff; border-bottom: 1px solid #e5e9ef; }
.brand { color: #0F52BA; font-weight: 800; font-size: 22px; text-decoration: none; }
.tk-tabs { display: flex; gap: 4px; border-bottom: 1px solid #e5e9ef; overflow-x: auto; }
.tk-tab { padding: 8px 14px; white-space: nowrap; border: none; background: none; color: #6b7280; font-weight: 600; border-bottom: 2px solid transparent; }
.tk-tab.active { color: #0F52BA; border-bottom-color: #0F52BA; }
.dg-don { border-top: 1px dashed #e5e9ef; padding-top: 6px; }
.dg-dong { display: flex; align-items: center; gap: 8px; padding: 4px 0; }
.vv-card { display: flex; background: #fff; border: 1px solid #d3eadf; border-radius: 10px; overflow: hidden; height: 100%; }
.vv-stub { flex: none; width: 56px; display: flex; align-items: center; justify-content: center; background: #0F52BA; color: #fff; font-size: 22px; }
.vv-card.ship { border-color: #c5e3ef; }
.vv-card.ship .vv-stub { background: #1c7ed6; }
.vv-card.het { opacity: .65; border-color: #e5e7eb; }
.vv-card.het .vv-stub { background: #9aa4b2; }
.vv-body { padding: 8px 12px; flex: 1; min-width: 0; display: flex; flex-direction: column; }
.yt-card { position: relative; background: #fff; border: 1px solid #eef1f4; border-radius: 12px; overflow: hidden; }
.yt-thumb { display: flex; aspect-ratio: 1/1; background: #f7f9fb; align-items: center; justify-content: center; }
.yt-thumb img { width: 82%; height: 82%; object-fit: contain; }
.yt-bo { position: absolute; top: 8px; right: 8px; border: none; background: #fff; border-radius: 50%; width: 32px; height: 32px; color: #e03131; box-shadow: 0 2px 6px rgba(16,24,40,.12); }
.yt-ten { font-weight: 600; font-size: 14px; color: inherit; text-decoration: none; }
.yt-gia { color: #0F52BA; font-weight: 800; }
.don-ma { color: #0F52BA; }
.don-dau { cursor: pointer; }
.loc-don { display: flex; flex-wrap: wrap; gap: 6px; }
.loc-btn { border: 1px solid #e5e9ef; background: #fff; color: #4b5563; border-radius: 999px; padding: 4px 12px; font-size: 13px; font-weight: 600; }
.loc-btn .n { display: inline-block; min-width: 18px; padding: 0 5px; margin-left: 4px; border-radius: 999px; background: #eef1f4; font-size: 11px; }
.loc-btn.active { background: #0F52BA; border-color: #0F52BA; color: #fff; }
.loc-btn.active .n { background: #fff; color: #0F52BA; }
.card { border: none; border-radius: 12px; box-shadow: 0 1px 2px rgba(16,24,40,.06); }
.btn-brand { background: #0F52BA; color: #fff; font-weight: 600; }
.btn-brand:hover { background: #0C4399; color: #fff; }
.addr.md { box-shadow: inset 3px 0 0 #0F52BA, 0 1px 2px rgba(16,24,40,.06); }
.badge-md { background: #E8F0FC; color: #0B3E8F; font-weight: 600; }
</style>
