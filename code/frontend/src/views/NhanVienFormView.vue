<script setup>
// #182: trang Thêm / Sửa / Xem nhân viên theo mẫu (/nhan-vien/them, /nhan-vien/sua/:id, /nhan-vien/xem/:id).
// Ảnh đại diện, mã NV tự sinh, chức vụ (= vai trò), tên, giới tính, SĐT, email, ngày sinh, tỉnh / phường / đường, CCCD;
// tài khoản + mật khẩu do hệ thống tạo và gửi email (#159). "Quét QR CCCD" tự điền từ mã QR trên thẻ căn cước.
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import AppModal from '../components/ui/AppModal.vue'
import ChonDiaChi from '../components/ui/ChonDiaChi.vue'
import PasswordInput from '../components/ui/PasswordInput.vue'
import QrScanner from '../components/ui/QrScanner.vue'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { nhanVienApi, taiKhoanCuaToiApi } from '../api/nhanVien'
import { useAuth } from '../composables/useAuth'
import { vaiTroApi } from '../api/vaiTro'
import { uploadApi } from '../api/upload'
import { dvhcApi } from '../api/dvhc'
import { validateImageFile } from '../utils/upload'
import { loiNhanVien } from '../utils/nhanVien'
import { viTat, ghepDiaChi, tachDiaChi, docQrCccd } from '../utils/nhanVienQl'

const route = useRoute()
const router = useRouter()
const { notify } = useToast()

// #270: /tai-khoan-cua-toi — thông tin tài khoản của chính mình (mọi nhân viên): chỉ xem, đổi được mật khẩu và ảnh đại diện
const cuaToi = computed(() => route.name === 'tai-khoan-cua-toi')
const { user } = useAuth()
const laAdmin = computed(() => (user.value?.quyen || '').trim() === '*')
const id = computed(() => (route.params.id ? Number(route.params.id) : null))
const cheDo = computed(() => (route.name === 'nhan-vien-xem' || cuaToi.value ? 'xem' : id.value ? 'sua' : 'them'))
const chiXem = computed(() => cheDo.value === 'xem')
const TIEU_DE = { them: 'Thêm nhân viên', sua: 'Sửa nhân viên', xem: 'Thông tin nhân viên' }

const rong = () => ({ id: null, ma: '', ten: '', taiKhoan: '', email: '', sdt: '', cccd: '', gioiTinh: '', idVaiTro: null,
  matKhau: '', trangThai: true, ngaySinh: '', diaChi: '', anh: '' })
const form = ref(rong())
const dc = ref({ maTinh: null, maPhuong: null, duong: '' })
const tenDc = ref({ tinh: '', phuong: '' })
const vaiTro = ref([])
const dvhc = ref([])
const dangLuu = ref(false)
const capMoi = ref(null)

// #270: quản lý chỉ tạo / gán chức vụ Nhân viên (backend cũng chặn)
const dsVaiTro = computed(() => (laAdmin.value || cuaToi.value || chiXem.value ? vaiTro.value
  : vaiTro.value.filter(v => /^staff$/i.test(v.ma || '') || /nhân viên/i.test(v.ten))))
onMounted(async () => {
  if (!cuaToi.value) { try { vaiTro.value = await vaiTroApi.findAll() } catch { vaiTro.value = [] } }
  try { dvhc.value = await dvhcApi.danhSach() } catch { dvhc.value = [] }
  if (form.value.diaChi) dc.value = tachDiaChi(form.value.diaChi, dvhc.value)
})
async function tai() {
  form.value = rong(); dc.value = { maTinh: null, maPhuong: null, duong: '' }
  if (cuaToi.value) {
    try {
      const n = await taiKhoanCuaToiApi.xem()
      vaiTro.value = n.idVaiTro ? [{ id: n.idVaiTro, ten: n.vaiTro }] : []
      form.value = { ...rong(), ...n, matKhau: '', ngaySinh: n.ngaySinh || '' }
      dc.value = tachDiaChi(n.diaChi, dvhc.value)
    } catch (e) { notify(crudErrorMessage(e), 'warning') }
    return
  }
  if (!id.value) {
    if (!form.value.idVaiTro) form.value.idVaiTro = vaiTro.value.find(v => /nhân viên|staff/i.test(v.ten + ' ' + (v.ma || '')))?.id ?? null
    return
  }
  try {
    const n = await nhanVienApi.findById(id.value)
    if (!n) { notify('Không tìm thấy nhân viên', 'warning'); router.push('/nhan-vien'); return }
    form.value = { ...rong(), ...n, matKhau: '', ngaySinh: n.ngaySinh || '' }
    dc.value = tachDiaChi(n.diaChi, dvhc.value)
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
    if (e?.response?.status === 404) router.push('/nhan-vien')    // #261: id không có → API trả 404
  }
}
watch(() => route.fullPath, tai, { immediate: true })
watch(vaiTro, (v) => { if (cheDo.value === 'them' && !form.value.idVaiTro) form.value.idVaiTro = v.find(x => /nhân viên/i.test(x.ten))?.id ?? null })
const maHienThi = computed(() => form.value.ma || 'Tự sinh khi lưu')
const tinhCu = computed(() => !!form.value.diaChi && dc.value.maTinh == null && cheDo.value !== 'them')

