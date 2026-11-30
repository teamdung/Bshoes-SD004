<script setup>
// #203: khung chat của khách với cửa hàng. Trợ lý AI trả lời tới khi nhân viên nhận cuộc chat.
// Tin nhắn cập nhật bằng hỏi lại server: 2,5 giây khi đang mở khung, 15 giây khi đóng (để báo tin mới).
import { ref, computed, watch, nextTick, onBeforeUnmount } from 'vue'
import { chatApi } from '../../api/chat'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { useChatKhach } from '../../composables/useChatKhach'
import { khoaChat, luuKhoaChat, gopTin, idCuoi, moTaTrangThai, tenNguoiGui, gioPhut } from '../../utils/chat'

const { mo, coTinMoi } = useChatKhach()
const { isAuthed, getToken } = useCustomerAuth()

const cuoc = ref(null)        // { id, khoa, trangThai, canNhanVien, tenNhanVien, nhanVienOnline, aiDangTraLoi }
const tin = ref([])
const nhap = ref('')
const loi = ref('')
const dangGui = ref(false)
const khung = ref(null)
let hen = null

const trangThai = computed(() => moTaTrangThai(cuoc.value))
const hienGapNv = computed(() => cuoc.value && cuoc.value.trangThai !== 'NHAN_VIEN' && !cuoc.value.canNhanVien)

function cuonXuong() {
  nextTick(() => { if (khung.value) khung.value.scrollTop = khung.value.scrollHeight })
}

function nhanKetQua(r) {
  const { tin: moi, ...c } = r
  cuoc.value = c
  const truoc = tin.value.length
  tin.value = gopTin(tin.value, moi)
  if (tin.value.length > truoc) {
    if (mo.value) cuonXuong()
    else if (truoc > 0 && moi.some(t => t.nguoiGui !== 'KHACH')) coTinMoi.value = true
  }
}

async function khoiDong() {
  try {
    const r = await chatApi.mo(khoaChat(), isAuthed.value ? getToken() : null)
    luuKhoaChat(r.khoa)
    tin.value = []
    nhanKetQua(r)
    loi.value = ''
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không kết nối được — vui lòng thử lại'
  }
}

async function hoiTin() {
  if (!cuoc.value) return
  try { nhanKetQua(await chatApi.tinKhach(cuoc.value.khoa, idCuoi(tin.value))) } catch { /* thử lại lượt sau */ }
}

function henHoi() {
  clearTimeout(hen)
  if (!cuoc.value) return
  hen = setTimeout(async () => { await hoiTin(); henHoi() }, mo.value ? 2500 : 15000)
}

watch(mo, async (v) => {
  if (v) {
    coTinMoi.value = false
    if (!cuoc.value) await khoiDong()
    else await hoiTin()
    cuonXuong()
  }
  henHoi()
})
// đăng nhập / đăng xuất → mở lại để gắn cuộc chat với tài khoản
watch(isAuthed, () => { if (cuoc.value) khoiDong() })
onBeforeUnmount(() => clearTimeout(hen))

async function gui() {
  const s = nhap.value.trim()
  if (!s || dangGui.value || !cuoc.value) return
  dangGui.value = true
  loi.value = ''
  try {
    const t = await chatApi.khachGui(cuoc.value.khoa, s)
    nhap.value = ''
    tin.value = gopTin(tin.value, [t])
    if (cuoc.value.trangThai !== 'NHAN_VIEN') cuoc.value = { ...cuoc.value, aiDangTraLoi: true }
    cuonXuong()
    setTimeout(hoiTin, 1200)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Gửi không được — vui lòng thử lại'
  } finally { dangGui.value = false }
}

async function gapNhanVien() {
  try { nhanKetQua(await chatApi.goiNhanVien(cuoc.value.khoa)) } catch (e) {
    loi.value = e?.response?.data?.message || 'Không gửi được yêu cầu — vui lòng thử lại'
  }
}

function phim(e) {
  if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); gui() }
}
</script>

