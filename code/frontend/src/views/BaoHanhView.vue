<script setup>
// M-13 Bảo hành (UC-AD-24). CSDL mới bỏ bảng bao_hanh: phiếu bảo hành là phieu_tra_hang
// loại 1. Màn này tiếp nhận bảo hành tại quầy, tra cứu và in phiếu; kiểm tra / duyệt /
// xử lý làm ở màn Trả hàng (M-21).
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
import { baoHanhApi } from '../api/baoHanh'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { badgeTrangThai, dungYeuCau, loiTraCuu } from '../utils/traHang'
import { printHtml } from '../utils/receipt'
import { buildWarrantyHtml } from '../utils/warranty'

const { notify } = useToast()

const TABS = [
  { key: null, label: 'Tất cả' },
  { key: 0, label: 'Chờ kiểm tra' },
  { key: 1, label: 'Chờ duyệt' },
  { key: 2, label: 'Hợp lệ' },
  { key: 3, label: 'Từ chối' },
  { key: 4, label: 'Hoàn tất' },
]
const columns = [
  { key: 'ma', label: 'Mã phiếu' },
  { key: 'maHoaDon', label: 'Hóa đơn' },
  { key: 'tenKhach', label: 'Khách' },
  { key: 'soDienThoai', label: 'SĐT' },
  { key: 'sanPham', label: 'Sản phẩm' },
  { key: 'ngayYeuCau', label: 'Tiếp nhận' },
  { key: 'trangThaiText', label: 'Trạng thái' },
]

const tab = ref(null)
const kw = ref('')
const rows = ref([])

async function load() {
  try {
    rows.value = await baoHanhApi.danhSach(tab.value ?? undefined)
  } catch (e) {
    rows.value = []
    notify(crudErrorMessage(e), 'warning')
  }
}

const hienThi = computed(() => {
  const k = kw.value.trim().toLowerCase()
  if (!k) return rows.value
  return rows.value.filter(r => [r.ma, r.maHoaDon, r.soDienThoai, r.tenKhach, ...(r.dong || []).map(l => l.sku)]
    .some(v => String(v || '').toLowerCase().includes(k)))
})
const { trang, dong, batDau } = usePhanTrang(hienThi)

// ---- xem / in ----
const xemOpen = ref(false)
const chon = ref(null)
function xem(row) { chon.value = row; xemOpen.value = true }
function inPhieu(p) {
  if (!printHtml(buildWarrantyHtml(p))) notify('Không thể in phiếu bảo hành', 'warning')
}

// ---- tiếp nhận tại quầy ----
const nhanOpen = ref(false)
const tim = ref({ ma: '', sdt: '' })
const hoaDon = ref(null)
const chonDong = ref({})
const loi = ref('')
const dangGui = ref(false)

function moTiepNhan() {
  tim.value = { ma: '', sdt: '' }
  hoaDon.value = null
  loi.value = ''
  nhanOpen.value = true
}

async function traCuu() {
  loi.value = loiTraCuu(tim.value.ma, tim.value.sdt)
  if (loi.value) return
  try {
    hoaDon.value = await baoHanhApi.traCuuHoaDon(tim.value.ma.trim(), tim.value.sdt.trim())
    chonDong.value = Object.fromEntries(hoaDon.value.dong.map(d => [d.idHoaDonChiTiet, { chon: false, soLuong: 1, lyDo: '' }]))
  } catch (e) {
    hoaDon.value = null
    loi.value = crudErrorMessage(e)
  }
}

async function tiepNhan() {
  const r = dungYeuCau({ maHoaDon: hoaDon.value.ma, soDienThoai: tim.value.sdt, loaiPhieu: 1, dong: hoaDon.value.dong, chon: chonDong.value })
  if (!r.ok) { loi.value = r.message; return }
  dangGui.value = true
  try {
    const p = await baoHanhApi.tiepNhan(r.req)
    nhanOpen.value = false
    notify(`Đã tiếp nhận ${p.ma}`, 'success')
    await load()
    xem(p)
  } catch (e) {
    loi.value = crudErrorMessage(e)
  } finally {
    dangGui.value = false
  }
}

function d(s) { return s ? String(s).slice(0, 10) : '' }

onMounted(load)
</script>

