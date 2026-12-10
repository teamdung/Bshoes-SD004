<script setup>
// #226: Ca làm việc (ca mẫu) — Quản lý + Admin. Lọc tên / khoảng giờ bắt đầu / trạng thái, thêm / sửa, bật tắt, xuất Excel.
import { ref, computed, onMounted } from 'vue'
import AppShell from '../../components/layout/AppShell.vue'
import AppModal from '../../components/ui/AppModal.vue'
import PhanTrang from '../../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../../composables/usePhanTrang'
import { useToast } from '../../composables/useToast'
import { caLamApi } from '../../api/caLam'
import { stamp } from '../../utils/csv'
import { csvCa, loiCa } from '../../utils/caLam'
import { taiExcel } from '../../utils/xlsx'

const { notify } = useToast()
const ds = ref([])
const loc = ref({ q: '', tuGio: '', denGio: '', trangThai: '' })
const boLocMo = ref(true)
async function tai() {
  try { ds.value = await caLamApi.dsCa() } catch (e) { notify(e?.response?.data?.message || 'Không tải được ca', 'warning') }
}
onMounted(tai)
const boDau = (s) => (s || '').normalize('NFD').replace(/\p{M}/gu, '').replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase()
const locDs = computed(() => ds.value.filter(c => {
  const k = boDau(loc.value.q.trim())
  if (k && !boDau(c.tenCa).includes(k) && !boDau(c.moTa).includes(k)) return false
  if (loc.value.tuGio && c.gioBatDau < loc.value.tuGio) return false
  if (loc.value.denGio && c.gioBatDau > loc.value.denGio) return false
  if (loc.value.trangThai === 'hd' && !c.trangThai) return false
  if (loc.value.trangThai === 'ngung' && c.trangThai) return false
  return true
}))
const soDong = ref(10)
const { trang, dong, batDau } = usePhanTrang(locDs, soDong)
function datLai() { loc.value = { q: '', tuGio: '', denGio: '', trangThai: '' } }
function xuat() {
  if (!locDs.value.length) { notify('Không có ca nào để xuất', 'warning'); return }
  taiExcel(`ca-lam-viec-${stamp()}.xlsx`, csvCa(locDs.value), 'Ca làm việc')
}

const form = ref(null)   // { id?, tenCa, gioBatDau, gioKetThuc, caGay, gioBatDau2, gioKetThuc2, moTa, trangThai } — #272 ca gãy
const dangLuu = ref(false)
function moThem() { form.value = { id: null, tenCa: '', gioBatDau: '08:00', gioKetThuc: '12:00', caGay: false, gioBatDau2: '17:00', gioKetThuc2: '21:00', moTa: '', trangThai: true } }
function moSua(c) { form.value = { ...c, caGay: !!c.gioBatDau2, gioBatDau2: c.gioBatDau2 || '17:00', gioKetThuc2: c.gioKetThuc2 || '21:00' } }
async function luu() {
  const loi = loiCa(form.value)
  if (loi) { notify(loi, 'warning'); return }
  dangLuu.value = true
  try {
    const f = form.value
    const body = { tenCa: f.tenCa.trim(), gioBatDau: f.gioBatDau, gioKetThuc: f.gioKetThuc,
      gioBatDau2: f.caGay ? f.gioBatDau2 : null, gioKetThuc2: f.caGay ? f.gioKetThuc2 : null, moTa: f.moTa, trangThai: f.trangThai }
    if (form.value.id) await caLamApi.suaCa(form.value.id, body)
    else await caLamApi.themCa(body)
    notify(form.value.id ? 'Đã cập nhật ca' : 'Đã thêm ca', 'success')
    form.value = null
    await tai()
  } catch (e) { notify(e?.response?.data?.message || 'Không lưu được ca', 'warning') } finally { dangLuu.value = false }
}
async function batTat(c, el) {
  const hd = el.checked
  if (!hd && !confirm(`Ngừng ca "${c.tenCa}"? Ca ngừng không xếp lịch mới được (lịch đã xếp vẫn giữ).`)) { el.checked = true; return }
  try { await caLamApi.doiTrangThaiCa(c.id, hd); notify(`${c.tenCa}: ${hd ? 'Hoạt động' : 'Ngừng'}`, 'success') }
  catch (e) { el.checked = !hd; notify(e?.response?.data?.message || 'Không đổi được trạng thái', 'warning') }
  await tai()
}
</script>

