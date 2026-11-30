<script setup>
// #203 + #211: màn Chat của nhân viên kiểu Messenger, 3 cột:
//  (1) Đoạn chat — tìm kiếm, tab Tất cả · Chưa đọc · Cần nhân viên · Đã đóng, ảnh đại diện, tin cuối, giờ, chấm chưa đọc;
//  (2) khung chat — đầu khung (ảnh + tên + trạng thái), luồng tin gom nhóm, ô nhập "Aa" + ảnh + emoji;
//  (3) thông tin khách — tài khoản / vãng lai, SĐT / email, trạng thái, Nhận · Trả lại AI · Đóng, ảnh đã gửi.
// AI trả lời tới khi nhân viên bấm Nhận hoặc gõ trả lời. Mở màn này = nhân viên đang trực tuyến (rời quá 2 phút thì
// cuộc chat đang phụ trách tự về AI). Hỏi lại server: danh sách 4 giây, tin nhắn 2,5 giây.
import { ref, computed, nextTick, onMounted, onBeforeUnmount } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import ChatLuongTin from '../components/chat/ChatLuongTin.vue'
import ChatNhap from '../components/chat/ChatNhap.vue'
import { chatApi } from '../api/chat'
import { useToast } from '../composables/useToast'
import { useAuth } from '../composables/useAuth'
import { gopTin, idCuoi, thoiGianNgan, chuCaiDau, mauAvatar, locCuocChat, TAB_CHAT, NHAN_TRANG_THAI, mocThoiGian } from '../utils/chat'

const { notify } = useToast()
const { user } = useAuth()

const ds = ref([])
const tab = ref('tat-ca')
const tim = ref('')
const chon = ref(null)        // id cuộc chat đang mở
const cuoc = ref(null)
const khach = ref(null)       // thông tin khách (cột phải)
const tin = ref([])
const aiDangTraLoi = ref(false)
const dangGui = ref(false)
const hienThongTin = ref(true)
const khung = ref(null)
let henDs = null, henTin = null

const dsLoc = computed(() => locCuocChat(ds.value, tab.value, tim.value))
const demTab = computed(() => Object.fromEntries(TAB_CHAT.map(t => [t.ma, locCuocChat(ds.value, t.ma, '').length])))
const dongChon = computed(() => ds.value.find(x => x.id === chon.value) || null)
const tenKhach = computed(() => khach.value?.ten || dongChon.value?.tenKhach || 'Khách')
const cuaToi = computed(() => cuoc.value?.trangThai === 'NHAN_VIEN' && user.value?.id != null && cuoc.value.idNhanVien === user.value.id)
const anhDaGui = computed(() => tin.value.filter(t => t.anh).map(t => t.anh).reverse())
const trangThaiChu = computed(() => {
  const c = cuoc.value
  if (!c) return ''
  if (c.trangThai === 'NHAN_VIEN') return `Đang do ${cuaToi.value ? 'bạn' : c.tenNhanVien} phụ trách — AI đã dừng`
  if (c.trangThai === 'DONG') return 'Đã đóng'
  return 'Trợ lý AI đang trả lời' + (c.canNhanVien ? ' — khách cần nhân viên' : '')
})

async function taiDs() {
  try { ds.value = await chatApi.danhSach(true) } catch { /* lượt sau */ }
}

function cuonXuong() {
  nextTick(() => { if (khung.value) khung.value.scrollTop = khung.value.scrollHeight })
}
// ảnh vừa tải xong: đang ở gần cuối thì cuộn tiếp xuống cuối
function anhTai() {
  const el = khung.value
  if (el && el.scrollHeight - el.scrollTop - el.clientHeight < 400) el.scrollTop = el.scrollHeight
}

