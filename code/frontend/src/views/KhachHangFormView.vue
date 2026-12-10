<script setup>
// #184: "Quản lý khách hàng / Thêm mới" theo mẫu (/khach-hang/them, /sua/:id, /xem/:id): ảnh, mã KH tự sinh, tên, SĐT,
// email (bắt buộc khi thêm), ngày sinh, giới tính, trạng thái + Quản lý địa chỉ (tối đa 5) với hộp "Thêm địa chỉ":
// người nhận, SĐT người nhận, tỉnh, phường, địa chỉ chi tiết, đặt mặc định.
// Thêm: địa chỉ soạn tạm rồi lưu cùng khách trong MỘT giao dịch. Sửa: mỗi thao tác địa chỉ lưu ngay.
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import AppModal from '../components/ui/AppModal.vue'
import ChonDiaChi from '../components/ui/ChonDiaChi.vue'
import CanhBaoBoom from '../components/ui/CanhBaoBoom.vue'
import { useToast } from '../composables/useToast'
import { useAuth } from '../composables/useAuth'
import { crudErrorMessage } from '../composables/useCrud'
import { khachHangApi } from '../api/khachHang'
import { diaChiApi } from '../api/diaChi'
import { uploadApi } from '../api/upload'
import { validateImageFile } from '../utils/upload'
import { loiHoSo } from '../utils/taiKhoan'
import { TOI_DA_DIA_CHI, loiDiaChiKhach, dongDiaChiKhach, chuanMacDinh } from '../utils/khachHangQl'

const route = useRoute()
const router = useRouter()
const { notify } = useToast()
const { can, user } = useAuth()
const laAdmin = computed(() => (user.value?.quyen || '').trim() === '*')   // #278: chỉ ADMIN xóa tài khoản

const id = computed(() => (route.params.id ? Number(route.params.id) : null))
const cheDo = computed(() => (route.name === 'khach-hang-xem' ? 'xem' : id.value ? 'sua' : 'them'))
const chiXem = computed(() => cheDo.value === 'xem')
const TIEU_DE = { them: 'Thêm mới', sua: 'Sửa', xem: 'Chi tiết' }

const rong = () => ({ id: null, ma: '', ten: '', sdt: '', email: '', ngaySinh: '', gioiTinh: 'Nam', trangThai: true, anh: '', diaChi: '' })
const form = ref(rong())
const dsDc = ref([])            // địa chỉ: đã lưu (sửa / xem) hoặc đang soạn (thêm)
const dangLuu = ref(false)

async function taiDiaChi() {
  if (!id.value) return
  try { dsDc.value = await diaChiApi.byKhachHang(id.value) } catch { dsDc.value = [] }
}
async function tai() {
  form.value = rong(); dsDc.value = []
  if (!id.value) return
  try {
    const k = await khachHangApi.findById(id.value)
    if (!k) { notify('Không tìm thấy khách hàng', 'warning'); router.push('/khach-hang'); return }
    form.value = { ...rong(), ...k, ngaySinh: k.ngaySinh || '', gioiTinh: k.gioiTinh || '' }
    await taiDiaChi()
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
    if (e?.response?.status === 404) router.push('/khach-hang')   // #261: id không có → API trả 404
  }
}
watch(() => route.fullPath, tai, { immediate: true })

// ---- ảnh ----
const fileAnh = ref(null)
async function chonAnh(ev) {
  const f = ev.target.files?.[0]; ev.target.value = ''
  if (!f) return
  const { ok, error } = validateImageFile(f)
  if (!ok) { notify(error, 'warning'); return }
  try { form.value.anh = (await uploadApi.image(f)).url } catch (e) { notify(crudErrorMessage(e) || 'Tải ảnh thất bại', 'warning') }
}

