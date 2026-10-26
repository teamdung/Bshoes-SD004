<script setup>
// M-19 /tai-khoan: tab Thông tin (UC-TK-03), tab Địa chỉ (UC-TK-04) và tab Đơn hàng
// (UC-MH-02) của khách đang đăng nhập. Mọi API gửi token khách; server lấy id khách từ token, không từ client.
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { authApi } from '../api/auth'
import { gioHangApi } from '../api/gioHang'
import { vnd, ngayGio } from '../utils/format'
import { TT, TT_LABEL, trangThaiTone } from '../utils/hoaDonTrangThai'
import { locDonTheoTrangThai, demTheoTrangThai } from '../utils/gioHang'
import { dongChoXacNhan } from '../utils/thanhToan'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import { useToast } from '../composables/useToast'
import ToastHost from '../components/ui/ToastHost.vue'
import { loiHoSo, loiDoiMatKhau, loiDiaChi, dongDiaChi, loiServer, MAT_KHAU_TOI_THIEU } from '../utils/taiKhoan'

const router = useRouter()
const { customer, isAuthed, getToken, logout, capNhatTen, hetPhien } = useCustomerAuth()
const { notify } = useToast()

const route = useRoute()
const TABS = ['thong-tin', 'dia-chi', 'don-hang']
const tab = ref(TABS.includes(route.query.tab) ? route.query.tab : 'thong-tin')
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
const loiForm = ref('')
const dangLuuHoSo = ref(false)

async function taiHoSo() {
  const p = await authApi.khachMe(getToken())
  hoSo.value = { ma: p.ma, ten: p.ten || '', gioiTinh: p.gioiTinh || '', email: p.email || '', sdt: p.sdt || '' }
}

async function luuHoSo() {
  loiForm.value = loiHoSo(hoSo.value)
  if (loiForm.value) return
  dangLuuHoSo.value = true
  try {
    const { ten, gioiTinh, email, sdt } = hoSo.value
    const p = await authApi.khachUpdateProfile(getToken(), { ten, gioiTinh, email, sdt })
    capNhatTen(p.ten)
    notify('Đã lưu thông tin cá nhân', 'success')
  } catch (e) {
    xuLyLoi(e, 'Lưu thông tin thất bại')
  } finally {
    dangLuuHoSo.value = false
  }
}

const mk = ref({ matKhauCu: '', matKhauMoi: '', nhapLai: '' })
const loiMk = ref('')
async function doiMatKhau() {
  loiMk.value = loiDoiMatKhau(mk.value)
  if (loiMk.value) return
  try {
    await authApi.khachDoiMatKhau(getToken(), mk.value.matKhauCu, mk.value.matKhauMoi)
    mk.value = { matKhauCu: '', matKhauMoi: '', nhapLai: '' }
    notify('Đã đổi mật khẩu', 'success')
  } catch (e) {
    if (e?.response?.status === 400) loiMk.value = loiServer(e)
    else xuLyLoi(e, 'Đổi mật khẩu thất bại')
  }
}

// ---------- Địa chỉ ----------
const diaChis = ref([])
const blankAddr = () => ({ id: null, diaChiThem: '', phuong: '', thanhPho: '', diaChiMacDinh: false })
const addrForm = ref(null)     // null = form đóng
const loiAddr = ref('')

async function taiDiaChi() {
  diaChis.value = await authApi.khachGetDiaChi(getToken())
}
function moThem() { addrForm.value = blankAddr(); loiAddr.value = '' }
function moSua(a) { addrForm.value = { ...a }; loiAddr.value = '' }
function dongForm() { addrForm.value = null }