async function taiTin(dau = false) {
  if (!chon.value) return
  const id = chon.value
  try {
    const r = await chatApi.tinNv(id, dau ? 0 : idCuoi(tin.value))
    if (chon.value !== id) return
    cuoc.value = r.cuoc
    if (r.khach) khach.value = r.khach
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
  khach.value = null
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

async function gui(noiDung, xong) {
  if (!chon.value) return
  dangGui.value = true
  try {
    const t = await chatApi.nvGui(chon.value, noiDung)
    xong()
    tin.value = gopTin(tin.value, [t])
    cuonXuong()
    await taiTin()
    taiDs()
  } catch (e) {
    notify(e?.response?.data?.message || 'Gửi không được', 'warning')
  } finally { dangGui.value = false }
}

async function guiAnh(file) {
  if (!chon.value) return
  dangGui.value = true
  try {
    const t = await chatApi.nvGuiAnh(chon.value, file)
    tin.value = gopTin(tin.value, [t])
    cuonXuong()
    await taiTin()
    taiDs()
  } catch (e) {
    notify(e?.response?.data?.message || 'Gửi ảnh không được', 'warning')
  } finally { dangGui.value = false }
}

onMounted(() => {
  taiDs()
  henDs = setInterval(taiDs, 4000)
  henTin = setInterval(() => taiTin(), 2500)
})
onBeforeUnmount(() => { clearInterval(henDs); clearInterval(henTin) })

const TIEN_TO = { KHACH: '', AI: 'AI: ', NHAN_VIEN: 'Bạn: ', HE_THONG: '' }
</script>

<template>
  <AppShell>
    <div class="msg" :class="{ 'co-tt': hienThongTin && chon }">
      <!-- (1) Đoạn chat -->
      <aside class="msg-ds">
        <div class="msg-ds-dau">
          <h4 class="fw-bold mb-3">Đoạn chat</h4>
          <div class="msg-tim">
            <i class="bi bi-search"></i>
            <input v-model="tim" type="search" placeholder="Tìm khách hoặc tin nhắn" aria-label="Tìm cuộc trò chuyện" data-testid="chat-tim">
          </div>
          <div class="msg-tab" role="tablist">
            <button v-for="t in TAB_CHAT" :key="t.ma" type="button" role="tab" :aria-selected="tab === t.ma" class="msg-tab-nut"
                    :class="{ active: tab === t.ma }" :data-testid="'tab-' + t.ma" @click="tab = t.ma">
              {{ t.nhan }}<span v-if="t.ma !== 'tat-ca' && t.ma !== 'da-dong' && demTab[t.ma]" class="msg-tab-dem">{{ demTab[t.ma] }}</span>
            </button>
          </div>
        </div>
        <div class="msg-ds-than">
          <div v-if="!dsLoc.length" class="text-muted small p-3 text-center">{{ tim ? 'Không tìm thấy cuộc trò chuyện.' : 'Chưa có cuộc trò chuyện nào.' }}</div>
          <button v-for="c in dsLoc" :key="c.id" type="button" class="msg-muc" :class="{ active: c.id === chon, 'chua-doc': c.soChuaDoc > 0 }"
                  :data-testid="'cuoc-' + c.id" @click="moCuoc(c.id)">
            <span class="msg-av lon" :style="{ background: mauAvatar(c.id) }">
              {{ chuCaiDau(c.tenKhach) }}
              <i v-if="c.canNhanVien" class="msg-av-cham do" title="Khách cần nhân viên" data-testid="can-nv"></i>
            </span>
            <span class="msg-muc-giua">
              <span class="msg-muc-ten">{{ c.tenKhach }}<i v-if="c.coTaiKhoan" class="bi bi-patch-check-fill text-primary ms-1" title="Khách có tài khoản"></i></span>
              <span class="msg-muc-tin">
                <span class="text-truncate">{{ TIEN_TO[c.nguoiGuiCuoi] || '' }}{{ c.tinCuoi }}</span>
                <span class="flex-shrink-0">· {{ thoiGianNgan(c.tinCuoiLuc) }}</span>
              </span>
            </span>
            <span v-if="c.soChuaDoc" class="msg-cham" :title="`${c.soChuaDoc} tin chưa đọc`" data-testid="chua-doc"></span>
          </button>
        </div>
      </aside>

      <!-- (2) Khung chat -->
      <section class="msg-noi">
        <div v-if="!chon" class="m-auto text-center text-muted">
          <i class="bi bi-chat-dots" style="font-size:48px;color:#c9ccd1"></i>
          <div class="mt-2">Chọn một cuộc trò chuyện ở bên trái</div>
        </div>
        <template v-else>
          <header class="msg-noi-dau">
            <span class="msg-av" :style="{ background: mauAvatar(chon) }">{{ chuCaiDau(tenKhach) }}</span>
            <div class="flex-grow-1" style="min-width:0">
              <div class="fw-semibold text-truncate">{{ tenKhach }}</div>
              <div class="small text-muted text-truncate" data-testid="cnv-trang-thai">{{ trangThaiChu }}</div>
            </div>
            <button v-if="!cuaToi && cuoc?.trangThai !== 'DONG'" type="button" class="btn btn-sm btn-primary rounded-pill px-3" data-testid="nhan"
                    @click="thaoTac(chatApi.nhan, 'Đã nhận cuộc trò chuyện — AI dừng trả lời')">
              <i class="bi bi-person-raised-hand"></i> Nhận
            </button>
            <button type="button" class="nut-tron" :class="{ dang: hienThongTin }" title="Thông tin cuộc trò chuyện" aria-label="Thông tin cuộc trò chuyện"
                    data-testid="nut-thong-tin" @click="hienThongTin = !hienThongTin">
              <i class="bi bi-info-circle-fill"></i>
            </button>
          </header>
          <div ref="khung" class="msg-noi-than">
            <ChatLuongTin :tin="tin" phia="nv" :ai-dang-tra-loi="aiDangTraLoi" :ten-khach="tenKhach" :khoa-mau="chon" @anh-tai="anhTai" />
          </div>
          <footer class="msg-noi-chan">
            <div v-if="!cuaToi && cuoc?.trangThai !== 'DONG'" class="small text-muted mb-1 ps-2">Gõ trả lời sẽ tự nhận cuộc trò chuyện (AI dừng).</div>
            <ChatNhap :dang-gui="dangGui" testid="nv" @gui="gui" @gui-anh="guiAnh" @loi="m => notify(m, 'warning')" />
          </footer>
        </template>
      </section>

      <!-- (3) Thông tin khách -->
      <aside v-if="chon && hienThongTin" class="msg-tt" data-testid="cot-thong-tin">
        <div class="text-center pt-4 pb-3 px-3">
          <span class="msg-av rat-lon mx-auto" :style="{ background: mauAvatar(chon) }">{{ chuCaiDau(tenKhach) }}</span>
          <div class="fw-bold fs-5 mt-2">{{ tenKhach }}</div>
          <div class="small text-muted" data-testid="tt-loai-khach">{{ khach?.coTaiKhoan ? 'Khách có tài khoản' : 'Khách vãng lai' }}</div>
        </div>
        <div class="msg-tt-nut">
          <button v-if="!cuaToi && cuoc?.trangThai !== 'DONG'" type="button" data-testid="tt-nhan" @click="thaoTac(chatApi.nhan, 'Đã nhận cuộc trò chuyện — AI dừng trả lời')">
            <span class="nut-tron xam"><i class="bi bi-person-raised-hand"></i></span>Nhận
          </button>
          <button v-if="cuaToi" type="button" data-testid="tra-ai" @click="thaoTac(chatApi.traAi, 'Đã trả lại cho trợ lý AI')">
            <span class="nut-tron xam"><i class="bi bi-robot"></i></span>Trả lại AI
          </button>
          <button v-if="cuoc && cuoc.trangThai !== 'DONG'" type="button" data-testid="dong" @click="thaoTac(chatApi.dong, 'Đã đóng cuộc trò chuyện')">
            <span class="nut-tron xam"><i class="bi bi-x-circle"></i></span>Đóng
          </button>
        </div>
        <div class="msg-tt-muc">
          <div class="msg-tt-tieu">Thông tin khách</div>
          <div v-if="khach?.maKhachHang" class="msg-tt-dong"><i class="bi bi-person-vcard"></i>{{ khach.maKhachHang }}</div>
          <div v-if="khach?.soDienThoai" class="msg-tt-dong" data-testid="tt-sdt"><i class="bi bi-telephone"></i>{{ khach.soDienThoai }}</div>
          <div v-if="khach?.email" class="msg-tt-dong"><i class="bi bi-envelope"></i>{{ khach.email }}</div>
          <div v-if="!khach?.coTaiKhoan" class="msg-tt-dong text-muted"><i class="bi bi-incognito"></i>Chưa đăng nhập — chưa có SĐT / email</div>
          <div v-if="khach?.batDauLuc" class="msg-tt-dong"><i class="bi bi-clock-history"></i>Bắt đầu {{ mocThoiGian(khach.batDauLuc) }}</div>
        </div>
        <div class="msg-tt-muc">
          <div class="msg-tt-tieu">Trạng thái</div>
          <div class="msg-tt-dong"><i class="bi bi-chat-square-dots"></i>
            {{ cuoc?.trangThai === 'NHAN_VIEN' ? (cuoc.tenNhanVien || 'Nhân viên') + ' phụ trách' : NHAN_TRANG_THAI[cuoc?.trangThai] || '' }}</div>
          <div v-if="cuoc?.canNhanVien" class="msg-tt-dong text-danger"><i class="bi bi-exclamation-circle"></i>Khách đang cần nhân viên</div>
        </div>
        <div class="msg-tt-muc">
          <div class="msg-tt-tieu">File phương tiện</div>
          <div v-if="!anhDaGui.length" class="small text-muted px-1">Chưa có ảnh nào.</div>
          <div v-else class="msg-tt-anh" data-testid="tt-anh">
            <a v-for="a in anhDaGui" :key="a" :href="a" target="_blank" rel="noopener"><img :src="a" alt="Ảnh đã gửi" loading="lazy"></a>
          </div>
        </div>
      </aside>
    </div>
  </AppShell>
</template>

<style scoped>
.msg { display:grid; grid-template-columns:340px 1fr; height:calc(100vh - 110px); min-height:460px; background:#fff;
  border-radius:12px; box-shadow:0 1px 3px rgba(16,24,40,.08); overflow:hidden; }
.msg.co-tt { grid-template-columns:340px 1fr 300px; }
/* (1) */
.msg-ds { display:flex; flex-direction:column; min-height:0; border-right:1px solid #e4e6eb; }
.msg-ds-dau { padding:16px 16px 8px; }
.msg-tim { display:flex; align-items:center; gap:8px; background:#f0f2f5; border-radius:20px; padding:0 12px; height:38px; color:#65676b; }
.msg-tim input { flex:1; border:none; background:transparent; outline:none; font-size:15px; min-width:0; }
.msg-tab { display:flex; gap:2px; margin-top:12px; overflow-x:auto; scrollbar-width:none; }
.msg-tab-nut { flex-shrink:0; white-space:nowrap; border:none; background:none; padding:6px 9px; border-radius:18px; font-size:13px; font-weight:600; color:#050505; }
.msg-tab-nut:hover { background:#f0f2f5; }
.msg-tab-nut.active { background:#e7f0ff; color:#0F52BA; }
.msg-tab-dem { margin-left:4px; background:#dc3545; color:#fff; border-radius:10px; padding:0 6px; font-size:11px; }
.msg-ds-than { flex:1; min-height:0; overflow-y:auto; padding:0 8px 8px; }
.msg-muc { width:100%; display:flex; align-items:center; gap:12px; padding:8px; border:none; background:none; border-radius:10px; text-align:left; }
.msg-muc:hover { background:#f2f2f2; }
.msg-muc.active { background:#e7f0ff; }
.msg-muc-giua { flex:1; min-width:0; display:flex; flex-direction:column; }
.msg-muc-ten { font-size:15px; color:#050505; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.msg-muc-tin { display:flex; gap:4px; font-size:13px; color:#65676b; min-width:0; }
.msg-muc.chua-doc .msg-muc-ten, .msg-muc.chua-doc .msg-muc-tin { font-weight:700; color:#050505; }
.msg-cham { width:12px; height:12px; border-radius:50%; background:#0F52BA; flex-shrink:0; }
.msg-av { position:relative; width:40px; height:40px; border-radius:50%; color:#fff; font-weight:700; font-size:15px; flex-shrink:0;
  display:inline-flex; align-items:center; justify-content:center; }
.msg-av.lon { width:56px; height:56px; font-size:19px; }
.msg-av.rat-lon { width:80px; height:80px; font-size:28px; display:flex; }
.msg-av-cham { position:absolute; right:0; bottom:2px; width:14px; height:14px; border-radius:50%; border:2px solid #fff; }
.msg-av-cham.do { background:#dc3545; }
/* (2) */
.msg-noi { display:flex; flex-direction:column; min-width:0; min-height:0; }
.msg-noi-dau { display:flex; align-items:center; gap:10px; padding:10px 14px; border-bottom:1px solid #e4e6eb; box-shadow:0 1px 2px rgba(0,0,0,.04); }
.msg-noi-than { flex:1; min-height:0; overflow-y:auto; padding:12px 16px; }
.msg-noi-chan { flex-shrink:0; padding:8px 12px 12px; }
.nut-tron { width:36px; height:36px; flex-shrink:0; border:none; border-radius:50%; background:none; color:#0F52BA; font-size:20px;
  display:inline-flex; align-items:center; justify-content:center; }
.nut-tron:hover, .nut-tron.dang { background:#e7f0ff; }
.nut-tron.xam { background:#e4e6eb; color:#050505; font-size:18px; }
/* (3) */
.msg-tt { border-left:1px solid #e4e6eb; overflow-y:auto; min-height:0; }
.msg-tt-nut { display:flex; justify-content:center; gap:20px; padding:0 12px 12px; }
.msg-tt-nut button { border:none; background:none; display:flex; flex-direction:column; align-items:center; gap:4px; font-size:13px; color:#050505; }
.msg-tt-nut button:hover .nut-tron { background:#d8dadf; }
.msg-tt-muc { padding:8px 16px; border-top:1px solid #f0f2f5; }
.msg-tt-tieu { font-weight:700; font-size:15px; padding:8px 0; }
.msg-tt-dong { display:flex; align-items:center; gap:10px; font-size:14px; padding:5px 0; overflow-wrap:anywhere; }
.msg-tt-dong .bi { color:#65676b; font-size:16px; }
.msg-tt-anh { display:grid; grid-template-columns:repeat(3, 1fr); gap:4px; }
.msg-tt-anh img { width:100%; aspect-ratio:1; object-fit:cover; border-radius:6px; }
@media (max-width: 1279.98px) {
  .msg.co-tt { grid-template-columns:300px 1fr; }
  .msg-tt { display:none; }
}
@media (max-width: 767.98px) {
  .msg, .msg.co-tt { grid-template-columns:1fr; grid-template-rows:auto 1fr; height:auto; }
  .msg-ds { max-height:300px; border-right:none; border-bottom:1px solid #e4e6eb; }
  .msg-noi { height:75vh; }
}
</style>
