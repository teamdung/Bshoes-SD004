<script setup>
// #253: thanh trạng thái CA BÁN HÀNG của cửa hàng ở màn Bán tại quầy — toàn cửa hàng chỉ 1 ca mở.
// Nhân viên (kiêm thu ngân) chỉ bán được khi có ca đang mở. Admin / Quản lý mở ca ngay tại đây; chốt ca + thu chi ở màn Ca bán hàng.
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import AppModal from '../ui/AppModal.vue'
import ONhapTien from '../ui/ONhapTien.vue'
import { caCuaToiApi, caBanHangApi } from '../../api/caLam'
import { useToast } from '../../composables/useToast'
import { vnd } from '../../utils/format'
import { gioVN } from '../../utils/caLam'

defineProps({ gon: { type: Boolean, default: false } })   // gon: thanh mỏng ở màn quầy
const emit = defineEmits(['doi'])
const { notify } = useToast()

const tt = ref(null)   // { ca, quanLy }
const dangTai = ref(true)
async function tai() {
  try { tt.value = await caCuaToiApi.caBanHang() } catch { tt.value = null } finally { dangTai.value = false }
}
let hen = null
onMounted(() => { tai(); hen = setInterval(tai, 60000) })
onBeforeUnmount(() => clearInterval(hen))
defineExpose({ tai })

const ca = computed(() => tt.value?.ca || null)
const quanLy = computed(() => !!tt.value?.quanLy)

const moMo = ref(false)
const fMo = ref({ tienDauCa: '', ghiChu: '' })
const dangMo = ref(false)
function batMoCa() { fMo.value = { tienDauCa: '', ghiChu: '' }; moMo.value = true }
async function moCa() {
  if (fMo.value.tienDauCa === '' || fMo.value.tienDauCa == null) { notify('Nhập tiền mặt đầu ca (0 nếu két trống)', 'warning'); return }
  dangMo.value = true
  try {
    const c = await caBanHangApi.moCa(Number(fMo.value.tienDauCa) || 0, fMo.value.ghiChu.trim() || null)
    notify(`Đã mở ca bán hàng ${c.maCa}`, 'success')
    moMo.value = false
    await tai(); emit('doi')
  } catch (e) { notify(e?.response?.data?.message || 'Không mở được ca', 'warning'); await tai() } finally { dangMo.value = false }
}
</script>

<template>
  <div v-if="!dangTai && tt" class="thanh-ca" :class="{ gon, 'tc-mo': ca, 'tc-dong': !ca }" data-testid="thanh-ca">
    <template v-if="ca">
      <i class="bi bi-shop"></i>
      <div class="flex-grow-1 min-w-0">
        <div class="fw-semibold">Ca bán hàng {{ ca.maCa }} đang mở</div>
        <div class="small tc-phu">Từ {{ gioVN(ca.gioMo) }} · mở bởi {{ ca.tenNvMo }} · {{ ca.soDon }} đơn · doanh thu {{ vnd(ca.doanhThu) }}</div>
      </div>
      <router-link v-if="quanLy" to="/ca-ban-hang" class="btn btn-sm btn-outline-dark" data-testid="nut-quan-ly-ca">
        <i class="bi bi-cash-stack"></i> Thu chi / Chốt ca</router-link>
    </template>
    <template v-else>
      <i class="bi bi-shop-window"></i>
      <div class="flex-grow-1">
        <div class="fw-semibold">Chưa mở ca bán hàng — chưa bán hàng tại quầy được</div>
        <div class="small tc-phu">{{ quanLy ? 'Mở ca (nhập tiền mặt đầu ca) để nhân viên bắt đầu bán.' : 'Nhờ Quản lý hoặc Admin mở ca bán hàng.' }}</div>
      </div>
      <button v-if="quanLy" type="button" class="btn btn-sm btn-primary" data-testid="nut-mo-ca" @click="batMoCa">
        <i class="bi bi-play-fill"></i> Mở ca bán hàng</button>
    </template>
  </div>

  <AppModal :open="moMo" title="Mở ca bán hàng" @update:open="v => (moMo = v)">
    <div data-testid="modal-mo-ca">
      <label class="form-label small mb-1">Tiền mặt đầu ca trong két (₫)</label>
      <ONhapTien v-model="fMo.tienDauCa" class="form-control" placeholder="VD: 500.000" data-testid="tien-dau-ca" />
      <label class="form-label small mb-1 mt-3">Ghi chú (không bắt buộc)</label>
      <input v-model="fMo.ghiChu" class="form-control form-control-sm" maxlength="255" placeholder="VD: ca sáng">
      <div class="small text-muted mt-2">Toàn cửa hàng chỉ có 1 ca bán hàng mở. Cuối ca, Admin / Quản lý chốt ca ở màn Ca bán hàng.</div>
    </div>
    <template #footer>
      <button class="btn btn-secondary btn-sm" @click="moMo = false">Hủy</button>
      <button class="btn btn-primary btn-sm" :disabled="dangMo" data-testid="xac-nhan-mo-ca" @click="moCa">{{ dangMo ? 'Đang mở…' : 'Mở ca' }}</button>
    </template>
  </AppModal>
</template>

<style scoped>
.thanh-ca { display:flex; align-items:center; gap:12px; padding:10px 14px; border-radius:10px; margin-bottom:12px; border:1px solid; }
.thanh-ca > .bi { font-size:1.3rem; }
.thanh-ca.gon { padding:6px 12px; margin-bottom:8px; }
.tc-mo { background:#ECFDF3; border-color:#A6E9C1; color:#05603A; }
.tc-dong { background:#FEF3F2; border-color:#FDA29B; color:#B42318; }
.tc-phu { opacity:.85; }
</style>
