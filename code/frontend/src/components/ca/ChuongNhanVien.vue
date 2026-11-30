<script setup>
// #226: chuông thông báo của nhân viên (được xếp / đổi / hủy ca, ca lệch tiền chờ xác nhận…). Hỏi lại mỗi 30 giây.
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { thongBaoNvApi } from '../../api/caLam'

const router = useRouter()
const dem = ref(0)
const ds = ref([])
const mo = ref(false)
const khung = ref(null)
async function taiDem() { try { dem.value = (await thongBaoNvApi.dem()).chuaDoc || 0 } catch { /* bỏ qua */ } }
async function bam() {
  mo.value = !mo.value
  if (mo.value) { try { ds.value = await thongBaoNvApi.ds() } catch { ds.value = [] } }
}
async function chon(t) {
  mo.value = false
  if (!t.daDoc) { try { await thongBaoNvApi.doc(t.id) } catch { /* bỏ qua */ } taiDem() }
  if (t.duongDan) router.push(t.duongDan)
}
async function docHet() {
  try { await thongBaoNvApi.docHet(); ds.value = ds.value.map(t => ({ ...t, daDoc: true })); dem.value = 0 } catch { /* bỏ qua */ }
}
const luc = (iso) => new Date(iso).toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', timeZone: 'Asia/Ho_Chi_Minh' })
function ngoai(e) { if (mo.value && khung.value && !khung.value.contains(e.target)) mo.value = false }
let hen = null
onMounted(() => { taiDem(); hen = setInterval(taiDem, 30000); document.addEventListener('click', ngoai) })
onBeforeUnmount(() => { clearInterval(hen); document.removeEventListener('click', ngoai) })
</script>

<template>
  <div ref="khung" class="position-relative">
    <button type="button" class="chuong-nv" title="Thông báo" data-testid="chuong-nv" @click="bam">
      <i class="bi bi-bell"></i><span v-if="dem" class="chuong-dem" data-testid="chuong-nv-dem">{{ dem > 99 ? '99+' : dem }}</span>
    </button>
    <div v-if="mo" class="chuong-ds shadow" data-testid="chuong-nv-ds">
      <div class="d-flex align-items-center justify-content-between px-3 py-2 border-bottom">
        <b class="small">Thông báo</b>
        <button v-if="ds.some(t => !t.daDoc)" type="button" class="btn btn-link btn-sm p-0 text-decoration-none" @click="docHet">Đánh dấu đã đọc hết</button>
      </div>
      <button v-for="t in ds" :key="t.id" type="button" class="chuong-dong" :class="{ moi: !t.daDoc }" @click="chon(t)">
        <div class="fw-semibold small">{{ t.tieuDe }}</div>
        <div class="small text-muted">{{ t.noiDung }}</div>
        <div class="chuong-luc">{{ luc(t.ngayTao) }}</div>
      </button>
      <div v-if="!ds.length" class="small text-muted text-center py-4">Chưa có thông báo</div>
    </div>
  </div>
</template>

<style scoped>
.chuong-nv { position:relative; border:0; background:rgba(255,255,255,.12); color:#fff; width:34px; height:34px; border-radius:50%; font-size:1.05rem; }
.chuong-nv:hover { background:rgba(255,255,255,.22); }
.chuong-dem { position:absolute; top:-4px; right:-4px; min-width:18px; height:18px; padding:0 5px; border-radius:9px; background:#F04438; color:#fff; font-size:11px; font-weight:700; line-height:18px; }
.chuong-ds { position:absolute; right:0; top:calc(100% + 8px); width:340px; max-height:420px; overflow:auto; background:#fff; border-radius:10px; z-index:1050; color:#1F2933; }
.chuong-dong { display:block; width:100%; text-align:left; border:0; border-bottom:1px solid #F2F4F7; background:#fff; padding:10px 14px; }
.chuong-dong.moi { background:#EFF5FF; }
.chuong-dong:hover { background:#F5F8FF; }
.chuong-luc { font-size:11px; color:#98A2B3; margin-top:2px; }
</style>