<template>
  <div v-if="mo" class="ck" role="dialog" aria-label="Chat với cửa hàng" data-testid="chat-khach">
    <div class="ck-dau">
      <div class="flex-grow-1 min-w-0">
        <div class="fw-semibold"><i class="bi bi-chat-dots-fill"></i> Chat với BShoes</div>
        <div class="ck-tt text-truncate" data-testid="chat-trang-thai">{{ trangThai }}</div>
      </div>
      <button type="button" class="btn btn-sm btn-link text-white" aria-label="Đóng chat" @click="mo = false"><i class="bi bi-x-lg"></i></button>
    </div>
    <div ref="khung" class="ck-than">
      <template v-for="t in tin" :key="t.id">
        <div v-if="t.nguoiGui === 'HE_THONG'" class="ck-ht" data-testid="chat-he-thong">{{ t.noiDung }}</div>
        <div v-else class="ck-dong" :class="t.nguoiGui === 'KHACH' ? 'phai' : 'trai'">
          <div class="ck-ten">{{ tenNguoiGui(t) }} · {{ gioPhut(t.thoiGian) }}</div>
          <div class="ck-bong" :class="t.nguoiGui.toLowerCase()" :data-testid="'tin-' + t.nguoiGui.toLowerCase()">{{ t.noiDung }}</div>
        </div>
      </template>
      <div v-if="cuoc?.aiDangTraLoi" class="ck-dong trai" data-testid="ai-dang-tra-loi">
        <div class="ck-bong ai ck-go"><span></span><span></span><span></span></div>
      </div>
    </div>
    <div class="ck-chan">
      <div v-if="loi" class="small text-danger mb-1" data-testid="chat-loi">{{ loi }}</div>
      <button v-if="hienGapNv" type="button" class="btn btn-sm btn-outline-primary mb-2 w-100" data-testid="gap-nhan-vien" @click="gapNhanVien">
        <i class="bi bi-person-raised-hand"></i> Gặp nhân viên
      </button>
      <div class="d-flex gap-2">
        <textarea v-model="nhap" class="form-control form-control-sm" rows="1" maxlength="1000" placeholder="Nhập tin nhắn..."
                  data-testid="chat-nhap" @keydown="phim"></textarea>
        <button type="button" class="btn btn-sm btn-primary" :disabled="dangGui || !nhap.trim()" aria-label="Gửi" data-testid="chat-gui" @click="gui">
          <i class="bi bi-send-fill"></i>
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.ck { position:fixed; right:16px; bottom:76px; z-index:1045; width:360px; height:520px; max-height:calc(100vh - 100px);
  background:#fff; border-radius:14px; box-shadow:0 12px 36px rgba(16,24,40,.25); display:flex; flex-direction:column; overflow:hidden; }
.ck-dau { background:#0F52BA; color:#fff; padding:10px 8px 10px 14px; display:flex; align-items:center; gap:8px; }
.ck-tt { font-size:12px; opacity:.85; }
/* #209: min-height:0 để khung tin tự cuộn, ô nhập luôn ở đáy */
.ck-than { flex:1; min-height:0; overflow-y:auto; padding:12px; background:#f6f7f9; display:flex; flex-direction:column; gap:8px; }
.ck-dong { display:flex; flex-direction:column; max-width:85%; }
.ck-dong.phai { align-self:flex-end; align-items:flex-end; }
.ck-dong.trai { align-self:flex-start; align-items:flex-start; }
.ck-ten { font-size:11px; color:#6b7280; margin:0 4px 2px; }
.ck-bong { padding:8px 12px; border-radius:14px; font-size:14px; white-space:pre-wrap; word-break:break-word; }
.ck-bong.khach { background:#0F52BA; color:#fff; border-bottom-right-radius:4px; }
.ck-bong.ai { background:#fff; border:1px solid #e5e7eb; border-bottom-left-radius:4px; }
.ck-bong.nhan_vien { background:#e7f0ff; border:1px solid #c9dcff; border-bottom-left-radius:4px; }
.ck-ht { align-self:center; font-size:12px; color:#6b7280; text-align:center; max-width:90%; }
.ck-chan { flex-shrink:0; padding:10px; border-top:1px solid #e5e7eb; }
.ck-chan textarea { resize:none; }
.ck-go { display:flex; gap:4px; padding:12px; }
.ck-go span { width:6px; height:6px; border-radius:50%; background:#9ca3af; animation:ck-nhay 1s infinite; }
.ck-go span:nth-child(2) { animation-delay:.15s; } .ck-go span:nth-child(3) { animation-delay:.3s; }
@keyframes ck-nhay { 0%, 60%, 100% { opacity:.3 } 30% { opacity:1 } }
@media (max-width: 575.98px) {
  .ck { right:0; bottom:0; width:100%; height:100%; max-height:none; border-radius:0; }
}
</style>
