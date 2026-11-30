<script setup>
// #203: màn Chat của nhân viên. Trái: cuộc chat (khách cần nhân viên lên đầu); phải: nội dung + trả lời.
// AI trả lời tới khi nhân viên bấm Nhận hoặc gõ trả lời; Trả lại AI / Đóng. Mở màn này = nhân viên đang trực tuyến
// (rời quá 2 phút thì cuộc chat đang phụ trách tự về AI). Hỏi lại server: danh sách 4 giây, tin nhắn 2,5 giây.
import { ref, computed, nextTick, onMounted, onBeforeUnmount } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import { chatApi } from '../api/chat'
import { useToast } from '../composables/useToast'
import { useAuth } from '../composables/useAuth'
import { gopTin, idCuoi, tenNguoiGui, gioPhut, NHAN_TRANG_THAI } from '../utils/chat'

const { notify } = useToast()
const { user } = useAuth()

const ds = ref([])
const caDaDong = ref(false)
const chon = ref(null)        // id cuộc chat đang mở
const cuoc = ref(null)
const tin = ref([])
const aiDangTraLoi = ref(false)
const nhap = ref('')
const dangGui = ref(false)
const khung = ref(null)
let henDs = null, henTin = null

const cuaToi = computed(() => cuoc.value?.trangThai === 'NHAN_VIEN' && user.value?.id != null && cuoc.value.idNhanVien === user.value.id)

async function taiDs() {
  try { ds.value = await chatApi.danhSach(caDaDong.value) } catch { /* lượt sau */ }
}

function cuonXuong() {
  nextTick(() => { if (khung.value) khung.value.scrollTop = khung.value.scrollHeight })
}

async function taiTin(dau = false) {
  if (!chon.value) return
  const id = chon.value
  try {
    const r = await chatApi.tinNv(id, dau ? 0 : idCuoi(tin.value))
    if (chon.value !== id) return
    cuoc.value = r.cuoc
    aiDangTraLoi.value = r.aiDangTraLoi
    const truoc = tin.value.length
    tin.value = dau ? r.tin : gopTin(tin.value, r.tin)
    if (dau || tin.value.length > truoc) cuonXuong()
  } catch { /* lượt sau */ }
}

async function moCuoc(id) {
  chon.value = id
  tin.value = []
  cuoc.value = null
  nhap.value = ''
  await taiTin(true)
  taiDs()
}

async function thaoTac(fn, thanhCong) {
  try {
    cuoc.value = await fn(chon.value)
    if (thanhCong) notify(thanhCong, 'success')
    await taiTin()
    taiDs()
  } catch (e) {
    notify(e?.response?.data?.message || 'Không thực hiện được', 'warning')
  }
}

async function gui() {
  const s = nhap.value.trim()
  if (!s || dangGui.value || !chon.value) return
  dangGui.value = true
  try {
    const t = await chatApi.nvGui(chon.value, s)
    nhap.value = ''
    tin.value = gopTin(tin.value, [t])
    cuonXuong()
    await taiTin()
    taiDs()
  } catch (e) {
    notify(e?.response?.data?.message || 'Gửi không được', 'warning')
  } finally { dangGui.value = false }
}

function phim(e) {
  if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); gui() }
}

onMounted(() => {
  taiDs()
  henDs = setInterval(taiDs, 4000)
  henTin = setInterval(() => taiTin(), 2500)
})
onBeforeUnmount(() => { clearInterval(henDs); clearInterval(henTin) })

const NHAN_NGUOI_GUI_CUOI = { KHACH: 'Khách: ', AI: 'AI: ', NHAN_VIEN: 'NV: ', HE_THONG: '' }
</script>

