<script setup>
// M-21 — Nhân viên xử lý phiếu trả hàng.
// UC-DT-04 kiểm tra điều kiện, UC-DT-05 duyệt, UC-DT-03 xử lý; tab Sản phẩm trả về là UC-DT-06. Các bước (duyệt, xử lý, sản phẩm trả về) gắn vào
// cùng modal theo buocTiepTheo(trangThai).
import { ref, computed, onMounted } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import AppButton from '../components/ui/AppButton.vue'
import DataTable from '../components/ui/DataTable.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import AppModal from '../components/ui/AppModal.vue'
import FormField from '../components/ui/FormField.vue'
import PhieuTraHangCard from '../components/ui/PhieuTraHangCard.vue'
import { traHangApi } from '../api/traHang'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { HINH_THUC, badgeTrangThai, buocTiepTheo, tienHoanDuKien, docCsvTraHang, COT_CSV_TRA } from '../utils/traHang'
import { buildCsv } from '../utils/csv'
import { vnd } from '../utils/format'
import { boDau } from '../utils/diaChiHanhChinh'
import { taiExcel, docBangTuFile } from '../utils/xlsx'

const { notify } = useToast()

const TABS = [
  { key: null, label: 'Tất cả' },
  { key: 0, label: 'Chờ kiểm tra' },
  { key: 1, label: 'Chờ duyệt' },
  { key: 2, label: 'Hợp lệ' },
  { key: 3, label: 'Từ chối' },
  { key: 4, label: 'Hoàn tất' },
  { key: 5, label: 'Khách hủy' },   // #241
]

const columns = [
  { key: 'ma', label: 'Mã phiếu' },
  { key: 'maHoaDon', label: 'Hóa đơn' },
  { key: 'tenKhach', label: 'Khách' },
  { key: 'soDienThoai', label: 'SĐT' },
  { key: 'ngayYeuCau', label: 'Ngày yêu cầu' },
  { key: 'trangThaiText', label: 'Trạng thái' },
]

const tab = ref(null)
const rows = ref([])
// TC-BH-06-01: ô tìm kiếm (mã phiếu, mã hóa đơn, tên khách, SĐT) — lọc khi bấm "Tìm kiếm" hoặc Enter
const kwInput = ref('')
const kw = ref('')
const loc = computed(() => {
  const k = boDau(kw.value.trim())
  if (!k) return rows.value
  return rows.value.filter(r => [r.ma, r.maHoaDon, r.tenKhach, r.soDienThoai].some(v => boDau(v).includes(k)))
})
function timKiem() { kw.value = kwInput.value }
function xoaTim() { kwInput.value = ''; kw.value = '' }
const { trang, dong, batDau } = usePhanTrang(loc)
const dangTai = ref(false)

async function load() {
  dangTai.value = true
  try {
    rows.value = await traHangApi.danhSach({
      trangThai: tab.value ?? undefined,
    })
  } catch (e) {
    rows.value = []
    notify(crudErrorMessage(e), 'warning')
  } finally {
    dangTai.value = false
  }
}

function chonTab(k) { tab.value = k; load() }