<template>
  <AppShell>
    <div class="cl-head">
      <h5 class="cl-title"><i class="bi bi-clock"></i> Ca làm việc</h5>
      <div class="d-flex gap-2">
        <button class="btn btn-sm btn-outline-primary" data-testid="ca-excel" @click="xuat"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
        <button class="btn btn-sm btn-primary" data-testid="ca-them" @click="moThem"><i class="bi bi-plus-lg"></i> Thêm mới</button>
      </div>
    </div>

    <div class="card cl-card mb-3">
      <button type="button" class="cl-loc-head" :aria-expanded="boLocMo" @click="boLocMo = !boLocMo">
        <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
        <span class="small fw-normal">Nhấn để thu gọn / mở rộng</span>
      </button>
      <div v-show="boLocMo" class="card-body">
        <div class="row g-3 align-items-end">
          <div class="col-md-5"><label class="form-label small mb-1">Tìm kiếm</label>
            <input v-model="loc.q" class="form-control form-control-sm" placeholder="Nhập tên ca, mô tả…" data-testid="ca-tim"></div>
          <div class="col-md-4"><label class="form-label small mb-1">Khoảng giờ bắt đầu</label>
            <div class="d-flex align-items-center gap-2">
              <input v-model="loc.tuGio" type="time" class="form-control form-control-sm"><span>–</span>
              <input v-model="loc.denGio" type="time" class="form-control form-control-sm">
            </div></div>
          <div class="col-md-3"><label class="form-label small mb-1">Trạng thái</label>
            <div class="d-flex gap-3 small pt-1">
              <label class="d-flex gap-1 align-items-center"><input v-model="loc.trangThai" type="radio" value=""> Tất cả</label>
              <label class="d-flex gap-1 align-items-center"><input v-model="loc.trangThai" type="radio" value="hd"> Hoạt động</label>
              <label class="d-flex gap-1 align-items-center"><input v-model="loc.trangThai" type="radio" value="ngung"> Ngừng</label>
            </div></div>
        </div>
        <div class="text-end mt-2"><button type="button" class="btn btn-sm btn-link text-decoration-none" @click="datLai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại bộ lọc</button></div>
      </div>
    </div>

    <div class="card cl-card">
      <div class="table-responsive">
        <table class="table align-middle mb-0 cl-table" data-testid="ca-bang">
          <thead><tr><th>STT</th><th>Tên ca</th><th>Giờ bắt đầu</th><th>Giờ kết thúc</th><th>Mô tả</th><th>Trạng thái</th><th class="text-end">Hành động</th></tr></thead>
          <tbody>
            <tr v-for="(c, i) in dong" :key="c.id" :data-testid="'ca-dong-' + c.id">
              <td>{{ batDau + i + 1 }}</td>
              <td class="fw-semibold">{{ c.tenCa }} <span v-if="c.gioBatDau2" class="badge text-bg-warning ms-1" title="Ca có 2 khoảng giờ">Ca gãy</span></td>
              <td>{{ c.gioBatDau }}<div v-if="c.gioBatDau2" class="small text-muted">{{ c.gioBatDau2 }}</div></td>
              <td>{{ c.gioKetThuc }}<div v-if="c.gioKetThuc2" class="small text-muted">{{ c.gioKetThuc2 }}</div></td>
              <td class="text-muted">{{ c.moTa || '—' }}</td>
              <td><span class="cl-tt" :class="c.trangThai ? 'hd' : 'ngung'">{{ c.trangThai ? 'Hoạt động' : 'Ngừng' }}</span></td>
              <td class="text-end">
                <div class="d-inline-flex align-items-center gap-2">
                  <button class="cl-nut" title="Sửa" data-testid="ca-sua" @click="moSua(c)"><i class="bi bi-pencil-square"></i></button>
                  <div class="form-check form-switch m-0">
                    <input class="form-check-input" type="checkbox" role="switch" :checked="c.trangThai" data-testid="ca-switch" @change="batTat(c, $event.target)">
                  </div>
                </div>
              </td>
            </tr>
            <tr v-if="!locDs.length"><td colspan="7" class="text-center text-muted py-4">Không có ca làm việc</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap p-2">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="locDs.length" :moi-trang="soDong" don-vi="ca" @doi="trang = $event" />
        <select v-model.number="soDong" class="form-select form-select-sm" style="width:auto"><option v-for="s in [10, 20, 50]" :key="s" :value="s">{{ s }} / trang</option></select>
      </div>
    </div>

    <AppModal :open="!!form" :title="form?.id ? 'Sửa ca làm việc' : 'Thêm ca làm việc'" @update:open="v => { if (!v) form = null }">
      <div v-if="form" data-testid="ca-form">
        <label class="form-label small mb-1">Tên ca <span class="text-danger">*</span></label>
        <input v-model="form.tenCa" class="form-control form-control-sm mb-3" maxlength="100" placeholder="VD: Ca sáng, Ca hành chính…" data-testid="ca-ten">
        <div class="row g-2 mb-3">
          <div class="col"><label class="form-label small mb-1">Giờ bắt đầu <span class="text-danger">*</span></label>
            <input v-model="form.gioBatDau" type="time" class="form-control form-control-sm" data-testid="ca-bd"></div>
          <div class="col"><label class="form-label small mb-1">Giờ kết thúc <span class="text-danger">*</span></label>
            <input v-model="form.gioKetThuc" type="time" class="form-control form-control-sm" data-testid="ca-kt"></div>
        </div>
        <!-- #272: ca gãy — thêm khoảng 2 (VD sáng 08:00–12:00, chiều 17:00–21:00) -->
        <div class="form-check form-switch mb-2">
          <input id="ca-gay" v-model="form.caGay" class="form-check-input" type="checkbox" data-testid="ca-gay">
          <label for="ca-gay" class="form-check-label small">Ca gãy (thêm khoảng 2, nghỉ giữa ca)</label>
        </div>
        <div v-if="form.caGay" class="row g-2 mb-3">
          <div class="col"><label class="form-label small mb-1">Khoảng 2 — bắt đầu <span class="text-danger">*</span></label>
            <input v-model="form.gioBatDau2" type="time" class="form-control form-control-sm" data-testid="ca-bd2"></div>
          <div class="col"><label class="form-label small mb-1">Khoảng 2 — kết thúc <span class="text-danger">*</span></label>
            <input v-model="form.gioKetThuc2" type="time" class="form-control form-control-sm" data-testid="ca-kt2"></div>
        </div>
        <label class="form-label small mb-1">Mô tả / ghi chú</label>
        <textarea v-model="form.moTa" class="form-control form-control-sm mb-3" rows="3" maxlength="255"></textarea>
        <div class="form-check form-switch"><input id="ca-hd" v-model="form.trangThai" class="form-check-input" type="checkbox"><label for="ca-hd" class="form-check-label small">Hoạt động</label></div>
        <div class="small text-muted mt-2">Ca không qua đêm. Ca gãy: nhân viên bấm Vào / Tan ca riêng cho từng khoảng. Ca đang có lịch từ hôm nay trở đi thì không đổi giờ được.</div>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="form = null">Hủy bỏ</button>
        <button class="btn btn-primary btn-sm" :disabled="dangLuu" data-testid="ca-luu" @click="luu">{{ dangLuu ? 'Đang lưu…' : 'Lưu thông tin' }}</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.cl-head { display:flex; align-items:center; justify-content:space-between; margin-bottom:14px; }
.cl-title { margin:0; font-weight:700; }
.cl-card { border-radius:10px; overflow:hidden; }
.cl-loc-head { display:flex; justify-content:space-between; align-items:center; width:100%; border:0; background:var(--c-primary, #0D47A1); color:#fff; padding:10px 16px; font-weight:600; }
.cl-table thead th { background:var(--c-primary, #0D47A1); color:#fff; font-weight:600; white-space:nowrap; }
.cl-tt { font-size:12px; font-weight:600; padding:3px 10px; border-radius:10px; }
.cl-tt.hd { background:#E3F2E8; color:#05603A; }
.cl-tt.ngung { background:#EEF0F3; color:#6B7280; }
.cl-nut { border:1px solid #F5B301; background:#FFF8E1; color:#B7791F; border-radius:6px; width:30px; height:30px; }
</style>
