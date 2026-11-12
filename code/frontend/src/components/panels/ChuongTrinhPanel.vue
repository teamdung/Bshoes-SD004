<script setup>
// Chương trình giảm giá theo sản phẩm (UC-AD-25) — tab ở màn Khuyến mãi (M-14).
// Trái: danh sách + form tạo/sửa chương trình. Phải: biến thể đã gán (giá gốc → giá sau
// giảm, suất đã bán / giới hạn) và ô gán thêm biến thể.
import ONhapTien from '../ui/ONhapTien.vue'
import { ref, computed, onMounted } from 'vue'
import { chuongTrinhGiamGiaApi as api } from '../../api/chuongTrinhGiamGia'
import { hoaDonApi } from '../../api/hoaDon'
import { useToast } from '../../composables/useToast'
import { vnd } from '../../utils/format'
import { toLocalInput, fromLocalInput, mucGiam } from '../../utils/chuongTrinh'

const { notify } = useToast()
const ds = ref([])
const chon = ref(null)          // chương trình đang xem (có bienThes)
const form = ref(blank())
const bienTheOptions = ref([])
const ganForm = ref({ idSanPhamChiTiet: '', gioiHan: '' })
const kw = ref('')

function blank() {
  return { id: null, ma: '', ten: '', loai: 0, giaTri: 10, giamToiDa: '', donToiThieu: '', soLuong: '', batDau: '', ketThuc: '', trangThai: true }
}
const loi = (e, fb) => notify(e?.response?.data?.message || fb, 'warning')

const dsLoc = computed(() => {
  const k = kw.value.trim().toLowerCase()
  return ds.value.filter(c => !k || (c.ma || '').toLowerCase().includes(k) || (c.ten || '').toLowerCase().includes(k))
})
const chuaGan = computed(() => {
  const da = new Set((chon.value?.bienThes || []).map(b => b.idSanPhamChiTiet))
  return bienTheOptions.value.filter(o => !da.has(o.id))
})

async function load() {
  try { ds.value = await api.findAll() } catch (e) { loi(e, 'Không tải được chương trình giảm giá'); ds.value = [] }
}
async function xem(c) {
  try {
    chon.value = await api.findById(c.id)
    form.value = { ...blank(), ...chon.value, batDau: toLocalInput(chon.value.batDau), ketThuc: toLocalInput(chon.value.ketThuc),
      giamToiDa: chon.value.giamToiDa ?? '', donToiThieu: chon.value.donToiThieu ?? '', soLuong: chon.value.soLuong ?? '' }
  } catch (e) { loi(e, 'Không mở được chương trình') }
}
function moi() { chon.value = null; form.value = blank() }

async function luu() {
  const f = form.value
  const body = {
    ma: f.ma, ten: f.ten, loai: Number(f.loai), giaTri: Number(f.giaTri),
    giamToiDa: f.giamToiDa === '' ? null : Number(f.giamToiDa),
    donToiThieu: f.donToiThieu === '' ? null : Number(f.donToiThieu),
    soLuong: f.soLuong === '' ? null : Number(f.soLuong),
    batDau: fromLocalInput(f.batDau), ketThuc: fromLocalInput(f.ketThuc), trangThai: !!f.trangThai,
  }
  try {
    const kq = f.id ? await api.update(f.id, body) : await api.create(body)
    notify(f.id ? 'Đã cập nhật chương trình' : 'Đã tạo chương trình', 'success')
    await load()
    await xem(kq)
  } catch (e) { loi(e, 'Không lưu được chương trình') }
}
async function xoa() {
  if (!chon.value || !confirm(`Xóa chương trình ${chon.value.ma}? Hóa đơn đã bán giữ nguyên giá.`)) return
  try { await api.remove(chon.value.id); notify('Đã xóa chương trình', 'success'); moi(); await load() }
  catch (e) { loi(e, 'Không xóa được chương trình') }
}
async function ganBienThe() {
  const id = Number(ganForm.value.idSanPhamChiTiet)
  if (!chon.value || !id) return
  const gh = ganForm.value.gioiHan === '' ? null : Number(ganForm.value.gioiHan)
  try {
    chon.value = await api.ganBienThe(chon.value.id, id, gh)
    ganForm.value = { idSanPhamChiTiet: '', gioiHan: '' }
    notify('Đã gán biến thể', 'success')
    await load()
  } catch (e) { loi(e, 'Không gán được biến thể') }
}
async function boBienThe(b) {
  if (!confirm(`Bỏ ${b.sku} khỏi chương trình?`)) return
  try { chon.value = await api.boBienThe(b.id); await load() } catch (e) { loi(e, 'Không bỏ được biến thể') }
}

onMounted(async () => {
  await load()
  try {
    const rows = await hoaDonApi.posProducts()
    bienTheOptions.value = rows.map(p => ({ id: p.id, nhan: `${p.ma} — ${p.ten} (${p.mau}/${p.size}) — ${vnd(p.giaGoc ?? p.gia)}` }))
  } catch { bienTheOptions.value = [] }
})
</script>