async function luuDiaChi() {
  loiAddr.value = loiDiaChi(addrForm.value)
  if (loiAddr.value) return
  const { id, diaChiThem, phuong, thanhPho, diaChiMacDinh } = addrForm.value
  const body = { diaChiThem, phuong, thanhPho, diaChiMacDinh }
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

// ---------- Đơn hàng (UC-MH-02) ----------
// Server lấy id khách từ token, nên chỉ thấy đơn của chính mình (không cần SĐT + mã đơn).
const donHangs = ref([])
async function taiDonHang() {
  donHangs.value = await gioHangApi.donCuaToi(getToken())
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
const LOC_DON = [{ code: null, ten: 'Tất cả' }, ...Object.values(TT).map(code => ({ code, ten: TT_LABEL[code] }))]
const locDon = ref(null)
const donLoc = computed(() => locDonTheoTrangThai(donHangs.value, locDon.value))
const demDon = computed(() => demTheoTrangThai(donHangs.value))
const donMo = ref(null)        // id đơn đang mở chi tiết
const moDon = (o) => { donMo.value = donMo.value === o.id ? null : o.id }
const TT_THANH_TOAN = { 0: 'Chờ xác nhận', 1: 'Thành công', 2: 'Thất bại', 3: 'Hoàn tiền' }
const BADGE = { warning: 'text-bg-warning', info: 'text-bg-info', success: 'text-bg-success', danger: 'text-bg-danger' }
const badgeDon = (code) => BADGE[trangThaiTone(code)] || 'text-bg-secondary'
const ngay = (s) => (s ? String(s).slice(0, 10) : '')

async function dangXuat() {
  await logout()
  router.push('/home')
}

onMounted(async () => {
  if (!isAuthed.value) {
    router.replace({ name: 'dang-nhap', query: { redirect: '/tai-khoan' } })
    return
  }
  try {
    await Promise.all([taiHoSo(), taiDiaChi(), taiDonHang()])
  } catch (e) {
    xuLyLoi(e, 'Không tải được tài khoản (backend offline?)')
  } finally {
    dangTai.value = false
  }
})
</script>

<template>
  <div class="tk-page">
    <ToastHost />
    <header class="tk-head"><div class="container d-flex align-items-center gap-3 py-3">
      <router-link to="/home" class="brand"><i class="bi bi-bag-heart-fill"></i> BShoes</router-link>
      <span class="ms-auto small text-muted d-none d-sm-inline"><i class="bi bi-person-circle"></i> {{ customer?.ten }}</span>
      <button class="btn btn-sm btn-outline-secondary" @click="dangXuat"><i class="bi bi-box-arrow-right"></i> Đăng xuất</button>
    </div></header>

    <div class="container py-4" style="max-width: 860px">
      <h4 class="fw-bold mb-3">Tài khoản của tôi</h4>
      <div class="tk-tabs mb-3" role="tablist">
        <button class="tk-tab" role="tab" :aria-selected="tab === 'thong-tin'" :class="{ active: tab === 'thong-tin' }" @click="tab = 'thong-tin'">
          <i class="bi bi-person"></i> Thông tin
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'dia-chi'" :class="{ active: tab === 'dia-chi' }" @click="tab = 'dia-chi'">
          <i class="bi bi-geo-alt"></i> Địa chỉ ({{ diaChis.length }})
        </button>
        <button class="tk-tab" role="tab" :aria-selected="tab === 'don-hang'" :class="{ active: tab === 'don-hang' }" @click="tab = 'don-hang'">
          <i class="bi bi-receipt"></i> Đơn hàng ({{ donHangs.length }})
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
          <h6 class="fw-bold mb-3">Đổi mật khẩu</h6>
          <form @submit.prevent="doiMatKhau" novalidate>
            <div class="mb-2">
              <label class="form-label small mb-1" for="tk-mk-cu">Mật khẩu hiện tại</label>
              <input id="tk-mk-cu" type="password" class="form-control" v-model="mk.matKhauCu" autocomplete="current-password" />
            </div>
            <div class="mb-2">
              <label class="form-label small mb-1" for="tk-mk-moi">Mật khẩu mới</label>
              <input id="tk-mk-moi" type="password" class="form-control" v-model="mk.matKhauMoi" autocomplete="new-password" />
              <div class="form-text">Ít nhất {{ MAT_KHAU_TOI_THIEU }} ký tự.</div>
            </div>
            <div class="mb-3">
              <label class="form-label small mb-1" for="tk-mk-2">Nhập lại mật khẩu mới</label>
              <input id="tk-mk-2" type="password" class="form-control" v-model="mk.nhapLai" autocomplete="new-password" />
            </div>
            <div v-if="loiMk" class="alert alert-danger py-2 small">{{ loiMk }}</div>
            <button class="btn btn-outline-success w-100">Đổi mật khẩu</button>
          </form>
        </div></div></div>
      </div>

      <!-- ===== Đơn hàng (UC-MH-02) ===== -->
      <div v-else-if="tab === 'don-hang'">
        <div v-if="!donHangs.length" class="text-center text-muted py-5 card">
          <i class="bi bi-receipt fs-2 d-block mb-2 opacity-50"></i>
          Bạn chưa có đơn hàng nào.
          <div class="mt-3"><router-link to="/home" class="btn btn-sm btn-success">Mua sắm ngay</router-link></div>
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
              <b class="ms-auto">{{ vnd(o.tongTien) }}</b>
              <i class="bi text-muted" :class="donMo === o.id ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
            </div>
            <div v-if="donMo !== o.id" class="small text-muted mt-1">{{ (o.chiTiet || []).map(c => `${c.ten} ×${c.soLuong}`).join(', ') || '—' }}</div>

            <!-- chi tiết đơn -->
            <div v-else class="don-ct mt-2">
              <table class="table table-sm align-middle mb-2">
                <thead><tr class="small text-muted"><th>Sản phẩm</th><th class="text-end">Đơn giá</th><th class="text-center">SL</th><th class="text-end">Thành tiền</th></tr></thead>
                <tbody>
                  <tr v-for="c in o.chiTiet || []" :key="c.id" class="small">
                    <td>{{ c.ten }}<div v-if="c.sku" class="text-muted">{{ c.sku }}</div></td>
                    <td class="text-end">{{ vnd(c.donGia) }}</td>
                    <td class="text-center">{{ c.soLuong }}</td>
                    <td class="text-end">{{ vnd(c.thanhTien) }}</td>
                  </tr>
                  <tr v-if="!(o.chiTiet || []).length"><td colspan="4" class="text-muted small">Không có sản phẩm.</td></tr>
                </tbody>
              </table>
              <div class="row g-3 small">
                <div class="col-sm-6">
                  <div class="fw-semibold mb-1">Nhận hàng</div>
                  <div><i class="bi bi-person"></i> {{ o.khach || '—' }}</div>
                  <div v-if="o.soDienThoai"><i class="bi bi-telephone"></i> {{ o.soDienThoai }}</div>
                  <div v-if="o.diaChi"><i class="bi bi-geo-alt"></i> {{ o.diaChi }}</div>
                  <div v-if="o.ghiChu" class="text-muted"><i class="bi bi-chat-left-text"></i> {{ o.ghiChu }}</div>
                  <div class="text-muted mt-1">Đặt lúc {{ ngayGio(o.ngayTao) }}</div>
                </div>
                <div class="col-sm-6">
                  <div class="d-flex justify-content-between"><span class="text-muted">Tạm tính</span><span>{{ vnd(o.tongTienBanDau ?? o.tongTien) }}</span></div>
                  <div v-if="Number(o.tienGiamGia) > 0" class="d-flex justify-content-between"><span class="text-muted">Giảm giá</span><span class="text-danger">−{{ vnd(o.tienGiamGia) }}</span></div>
                  <div class="d-flex justify-content-between fw-bold"><span>Tổng cộng</span><span class="don-ma">{{ vnd(o.tongTien) }}</span></div>
                  <div v-if="o.tongTienDaThanhToan != null" class="d-flex justify-content-between"><span class="text-muted">Đã thanh toán</span><span>{{ vnd(o.tongTienDaThanhToan) }}</span></div>
                  <div v-if="Number(o.tienConThieu) > 0" class="d-flex justify-content-between"><span class="text-muted">Còn phải trả</span><span class="text-warning">{{ vnd(o.tienConThieu) }}</span></div>
                  <div v-if="(o.thanhToans || []).length" class="mt-2">
                    <div class="fw-semibold mb-1">Thanh toán</div>
                    <div v-for="t in o.thanhToans" :key="t.id" class="d-flex justify-content-between">
                      <span>{{ t.phuongThuc }} <span class="text-muted">· {{ TT_THANH_TOAN[t.trangThai] || '—' }}</span></span>
                      <span>{{ vnd(t.soTien) }}</span>
                    </div>
                  </div>
                  <div v-else class="text-muted mt-2">Thanh toán khi nhận hàng (COD)</div>
                </div>
              </div>
            </div>
            <button v-if="o.trangThaiCode === TT.DANG_GIAO" class="btn btn-sm btn-success mt-2" @click="daNhan(o)">Đã nhận hàng</button>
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
            <div class="mb-2">
              <label class="form-label small mb-1" for="dc-duong">Số nhà, tên đường</label>
              <input id="dc-duong" class="form-control" v-model="addrForm.diaChiThem" />
            </div>
            <div class="row g-2 mb-2">
              <div class="col-sm-6">
                <label class="form-label small mb-1" for="dc-phuong">Phường / xã</label>
                <input id="dc-phuong" class="form-control" v-model="addrForm.phuong" />
              </div>
              <div class="col-sm-6">
                <label class="form-label small mb-1" for="dc-tp">Tỉnh / thành phố</label>
                <input id="dc-tp" class="form-control" v-model="addrForm.thanhPho" />
              </div>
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
        <div v-for="a in diaChis" :key="a.id" class="card mb-2 addr" :class="{ md: a.diaChiMacDinh }">
          <div class="card-body py-2 d-flex align-items-center gap-2 flex-wrap">
            <div class="me-auto">
              <div>{{ dongDiaChi(a) }}</div>
              <span v-if="a.diaChiMacDinh" class="badge badge-md">Mặc định</span>
            </div>
            <button v-if="!a.diaChiMacDinh" class="btn btn-sm btn-link text-decoration-none" @click="datMacDinh(a)">Đặt mặc định</button>
            <button class="btn btn-sm btn-outline-secondary" @click="moSua(a)" title="Sửa"><i class="bi bi-pencil"></i></button>
            <button class="btn btn-sm btn-outline-danger" @click="xoaDiaChi(a)" title="Xóa"><i class="bi bi-trash"></i></button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.tk-page { min-height: 100vh; background: #f4f6f8; }
.tk-head { background: #fff; border-bottom: 1px solid #e5e9ef; }
.brand { color: #0B895A; font-weight: 800; font-size: 22px; text-decoration: none; }
.tk-tabs { display: flex; gap: 4px; border-bottom: 1px solid #e5e9ef; }
.tk-tab { padding: 8px 18px; border: none; background: none; color: #6b7280; font-weight: 600; border-bottom: 2px solid transparent; }
.tk-tab.active { color: #0B895A; border-bottom-color: #0B895A; }
.don-ma { color: #0B895A; }
.don-dau { cursor: pointer; }
.don-ct { border-top: 1px dashed #e5e7eb; padding-top: 8px; }
.loc-don { display: flex; flex-wrap: wrap; gap: 6px; }
.loc-btn { border: 1px solid #e5e9ef; background: #fff; color: #4b5563; border-radius: 999px; padding: 4px 12px; font-size: 13px; font-weight: 600; }
.loc-btn .n { display: inline-block; min-width: 18px; padding: 0 5px; margin-left: 4px; border-radius: 999px; background: #eef1f4; font-size: 11px; }
.loc-btn.active { background: #0B895A; border-color: #0B895A; color: #fff; }
.loc-btn.active .n { background: #fff; color: #0B895A; }
.card { border: none; border-radius: 12px; box-shadow: 0 1px 2px rgba(16,24,40,.06); }
.btn-brand { background: #0B895A; color: #fff; font-weight: 600; }
.btn-brand:hover { background: #0E9F67; color: #fff; }
.addr.md { box-shadow: inset 3px 0 0 #0B895A, 0 1px 2px rgba(16,24,40,.06); }
.badge-md { background: #E7F4EF; color: #0A6E48; font-weight: 600; }
</style>
