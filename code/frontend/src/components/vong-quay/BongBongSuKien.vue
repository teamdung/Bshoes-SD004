<script setup>
// #230: bong bóng sự kiện Vòng quay may mắn — nổi phía trên nút Hỗ trợ ở trang bán hàng. Bấm mở khung: nhập SĐT
// (khách đăng nhập tự điền) → xem đã mua bao nhiêu, còn thiếu bao nhiêu cho lượt tiếp, số lượt → quay → nhận quà.
import { ref, computed, onMounted } from 'vue'
import VongQuaySvg from './VongQuaySvg.vue'
import TheQua from './TheQua.vue'
import { vongQuayKhachApi } from '../../api/vongQuay'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { useToast } from '../../composables/useToast'
import { vnd } from '../../utils/format'
import { sdtSach, sdtHopLe } from '../../utils/vongQuay'

const { getToken, isAuthed } = useCustomerAuth()
const { notify } = useToast()
const ct = ref(null)
const o = ref([])
const mo = ref(false)
const sdt = ref('')
const tt = ref(null)
const qua = ref([])
const moi = ref({})            // quà vừa trúng trong phiên này (đủ mã, kể cả khách vãng lai)
const kq = ref(null)
const dangTai = ref(false)
const wheel = ref(null)
const ngay = (iso) => (iso ? String(iso).slice(0, 10).split('-').reverse().join('/') : '')

onMounted(async () => {
  try {
    const r = await vongQuayKhachApi.chuongTrinh(getToken())
    ct.value = r.chuongTrinh; o.value = r.o
    if (r.sdtCuaToi) sdt.value = r.sdtCuaToi
  } catch { ct.value = null }
})
const hien = computed(() => !!ct.value?.dangDienRa)
const tienDo = computed(() => {
  if (!tt.value) return 0
  const n = Number(ct.value.nguong), m = Number(tt.value.daMua)
  return Math.min(100, Math.round(((m % n) / n) * 100))
})

async function batMo() {
  mo.value = !mo.value
  if (mo.value && sdtHopLe(sdt.value) && !tt.value) kiemTra()
}
async function kiemTra() {
  if (!sdtHopLe(sdt.value)) { notify('Nhập số điện thoại 10 số đã dùng khi mua hàng', 'warning'); return }
  dangTai.value = true; kq.value = null
  try {
    tt.value = await vongQuayKhachApi.trangThai(sdtSach(sdt.value), getToken())
    o.value = tt.value.o
    await taiQua()
  } catch (e) { tt.value = null; notify(e?.response?.data?.message || 'Không kiểm tra được', 'warning') } finally { dangTai.value = false }
}
async function taiQua() {
  try {
    const ds = await vongQuayKhachApi.qua(sdtSach(sdt.value), getToken())
    qua.value = ds.map(l => moi.value[l.id] || l)
  } catch { qua.value = [] }
}
async function quay() {
  kq.value = null
  try {
    const r = await vongQuayKhachApi.quay(sdtSach(sdt.value))
    await wheel.value.quayDen(r.viTriO)
    kq.value = r.luot
    tt.value = r.trangThai
    if (r.luot.loai !== 'KHONG_TRUNG') moi.value = { ...moi.value, [r.luot.id]: r.luot }
    await taiQua()
  } catch (e) { notify(e?.response?.data?.message || 'Không quay được', 'warning') }
}
function capNhat(l) {
  moi.value = { ...moi.value, [l.id]: { ...(moi.value[l.id] || {}), ...l } }
  qua.value = qua.value.map(x => (x.id === l.id ? { ...x, ...l } : x))
  if (kq.value?.id === l.id) kq.value = { ...kq.value, ...l }
}
</script>