<template>
  <AppShell>
    <PageHeader title="Chat với khách">
      <template #actions>
        <label class="form-check-label small d-flex align-items-center gap-1">
          <input v-model="caDaDong" type="checkbox" class="form-check-input" @change="taiDs"> Hiện cả cuộc đã đóng (7 ngày)
        </label>
      </template>
    </PageHeader>

    <div class="chat-nv card border-0 shadow-sm">
      <div class="cnv-ds">
        <div v-if="!ds.length" class="text-muted small p-3">Chưa có cuộc trò chuyện nào.</div>
        <button v-for="c in ds" :key="c.id" type="button" class="cnv-muc" :class="{ active: c.id === chon }"
                :data-testid="'cuoc-' + c.id" @click="moCuoc(c.id)">
          <div class="d-flex align-items-center gap-2">
            <span class="fw-semibold text-truncate">{{ c.tenKhach }}</span>
            <i v-if="c.coTaiKhoan" class="bi bi-person-check text-primary" title="Khách có tài khoản"></i>
            <span class="ms-auto small text-muted">{{ gioPhut(c.tinCuoiLuc) }}</span>
          </div>
          <div class="small text-muted text-truncate">{{ NHAN_NGUOI_GUI_CUOI[c.nguoiGuiCuoi] || '' }}{{ c.tinCuoi }}</div>
          <div class="d-flex gap-1 mt-1 flex-wrap">
            <span v-if="c.canNhanVien" class="badge text-bg-danger" data-testid="can-nv">Cần nhân viên</span>
            <span class="badge" :class="c.trangThai === 'NHAN_VIEN' ? 'text-bg-primary' : c.trangThai === 'DONG' ? 'text-bg-secondary' : 'text-bg-light border'">
              {{ c.trangThai === 'NHAN_VIEN' ? (c.tenNhanVien || 'Nhân viên') : NHAN_TRANG_THAI[c.trangThai] }}
            </span>
            <span v-if="c.soChuaDoc" class="badge rounded-pill text-bg-warning ms-auto" data-testid="chua-doc">{{ c.soChuaDoc }}</span>
          </div>
        </button>
      </div>

      <div class="cnv-noi">
        <div v-if="!chon" class="m-auto text-muted">Chọn một cuộc trò chuyện ở bên trái.</div>
        <template v-else>
          <div class="cnv-dau">
            <div class="flex-grow-1 min-w-0">
              <div class="fw-semibold text-truncate">{{ ds.find(x => x.id === chon)?.tenKhach || 'Khách' }}</div>
              <div class="small text-muted" data-testid="cnv-trang-thai">
                <template v-if="cuoc?.trangThai === 'NHAN_VIEN'">Đang do {{ cuaToi ? 'bạn' : cuoc.tenNhanVien }} phụ trách — AI đã dừng</template>
                <template v-else-if="cuoc?.trangThai === 'DONG'">Đã đóng</template>
                <template v-else>Trợ lý AI đang trả lời{{ cuoc?.canNhanVien ? ' — khách cần nhân viên' : '' }}</template>
              </div>
            </div>
            <button v-if="!cuaToi" type="button" class="btn btn-sm btn-primary" data-testid="nhan" @click="thaoTac(chatApi.nhan, 'Đã nhận cuộc trò chuyện — AI dừng trả lời')">
              <i class="bi bi-person-raised-hand"></i> Nhận
            </button>
            <button v-if="cuaToi" type="button" class="btn btn-sm btn-outline-secondary" data-testid="tra-ai" @click="thaoTac(chatApi.traAi, 'Đã trả lại cho trợ lý AI')">
              <i class="bi bi-robot"></i> Trả lại AI
            </button>
            <button v-if="cuoc && cuoc.trangThai !== 'DONG'" type="button" class="btn btn-sm btn-outline-danger" data-testid="dong" @click="thaoTac(chatApi.dong, 'Đã đóng cuộc trò chuyện')">
              <i class="bi bi-x-circle"></i> Đóng
            </button>
          </div>
          <div ref="khung" class="cnv-than">
            <template v-for="t in tin" :key="t.id">
              <div v-if="t.nguoiGui === 'HE_THONG'" class="cnv-ht">{{ t.noiDung }}</div>
              <div v-else class="cnv-dong" :class="t.nguoiGui === 'KHACH' ? 'trai' : 'phai'">
                <div class="cnv-ten">{{ tenNguoiGui(t, true) }} · {{ gioPhut(t.thoiGian) }}</div>
                <div class="cnv-bong" :class="t.nguoiGui.toLowerCase()">{{ t.noiDung }}</div>
              </div>
            </template>
            <div v-if="aiDangTraLoi" class="cnv-ht"><i class="bi bi-robot"></i> Trợ lý AI đang trả lời...</div>
          </div>
          <div class="cnv-chan">
            <div v-if="!cuaToi && cuoc?.trangThai !== 'DONG'" class="small text-muted mb-1">Gõ trả lời sẽ tự nhận cuộc trò chuyện (AI dừng).</div>
            <div class="d-flex gap-2">
              <textarea v-model="nhap" class="form-control" rows="2" maxlength="1000" placeholder="Nhập tin nhắn cho khách... (Enter để gửi, Shift+Enter xuống dòng)"
                        data-testid="nv-nhap" @keydown="phim"></textarea>
              <button type="button" class="btn btn-primary" :disabled="dangGui || !nhap.trim()" data-testid="nv-gui" @click="gui">
                <i class="bi bi-send-fill"></i> Gửi
              </button>
            </div>
          </div>
        </template>
      </div>
    </div>
  </AppShell>
