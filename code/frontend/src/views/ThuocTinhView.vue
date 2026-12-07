<script setup>
// #168: một trang cho mỗi loại thuộc tính (Danh mục, Thương hiệu, Kích cỡ, …) — mở từ mục "Thuộc tính" trên menu trái.
// Tìm kiếm + Tải Excel + "Thêm …"; bảng STT / Mã / Tên / Trạng thái / Hành động (sửa + công tắc bật / tắt);
// thêm / sửa bằng hộp thoại; Nhập CSV (#261); không có xóa (ngừng hoạt động bằng công tắc). Mã do server tự sinh.
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import AppModal from '../components/ui/AppModal.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { catalogApi } from '../api/catalog'
import { LOAI_THUOC_TINH, SO_DONG_TUY_CHON, loaiTheoSlug, locThuocTinh, csvThuocTinh, docCsvThuocTinh } from '../utils/thuocTinh'
import { parseCsv } from '../utils/csv'

const route = useRoute()
const { notify } = useToast()
const loai = computed(() => loaiTheoSlug(route.params.loai) || LOAI_THUOC_TINH[0])
const api = computed(() => catalogApi(loai.value.api))

const ds = ref([])
const dangTai = ref(false)
const tuKhoa = ref('')
const soDong = ref(15)
const loc = computed(() => locThuocTinh(ds.value, tuKhoa.value))
const { trang, dong, batDau } = usePhanTrang(loc, soDong)

async function tai() {
  dangTai.value = true
  try { ds.value = await api.value.findAll() } catch (e) { ds.value = []; notify(crudErrorMessage(e), 'warning') }
  finally { dangTai.value = false }
}