<template>
  <template v-if="hien">
    <button type="button" class="bb" :class="{ mo }" data-testid="bong-bong-su-kien" :aria-expanded="mo" aria-label="Vòng quay may mắn Tết" @click="batMo">
      <span class="bb-ic"><i class="bi" :class="mo ? 'bi-x-lg' : 'bi-gift-fill'"></i></span>
      <span class="bb-chu">Quay thưởng Tết</span>
    </button>
    <Teleport to="body">
      <div v-if="mo" class="bb-khung shadow-lg" role="dialog" aria-label="Vòng quay may mắn" data-testid="khung-su-kien">
        <div class="bb-dau">
          <div class="fw-bold"><i class="bi bi-stars"></i> {{ ct.ten }}</div>
          <div class="small">{{ ngay(ct.tuNgay) }} – {{ ngay(ct.denNgay) }} · mỗi {{ vnd(ct.nguong) }} = 1 lượt quay</div>
          <button type="button" class="bb-dong" aria-label="Đóng" @click="mo = false"><i class="bi bi-x-lg"></i></button>
        </div>
        <div class="bb-than">
          <div class="d-flex gap-2 mb-2">
            <input v-model="sdt" class="form-control form-control-sm" inputmode="tel" placeholder="Số điện thoại đã dùng khi mua hàng"
                   data-testid="su-kien-sdt" @keyup.enter="kiemTra">
            <button type="button" class="btn btn-sm btn-danger text-nowrap" :disabled="dangTai" data-testid="su-kien-kiem-tra" @click="kiemTra">Kiểm tra</button>
          </div>
          <div v-if="tt" class="bb-tt mb-2" data-testid="su-kien-trang-thai">
            <div class="d-flex justify-content-between small"><span>Đã mua ({{ tt.soDienThoai }})</span><b>{{ vnd(tt.daMua) }}</b></div>
            <div class="bb-tien-do my-1"><span :style="{ width: tienDo + '%' }"></span></div>
            <div class="d-flex justify-content-between small">
              <span>Mua thêm <b class="text-danger">{{ vnd(tt.conThieu) }}</b> để có lượt tiếp</span>
              <span>Còn <b class="text-danger" data-testid="su-kien-con-luot">{{ tt.conLai }}</b> lượt</span>
            </div>
          </div>
          <div v-else class="small text-muted mb-2">{{ ct.moTa || 'Nhập số điện thoại để xem số lượt quay.' }}</div>

          <VongQuaySvg ref="wheel" :o="o" :khoa="!tt || tt.conLai <= 0" :kich-thuoc="280" @quay="quay" />
          <div v-if="tt && tt.conLai <= 0 && !kq" class="text-center small text-muted mt-1">Hết lượt — mua thêm để nhận lượt quay mới.</div>

          <div v-if="kq" class="mt-3" data-testid="su-kien-ket-qua">
            <div v-if="kq.loai === 'KHONG_TRUNG'" class="text-center fw-semibold py-2">Chúc bạn may mắn lần sau! 🍀</div>
            <template v-else>
              <div class="text-center fw-bold text-danger mb-2">🎉 Chúc mừng! Bạn trúng {{ kq.tenQua }}</div>
              <TheQua :luot="kq" :sdt="sdtSach(sdt)" :token="getToken() || ''" @doi="capNhat" />
              <div v-if="kq.loai === 'HIEN_VAT' && !isAuthed" class="small text-danger mt-1">Lưu lại mã nhận quà {{ kq.maNhan }} (chụp màn hình) — mã chỉ hiện đầy đủ lúc này hoặc khi đăng nhập bằng SĐT này.</div>
            </template>
          </div>

          <template v-if="qua.length">
            <div class="fw-semibold small mt-3 mb-1">Quà đã trúng ({{ qua.length }})</div>
            <div class="d-flex flex-column gap-2">
              <TheQua v-for="l in qua.filter(x => x.id !== kq?.id)" :key="l.id" :luot="l" :sdt="sdtSach(sdt)" :token="getToken() || ''" @doi="capNhat" />
            </div>
          </template>
        </div>
      </div>
    </Teleport>
  </template>
</template>

<style scoped>
.bb { position:fixed; right:16px; bottom:84px; z-index:1040; display:flex; align-items:center; gap:6px; border:0; border-radius:999px; padding:6px 14px 6px 6px;
  background:linear-gradient(135deg, #E53935, #B71C1C); color:#FFE082; font-weight:700; box-shadow:0 6px 16px rgba(183,28,28,.4); }
.bb:not(.mo) .bb-ic { animation:bb-nhun 2.4s ease-in-out infinite; }   /* nhún biểu tượng quà cho dễ thấy */
.bb-ic { width:34px; height:34px; border-radius:50%; background:#FFD54F; color:#B71C1C; display:flex; align-items:center; justify-content:center; font-size:17px; }
.bb-chu { font-size:13px; }
@keyframes bb-nhun { 0%, 100% { transform:translateY(0) rotate(0) } 25% { transform:translateY(-3px) rotate(-12deg) } 75% { transform:translateY(-3px) rotate(12deg) } }
.bb-khung { position:fixed; right:16px; bottom:140px; z-index:1060; width:min(380px, calc(100vw - 32px)); max-height:calc(100vh - 160px); overflow:auto;
  background:#fff; border-radius:16px; border:2px solid #FFD54F; }
.bb-dau { position:sticky; top:0; z-index:1; background:linear-gradient(135deg, #C62828, #8E0000); color:#FFE082; padding:12px 40px 10px 14px; }
.bb-dong { position:absolute; right:8px; top:8px; border:0; background:transparent; color:#FFE082; font-size:16px; }
.bb-than { padding:12px 14px 16px; }
.bb-tt { background:#FFF8E1; border:1px solid #FFE082; border-radius:10px; padding:8px 10px; }
.bb-tien-do { height:8px; border-radius:999px; background:#FFECB3; overflow:hidden; }
.bb-tien-do > span { display:block; height:100%; background:linear-gradient(90deg, #E53935, #FB8C00); }
@media (max-width: 575.98px) { .bb { right:12px; bottom:76px; } .bb-chu { display:none; } .bb { padding:6px; } .bb-khung { right:16px; bottom:124px; } }
</style>
