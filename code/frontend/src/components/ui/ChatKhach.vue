<script setup>
// #203 + #211: khung chat của khách với cửa hàng, kiểu Messenger. Trợ lý AI trả lời tới khi nhân viên nhận cuộc chat.
// Gửi chữ, emoji, ảnh (JPG / PNG / WEBP ≤ 5 MB). Tin nhắn cập nhật bằng hỏi lại server: 2,5 giây khi đang mở khung,
// 15 giây khi đóng (để báo tin mới).
import { ref, computed, watch, nextTick, onBeforeUnmount } from 'vue'
import { chatApi } from '../../api/chat'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { useChatKhach } from '../../composables/useChatKhach'
import ChatLuongTin from '../chat/ChatLuongTin.vue'
import ChatNhap from '../chat/ChatNhap.vue'
import ThuGiayKhung from '../chat/ThuGiayKhung.vue'
import { khoaChat, luuKhoaChat, gopTin, idCuoi, moTaTrangThai } from '../../utils/chat'

const { mo, coTinMoi } = useChatKhach()
const { isAuthed, getToken } = useCustomerAuth()

const cuoc = ref(null)        // { id, khoa, trangThai, canNhanVien, tenNhanVien, nhanVienOnline, aiDangTraLoi }
const tin = ref([])
const loi = ref('')
const dangGui = ref(false)
const khung = ref(null)
let hen = null

// #245: 2 tab — chat với cửa hàng | Thử giày AI (nhớ tab đang mở trên trình duyệt này)
const TAB_KEY = 'bshoes.chat.tab'
const tab = ref((() => { try { return localStorage.getItem(TAB_KEY) === 'thu-giay' ? 'thu-giay' : 'cua-hang' } catch { return 'cua-hang' } })())
watch(tab, (t) => { try { localStorage.setItem(TAB_KEY, t) } catch { /* bỏ qua */ } if (t === 'cua-hang') cuonXuong() })
const trangThai = computed(() => tab.value === 'thu-giay' ? 'Trợ lý phối đồ AI' : moTaTrangThai(cuoc.value))
const hienGapNv = computed(() => cuoc.value && cuoc.value.trangThai !== 'NHAN_VIEN' && !cuoc.value.canNhanVien)