<template>
  <AppShell>
    <PageHeader title="Bảo hành">
      <template #actions>
        <router-link to="/tra-hang" class="btn btn-outline-secondary btn-sm align-self-center">Xử lý ở màn Trả hàng →</router-link>
        <AppButton icon="plus-lg" @click="moTiepNhan">Tiếp nhận bảo hành</AppButton>
      </template>
    </PageHeader>

    <div class="d-flex flex-wrap gap-2 mb-3 align-items-center">
      <button v-for="t in TABS" :key="String(t.key)" class="btn btn-sm"
              :class="tab === t.key ? 'btn-primary' : 'btn-outline-secondary'" @click="tab = t.key; load()">{{ t.label }}</button>
      <input class="form-control form-control-sm ms-auto" style="max-width:260px" v-model="kw" placeholder="Mã phiếu / hóa đơn / SĐT / SKU...">
    </div>

    <DataTable :columns="columns" :rows="dong" :bat-dau="batDau" empty-text="Chưa có phiếu bảo hành">
      <template #cell-ma="{ value }"><b>{{ value }}</b></template>
      <template #cell-sanPham="{ row }">{{ (row.dong || []).map(l => `${l.sku} ×${l.soLuong}`).join(', ') }}</template>
      <template #cell-ngayYeuCau="{ value }">{{ d(value) }}</template>
      <template #cell-trangThaiText="{ row, value }"><span class="badge-soft" :class="badgeTrangThai(row.trangThai)">{{ value }}</span></template>
      <template #actions="{ row }">
        <AppButton size="sm" variant="outline-secondary" @click="xem(row)">Xem</AppButton>
        <AppButton size="sm" variant="outline-secondary" icon="printer" class="ms-1" @click="inPhieu(row)">In</AppButton>
      </template>
    </DataTable>
    <PhanTrang :trang="trang" :so-muc="hienThi.length" :moi-trang="15" don-vi="phiếu" @doi="trang = $event" />

    <AppModal v-model:open="xemOpen" :title="chon ? `Phiếu bảo hành ${chon.ma}` : ''">
      <PhieuTraHangCard v-if="chon" :phieu="chon" />
      <template #footer>
        <AppButton variant="secondary" @click="xemOpen = false">Đóng</AppButton>
        <AppButton icon="printer" @click="inPhieu(chon)">In phiếu bảo hành</AppButton>
      </template>
    </AppModal>

    <AppModal v-model:open="nhanOpen" title="Tiếp nhận bảo hành tại quầy">
      <div class="row g-2 align-items-end mb-2">
        <div class="col-5"><FormField label="Mã hóa đơn"><input class="form-control" v-model="tim.ma" placeholder="HD12112026-1126" @keyup.enter="traCuu"></FormField></div>
        <div class="col-5"><FormField label="SĐT khách"><input class="form-control" v-model="tim.sdt" placeholder="09xxxxxxxx" @keyup.enter="traCuu"></FormField></div>
        <div class="col-2"><AppButton class="w-100 mb-3" variant="outline-secondary" @click="traCuu">Tra</AppButton></div>
      </div>

      <template v-if="hoaDon">
        <div class="small mb-2"><b>{{ hoaDon.ma }}</b> · {{ hoaDon.tenKhach }} · mua {{ d(hoaDon.ngayMua) }}</div>
        <div v-if="!hoaDon.duocYeuCau" class="alert alert-warning py-1 px-2 small">{{ hoaDon.lyDoKhongDuoc }}</div>
        <table v-else class="table table-sm align-middle small mb-2">
          <thead><tr><th></th><th class="text-center">STT</th><th>Sản phẩm</th><th>Hạn BH</th><th style="width:70px">SL</th><th>Lỗi</th></tr></thead>
          <tbody>
            <tr v-for="(l, i) in hoaDon.dong" :key="l.idHoaDonChiTiet" :class="{ 'text-muted': l.conLai === 0 }">
              <td><input type="checkbox" class="form-check-input" v-model="chonDong[l.idHoaDonChiTiet].chon" :disabled="l.conLai === 0"></td>
              <td class="text-center">{{ i + 1 }}</td>
              <td>{{ l.tenSanPham }}<div class="text-muted">{{ l.sku }}</div></td>
              <td :class="new Date(l.hanBaoHanh) < new Date() ? 'text-danger' : ''">{{ d(l.hanBaoHanh) }}</td>
              <td><input type="number" min="1" :max="l.conLai" class="form-control form-control-sm"
                         v-model.number="chonDong[l.idHoaDonChiTiet].soLuong" :disabled="!chonDong[l.idHoaDonChiTiet].chon"></td>
              <td><input class="form-control form-control-sm" maxlength="255" v-model="chonDong[l.idHoaDonChiTiet].lyDo"
                         :disabled="!chonDong[l.idHoaDonChiTiet].chon" placeholder="Mô tả lỗi"></td>
            </tr>
          </tbody>
        </table>
      </template>
      <div class="alert alert-danger py-1 px-2 small mb-0" v-if="loi">{{ loi }}</div>
      <template #footer>
        <AppButton variant="secondary" @click="nhanOpen = false">Huỷ</AppButton>
        <AppButton :disabled="!hoaDon?.duocYeuCau || dangGui" @click="tiepNhan">Tiếp nhận</AppButton>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.badge-soft { font-weight:600; font-size:11px; padding:4px 8px; border-radius:999px; white-space:nowrap; }
.b-wait { background:#FFF4E0; color:#9A6700; } .b-done { background:#E6F4EA; color:#157347; }
.b-fail { background:#FDECEA; color:#B42318; } .b-exp { background:#eceff3; color:#556; }
</style>