</template>

<style scoped>
.chat-nv { display:flex; height:calc(100vh - 170px); min-height:420px; overflow:hidden; border-radius:12px; }
.cnv-ds { width:300px; flex-shrink:0; border-right:1px solid var(--c-border, #e5e7eb); overflow-y:auto; }
.cnv-muc { display:block; width:100%; text-align:left; border:none; background:none; padding:10px 12px; border-bottom:1px solid #f0f1f3; }
.cnv-muc:hover { background:#f6f7f9; }
.cnv-muc.active { background:#e7f0ff; }
/* #209: min-height:0 để khung tin nhắn tự cuộn — không thì nhiều tin sẽ đẩy ô nhập ra ngoài khung (bị che) */
.cnv-noi { flex:1; display:flex; flex-direction:column; min-width:0; min-height:0; }
.cnv-dau { display:flex; align-items:center; gap:8px; padding:10px 14px; border-bottom:1px solid #e5e7eb; }
.cnv-than { flex:1; min-height:0; overflow-y:auto; padding:14px; background:#f6f7f9; display:flex; flex-direction:column; gap:8px; }
.cnv-dong { display:flex; flex-direction:column; max-width:75%; }
.cnv-dong.trai { align-self:flex-start; align-items:flex-start; }
.cnv-dong.phai { align-self:flex-end; align-items:flex-end; }
.cnv-ten { font-size:11px; color:#6b7280; margin:0 4px 2px; }
.cnv-bong { padding:8px 12px; border-radius:14px; font-size:14px; white-space:pre-wrap; word-break:break-word; }
.cnv-bong.khach { background:#fff; border:1px solid #e5e7eb; }
.cnv-bong.ai { background:#eef2f7; color:#374151; }
.cnv-bong.nhan_vien { background:#0F52BA; color:#fff; }
.cnv-ht { align-self:center; font-size:12px; color:#6b7280; text-align:center; }
.cnv-chan { flex-shrink:0; padding:10px 14px; border-top:1px solid #e5e7eb; }
.cnv-chan textarea { resize:none; }
@media (max-width: 767.98px) {
  .chat-nv { flex-direction:column; height:auto; }
  .cnv-ds { width:100%; max-height:240px; border-right:none; border-bottom:1px solid #e5e7eb; }
  .cnv-noi { height:70vh; }
}
</style>
