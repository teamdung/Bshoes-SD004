<script setup>
import ONhapTien from '../components/ui/ONhapTien.vue'
import { ref } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import AppButton from '../components/ui/AppButton.vue'
import SearchBar from '../components/ui/SearchBar.vue'
import DataTable from '../components/ui/DataTable.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import AppModal from '../components/ui/AppModal.vue'
import ConfirmDialog from '../components/ui/ConfirmDialog.vue'
import FormField from '../components/ui/FormField.vue'
import AppSelect from '../components/ui/AppSelect.vue'
import StatusBadge from '../components/ui/StatusBadge.vue'
import ChuongTrinhPanel from '../components/panels/ChuongTrinhPanel.vue'
import { usePhieuGiamGia } from '../composables/usePhieuGiamGia'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { vnd } from '../utils/format'
import { ngayInput, ngayHienThi, loiPhieu } from '../utils/phieuGiamGia'

const { keyword, filtered, add, update, remove, load, isDemo } = usePhieuGiamGia()
const { trang, dong, batDau } = usePhanTrang(filtered)
const { notify } = useToast()
// Tab: phiếu giảm giá (theo hóa đơn) | chương trình giảm giá (theo sản phẩm, UC-AD-25)
const tab = ref('phieu')

const columns = [
  { key: 'ma', label: 'Mã' },
  { key: 'ten', label: 'Tên' },
  { key: 'loai', label: 'Loại' },
  { key: 'giaTri', label: 'Giá trị', align: 'end' },
  { key: 'donToiThieu', label: 'Đơn tối thiểu', align: 'end' },
  { key: 'soLuong', label: 'SL', align: 'end' },
  { key: 'batDau', label: 'Bắt đầu' },
  { key: 'ketThuc', label: 'Kết thúc' },
  { key: 'trangThai', label: 'Trạng thái' }
]

const loaiOptions = [
  { value: 0, label: 'Phần trăm' },
  { value: 1, label: 'Số tiền' },
  { value: 2, label: 'Miễn phí vận chuyển' }   // UC-AD-54: giảm vào phí ship, tối đa "giá trị"
]

function blankForm() {
  return { id: null, ma: '', ten: '', loai: 0, giaTri: 0, donToiThieu: 0, giamToiDa: 0, soLuong: 0, batDau: '', ketThuc: '', trangThai: true }
}

const modalOpen = ref(false)
const form = ref(blankForm())
const confirmOpen = ref(false)
const target = ref(null)

function openCreate() {
  form.value = blankForm()
  modalOpen.value = true
}

function openEdit(row) {
  const f = JSON.parse(JSON.stringify(row))
  form.value = { ...f, batDau: ngayInput(f.batDau), ketThuc: ngayInput(f.ketThuc) }
  modalOpen.value = true
}

async function save() {
  const loi = loiPhieu(form.value)
  if (loi) { notify(loi, 'warning'); return }
  try {
    if (form.value.id) {
      await update(form.value)
    } else {
      await add(form.value)
    }
    modalOpen.value = false
    notify('Đã lưu', 'success')
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  }
}

function askDelete(row) {
  target.value = row
  confirmOpen.value = true
}

async function doDelete() {
  try {
    await remove(target.value.id)
    confirmOpen.value = false
    notify('Đã xoá', 'success')
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  }
}
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="danh sách phiếu giảm giá" @retry="load" />
    <PageHeader title="Khuyến mãi">
      <template #actions>
        <AppButton v-if="tab === 'phieu'" icon="plus-lg" @click="openCreate">Thêm phiếu</AppButton>
      </template>
    </PageHeader>

    <ul class="nav nav-tabs mb-3">
      <li class="nav-item"><a href="#" class="nav-link" :class="{ active: tab === 'phieu' }" @click.prevent="tab = 'phieu'">Phiếu giảm giá</a></li>
      <li class="nav-item"><a href="#" class="nav-link" :class="{ active: tab === 'chuongtrinh' }" @click.prevent="tab = 'chuongtrinh'">Chương trình giảm giá</a></li>
    </ul>

    <ChuongTrinhPanel v-if="tab === 'chuongtrinh'" />

    <template v-else>
    <SearchBar v-model="keyword" class="mb-3" placeholder="Tìm theo mã / tên..." />

    <DataTable :columns="columns" :rows="dong" :bat-dau="batDau">
      <template #cell-loai="{ value }">{{ value === 0 ? '%' : value === 2 ? 'Freeship' : 'Tiền' }}</template>
      <template #cell-giaTri="{ row }">{{ row.loai === 0 ? row.giaTri + '%' : vnd(row.giaTri) }}</template>
      <template #cell-donToiThieu="{ value }">{{ vnd(value) }}</template>
      <template #cell-batDau="{ value }">{{ ngayHienThi(value) }}</template>
      <template #cell-ketThuc="{ value }">{{ ngayHienThi(value) }}</template>
      <template #cell-trangThai="{ value }"><StatusBadge :active="value" /></template>
      <template #actions="{ row }">
        <AppButton size="sm" variant="outline-secondary" icon="pencil" @click="openEdit(row)">Sửa</AppButton>
        <AppButton size="sm" variant="outline-danger" icon="trash" class="ms-1" @click="askDelete(row)">Xoá</AppButton>
      </template>
    </DataTable>
    <PhanTrang :trang="trang" :so-muc="filtered.length" :moi-trang="15" don-vi="phiếu" @doi="trang = $event" />
    </template>

    <AppModal v-model:open="modalOpen" :title="form.id ? 'Sửa phiếu giảm giá' : 'Thêm phiếu giảm giá'">
      <FormField label="Tên"><input class="form-control" v-model="form.ten"></FormField>
      <FormField label="Loại"><AppSelect v-model.number="form.loai" :options="loaiOptions" /></FormField>
      <div class="row">
        <div class="col"><FormField label="Giá trị giảm"><input v-if="form.loai === 0" type="number" class="form-control" v-model.number="form.giaTri"><ONhapTien v-else class="form-control" v-model="form.giaTri" /></FormField></div>
        <div class="col"><FormField label="Số lượng"><input type="number" class="form-control" v-model.number="form.soLuong"></FormField></div>
      </div>
      <div class="row">
        <div class="col"><FormField label="Đơn tối thiểu"><ONhapTien class="form-control" v-model="form.donToiThieu" /></FormField></div>
        <div class="col"><FormField label="Giảm tối đa"><ONhapTien class="form-control" v-model="form.giamToiDa" /></FormField></div>
      </div>
      <div class="row">
        <div class="col"><FormField label="Bắt đầu"><input type="date" class="form-control" v-model="form.batDau"></FormField></div>
        <div class="col"><FormField label="Kết thúc"><input type="date" class="form-control" v-model="form.ketThuc"></FormField></div>
      </div>
      <div class="form-check">
        <input class="form-check-input" type="checkbox" v-model="form.trangThai" id="pgg-trangthai">
        <label class="form-check-label" for="pgg-trangthai">Hoạt động</label>
      </div>
      <template #footer>
        <AppButton variant="secondary" @click="modalOpen = false">Huỷ</AppButton>
        <AppButton @click="save">Lưu</AppButton>
      </template>
    </AppModal>

    <ConfirmDialog v-model:open="confirmOpen" :message="`Xoá phiếu ${target?.ma}?`" @confirm="doDelete" />
  </AppShell>
</template>