// ---- #261 (TC-BH-08-01): nhập CSV yêu cầu trả hàng (mỗi mã hóa đơn một phiếu, đủ luật như khách tự gửi) ----
const fileCsv = ref(null)
const dangNhap = ref(false)
function taiMauCsv() {
  taiExcel('mau-nhap-phieu-tra.xlsx', buildCsv(
    [{ 'Mã hóa đơn': 'HD001', SKU: 'AJ1-BLK-41', 'Số lượng': 1, 'Lý do': 'Sai size', 'Ảnh bằng chứng': '/uploads/th/anh1.jpg' }],
    COT_CSV_TRA.map(c => ({ key: c, label: c }))), 'Mẫu nhập phiếu trả')
}
async function nhapCsv(ev) {
  const f = ev.target.files?.[0]; ev.target.value = ''
  if (!f) return
  if (!/\.(xlsx|csv)$/i.test(f.name)) { notify('Chỉ nhận file Excel .xlsx hoặc .csv (dùng file mẫu).', 'warning'); return }
  const { dong: ds, loi } = docCsvTraHang(await docBangTuFile(f))
  if (loi) { notify(loi, 'warning'); return }
  dangNhap.value = true
  try {
    const kq = await traHangApi.nhapCsv(ds)
    const ok = kq.filter(x => x.maPhieu); const hong = kq.filter(x => x.loi)
    const phan = [`tạo ${ok.length} phiếu${ok.length ? ' (' + ok.map(x => x.maPhieu).join(', ') + ')' : ''}`]
    if (hong.length) phan.push(`${hong.length} hóa đơn lỗi: ${hong.slice(0, 2).map(x => x.maHoaDon + ' – ' + x.loi).join('; ')}`)
    notify('Nhập Excel: ' + phan.join('; '), hong.length ? 'warning' : 'success')
    await load()
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
  finally { dangNhap.value = false }
}

// ---- UC-DT-06: sản phẩm trả về ----
const cheDo = ref('phieu')          // phieu | tra-ve
const traVe = ref([])
const traVeTab = ref(0)
const { trang: tvTrang, dong: tvDong, batDau: tvBd } = usePhanTrang(traVe)
const traVeColumns = [
  { key: 'maPhieu', label: 'Phiếu' },
  { key: 'sku', label: 'SKU' },
  { key: 'tenSanPham', label: 'Sản phẩm' },
  { key: 'soLuong', label: 'SL', align: 'end' },
  { key: 'ngayTraVe', label: 'Ngày trả về' },
  { key: 'trangThaiText', label: 'Trạng thái' },
]

async function loadTraVe() {
  try {
    traVe.value = await traHangApi.traVe({ trangThai: traVeTab.value ?? undefined })
  } catch (e) {
    traVe.value = []
    notify(crudErrorMessage(e), 'warning')
  }
}

function moCheDo(c) { cheDo.value = c; c === 'tra-ve' ? loadTraVe() : load() }

async function xuLyTraVe(row, trangThai) {
  const viec = trangThai === 1 ? `nhập lại kho ${row.soLuong} × ${row.sku}` : `trả nhà máy ${row.soLuong} × ${row.sku}`
  if (!confirm(`Xác nhận ${viec}?`)) return
  try {
    await traHangApi.xuLyTraVe(row.id, { trangThai })
    notify(`${row.sku}: đã ${trangThai === 1 ? 'nhập lại kho' : 'trả nhà máy'}`, 'success')
    await loadTraVe()
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  }
}

// ---- modal chi tiết + thao tác ----
const modalOpen = ref(false)
const chon = ref(null)
const form = ref({})
const dangLuu = ref(false)
const buoc = computed(() => (chon.value ? buocTiepTheo(chon.value.trangThai) : null))

function mo(row) {
  chon.value = row
  form.value = { datDieuKien: null, ketQua: null, hinhThuc: null, ghiChu: '' }
  modalOpen.value = true
}

async function luu() {
  dangLuu.value = true
  try {
    let kq
    if (buoc.value === 'kiem-tra') {
      if (form.value.datDieuKien === null) { notify('Chọn đạt hay không đạt điều kiện.', 'warning'); return }
      kq = await traHangApi.kiemTra(chon.value.id, form.value)
    } else if (buoc.value === 'duyet') {
      if (form.value.ketQua === null) { notify('Chọn chấp nhận hoặc từ chối.', 'warning'); return }
      if (form.value.ketQua === false && !form.value.ghiChu.trim()) { notify('Nhập lý do từ chối.', 'warning'); return }
      kq = await traHangApi.duyet(chon.value.id, form.value)
    } else if (buoc.value === 'xu-ly') {
      if (form.value.hinhThuc === null) { notify('Chọn hình thức xử lý.', 'warning'); return }
      kq = await traHangApi.xuLy(chon.value.id, form.value)
    }
    notify(`${kq.ma}: ${kq.trangThaiText}`, 'success')
    modalOpen.value = false
    await load()
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  } finally {
    dangLuu.value = false
  }
}

// UC-AD-52: bước "Đã nhận hàng trả" — khách thấy ở tiến độ; xử lý xong cũng tự ghi nhận nếu bỏ qua bước này
async function nhanHang() {
  dangLuu.value = true
  try {
    chon.value = await traHangApi.nhanHang(chon.value.id)
    notify(`${chon.value.ma}: đã nhận hàng trả`, 'success')
    await load()
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  } finally {
    dangLuu.value = false
  }
}

function d(s) { return s ? String(s).slice(0, 10) : '' }

onMounted(load)
</script>

<template>
  <AppShell>
    <PageHeader title="Phiếu trả hàng">
      <template #actions>
        <AppButton variant="outline-secondary" icon="file-earmark-arrow-down" @click="taiMauCsv" data-testid="th-mau-csv">File mẫu</AppButton>
        <AppButton variant="outline-secondary" icon="upload" :disabled="dangNhap" @click="fileCsv?.click()" data-testid="th-nhap-csv">Nhập Excel</AppButton>
        <input ref="fileCsv" type="file" accept=".xlsx,.csv" class="d-none" @change="nhapCsv" data-testid="th-file-csv">
        <AppButton variant="outline-secondary" icon="arrow-clockwise" :disabled="dangTai" @click="moCheDo(cheDo)">Làm mới</AppButton>
      </template>
    </PageHeader>

    <ul class="nav nav-tabs mb-3">
      <li class="nav-item"><a class="nav-link" :class="{ active: cheDo === 'phieu' }" href="#" @click.prevent="moCheDo('phieu')">Phiếu</a></li>
      <li class="nav-item"><a class="nav-link" :class="{ active: cheDo === 'tra-ve' }" href="#" @click.prevent="moCheDo('tra-ve')">Sản phẩm trả về</a></li>
    </ul>

    <template v-if="cheDo === 'tra-ve'">
      <div class="d-flex flex-wrap gap-1 mb-3">
        <button v-for="t in [{ k: 0, l: 'Chờ kiểm tra' }, { k: 1, l: 'Nhập lại kho' }, { k: 2, l: 'Trả nhà máy' }, { k: null, l: 'Tất cả' }]"
                :key="String(t.k)" class="btn btn-sm" :class="traVeTab === t.k ? 'btn-primary' : 'btn-outline-secondary'"
                @click="traVeTab = t.k; loadTraVe()">{{ t.l }}</button>
      </div>
      <DataTable :columns="traVeColumns" :rows="tvDong" :bat-dau="tvBd" empty-text="Không có sản phẩm trả về">
        <template #cell-ngayTraVe="{ value }">{{ d(value) }}</template>
        <template #actions="{ row }">
          <template v-if="row.trangThai === 0">
            <AppButton size="sm" icon="box-arrow-in-down" @click="xuLyTraVe(row, 1)">Nhập lại kho</AppButton>
            <AppButton size="sm" variant="outline-danger" class="ms-1" @click="xuLyTraVe(row, 2)">Trả nhà máy</AppButton>
          </template>
          <span v-else class="small text-muted">{{ row.ghiChu }}</span>
        </template>
      </DataTable>
      <PhanTrang :trang="tvTrang" :so-muc="traVe.length" :moi-trang="15" don-vi="sản phẩm" @doi="tvTrang = $event" />
    </template>

    <template v-else>
    <div class="d-flex flex-wrap gap-2 mb-2" style="max-width: 520px">
      <input v-model="kwInput" class="form-control form-control-sm flex-grow-1" placeholder="Mã phiếu, mã hóa đơn, tên khách, SĐT…"
             data-enter-rieng @keyup.enter="timKiem" data-testid="pth-tim">
      <AppButton size="sm" icon="search" @click="timKiem" data-testid="pth-nut-tim">Tìm kiếm</AppButton>
      <AppButton v-if="kw" size="sm" variant="outline-secondary" @click="xoaTim">Xóa lọc</AppButton>
    </div>
    <div class="d-flex flex-wrap gap-1 mb-3">
      <button v-for="t in TABS" :key="String(t.key)" class="btn btn-sm"
              :class="tab === t.key ? 'btn-primary' : 'btn-outline-secondary'" @click="chonTab(t.key)">{{ t.label }}</button>
    </div>

    <DataTable :columns="columns" :rows="dong" :bat-dau="batDau" empty-text="Không có phiếu nào">
      <template #cell-ma="{ value }"><b>{{ value }}</b></template>
      <template #cell-ngayYeuCau="{ value }">{{ d(value) }}</template>
      <template #cell-trangThaiText="{ row, value }"><span class="badge-soft" :class="badgeTrangThai(row.trangThai)">{{ value }}</span></template>
      <template #actions="{ row }">
        <AppButton size="sm" :variant="buocTiepTheo(row.trangThai) ? 'primary' : 'outline-secondary'" @click="mo(row)">
          {{ buocTiepTheo(row.trangThai) ? 'Xử lý' : 'Xem' }}
        </AppButton>
      </template>
    </DataTable>
    <PhanTrang :trang="trang" :so-muc="loc.length" :moi-trang="15" don-vi="phiếu" @doi="trang = $event" />
    </template>

    <AppModal v-model:open="modalOpen" :title="chon ? `Phiếu ${chon.ma}` : ''">
      <template v-if="chon">
        <PhieuTraHangCard :phieu="chon" :khach="false" class="mb-3" />
        <div class="small text-muted mb-3" v-if="chon.ngayKiemTra">
          Kiểm tra {{ d(chon.ngayKiemTra) }}: {{ chon.datDieuKien ? 'đạt điều kiện' : 'không đạt' }},
          {{ chon.trongHan ? 'trong hạn' : 'quá hạn' }}
        </div>

        <!-- UC-DT-04: kiểm tra điều kiện -->
        <template v-if="buoc === 'kiem-tra'">
          <FormField label="Kết quả kiểm tra">
            <div class="btn-group btn-group-sm">
              <button type="button" class="btn" :class="form.datDieuKien === true ? 'btn-primary' : 'btn-outline-secondary'"
                      @click="form.datDieuKien = true">Đạt điều kiện</button>
              <button type="button" class="btn" :class="form.datDieuKien === false ? 'btn-danger' : 'btn-outline-secondary'"
                      @click="form.datDieuKien = false">Không đạt</button>
            </div>
          </FormField>
          <FormField label="Ghi chú kiểm tra">
            <textarea rows="2" class="form-control" maxlength="255" v-model="form.ghiChu"
                      placeholder="Tình trạng sản phẩm, lỗi phát hiện..."></textarea>
          </FormField>
          <div class="small text-muted">Hệ thống tự tính "trong hạn" theo ngày khách gửi yêu cầu.</div>
        </template>

        <!-- UC-AD-52: phiếu trả hàng đã duyệt — ghi nhận đã nhận hàng khách gửi trả -->
        <div v-if="buoc === 'xu-ly'" class="d-flex align-items-center gap-2 mb-2 small">
          <template v-if="chon.ngayNhanHangTra"><i class="bi bi-box-seam text-success"></i> Đã nhận hàng trả {{ d(chon.ngayNhanHangTra) }}</template>
          <template v-else>
            <span class="text-muted">Chưa nhận được hàng khách gửi trả.</span>
            <AppButton size="sm" variant="outline-primary" icon="box-seam" :disabled="dangLuu" @click="nhanHang">Đã nhận hàng trả</AppButton>
          </template>
        </div>

        <!-- UC-DT-03: xử lý -->
        <template v-if="buoc === 'xu-ly'">
          <FormField label="Hình thức xử lý">
            <div class="d-grid gap-1">
              <label v-for="h in HINH_THUC" :key="h.value" class="border rounded px-2 py-1 small"
                     :class="{ 'border-primary': form.hinhThuc === h.value }" style="cursor:pointer">
                <input type="radio" class="form-check-input me-1" :value="h.value" v-model="form.hinhThuc">
                <b>{{ h.label }}</b> — <span class="text-muted">{{ h.moTa }}</span>
              </label>
            </div>
          </FormField>
          <div v-if="form.hinhThuc === 2" class="small mb-2">Số tiền hoàn: <b>{{ vnd(tienHoanDuKien(chon)) }}</b></div>
          <FormField label="Ghi chú xử lý">
            <textarea rows="2" class="form-control" maxlength="255" v-model="form.ghiChu"></textarea>
          </FormField>
        </template>

        <!-- UC-DT-05: duyệt -->
        <template v-if="buoc === 'duyet'">
          <div v-if="!chon.datDieuKien || !chon.trongHan" class="alert alert-warning py-1 px-2 small">
            Sản phẩm {{ !chon.datDieuKien ? 'không đạt điều kiện' : 'đã quá hạn' }} — chỉ có thể từ chối.
          </div>
          <FormField label="Kết quả duyệt">
            <div class="btn-group btn-group-sm">
              <button type="button" class="btn" :disabled="!chon.datDieuKien || !chon.trongHan"
                      :class="form.ketQua === true ? 'btn-primary' : 'btn-outline-secondary'" @click="form.ketQua = true">Chấp nhận</button>
              <button type="button" class="btn" :class="form.ketQua === false ? 'btn-danger' : 'btn-outline-secondary'"
                      @click="form.ketQua = false">Từ chối</button>
            </div>
          </FormField>
          <FormField :label="form.ketQua === false ? 'Lý do từ chối (khách sẽ thấy)' : 'Ghi chú duyệt'">
            <textarea rows="2" class="form-control" maxlength="255" v-model="form.ghiChu"></textarea>
          </FormField>
        </template>
      </template>
      <template #footer>
        <AppButton variant="secondary" @click="modalOpen = false">Đóng</AppButton>
        <AppButton v-if="buoc" :disabled="dangLuu" @click="luu">Lưu</AppButton>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.badge-soft { font-weight:600; font-size:11px; padding:4px 8px; border-radius:999px; white-space:nowrap; }
.b-wait { background:#FFF4E0; color:#9A6700; } .b-done { background:#E6F4EA; color:#157347; }
.b-fail { background:#FDECEA; color:#B42318; } .b-exp { background:#eceff3; color:#556; }
</style>