// ---- hộp Thêm / Sửa địa chỉ ----
const dcMo = ref(false)
const dcForm = ref({})
const dcTen = ref({ tinh: '', phuong: '' })
const dcViTri = ref(-1)        // vị trí trong dsDc khi sửa địa chỉ đang soạn (trang Thêm)
const conThemDc = computed(() => dsDc.value.length < TOI_DA_DIA_CHI)
function moThemDc() {
  if (!conThemDc.value) { notify(`Tối đa ${TOI_DA_DIA_CHI} địa chỉ`, 'warning'); return }
  dcViTri.value = -1
  dcForm.value = { id: null, tenNguoiNhan: form.value.ten || '', sdtNguoiNhan: form.value.sdt || '', maTinh: null, maPhuong: null, diaChiThem: '', diaChiMacDinh: !dsDc.value.length }
  dcMo.value = true
}
function moSuaDc(d, i) {
  dcViTri.value = i
  dcForm.value = { ...d, tenNguoiNhan: d.tenNguoiNhan || form.value.ten || '', sdtNguoiNhan: d.sdtNguoiNhan || form.value.sdt || '' }
  dcMo.value = true
}
async function luuDc() {
  const loi = loiDiaChiKhach(dcForm.value)
  if (loi) { notify(loi, 'warning'); return }
  const d = { ...dcForm.value, thanhPho: dcTen.value.tinh, phuong: dcTen.value.phuong, diaChiThem: dcForm.value.diaChiThem.trim() }
  if (cheDo.value === 'them') {
    const ds = [...dsDc.value]
    if (dcViTri.value >= 0) ds[dcViTri.value] = d
    else ds.push(d)
    if (d.diaChiMacDinh) ds.forEach((x, i) => { x.diaChiMacDinh = i === (dcViTri.value >= 0 ? dcViTri.value : ds.length - 1) })
    dsDc.value = chuanMacDinh(ds)
    dcMo.value = false
    return
  }
  try {
    if (d.id) await diaChiApi.update(d.id, d)
    else await diaChiApi.create({ ...d, idKhachHang: id.value })
    notify(d.id ? 'Đã cập nhật địa chỉ' : 'Đã thêm địa chỉ', 'success')
    dcMo.value = false
    await taiDiaChi()
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
}
async function xoaDc(d, i) {
  if (!confirm('Xóa địa chỉ này?')) return
  if (cheDo.value === 'them') { dsDc.value = chuanMacDinh(dsDc.value.filter((_, j) => j !== i)); return }
  try { await diaChiApi.remove(d.id); notify('Đã xóa địa chỉ', 'success'); await taiDiaChi() } catch (e) { notify(crudErrorMessage(e), 'warning') }
}
async function datMacDinh(d, i) {
  if (cheDo.value === 'them') { dsDc.value = dsDc.value.map((x, j) => ({ ...x, diaChiMacDinh: j === i })); return }
  try { await diaChiApi.update(d.id, { ...d, diaChiMacDinh: true }); await taiDiaChi() } catch (e) { notify(crudErrorMessage(e), 'warning') }
}

// ---- lưu khách ----
function loiKhach() {
  const f = form.value
  if (!(f.ten || '').trim()) return 'Nhập tên khách hàng'
  if (!(f.sdt || '').trim()) return 'Nhập số điện thoại'
  if (cheDo.value === 'them' && !(f.email || '').trim()) return 'Nhập email khách hàng'
  return loiHoSo(f)
}
async function luu() {
  const loi = loiKhach()
  if (loi) { notify(loi, 'warning'); return }
  const kh = { ...form.value, ngaySinh: form.value.ngaySinh || null, anh: form.value.anh || null, gioiTinh: form.value.gioiTinh || null }
  dangLuu.value = true
  try {
    if (cheDo.value === 'them') {
      const md = dsDc.value.find(d => d.diaChiMacDinh)
      if (md && !kh.diaChi) kh.diaChi = dongDiaChiKhach(md)
      const kq = await khachHangApi.taoKemDiaChi({ khachHang: { ...kh, id: null, ma: '' }, diaChi: dsDc.value })
      notify(`Đã thêm khách hàng ${kq.ma}`, 'success')
    } else {
      await khachHangApi.update(kh)
      notify('Đã cập nhật khách hàng', 'success')
    }
    router.push('/khach-hang')
  } catch (e) { notify(crudErrorMessage(e), 'warning') } finally { dangLuu.value = false }
}
// #278: ADMIN xóa tài khoản khách (xóa mềm — hóa đơn cũ giữ nguyên)
async function xoaTaiKhoan() {
  if (!confirm(`Xóa tài khoản khách hàng ${form.value.ma} - ${form.value.ten}? Khách sẽ không đăng nhập được nữa.`)) return
  dangLuu.value = true
  try { await khachHangApi.remove(id.value); notify('Đã xóa tài khoản khách hàng', 'success'); router.push('/khach-hang') }
  catch (e) { notify(crudErrorMessage(e), 'warning') } finally { dangLuu.value = false }
}

// #166: cảnh báo khách boom hàng + quản lý gỡ hạn chế COD (giữ từ màn cũ)
const boomKq = ref(null)
const boomRef = ref(null)
async function goHanCheCod() {
  if (!confirm(`Gỡ hạn chế COD cho ${form.value.ten}? Bộ đếm boom hàng tính lại từ bây giờ.`)) return
  try {
    await khachHangApi.goHanCheCod(form.value.id)
    notify('Đã gỡ hạn chế COD', 'success')
    await boomRef.value?.tai()
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
}
</script>

<template>
  <AppShell>
    <div class="khf-head">
      <h5 class="khf-title" data-testid="khf-tieu-de">Quản lý khách hàng / {{ TIEU_DE[cheDo] }}</h5>
      <div class="d-flex gap-2">
        <button v-if="chiXem" class="btn btn-sm btn-outline-warning" @click="router.push(`/khach-hang/sua/${id}`)" data-testid="khf-sang-sua"><i class="bi bi-pencil-square"></i> Sửa</button>
        <button class="btn btn-sm btn-outline-secondary" @click="router.push('/khach-hang')" data-testid="khf-quay-lai"><i class="bi bi-arrow-left"></i> Quay lại danh sách</button>
      </div>
    </div>

    <div class="card khf-card">
      <div v-if="form.id" class="mb-2">
        <CanhBaoBoom ref="boomRef" :id-khach-hang="form.id" @ket-qua="k => boomKq = k" />
        <button v-if="boomKq && boomKq.chanCod && can('nhan-vien') && !chiXem" class="btn btn-sm btn-outline-danger" data-testid="go-han-che" @click="goHanCheCod">
          <i class="bi bi-unlock"></i> Gỡ hạn chế COD
        </button>
      </div>
      <fieldset :disabled="chiXem">
        <div class="text-center mb-3">
          <button type="button" class="khf-anh" title="Chọn ảnh" @click="fileAnh?.click()" data-testid="khf-anh">
            <img v-if="form.anh" :src="form.anh" alt="Ảnh khách hàng"><i v-else class="bi bi-person-fill"></i>
          </button>
          <input ref="fileAnh" type="file" accept="image/png,image/jpeg" class="d-none" @change="chonAnh">
          <div class="small text-muted mt-1">Bấm vào ảnh để chọn (PNG / JPG, tối đa 1MB).<button v-if="form.anh && !chiXem" type="button" class="btn btn-link btn-sm p-0 ms-2" @click="form.anh = ''">Bỏ ảnh</button></div>
        </div>
        <div class="khf-luoi">
          <div><label class="form-label">Mã khách hàng</label><input class="form-control" :value="form.ma || 'Tự sinh khi lưu'" readonly tabindex="-1"></div>
          <div><label class="form-label" for="khf-ten">Tên khách hàng <span class="text-danger">*</span></label><input id="khf-ten" class="form-control" v-model="form.ten" maxlength="100" data-testid="khf-ten"></div>
          <div><label class="form-label" for="khf-sdt">Số điện thoại <span class="text-danger">*</span></label><input id="khf-sdt" class="form-control" v-model="form.sdt" placeholder="VD: 0912345678" data-testid="khf-sdt"></div>
          <div><label class="form-label" for="khf-email">Email <span v-if="cheDo === 'them'" class="text-danger">*</span></label><input id="khf-email" type="email" class="form-control" v-model="form.email" placeholder="VD: abc@gmail.com" data-testid="khf-email"></div>
          <div><label class="form-label" for="khf-ns">Ngày sinh</label><input id="khf-ns" type="date" class="form-control" v-model="form.ngaySinh" data-testid="khf-ns"></div>
          <div class="d-flex gap-4 flex-wrap">
            <div>
              <label class="form-label d-block">Giới tính</label>
              <div class="d-flex gap-3 pt-1" data-testid="khf-gt">
                <label class="form-check m-0"><input class="form-check-input" type="radio" value="Nam" v-model="form.gioiTinh"> Nam</label>
                <label class="form-check m-0"><input class="form-check-input" type="radio" value="Nữ" v-model="form.gioiTinh"> Nữ</label>
              </div>
            </div>
            <div>
              <label class="form-label d-block">Trạng thái</label>
              <div class="d-flex gap-3 pt-1" data-testid="khf-tt">
                <label class="form-check m-0"><input class="form-check-input" type="radio" :value="true" v-model="form.trangThai"> Hoạt động</label>
                <label class="form-check m-0"><input class="form-check-input" type="radio" :value="false" v-model="form.trangThai"> Không hoạt động</label>
              </div>
            </div>
          </div>
        </div>
      </fieldset>

      <h6 class="fw-bold mt-4 mb-2">Quản lý địa chỉ</h6>
      <div class="khf-dc">
        <div v-if="!chiXem" class="khf-dc-them">
          <div>
            <div class="fw-bold text-primary">Thêm địa chỉ mới</div>
            <div class="small text-muted">Nhập thông tin địa chỉ để lưu vào danh sách bên dưới.</div>
          </div>
          <button class="btn btn-success btn-sm fw-semibold" :disabled="!conThemDc" @click="moThemDc" data-testid="khf-them-dc">Thêm địa chỉ</button>
        </div>
        <div v-if="!dsDc.length" class="small text-muted px-2 py-2">Chưa có địa chỉ nào.<template v-if="!chiXem"> Nhấn <b>Thêm địa chỉ</b> để tạo mới.</template></div>
        <div v-for="(d, i) in dsDc" :key="d.id || 'moi' + i" class="khf-dc-dong" data-testid="khf-dc-dong">
          <div class="flex-grow-1">
            <div><b>{{ d.tenNguoiNhan || form.ten }}</b> · {{ d.sdtNguoiNhan || form.sdt }}
              <span v-if="d.diaChiMacDinh" class="badge bg-primary-subtle text-primary-emphasis ms-1">Mặc định</span></div>
            <div class="small text-muted">{{ dongDiaChiKhach(d) }}</div>
          </div>
          <div v-if="!chiXem" class="d-flex gap-1">
            <button v-if="!d.diaChiMacDinh" class="btn btn-sm btn-outline-secondary" @click="datMacDinh(d, i)">Đặt mặc định</button>
            <button class="btn btn-sm btn-outline-warning" title="Sửa" @click="moSuaDc(d, i)" data-testid="khf-sua-dc"><i class="bi bi-pencil-square"></i></button>
            <button class="btn btn-sm btn-outline-danger" title="Xóa" @click="xoaDc(d, i)" data-testid="khf-xoa-dc"><i class="bi bi-trash"></i></button>
          </div>
        </div>
        <div class="small text-muted px-2 pt-1">Tối đa {{ TOI_DA_DIA_CHI }} địa chỉ.</div>
      </div>

      <div v-if="!chiXem" class="d-flex justify-content-between align-items-center mt-3">
        <span class="small text-muted fst-italic">Vui lòng điền đầy đủ các thông tin.</span>
        <div class="d-flex gap-2">
          <button v-if="cheDo === 'sua' && laAdmin" class="btn btn-outline-danger" :disabled="dangLuu" @click="xoaTaiKhoan" data-testid="khf-xoa-tk"><i class="bi bi-trash"></i> Xóa tài khoản</button>
          <button class="btn btn-light" @click="router.push('/khach-hang')">Hủy</button>
          <button class="btn btn-primary fw-semibold" :disabled="dangLuu" @click="luu" data-testid="khf-luu">{{ cheDo === 'them' ? 'Thêm mới' : 'Lưu' }}</button>
        </div>
      </div>
    </div>

    <AppModal v-model:open="dcMo" :title="dcForm.id || dcViTri >= 0 ? 'Sửa địa chỉ' : 'Thêm địa chỉ'">
      <p class="small text-muted mt-n2">Nhập đầy đủ thông tin địa chỉ.</p>
      <div class="row g-2" data-testid="khf-dc-form">
        <div class="col-sm-6"><label class="form-label small mb-1" for="dc-nn">Người nhận <span class="text-danger">*</span></label><input id="dc-nn" class="form-control form-control-sm" v-model="dcForm.tenNguoiNhan" placeholder="Tên người nhận" data-testid="dc-nn"></div>
        <div class="col-sm-6"><label class="form-label small mb-1" for="dc-sdt">SĐT người nhận <span class="text-danger">*</span></label><input id="dc-sdt" class="form-control form-control-sm" v-model="dcForm.sdtNguoiNhan" placeholder="VD: 0912345678" data-testid="dc-sdt"></div>
        <div class="col-12"><ChonDiaChi id-prefix="khf-dc" size="sm" v-model:ma-tinh="dcForm.maTinh" v-model:ma-phuong="dcForm.maPhuong" @doi="v => (dcTen = v)" /></div>
        <div class="col-sm-6"><label class="form-label small mb-1" for="dc-ct">Địa chỉ chi tiết <span class="text-danger">*</span></label><input id="dc-ct" class="form-control form-control-sm" v-model="dcForm.diaChiThem" placeholder="VD: 12 Cầu Giấy" data-testid="dc-ct"></div>
        <div class="col-12"><label class="form-check"><input class="form-check-input" type="checkbox" v-model="dcForm.diaChiMacDinh"> Đặt làm mặc định</label></div>
      </div>
      <template #footer>
        <button class="btn btn-outline-secondary" @click="dcMo = false">Hủy</button>
        <button class="btn btn-primary" @click="luuDc" data-testid="dc-luu">Lưu</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.khf-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.khf-title { margin: 0; font-weight: 700; color: var(--c-text); }
.khf-card { padding: 22px 26px; border: 1px solid var(--c-border); }
.khf-card fieldset { border: 0; margin: 0; padding: 0; min-width: 0; }
.khf-anh { width: 72px; height: 72px; border-radius: 50%; border: 1px solid #E5E9EF; background: #F3F0FA; color: #6D5BA8; font-size: 30px; overflow: hidden; padding: 0; }
.khf-anh img { width: 100%; height: 100%; object-fit: cover; }
.khf-luoi { display: grid; grid-template-columns: 1fr 1fr; gap: 14px 20px; }
.khf-luoi .form-label { font-size: 13.5px; margin-bottom: 4px; font-weight: 600; }
.khf-dc { border: 1px solid var(--c-border); border-radius: 10px; padding: 10px; }
.khf-dc-them { display: flex; justify-content: space-between; align-items: center; gap: 12px; background: #ECFDF5; border-radius: 8px; padding: 12px 14px; margin-bottom: 8px; }
.khf-dc-dong { display: flex; align-items: center; gap: 12px; padding: 10px 12px; border-bottom: 1px dashed #E5E9EF; }
@media (max-width: 768px) { .khf-luoi { grid-template-columns: 1fr; } }
</style>
