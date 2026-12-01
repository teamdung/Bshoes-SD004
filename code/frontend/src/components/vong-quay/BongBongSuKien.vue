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
// #232: nút ✕ tắt thẻ nổi trong phiên duyệt web (sessionStorage; lỗi lưu trữ thì chỉ ẩn tạm)
const KHOA_TAT = 'bshoes_vq_tat'
const daTat = ref((() => { try { return sessionStorage.getItem(KHOA_TAT) === '1' } catch { return false } })())
function tatThe() {
  daTat.value = true; mo.value = false
  try { sessionStorage.setItem(KHOA_TAT, '1') } catch { /* chỉ ẩn trong lần xem này */ }
}
const hien = computed(() => !!ct.value?.dangDienRa && !daTat.value)
const MAU_LAT = ['#E53935', '#FFD54F', '#C62828', '#FFB300', '#E53935', '#FFD54F', '#C62828', '#FFB300']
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
    <div class="bb-the" :class="{ mo }">
      <button type="button" class="bb" data-testid="bong-bong-su-kien" :aria-expanded="mo" aria-label="Tết rộn ràng, quà ngập tràn — vòng quay may mắn" @click="batMo">
        <!-- hoa mai -->
        <svg v-for="(h, k) in [{ x: 2, y: 4, s: 1 }, { x: 80, y: 44, s: .7 }]" :key="k" class="bb-mai" viewBox="-12 -12 24 24"
             :style="{ left: h.x + '%', top: h.y + 'px', transform: `scale(${h.s})` }" aria-hidden="true">
          <ellipse v-for="g in 5" :key="g" rx="4.2" ry="6.5" cy="-6" fill="#FFD54F" stroke="#F9A825" stroke-width=".6" :transform="`rotate(${g * 72})`" />
          <circle r="3" fill="#FB8C00" /><circle r="1.2" fill="#B71C1C" />
        </svg>
        <span class="bb-lap lap1" aria-hidden="true">✦</span><span class="bb-lap lap2" aria-hidden="true">✦</span>
        <!-- vòng quay nhỏ tự xoay -->
        <svg class="bb-banh" viewBox="-52 -52 104 104" aria-hidden="true">
          <circle r="51" fill="#FFD54F" /><circle r="47" fill="#B71C1C" />
          <g class="bb-xoay">
            <path v-for="(m, i) in MAU_LAT" :key="i" :fill="m" stroke="#fff" stroke-width="1.2"
                  :d="`M0 0 L ${(44 * Math.sin(i * Math.PI / 4)).toFixed(2)} ${(-44 * Math.cos(i * Math.PI / 4)).toFixed(2)} A 44 44 0 0 1 ${(44 * Math.sin((i + 1) * Math.PI / 4)).toFixed(2)} ${(-44 * Math.cos((i + 1) * Math.PI / 4)).toFixed(2)} Z`" />
            <text v-for="i in 8" :key="'q' + i" :transform="`rotate(${(i - .5) * 45}) translate(0 -29)`" text-anchor="middle" font-size="9" dominant-baseline="middle">{{ ['🎁', '🧧', '👟', '🎫'][i % 4] }}</text>
          </g>
          <circle v-for="i in 12" :key="'d' + i" r="1.6" :fill="i % 2 ? '#fff' : '#FFF59D'" :cx="(49 * Math.sin(i * Math.PI / 6)).toFixed(2)" :cy="(-49 * Math.cos(i * Math.PI / 6)).toFixed(2)" />
          <circle r="11" fill="#FFD54F" stroke="#B71C1C" stroke-width="2" />
          <text text-anchor="middle" dominant-baseline="middle" font-size="7" font-weight="800" fill="#B71C1C">QUAY</text>
          <path d="M -6 -55 L 6 -55 L 0 -43 Z" fill="#FFD54F" stroke="#B71C1C" stroke-width="1.5" />
        </svg>
        <span class="bb-ten1">TẾT RỘN RÀNG</span>
        <span class="bb-ten2">QUÀ NGẬP TRÀN</span>
      </button>
      <button type="button" class="bb-tat" data-testid="tat-su-kien" aria-label="Tắt thẻ sự kiện" @click="tatThe"><i class="bi bi-x-lg"></i></button>
    </div>
    <Teleport to="body">
      <div v-if="mo" class="bb-khung shadow-lg" role="dialog" aria-label="Vòng quay may mắn" data-testid="khung-su-kien">
        <div class="bb-dau">
          <div class="bb-dau-ten">🧧 {{ ct.ten }}</div>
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
/* #232: thẻ nổi Tết — vòng quay nhỏ tự xoay, hoa mai, tên sự kiện */
.bb-the { position:fixed; right:16px; bottom:76px; z-index:1040; opacity:.55; transition:opacity .25s; }
/* bình thường mờ để không che cửa hàng; rê chuột / bấm phím Tab / đang mở khung → hiện rõ */
.bb-the:hover, .bb-the:focus-within, .bb-the.mo { opacity:1; }
.bb { position:relative; width:100px; padding:6px 4px 6px; border:2px solid #FFD54F; border-radius:14px; overflow:hidden; cursor:pointer;
  background:radial-gradient(circle at 50% 30%, #EF5350 0%, #C62828 55%, #7F0000 100%); box-shadow:0 8px 22px rgba(127,0,0,.45);
  display:flex; flex-direction:column; align-items:center; gap:2px; transition:transform .2s; }
.bb:hover { transform:translateY(-3px) scale(1.03); }
.bb-banh { width:58px; height:58px; filter:drop-shadow(0 3px 6px rgba(0,0,0,.35)); position:relative; z-index:1; }
.bb-xoay { animation:bb-quay 9s linear infinite; transform-origin:0 0; }
.bb-the.mo .bb-xoay { animation-duration:3s; }
@keyframes bb-quay { to { transform:rotate(360deg) } }
.bb-ten1 { position:relative; z-index:1; font-weight:900; font-size:10.5px; letter-spacing:.2px; line-height:1.1; margin-top:1px;
  background:linear-gradient(180deg, #FFF8E1, #FFD54F 55%, #FFA000); -webkit-background-clip:text; background-clip:text; color:transparent;
  filter:drop-shadow(0 1px 1px rgba(80,0,0,.6)); white-space:nowrap; }
.bb-ten2 { position:relative; z-index:1; font-weight:800; font-size:8.5px; color:#7F0000; background:linear-gradient(90deg, #FFB300, #FFE082, #FFB300);
  padding:1px 5px; border-radius:6px; white-space:nowrap; box-shadow:0 1px 3px rgba(0,0,0,.25); }
.bb-mai { position:absolute; width:16px; height:16px; z-index:0; opacity:.95; animation:bb-lung 3.5s ease-in-out infinite; }
@keyframes bb-lung { 0%, 100% { rotate:-8deg } 50% { rotate:8deg } }
.bb-lap { position:absolute; color:#FFF59D; font-size:10px; z-index:2; animation:bb-lap 1.8s ease-in-out infinite; }
.bb-lap.lap1 { left:12px; top:26px; } .bb-lap.lap2 { right:10px; top:8px; animation-delay:.9s; }
@keyframes bb-lap { 0%, 100% { opacity:.2; transform:scale(.6) } 50% { opacity:1; transform:scale(1.2) } }
.bb-tat { position:absolute; top:-7px; right:-7px; z-index:3; width:20px; height:20px; border-radius:50%; border:2px solid #fff; background:#1F2A44; color:#fff;
  font-size:9px; display:flex; align-items:center; justify-content:center; padding:0; box-shadow:0 2px 6px rgba(0,0,0,.35); }
.bb-tat:hover { background:#000; }
.bb-dau-ten { font-weight:900; font-size:16px; color:#FFE082; letter-spacing:.3px; }
.bb-khung { position:fixed; right:128px; bottom:76px; z-index:1060; width:min(380px, calc(100vw - 32px)); max-height:calc(100vh - 160px); overflow:auto;
  background:#fff; border-radius:16px; border:2px solid #FFD54F; }
.bb-dau { position:sticky; top:0; z-index:1; background:linear-gradient(135deg, #C62828, #8E0000); color:#FFE082; padding:12px 40px 10px 14px; }
.bb-dong { position:absolute; right:8px; top:8px; border:0; background:transparent; color:#FFE082; font-size:16px; }
.bb-than { padding:12px 14px 16px; }
.bb-tt { background:#FFF8E1; border:1px solid #FFE082; border-radius:10px; padding:8px 10px; }
.bb-tien-do { height:8px; border-radius:999px; background:#FFECB3; overflow:hidden; }
.bb-tien-do > span { display:block; height:100%; background:linear-gradient(90deg, #E53935, #FB8C00); }
@media (max-width: 575.98px) {
  /* điện thoại: chỉ còn vòng quay tròn 48px, bằng nút Hỗ trợ */
  .bb-the { right:12px; bottom:72px; }
  .bb { width:48px; height:48px; padding:0; border-radius:50%; justify-content:center; }
  .bb-banh { width:44px; height:44px; }
  .bb-ten1, .bb-ten2, .bb-mai, .bb-lap { display:none; }
  .bb-khung { right:16px; bottom:16px; max-height:calc(100vh - 32px); }
}
</style>
