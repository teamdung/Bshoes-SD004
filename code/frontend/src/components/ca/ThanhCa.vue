<script setup>
// #226: thanh trạng thái ca của người đang đăng nhập — mở ca (tiền đầu ca) / chốt ca (đếm tiền, đối chiếu).
// Mô hình CHỐT CA: ai mở ca thì chính người đó chốt ca. Dùng ở màn Bán tại quầy và Lịch của tôi.
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import AppModal from '../ui/AppModal.vue'
import ONhapTien from '../ui/ONhapTien.vue'
import { caCuaToiApi } from '../../api/caLam'
import { useToast } from '../../composables/useToast'
import { vnd } from '../../utils/format'
import { MENH_GIA, tongMenhGia, ngayVN } from '../../utils/caLam'

defineProps({ gon: { type: Boolean, default: false } })   // gon: thanh mỏng ở màn quầy
const emit = defineEmits(['doi'])
const { notify } = useToast()

const tt = ref(null)
const dangTai = ref(true)
async function tai() {
  try { tt.value = await caCuaToiApi.trangThai() } catch { tt.value = null } finally { dangTai.value = false }
}
let hen = null
onMounted(() => { tai(); hen = setInterval(tai, 60000) })
onBeforeUnmount(() => clearInterval(hen))
defineExpose({ tai })