<template>
  <div class="ct-grid">
    <!-- danh sách + form -->
    <div class="card"><div class="card-body">
      <div class="d-flex gap-2 mb-2">
        <input class="form-control form-control-sm" v-model="kw" placeholder="Tìm mã / tên chương trình...">
        <button class="btn btn-sm btn-primary text-nowrap" @click="moi"><i class="bi bi-plus-lg"></i> Mới</button>
      </div>
      <div class="list-group mb-3" style="max-height:240px;overflow:auto">
        <button v-for="c in dsLoc" :key="c.id" class="list-group-item list-group-item-action py-2"
                :class="{ active: chon && chon.id === c.id }" @click="xem(c)">
          <div class="d-flex justify-content-between">
            <span class="fw-semibold">{{ c.ma }}</span>
            <span class="badge" :class="c.dangHieuLuc ? 'text-bg-success' : 'text-bg-secondary'">{{ c.dangHieuLuc ? 'Đang chạy' : 'Không chạy' }}</span>
          </div>
          <div class="small">{{ c.ten }} · {{ mucGiam(c, vnd) }} · {{ c.soBienThe }} biến thể</div>
        </button>
        <div v-if="!dsLoc.length" class="text-muted small p-2">Chưa có chương trình</div>
      </div>

      <h6 class="fw-bold">{{ form.id ? 'Sửa ' + form.ma : 'Chương trình mới' }}</h6>
      <div class="row g-2 small">
        <div class="col-4"><label class="form-label mb-0">Mã</label><input class="form-control form-control-sm" v-model="form.ma" maxlength="20"></div>
        <div class="col-8"><label class="form-label mb-0">Tên</label><input class="form-control form-control-sm" v-model="form.ten"></div>
        <div class="col-4"><label class="form-label mb-0">Loại</label>
          <select class="form-select form-select-sm" v-model.number="form.loai"><option :value="0">Giảm %</option><option :value="1">Giảm tiền</option></select></div>
        <div class="col-4"><label class="form-label mb-0">Giá trị</label><input v-if="form.loai === 0" type="number" min="0" class="form-control form-control-sm" v-model="form.giaTri"><ONhapTien v-else class="form-control form-control-sm" v-model="form.giaTri" /></div>
        <div class="col-4"><label class="form-label mb-0">Giảm tối đa</label><ONhapTien class="form-control form-control-sm" v-model="form.giamToiDa" :disabled="form.loai !== 0" placeholder="Không giới hạn" /></div>
        <div class="col-6"><label class="form-label mb-0">Bắt đầu</label><input type="datetime-local" class="form-control form-control-sm" v-model="form.batDau"></div>
        <div class="col-6"><label class="form-label mb-0">Kết thúc</label><input type="datetime-local" class="form-control form-control-sm" v-model="form.ketThuc"></div>
        <div class="col-12 form-check ms-2"><input id="ct-tt" type="checkbox" class="form-check-input" v-model="form.trangThai"><label for="ct-tt" class="form-check-label">Bật chương trình</label></div>
      </div>
      <div class="d-flex gap-2 mt-2">
        <button class="btn btn-sm btn-primary flex-fill" @click="luu"><i class="bi bi-save"></i> Lưu</button>
        <button v-if="form.id" class="btn btn-sm btn-outline-danger" @click="xoa"><i class="bi bi-trash"></i></button>
      </div>
    </div></div>

    <!-- biến thể đã gán -->
    <div class="card"><div class="card-body">
      <div v-if="!chon" class="text-muted text-center py-5"><i class="bi bi-tags fs-1 d-block mb-2 opacity-50"></i>Chọn hoặc tạo chương trình để gán biến thể</div>
      <template v-else>
        <h6 class="fw-bold mb-1">{{ chon.ten }} <span class="text-muted small">({{ mucGiam(chon, vnd) }})</span></h6>
        <div class="small text-muted mb-2">Giá bán dùng giá sau giảm khi chương trình đang chạy và biến thể còn suất.</div>
        <div class="d-flex gap-2 mb-2">
          <select class="form-select form-select-sm" v-model="ganForm.idSanPhamChiTiet">
            <option value="">— Chọn biến thể để gán —</option>
            <option v-for="o in chuaGan" :key="o.id" :value="o.id">{{ o.nhan }}</option>
          </select>
          <input type="number" min="0" class="form-control form-control-sm" style="width:120px" v-model="ganForm.gioiHan" placeholder="Giới hạn suất">
          <button class="btn btn-sm btn-primary text-nowrap" :disabled="!ganForm.idSanPhamChiTiet" @click="ganBienThe">Gán</button>
        </div>
        <table class="table table-sm align-middle mb-0">
          <thead><tr class="small"><th class="text-center">STT</th><th>SKU</th><th>Sản phẩm</th><th class="text-end">Giá gốc</th><th class="text-end">Sau giảm</th><th class="text-end">Đã bán / suất</th><th></th></tr></thead>
          <tbody>
            <tr v-for="(b, i) in chon.bienThes" :key="b.id">
              <td class="text-center">{{ i + 1 }}</td><td class="small">{{ b.sku }}</td><td>{{ b.ten }}</td>
              <td class="text-end text-muted text-decoration-line-through">{{ vnd(b.giaGoc) }}</td>
              <td class="text-end fw-semibold text-success">{{ vnd(b.giaSauGiam) }}</td>
              <td class="text-end">{{ b.soLuongDaBan }} / {{ b.gioiHanSoLuong ?? '∞' }}</td>
              <td class="text-end"><button class="btn btn-sm btn-outline-danger py-0 px-2" title="Bỏ khỏi chương trình" @click="boBienThe(b)"><i class="bi bi-x-lg"></i></button></td>
            </tr>
            <tr v-if="!(chon.bienThes || []).length"><td colspan="7" class="text-center text-muted py-3">Chưa gán biến thể nào</td></tr>
          </tbody>
        </table>
      </template>
    </div></div>
  </div>
</template>

<style scoped>
.ct-grid { display: grid; grid-template-columns: 380px minmax(0, 1fr); gap: 16px; align-items: start; }
@media (max-width: 992px) { .ct-grid { grid-template-columns: 1fr; } }
</style>