function cuonXuong() {
  nextTick(() => { if (khung.value) khung.value.scrollTop = khung.value.scrollHeight })
}
// ảnh vừa tải xong: đang ở gần cuối thì cuộn tiếp xuống cuối (đang kéo lên đọc tin cũ thì để yên)
function anhTai() {
  const el = khung.value
  if (el && el.scrollHeight - el.scrollTop - el.clientHeight < 400) el.scrollTop = el.scrollHeight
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

function sauKhiGui(t) {
  tin.value = gopTin(tin.value, [t])
  if (cuoc.value.trangThai !== 'NHAN_VIEN') cuoc.value = { ...cuoc.value, aiDangTraLoi: true }
  cuonXuong()
  setTimeout(hoiTin, 1200)
}

async function gui(noiDung, xong) {
  if (!cuoc.value) return
  dangGui.value = true
  loi.value = ''
  try {
    sauKhiGui(await chatApi.khachGui(cuoc.value.khoa, noiDung))
    xong()
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Gửi không được — vui lòng thử lại'
  } finally { dangGui.value = false }
}

async function guiAnh(file) {
  if (!cuoc.value) return
  dangGui.value = true
  loi.value = ''
  try {
    sauKhiGui(await chatApi.khachGuiAnh(cuoc.value.khoa, file))
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Gửi ảnh không được — vui lòng thử lại'
  } finally { dangGui.value = false }
}

async function gapNhanVien() {
  try { nhanKetQua(await chatApi.goiNhanVien(cuoc.value.khoa)) } catch (e) {
    loi.value = e?.response?.data?.message || 'Không gửi được yêu cầu — vui lòng thử lại'
  }
}
</script>

<template>
  <div v-if="mo" class="ck" role="dialog" aria-label="Chat với cửa hàng" data-testid="chat-khach">
    <div class="ck-dau">
      <span class="ck-logo"><img src="/favicon.svg" alt=""><i class="ck-online" :class="{ bat: cuoc?.nhanVienOnline || cuoc?.trangThai === 'NHAN_VIEN' }"></i></span>
      <div class="flex-grow-1" style="min-width:0">
        <div class="fw-bold">BShoes</div>
        <div class="ck-tt text-truncate" data-testid="chat-trang-thai">{{ trangThai }}</div>
      </div>
      <button type="button" class="ck-x" aria-label="Thu nhỏ chat" @click="mo = false"><i class="bi bi-dash-lg"></i></button>
      <button type="button" class="ck-x" aria-label="Đóng chat" @click="mo = false"><i class="bi bi-x-lg"></i></button>
    </div>
    <div class="ck-tabs" role="tablist">
      <button type="button" role="tab" class="ck-tab" :class="{ on: tab === 'cua-hang' }" :aria-selected="tab === 'cua-hang'"
              data-testid="tab-chat-cua-hang" @click="tab = 'cua-hang'"><i class="bi bi-chat-dots"></i> Chat với cửa hàng</button>
      <button type="button" role="tab" class="ck-tab" :class="{ on: tab === 'thu-giay' }" :aria-selected="tab === 'thu-giay'"
              data-testid="tab-thu-giay" @click="tab = 'thu-giay'"><i class="bi bi-stars"></i> Thử giày AI</button>
    </div>
    <ThuGiayKhung v-show="tab === 'thu-giay'" :hien="mo && tab === 'thu-giay'" />
    <div v-show="tab === 'cua-hang'" ref="khung" class="ck-than">
      <div class="ck-gioi-thieu">
        <span class="ck-logo lon"><img src="/favicon.svg" alt=""></span>
        <div class="fw-bold mt-2">BShoes</div>
        <div class="small text-muted">Giày chính hãng · Thường trả lời trong vài phút</div>
      </div>
      <ChatLuongTin :tin="tin" phia="khach" :ai-dang-tra-loi="!!cuoc?.aiDangTraLoi" @anh-tai="anhTai" />
    </div>
    <div v-show="tab === 'cua-hang'" class="ck-chan">
      <div v-if="loi" class="small text-danger mb-1 px-1" data-testid="chat-loi">{{ loi }}</div>
      <button v-if="hienGapNv" type="button" class="ck-gap" data-testid="gap-nhan-vien" @click="gapNhanVien">
        <i class="bi bi-person-raised-hand"></i> Gặp nhân viên
      </button>
      <ChatNhap :dang-gui="dangGui" testid="chat" @gui="gui" @gui-anh="guiAnh" @loi="m => (loi = m)" />
    </div>
  </div>
</template>

<style scoped>
.ck { position:fixed; right:16px; bottom:76px; z-index:1045; width:380px; height:600px; max-height:calc(100vh - 100px);
  background:#fff; border-radius:12px; box-shadow:0 12px 36px rgba(16,24,40,.25); display:flex; flex-direction:column; overflow:hidden; }
.ck-dau { display:flex; align-items:center; gap:10px; padding:8px 6px 8px 12px; border-bottom:1px solid #e4e6eb; box-shadow:0 1px 2px rgba(0,0,0,.05); }
.ck-logo { position:relative; width:36px; height:36px; flex-shrink:0; border-radius:50%; background:#fff; border:1px solid #e4e6eb;
  display:inline-flex; align-items:center; justify-content:center; }
.ck-logo img { width:24px; height:24px; }
.ck-logo.lon { width:60px; height:60px; }
.ck-logo.lon img { width:40px; height:40px; }
.ck-online { position:absolute; right:-1px; bottom:-1px; width:11px; height:11px; border-radius:50%; border:2px solid #fff; background:#adb5bd; }
.ck-online.bat { background:#31a24c; }
.ck-tt { font-size:12px; color:#65676b; }
.ck-x { width:32px; height:32px; border:none; border-radius:50%; background:none; color:#0F52BA; font-size:16px; }
.ck-x:hover { background:#f0f2f5; }
/* #209: min-height:0 để khung tin tự cuộn, ô nhập luôn ở đáy */
.ck-tabs { display:flex; gap:4px; padding:6px 8px; border-bottom:1px solid #e4e6eb; flex-shrink:0; }
.ck-tab { flex:1; border:none; border-radius:16px; background:#f0f2f5; color:#444; font-size:13px; font-weight:600; padding:6px 4px; white-space:nowrap; }
.ck-tab.on { background:#0F52BA; color:#fff; }
.ck-tab:not(.on):hover { background:#e4e8ee; }
.ck-than { flex:1; min-height:0; overflow-y:auto; padding:12px; }
.ck-gioi-thieu { text-align:center; padding:8px 0 16px; }
.ck-chan { flex-shrink:0; padding:8px 8px 10px; }
.ck-gap { display:block; width:100%; margin-bottom:8px; border:1px solid #c9dcff; background:#e7f0ff; color:#0F52BA; border-radius:18px;
  padding:6px; font-size:14px; font-weight:600; }
.ck-gap:hover { background:#d6e5ff; }
@media (max-width: 575.98px) {
  .ck { right:0; bottom:0; width:100%; height:100%; max-height:none; border-radius:0; }
}
</style>