const phien = computed(() => tt.value?.phienDangMo || null)
const soLieu = computed(() => tt.value?.soLieu || null)
const coTheMo = computed(() => (tt.value?.caHomNay || []).filter(l => l.trangThai === 'CO_THE_MO'))
const sapToi = computed(() => (tt.value?.caHomNay || []).find(l => l.trangThai === 'SAP_TOI') || null)
const gio = (iso) => (iso ? new Date(iso).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Ho_Chi_Minh' }) : '')
const truPhut = (hhmm, phut) => { const [h, m] = hhmm.split(':').map(Number); const t = h * 60 + m - phut; return `${String(Math.floor(t / 60)).padStart(2, '0')}:${String(t % 60).padStart(2, '0')}` }

// ---- mở ca
const moMo = ref(false)
const fMo = ref({ idLich: null, tienDauCa: '' })
const dangMo = ref(false)
function batMoCa() {
  fMo.value = { idLich: coTheMo.value[0]?.id ?? null, tienDauCa: '' }
  moMo.value = true
}
async function moCa() {
  if (!fMo.value.idLich) { notify('Chọn ca cần mở', 'warning'); return }
  if (fMo.value.tienDauCa === '' || fMo.value.tienDauCa == null) { notify('Nhập tiền mặt đầu ca (0 nếu két trống)', 'warning'); return }
  dangMo.value = true
  try {
    const p = await caCuaToiApi.moCa(fMo.value.idLich, Number(fMo.value.tienDauCa) || 0)
    notify(`Đã mở ${p.tenCa}${p.phutMuon ? ` — muộn ${p.phutMuon} phút` : ''}`, p.phutMuon ? 'warning' : 'success')
    moMo.value = false
    await tai(); emit('doi')
  } catch (e) { notify(e?.response?.data?.message || 'Không mở được ca', 'warning') } finally { dangMo.value = false }
}

// ---- chốt ca
const moChot = ref(false)
const fChot = ref({ tienMatThucTe: '', lyDo: '', demMenhGia: false, dem: {} })
const dangChot = ref(false)
const thucTe = computed(() => (fChot.value.demMenhGia ? tongMenhGia(fChot.value.dem) : Number(fChot.value.tienMatThucTe)))
const coThucTe = computed(() => fChot.value.demMenhGia || (fChot.value.tienMatThucTe !== '' && fChot.value.tienMatThucTe != null))
const lech = computed(() => (coThucTe.value && soLieu.value ? thucTe.value - Number(soLieu.value.tienMatDuKien) : 0))
async function batChotCa() {
  await tai()
  if (!phien.value) return
  fChot.value = { tienMatThucTe: '', lyDo: '', demMenhGia: false, dem: {} }
  moChot.value = true
}
async function chotCa() {
  if (!coThucTe.value) { notify('Nhập tiền mặt thực tế đếm được trong két', 'warning'); return }
  if (lech.value !== 0 && !fChot.value.lyDo.trim()) { notify('Tiền mặt lệch — nhập lý do chênh lệch', 'warning'); return }
  if (!confirm(`Chốt ${phien.value.tenCa}? Sau khi chốt không sửa được số liệu.`)) return
  dangChot.value = true
  try {
    const p = await caCuaToiApi.chotCa(phien.value.id, thucTe.value, fChot.value.lyDo.trim() || null)
    notify(p.trangThai === 2 ? 'Đã chốt ca — tiền lệch, chờ quản lý xác nhận' : 'Đã chốt ca — tiền khớp', p.trangThai === 2 ? 'warning' : 'success')
    moChot.value = false
    await tai(); emit('doi')
  } catch (e) { notify(e?.response?.data?.message || 'Không chốt được ca', 'warning') } finally { dangChot.value = false }
}
</script>

<template>
  <div v-if="!dangTai && tt" class="thanh-ca" :class="{ gon, 'tc-mo': phien && !phien.quaGio, 'tc-qua': phien?.quaGio, 'tc-chua': !phien }" data-testid="thanh-ca">
    <template v-if="phien">
      <i class="bi" :class="phien.quaGio ? 'bi-exclamation-triangle-fill' : 'bi-clock-history'"></i>
      <div class="flex-grow-1 min-w-0">
        <div class="fw-semibold">
          {{ phien.quaGio ? 'Đã quá giờ kết thúc — hãy chốt ca' : 'Đang trong ca' }}:
          {{ phien.tenCa }} {{ phien.gioBatDau }}–{{ phien.gioKetThuc }}<span v-if="phien.quaGio"> ngày {{ ngayVN(phien.ngayLam) }}</span>
        </div>
        <div class="small tc-phu">Mở lúc {{ gio(phien.gioMo) }}<span v-if="phien.phutMuon"> (muộn {{ phien.phutMuon }} phút)</span>
          · đầu ca {{ vnd(phien.tienDauCa) }}<template v-if="soLieu"> · {{ soLieu.soDon }} đơn · doanh thu {{ vnd(soLieu.doanhThu) }}</template></div>
      </div>
      <button type="button" class="btn btn-sm" :class="phien.quaGio ? 'btn-danger' : 'btn-outline-dark'" data-testid="nut-chot-ca" @click="batChotCa">
        <i class="bi bi-lock"></i> Chốt ca</button>
    </template>
    <template v-else-if="coTheMo.length">
      <i class="bi bi-door-open"></i>
      <div class="flex-grow-1">
        <div class="fw-semibold">Chưa mở ca: {{ coTheMo.map(l => `${l.tenCa} ${l.gioBatDau}–${l.gioKetThuc}`).join(', ') }}</div>
        <div v-if="tt.phaiMoCaMoiBan" class="small tc-phu">Mở ca để bán hàng tại quầy.</div>
      </div>
      <button type="button" class="btn btn-sm btn-primary" data-testid="nut-mo-ca" @click="batMoCa"><i class="bi bi-play-fill"></i> Mở ca</button>
    </template>
    <template v-else>
      <i class="bi bi-calendar-x"></i>
      <div class="flex-grow-1 small">
        <template v-if="sapToi">Ca tiếp theo hôm nay: <b>{{ sapToi.tenCa }} {{ sapToi.gioBatDau }}–{{ sapToi.gioKetThuc }}</b> — mở ca từ {{ truPhut(sapToi.gioBatDau, 15) }}.</template>
        <template v-else>Hôm nay bạn không còn ca nào.</template>
        <span v-if="tt.phaiMoCaMoiBan"> Chưa mở ca thì không bán hàng tại quầy được.</span>
      </div>
    </template>
  </div>

  <AppModal :open="moMo" title="Mở ca" @update:open="v => (moMo = v)">
    <div data-testid="modal-mo-ca">
      <label class="form-label small mb-1">Ca</label>
      <select v-model="fMo.idLich" class="form-select form-select-sm mb-3">
        <option v-for="l in coTheMo" :key="l.id" :value="l.id">{{ l.tenCa }} {{ l.gioBatDau }}–{{ l.gioKetThuc }}</option>
      </select>
      <label class="form-label small mb-1">Tiền mặt đầu ca trong két (₫)</label>
      <ONhapTien v-model="fMo.tienDauCa" class="form-control" placeholder="VD: 500.000" data-testid="tien-dau-ca" />
      <div class="small text-muted mt-2">Đếm tiền lẻ trong két trước khi bán. Ai mở ca thì chính người đó chốt ca cuối ca.</div>
    </div>
    <template #footer>
      <button class="btn btn-secondary btn-sm" @click="moMo = false">Hủy</button>
      <button class="btn btn-primary btn-sm" :disabled="dangMo" data-testid="xac-nhan-mo-ca" @click="moCa">{{ dangMo ? 'Đang mở…' : 'Mở ca' }}</button>
    </template>
  </AppModal>

  <AppModal :open="moChot" :title="phien ? `Chốt ca — ${phien.tenCa} ${phien.gioBatDau}–${phien.gioKetThuc}` : 'Chốt ca'" size="lg" @update:open="v => (moChot = v)">
    <div v-if="phien && soLieu" data-testid="modal-chot-ca">
      <div v-if="soLieu.soHoaDonCho" class="alert alert-warning small py-2">Bạn còn {{ soLieu.soHoaDonCho }} hóa đơn chờ ở quầy — chúng không tính vào ca này cho đến khi thanh toán.</div>
      <div class="row g-3">
        <div class="col-md-6">
          <table class="table table-sm mb-0 tc-bang">
            <tbody>
              <tr><td>Số đơn trong ca</td><td class="text-end fw-semibold">{{ soLieu.soDon }}</td></tr>
              <tr><td>Tiền mặt thu</td><td class="text-end">{{ vnd(soLieu.tienMat) }}</td></tr>
              <tr><td>Chuyển khoản / QR</td><td class="text-end">{{ vnd(soLieu.chuyenKhoan) }}</td></tr>
              <tr v-if="Number(soLieu.khac)"><td>Khác</td><td class="text-end">{{ vnd(soLieu.khac) }}</td></tr>
              <tr class="fw-semibold"><td>Doanh thu ca</td><td class="text-end">{{ vnd(soLieu.doanhThu) }}</td></tr>
              <tr><td>Tiền đầu ca</td><td class="text-end">{{ vnd(soLieu.tienDauCa) }}</td></tr>
              <tr class="fw-bold tc-du-kien"><td>Tiền mặt phải có trong két</td><td class="text-end" data-testid="tien-du-kien">{{ vnd(soLieu.tienMatDuKien) }}</td></tr>
            </tbody>
          </table>
        </div>
        <div class="col-md-6">
          <div class="d-flex align-items-center justify-content-between mb-1">
            <label class="form-label small mb-0">Tiền mặt thực tế đếm được (₫)</label>
            <div class="form-check form-switch small m-0">
              <input id="tc-menh-gia" v-model="fChot.demMenhGia" class="form-check-input" type="checkbox">
              <label for="tc-menh-gia" class="form-check-label">Đếm theo mệnh giá</label>
            </div>
          </div>
          <ONhapTien v-if="!fChot.demMenhGia" v-model="fChot.tienMatThucTe" class="form-control" placeholder="Số tiền trong két" data-testid="tien-thuc-te" />
          <div v-else class="tc-menh-gia">
            <div v-for="m in MENH_GIA" :key="m" class="d-flex align-items-center gap-2 mb-1">
              <span class="tc-mg">{{ vnd(m) }}</span><span class="text-muted">×</span>
              <input v-model.number="fChot.dem[m]" type="number" min="0" class="form-control form-control-sm" style="width:80px">
              <span class="ms-auto small">{{ vnd(m * (Math.max(0, Math.floor(fChot.dem[m] || 0)))) }}</span>
            </div>
            <div class="fw-semibold text-end border-top pt-1">Tổng: {{ vnd(thucTe) }}</div>
          </div>
          <div v-if="coThucTe" class="tc-lech mt-2" :class="lech === 0 ? 'khop' : 'lech'" data-testid="chenh-lech">
            <template v-if="lech === 0"><i class="bi bi-check-circle-fill"></i> Tiền mặt khớp sổ sách</template>
            <template v-else><i class="bi bi-exclamation-triangle-fill"></i> {{ lech > 0 ? 'Thừa' : 'Thiếu' }} {{ vnd(Math.abs(lech)) }}</template>
          </div>
          <template v-if="coThucTe && lech !== 0">
            <label class="form-label small mb-1 mt-2">Lý do chênh lệch (bắt buộc)</label>
            <input v-model="fChot.lyDo" class="form-control form-control-sm" maxlength="255" placeholder="VD: thối nhầm tiền cho khách" data-testid="ly-do-lech">
            <div class="small text-muted mt-1">Ca lệch tiền sẽ chờ quản lý xác nhận.</div>
          </template>
        </div>
      </div>
    </div>
    <template #footer>
      <button class="btn btn-secondary btn-sm" @click="moChot = false">Hủy</button>
      <button class="btn btn-dark btn-sm" :disabled="dangChot" data-testid="xac-nhan-chot-ca" @click="chotCa">{{ dangChot ? 'Đang chốt…' : 'Chốt ca' }}</button>
    </template>
  </AppModal>
</template>

<style scoped>
.thanh-ca { display:flex; align-items:center; gap:12px; padding:10px 14px; border-radius:10px; margin-bottom:12px; border:1px solid; }
.thanh-ca > .bi { font-size:1.3rem; }
.thanh-ca.gon { padding:6px 12px; margin-bottom:8px; }
.tc-mo { background:#ECFDF3; border-color:#A6E9C1; color:#05603A; }
.tc-qua { background:#FEF3F2; border-color:#FDA29B; color:#B42318; }
.tc-chua { background:#F2F6FC; border-color:#C7D7F0; color:#1D3B6B; }
.tc-phu { opacity:.85; }
.tc-bang td { padding:5px 4px; }
.tc-du-kien td { border-top:2px solid #1F2933; }
.tc-mg { width:80px; text-align:right; font-variant-numeric:tabular-nums; }
.tc-lech { padding:8px 10px; border-radius:8px; font-weight:600; }
.tc-lech.khop { background:#ECFDF3; color:#05603A; }
.tc-lech.lech { background:#FEF3F2; color:#B42318; }
</style>