// ---- thêm / sửa ----
const moForm = ref(false)
const form = ref({})
const dangLuu = ref(false)
function moThem() { form.value = { id: null, ma: '', ten: '', moTa: '', trangThai: true }; moForm.value = true }
function moSua(r) { form.value = { id: r.id, ma: r.ma, ten: r.ten, moTa: r.moTa || '', trangThai: r.trangThai !== false }; moForm.value = true }
function payload(r) {
  const p = { id: r.id, ten: (r.ten || '').trim(), trangThai: r.trangThai }
  if (loai.value.moTa) p.moTa = r.moTa || ''
  return p   // không gửi mã: server tự sinh
}
async function luu() {
  if (!(form.value.ten || '').trim()) { notify(`Nhập tên ${loai.value.label.toLowerCase()}`, 'warning'); return }
  dangLuu.value = true
  try {
    if (form.value.id) await api.value.update(payload(form.value))
    else await api.value.create(payload({ ...form.value, id: null }))
    notify(form.value.id ? `Đã cập nhật ${loai.value.label.toLowerCase()}` : `Đã thêm ${loai.value.label.toLowerCase()}`, 'success')
    moForm.value = false
    await tai()
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
  finally { dangLuu.value = false }
}

// ---- công tắc trạng thái ----
async function doiTrangThai(r) {
  const moi = r.trangThai === false
  try {
    await api.value.update(payload({ ...r, trangThai: moi }))
    r.trangThai = moi
    notify(`${r.ten}: ${moi ? 'Hoạt động' : 'Ngừng hoạt động'}`, 'success')
  } catch (e) { notify(crudErrorMessage(e), 'warning'); await tai() }
}

// đổi trang con (cùng component) → tải lại, xóa ô tìm; đặt sau khai báo moForm (watch chạy ngay)
watch(() => loai.value.slug, () => { tuKhoa.value = ''; moForm.value = false; tai() }, { immediate: true })

function taiExcel() {
  const blob = new Blob([csvThuocTinh(loc.value, loai.value)], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob); a.download = `${loai.value.slug}.csv`; a.click(); URL.revokeObjectURL(a.href)
}

// ---- #261: nhập CSV (cùng mẫu file Tải Excel); tên đã có thì bỏ qua ----
const fileCsv = ref(null)
const dangNhap = ref(false)
async function nhapCsv(ev) {
  const f = ev.target.files?.[0]; ev.target.value = ''
  if (!f) return
  if (!/.csv$/i.test(f.name)) { notify('Chỉ nhận file .csv (dùng mẫu từ nút Tải Excel).', 'warning'); return }
  dangNhap.value = true
  try {
    await tai()
    const { them, boQua, loi } = docCsvThuocTinh(parseCsv(await f.text()), loai.value, ds.value)
    if (loi) { notify(loi, 'warning'); return }
    let ok = 0; const hong = []
    for (const p of them) {
      try { await api.value.create(payload(p)); ok++ } catch (e) { hong.push(`${p.ten}: ${crudErrorMessage(e)}`) }
    }
    await tai()
    notify(`Nhập CSV: thêm ${ok}, bỏ qua ${boQua} dòng trùng / trống${hong.length ? `, lỗi ${hong.length} (${hong.slice(0, 2).join('; ')})` : ''}`, hong.length ? 'warning' : 'success')
  } finally { dangNhap.value = false }
}
</script>

<template>
  <AppShell>
  <div class="tt-page">
    <h5 class="tt-title">Quản lý Sản phẩm / {{ loai.label }}</h5>

    <div class="tt-card mb-3">
      <label class="form-label small mb-1" for="tt-tim">Tìm kiếm</label>
      <div class="d-flex gap-2 flex-wrap">
        <input id="tt-tim" class="form-control flex-grow-1" style="min-width:220px;flex-basis:0" v-model="tuKhoa"
               :placeholder="`Tìm kiếm ${loai.label.toLowerCase()}...`" data-testid="tt-tim">
        <button class="btn btn-outline-secondary" @click="taiExcel" data-testid="tt-excel"><i class="bi bi-download"></i> Tải Excel</button>
        <button class="btn btn-outline-secondary" :disabled="dangNhap" @click="fileCsv?.click()" data-testid="tt-nhap-csv"><i class="bi bi-upload"></i> Nhập CSV</button>
        <input ref="fileCsv" type="file" accept=".csv,text/csv" class="d-none" @change="nhapCsv" data-testid="tt-file-csv">
        <button class="btn btn-primary" @click="moThem" data-testid="tt-them"><i class="bi bi-plus-lg"></i> Thêm {{ loai.label.toLowerCase() }}</button>
      </div>
    </div>

    <div class="tt-card">
      <div class="table-responsive">
        <table class="table align-middle mb-0 tt-table" data-testid="tt-bang">
          <thead><tr>
            <th style="width:80px">STT</th><th>Mã</th><th>{{ loai.label }}</th><th v-if="loai.moTa">Mô tả</th>
            <th>Trạng thái</th><th style="width:150px">Hành động</th>
          </tr></thead>
          <tbody>
            <tr v-for="(r, i) in dong" :key="r.id">
              <td>{{ batDau + i + 1 }}</td>
              <td>{{ r.ma }}</td>
              <td class="fw-semibold">{{ r.ten }}</td>
              <td v-if="loai.moTa" class="text-muted small tt-mota">{{ r.moTa }}</td>
              <td><span class="tt-tt" :class="r.trangThai !== false ? 'on' : 'off'">{{ r.trangThai !== false ? 'Hoạt động' : 'Ngừng hoạt động' }}</span></td>
              <td>
                <div class="d-inline-flex align-items-center gap-3">
                  <button class="tt-sua" title="Sửa" @click="moSua(r)" data-testid="tt-sua"><i class="bi bi-pencil-square"></i></button>
                  <div class="form-check form-switch m-0">
                    <input class="form-check-input tt-switch" type="checkbox" role="switch" :checked="r.trangThai !== false"
                           :title="r.trangThai !== false ? 'Tắt (ngừng hoạt động)' : 'Bật (hoạt động)'" @change="doiTrangThai(r)" data-testid="tt-switch">
                  </div>
                </div>
              </td>
            </tr>
            <tr v-if="!dangTai && loc.length === 0"><td :colspan="loai.moTa ? 6 : 5" class="text-center text-muted py-4">Chưa có dữ liệu</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="loc.length" :moi-trang="soDong" :don-vi="loai.label.toLowerCase()" @doi="trang = $event" />
        <select class="form-select form-select-sm tt-so-dong" v-model.number="soDong" aria-label="Số bản ghi / trang" data-testid="tt-so-dong">
          <option v-for="n in SO_DONG_TUY_CHON" :key="n" :value="n">{{ n }} bản ghi / trang</option>
        </select>
      </div>
    </div>

    <AppModal v-model:open="moForm" :title="form.id ? `Sửa ${loai.label.toLowerCase()}` : `Thêm ${loai.label.toLowerCase()}`">
      <div class="mb-3">
        <label class="form-label">Mã</label>
        <p class="tt-ma" :class="{ 'chua-co': !form.ma }">{{ form.ma || 'Tự sinh khi lưu' }}</p>
      </div>
      <div class="mb-3">
        <label class="form-label" for="tt-ten">{{ loai.label }} *</label>
        <input id="tt-ten" class="form-control" v-model="form.ten" maxlength="100" data-enter-rieng @keyup.enter="luu" data-testid="tt-ten">
      </div>
      <div v-if="loai.moTa" class="mb-3">
        <label class="form-label" for="tt-mo-ta">Mô tả</label>
        <textarea id="tt-mo-ta" class="form-control" rows="3" maxlength="300" v-model="form.moTa"></textarea>
      </div>
      <div class="form-check form-switch">
        <input id="tt-hd" class="form-check-input" type="checkbox" role="switch" v-model="form.trangThai">
        <label class="form-check-label" for="tt-hd">{{ form.trangThai ? 'Hoạt động' : 'Ngừng hoạt động' }}</label>
      </div>
      <template #footer>
        <button class="btn btn-outline-secondary" @click="moForm = false">Hủy</button>
        <button class="btn btn-primary" :disabled="dangLuu" @click="luu" data-testid="tt-luu">{{ form.id ? 'Lưu' : 'Thêm' }}</button>
      </template>
    </AppModal>
  </div>
  </AppShell>
</template>

<style scoped>
.tt-title { font-weight: 700; margin-bottom: 16px; color: var(--c-text); }
.tt-card { background: #fff; border: 1px solid var(--c-border); border-radius: var(--radius); padding: 16px; }
.tt-table thead th { background: #1F2933; color: #fff; font-weight: 600; font-size: 13px; text-align: center; padding: 12px 8px; white-space: nowrap; }
.tt-table tbody td { text-align: center; font-size: 13.5px; padding: 12px 8px; }
.tt-table td.tt-mota { max-width: 280px; text-align: left; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.tt-tt { display: inline-block; font-size: 11.5px; font-weight: 600; padding: 3px 10px; border-radius: 6px; }
.tt-tt.on { background: #DCFCE7; color: #15803D; }
.tt-tt.off { background: #F1F5F9; color: #64748B; }
.tt-sua { width: 30px; height: 30px; border: 1px solid #F5B301; background: #FFFBEB; color: #B7791F; border-radius: 6px; display: inline-flex; align-items: center; justify-content: center; }
.tt-sua:hover { background: #FEF3C7; }
.tt-switch { width: 2.6em; height: 1.35em; cursor: pointer; }
.tt-so-dong { width: auto; margin-top: 18px; }
.tt-ma { margin: 0; font-weight: 600; letter-spacing: .3px; }
.tt-ma.chua-co { font-weight: 400; font-style: italic; opacity: .7; }
</style>