// ---- ảnh đại diện ----
const fileAnh = ref(null)
async function chonAnh(ev) {
  const f = ev.target.files?.[0]; ev.target.value = ''
  if (!f) return
  const { ok, error } = validateImageFile(f)
  if (!ok) { notify(error, 'warning'); return }
  try {
    const url = (await uploadApi.image(f)).url
    if (cuaToi.value) { await luuAnhCuaToi(url); return }
    form.value.anh = url
  } catch (e) { notify(crudErrorMessage(e) || 'Tải ảnh thất bại', 'warning') }
}
// #270: trang của tôi — đổi ảnh lưu ngay
async function luuAnhCuaToi(url) {
  try {
    const n = await taiKhoanCuaToiApi.doiAnh(url)
    form.value.anh = n?.anh || ''
    notify(url ? 'Đã đổi ảnh đại diện' : 'Đã bỏ ảnh đại diện', 'success')
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
}
// #270: đổi mật khẩu của chính mình
const mkMo = ref(false)
const mk = ref({ cu: '', moi: '', lai: '' })
const dangDoiMk = ref(false)
function moDoiMk() { mk.value = { cu: '', moi: '', lai: '' }; mkMo.value = true }
async function doiMk() {
  const { cu, moi, lai } = mk.value
  if (!cu) { notify('Nhập mật khẩu hiện tại', 'warning'); return }
  if (!moi) { notify('Nhập mật khẩu mới', 'warning'); return }
  if (moi !== lai) { notify('Nhập lại mật khẩu mới chưa khớp', 'warning'); return }
  dangDoiMk.value = true
  try {
    await taiKhoanCuaToiApi.doiMatKhau(cu, moi)
    notify('Đã đổi mật khẩu — lần đăng nhập sau dùng mật khẩu mới', 'success')
    mkMo.value = false
  } catch (e) { notify(crudErrorMessage(e), 'warning') } finally { dangDoiMk.value = false }
}

// ---- quét QR CCCD ----
const quetMo = ref(false)
function daQuet(text) {
  const t = docQrCccd(text)
  if (!t) { notify('Mã QR không phải QR căn cước công dân', 'warning'); return }
  form.value.cccd = t.cccd
  if (t.ten) form.value.ten = t.ten
  if (t.ngaySinh) form.value.ngaySinh = t.ngaySinh
  if (t.gioiTinh) form.value.gioiTinh = t.gioiTinh
  if (t.diaChi) dc.value = tachDiaChi(t.diaChi, dvhc.value)
  notify('Đã điền thông tin từ CCCD — kiểm tra lại trước khi lưu', 'success')
}

function dto() {
  const diaChi = dc.value.maTinh != null ? ghepDiaChi(dc.value.duong, tenDc.value.phuong, tenDc.value.tinh) : (dc.value.duong || '').trim()
  return { ...form.value, diaChi, ngaySinh: form.value.ngaySinh || null, anh: form.value.anh || null, gioiTinh: form.value.gioiTinh || null }
}
async function luu() {
  const d = dto()
  const loi = loiNhanVien(d, { taoMoi: cheDo.value === 'them' })
  if (loi) { notify(loi, 'warning'); return }
  dangLuu.value = true
  try {
    if (cheDo.value === 'them') {
      const kq = await nhanVienApi.create({ ...d, id: null, ma: '', taiKhoan: '', matKhau: '' })
      notify('Đã thêm nhân viên', 'success')
      capMoi.value = { ten: kq?.ten, email: kq?.email, taiKhoan: kq?.taiKhoan, matKhau: kq?.matKhauTuSinh }
    } else {
      await nhanVienApi.update(d)
      notify('Đã cập nhật nhân viên', 'success')
      router.push('/nhan-vien')
    }
  } catch (e) { notify(crudErrorMessage(e), 'warning') } finally { dangLuu.value = false }
}
async function saoChep() {
  try {
    await navigator.clipboard.writeText(`Tài khoản: ${capMoi.value.taiKhoan}\nMật khẩu: ${capMoi.value.matKhau}`)
    notify('Đã sao chép tài khoản và mật khẩu', 'success')
  } catch { notify('Không sao chép được — hãy chép tay', 'warning') }
}
// Không đóng hộp trước khi chuyển trang: đang chạy hiệu ứng đóng mà trang bị gỡ thì bootstrap lỗi
// (_hideModal đọc phần tử đã mất). Rời trang luôn — AppModal tự gỡ hộp khi unmount.
function xongCapMoi() { router.push('/nhan-vien') }
// #278: ADMIN xóa tài khoản Nhân viên / Quản lý (xóa mềm); không xóa ADMIN, không tự xóa mình
const xoaDuoc = computed(() => cheDo.value === 'sua' && laAdmin.value && form.value.id !== user.value?.id
  && vaiTro.value.find(v => v.id === form.value.idVaiTro)?.ma !== 'ADMIN')
async function xoaTaiKhoan() {
  if (!confirm(`Xóa tài khoản ${form.value.ma} - ${form.value.ten}? Tài khoản sẽ không đăng nhập được nữa.`)) return
  dangLuu.value = true
  try { await nhanVienApi.remove(id.value); notify('Đã xóa tài khoản', 'success'); router.push('/nhan-vien') }
  catch (e) { notify(crudErrorMessage(e), 'warning') } finally { dangLuu.value = false }
}
</script>

<template>
  <AppShell>
    <div class="nvf-head">
      <h5 class="nvf-title" data-testid="nvf-tieu-de"><i class="bi bi-person-vcard"></i> {{ TIEU_DE[cheDo] }}</h5>
      <div class="d-flex gap-2">
        <button v-if="!chiXem" class="btn btn-sm btn-outline-primary" @click="quetMo = true" data-testid="nvf-quet"><i class="bi bi-qr-code-scan"></i> Quét QR CCCD</button>
        <button v-else-if="cuaToi" class="btn btn-sm btn-outline-primary" @click="moDoiMk" data-testid="nvf-doi-mk"><i class="bi bi-key"></i> Đổi mật khẩu</button>
        <button v-else class="btn btn-sm btn-outline-warning" @click="router.push(`/nhan-vien/sua/${id}`)" data-testid="nvf-sang-sua"><i class="bi bi-pencil-square"></i> Sửa</button>
        <button v-if="!cuaToi" class="btn btn-sm btn-outline-secondary" @click="router.push('/nhan-vien')" data-testid="nvf-quay-lai"><i class="bi bi-arrow-left"></i> Quay lại danh sách</button>
      </div>
    </div>

    <div class="card nvf-card">
      <div class="text-center mb-3">
          <button type="button" class="nvf-anh" :disabled="chiXem && !cuaToi" :title="chiXem && !cuaToi ? '' : 'Chọn ảnh đại diện'" @click="fileAnh?.click()" data-testid="nvf-anh">
            <img v-if="form.anh" :src="form.anh" alt="Ảnh đại diện">
            <span v-else>{{ form.ten ? viTat(form.ten) : 'NV' }}</span>
          </button>
          <input ref="fileAnh" type="file" accept="image/png,image/jpeg" class="d-none" @change="chonAnh">
          <div class="small text-muted mt-1">{{ cuaToi ? 'Bấm vào ảnh để đổi ảnh đại diện · ' : '' }}PNG, JPG — tối đa 1MB.<button v-if="form.anh && (!chiXem || cuaToi)" type="button" class="btn btn-link btn-sm p-0 ms-2" @click="cuaToi ? luuAnhCuaToi('') : (form.anh = '')" data-testid="nvf-bo-anh">Bỏ ảnh</button></div>
      </div>
      <fieldset :disabled="chiXem">
        <div class="nvf-luoi">
          <div><label class="form-label">Mã nhân viên</label><input class="form-control" :value="maHienThi" readonly tabindex="-1"></div>
          <div>
            <label class="form-label" for="nvf-cv">Chức vụ <span class="text-danger">*</span></label>
            <select id="nvf-cv" class="form-select" v-model="form.idVaiTro" data-testid="nvf-cv">
              <option :value="null" disabled>-- Chọn chức vụ --</option>
              <option v-for="v in dsVaiTro" :key="v.id" :value="v.id">{{ v.ten }}</option>
            </select>
          </div>
          <div><label class="form-label" for="nvf-ten">Tên nhân viên <span class="text-danger">*</span></label><input id="nvf-ten" class="form-control" v-model="form.ten" maxlength="100" data-testid="nvf-ten"></div>
          <div>
            <label class="form-label d-block">Giới tính</label>
            <div class="form-control d-flex gap-4" data-testid="nvf-gt">
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="Nam" v-model="form.gioiTinh"> Nam</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="Nữ" v-model="form.gioiTinh"> Nữ</label>
            </div>
          </div>
          <div><label class="form-label" for="nvf-sdt">Số điện thoại <span class="text-danger">*</span></label><input id="nvf-sdt" class="form-control" v-model="form.sdt" placeholder="VD: 0912345678" data-testid="nvf-sdt"></div>
          <div><label class="form-label" for="nvf-email">Email <span class="text-danger" v-if="cheDo === 'them'">*</span></label><input id="nvf-email" type="email" class="form-control" v-model="form.email" placeholder="VD: abc@gmail.com" data-testid="nvf-email"></div>
          <div><label class="form-label" for="nvf-ns">Ngày sinh</label><input id="nvf-ns" type="date" class="form-control" v-model="form.ngaySinh" data-testid="nvf-ns"></div>
          <div><label class="form-label" for="nvf-cccd">CCCD <span class="text-danger">*</span></label><input id="nvf-cccd" class="form-control" v-model="form.cccd" placeholder="12 chữ số" data-testid="nvf-cccd"></div>
          <div class="nvf-dc">
            <div v-if="tinhCu" class="alert alert-warning py-1 px-2 small mb-2">Địa chỉ cũ chưa theo danh mục: "{{ form.diaChi }}" — chọn lại tỉnh / phường nếu cần.</div>
            <ChonDiaChi id-prefix="nvf-dc" v-model:ma-tinh="dc.maTinh" v-model:ma-phuong="dc.maPhuong" @doi="v => (tenDc = v)" />
          </div>
          <div><label class="form-label" for="nvf-duong">Tên đường</label><input id="nvf-duong" class="form-control" v-model="dc.duong" placeholder="Số nhà, tên đường..." data-testid="nvf-duong"></div>
          <div>
            <label class="form-label">Tài khoản</label>
            <input v-if="cheDo === 'them'" class="form-control" value="" placeholder="Tự động tạo và gửi qua email" readonly tabindex="-1">
            <input v-else class="form-control" v-model="form.taiKhoan" data-testid="nvf-tk">
          </div>
          <div>
            <label class="form-label">Mật khẩu</label>
            <input v-if="cheDo === 'them'" class="form-control" placeholder="Tự động tạo và gửi qua email" readonly tabindex="-1">
            <input v-else-if="chiXem" class="form-control" value="••••••••" readonly>
            <PasswordInput v-else id="nvf-mk" v-model="form.matKhau" autocomplete="new-password" placeholder="Để trống nếu không đổi" />
          </div>
        </div>
      </fieldset>
      <div v-if="!chiXem" class="d-flex justify-content-between align-items-center mt-3">
        <span class="small text-muted fst-italic">Vui lòng điền đầy đủ các thông tin (*).</span>
        <div class="d-flex gap-2">
          <button v-if="xoaDuoc" class="btn btn-outline-danger" :disabled="dangLuu" @click="xoaTaiKhoan" data-testid="nvf-xoa-tk"><i class="bi bi-trash"></i> Xóa tài khoản</button>
          <button class="btn btn-light" @click="router.push('/nhan-vien')" data-testid="nvf-huy">Hủy</button>
          <button class="btn btn-primary fw-semibold" :disabled="dangLuu" @click="luu" data-testid="nvf-luu">{{ dangLuu ? 'Đang lưu…' : 'Lưu nhân viên' }}</button>
        </div>
      </div>
    </div>

    <QrScanner v-model:open="quetMo" @detected="daQuet" />
    <AppModal v-if="cuaToi" v-model:open="mkMo" title="Đổi mật khẩu">
      <div data-testid="nvf-hop-mk">
        <label class="form-label small mb-1" for="mk-cu">Mật khẩu hiện tại</label>
        <PasswordInput id="mk-cu" v-model="mk.cu" autocomplete="current-password" />
        <label class="form-label small mb-1 mt-3" for="mk-moi">Mật khẩu mới</label>
        <PasswordInput id="mk-moi" v-model="mk.moi" autocomplete="new-password" />
        <label class="form-label small mb-1 mt-3" for="mk-lai">Nhập lại mật khẩu mới</label>
        <PasswordInput id="mk-lai" v-model="mk.lai" autocomplete="new-password" />
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="mkMo = false">Hủy</button>
        <button class="btn btn-primary btn-sm" :disabled="dangDoiMk" @click="doiMk" data-testid="nvf-luu-mk">{{ dangDoiMk ? 'Đang đổi…' : 'Đổi mật khẩu' }}</button>
      </template>
    </AppModal>
    <AppModal :open="!!capMoi" title="Tài khoản nhân viên mới" @update:open="v => { if (!v) xongCapMoi() }">
      <div v-if="capMoi" data-testid="tk-moi">
        <p class="small mb-2">Đã tạo tài khoản cho <b>{{ capMoi.ten }}</b>. Mật khẩu chỉ hiện <b>một lần</b> — hãy sao chép và gửi cho nhân viên.</p>
        <div class="tk-moi mb-2">
          <div><span>Tài khoản</span><b data-testid="tk-moi-tk">{{ capMoi.taiKhoan }}</b></div>
          <div><span>Mật khẩu</span><b data-testid="tk-moi-mk">{{ capMoi.matKhau }}</b></div>
        </div>
        <p class="small text-muted mb-3"><i class="bi bi-envelope"></i> Đã gửi kèm qua email {{ capMoi.email }} (nếu máy chủ đã cấu hình gửi email).</p>
        <div class="d-flex gap-2">
          <button class="btn btn-outline-primary flex-fill" @click="saoChep"><i class="bi bi-clipboard"></i> Sao chép</button>
          <button class="btn btn-primary flex-fill" @click="xongCapMoi" data-testid="tk-moi-xong">Đã lưu lại</button>
        </div>
      </div>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.nvf-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.nvf-title { margin: 0; font-weight: 700; color: var(--c-text); }
.nvf-card { padding: 24px 28px; border: 1px solid var(--c-border); }
.nvf-card fieldset { border: 0; margin: 0; padding: 0; min-width: 0; }
.nvf-anh { width: 84px; height: 84px; border-radius: 50%; border: 1px solid #E5E9EF; background: #F8FAFC; font-weight: 800; font-size: 22px; color: #1F2933; overflow: hidden; padding: 0; }
.nvf-anh img { width: 100%; height: 100%; object-fit: cover; }
.nvf-luoi { display: grid; grid-template-columns: 1fr 1fr; gap: 14px 20px; }
.nvf-luoi .form-label { font-size: 13.5px; margin-bottom: 4px; }
.nvf-dc { grid-column: 1 / -1; }
.tk-moi { background: #F3F7FE; border: 1px solid #DCE6F7; border-radius: 10px; padding: 10px 14px; }
.tk-moi > div { display: flex; justify-content: space-between; gap: 12px; padding: 4px 0; }
.tk-moi span { color: #6B7280; font-size: 13px; }
.tk-moi b { font-family: ui-monospace, Consolas, monospace; font-size: 16px; letter-spacing: .5px; }
@media (max-width: 768px) { .nvf-luoi { grid-template-columns: 1fr; } }
</style>
