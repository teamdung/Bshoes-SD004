<script setup>
// #245: tab "Thử giày AI" trong khung Hỗ trợ — khách đã đăng nhập gửi ảnh toàn thân / ảnh chân + câu hỏi, AI xem ảnh,
// tư vấn phối giày và gắn thẻ các mẫu thật của shop. Giới hạn tin / ảnh mỗi ngày; khách xóa được cuộc trò chuyện.
import { ref, computed, watch, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { thuGiayApi } from '../../api/thuGiay'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { thuNhoAnh } from '../../utils/thuNhoAnh'
import { GOI_Y, moTaLuot, tinTam, thayTinTam } from '../../utils/thuGiay'
import ChatLuongTin from './ChatLuongTin.vue'
import ChatNhap from './ChatNhap.vue'

const props = defineProps({ hien: { type: Boolean, default: false } })
const router = useRouter()
const route = useRoute()
const { isAuthed, getToken } = useCustomerAuth()

const tin = ref([])
const luot = ref(null)
const dangBat = ref(true)
const taoAnhBat = ref(false)   // #247: có dịch vụ tạo ảnh → hiện nút Thử lên ảnh
const dangThu = ref(null)      // id mẫu đang tạo ảnh thử
const daTai = ref(false)
const dangGui = ref(false)
const loi = ref('')
const khung = ref(null)
const nhap = ref(null)
const hetLuot = computed(() => luot.value && luot.value.conTin <= 0)

function cuonXuong() { nextTick(() => { if (khung.value) khung.value.scrollTop = khung.value.scrollHeight }) }
function anhTai() {
  const el = khung.value
  if (el && el.scrollHeight - el.scrollTop - el.clientHeight < 400) el.scrollTop = el.scrollHeight
}

async function tai() {
  if (!isAuthed.value) { tin.value = []; daTai.value = false; return }
  try {
    const r = await thuGiayApi.lay(getToken())
    tin.value = r.tin
    luot.value = r.luot
    dangBat.value = r.dangBat
    taoAnhBat.value = r.taoAnhBat
    daTai.value = true
    loi.value = ''
    cuonXuong()
  } catch (e) { loi.value = e?.response?.data?.message || 'Không tải được — vui lòng thử lại' }
}
watch(() => [props.hien, isAuthed.value], ([h]) => { if (h && !daTai.value) tai() }, { immediate: true })
watch(isAuthed, () => { daTai.value = false; if (props.hien) tai() })

async function gui(noiDung, xong, file) {
  if (dangGui.value) return
  loi.value = ''
  let tep = null
  if (file) {
    try { tep = await thuNhoAnh(file) } catch (e) { loi.value = e.message; return }
  }
  const xem = tep ? URL.createObjectURL(tep) : null
  tin.value = [...tin.value, tinTam(noiDung, xem)]
  xong()
  cuonXuong()
  dangGui.value = true
  try {
    const r = await thuGiayApi.gui(noiDung, tep, getToken())
    tin.value = thayTinTam(tin.value, [r.khach, r.ai])
    luot.value = r.luot
    cuonXuong()
  } catch (e) {
    tin.value = thayTinTam(tin.value, [])
    loi.value = e?.response?.data?.message || 'Gửi không được — vui lòng thử lại'
    nhap.value?.datChu(noiDung)
  } finally {
    dangGui.value = false
    if (xem) URL.revokeObjectURL(xem)
  }
}

// #247: ghép mẫu vào ảnh khách gửi gần nhất
const coAnhKhach = computed(() => tin.value.some(t => t.nguoiGui === 'KHACH' && t.anh && !t.tam))
async function thuAnh(p) {
  if (dangThu.value != null || dangGui.value) return
  loi.value = ''
  if (!coAnhKhach.value) {
    loi.value = 'Bạn gửi một ảnh toàn thân hoặc ảnh bàn chân trước, rồi bấm Thử lên ảnh nhé.'
    nhap.value?.chonAnh()
    return
  }
  if (luot.value && luot.value.conTaoAnh <= 0) { loi.value = `Hôm nay bạn đã tạo đủ ${luot.value.toiDaTaoAnh} ảnh thử giày. Mời bạn quay lại vào ngày mai nhé!`; return }
  dangThu.value = p.id
  cuonXuong()
  try {
    const r = await thuGiayApi.thuAnh(p.id, getToken())
    tin.value = thayTinTam(tin.value, [r.ai])
    luot.value = r.luot
    cuonXuong()
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Chưa tạo được ảnh thử — vui lòng thử lại'
  } finally { dangThu.value = null }
}

function goiY(g) {
  nhap.value?.datChu(g.chu)
  if (g.anh) nhap.value?.chonAnh()
  else nhap.value?.focus()
}

async function xoa() {
  if (!confirm('Xóa toàn bộ cuộc trò chuyện Thử giày AI (kể cả ảnh đã gửi)?')) return
  try { await thuGiayApi.xoa(getToken()); tin.value = []; loi.value = ''; await tai() } catch (e) {
    loi.value = e?.response?.data?.message || 'Không xóa được — vui lòng thử lại'
  }
}

function dangNhap() { router.push({ name: 'dang-nhap', query: { redirect: route.fullPath } }) }
</script>

<template>
  <div class="tg" data-testid="thu-giay">
    <template v-if="!isAuthed">
      <div class="tg-moi" data-testid="thu-giay-moi-dang-nhap">
        <div class="tg-icon"><i class="bi bi-stars"></i></div>
        <div class="fw-bold mt-2">Thử giày cùng BShoes</div>
        <div class="small text-muted mt-1 mb-3">Gửi ảnh bộ đồ hoặc ảnh chân, trợ lý AI sẽ gợi ý đôi giày hợp với bạn từ các mẫu đang bán.</div>
        <button type="button" class="btn btn-primary btn-sm px-4" @click="dangNhap">Đăng nhập để dùng</button>
      </div>
    </template>
    <template v-else>
      <div ref="khung" class="tg-than">
        <div class="tg-gioi-thieu">
          <div class="tg-icon"><i class="bi bi-stars"></i></div>
          <div class="fw-bold mt-2">Thử giày cùng BShoes</div>
          <div class="small text-muted">Gửi ảnh toàn thân để được gợi ý giày phối đồ, hoặc ảnh bàn chân để chọn form giày hợp.<template v-if="taoAnhBat"> Bấm <b>Thử lên ảnh</b> trên thẻ sản phẩm để xem mình đi đôi đó.</template></div>
          <div v-if="!dangBat" class="alert alert-warning py-1 px-2 small mt-2 mb-0">Tính năng đang tạm dừng.</div>
        </div>
        <div v-if="daTai && !tin.length" class="tg-goi-y">
          <button v-for="g in GOI_Y" :key="g.chu" type="button" class="tg-chip" :data-testid="'goi-y-' + GOI_Y.indexOf(g)" @click="goiY(g)">
            <i class="bi" :class="g.icon"></i> {{ g.chu }}
          </button>
        </div>
        <ChatLuongTin :tin="tin" phia="khach" :ai-dang-tra-loi="dangGui" :thu-anh="taoAnhBat" :dang-thu="dangThu"
                      @anh-tai="anhTai" @thu-anh="thuAnh" />
        <div v-if="dangThu != null" class="tg-dang-tao" data-testid="dang-tao-anh">
          <i class="bi bi-stars"></i> Đang tạo ảnh thử giày… thường mất 10–40 giây
        </div>
      </div>
      <div class="tg-chan">
        <div class="tg-thanh">
          <span data-testid="thu-giay-luot">{{ moTaLuot(luot, taoAnhBat) }}</span>
          <button v-if="tin.length" type="button" class="tg-xoa" :disabled="dangGui || dangThu != null" data-testid="thu-giay-xoa" @click="xoa">
            <i class="bi bi-trash3"></i> Xóa trò chuyện
          </button>
        </div>
        <div v-if="loi" class="small text-danger mb-1 px-1" data-testid="thu-giay-loi">{{ loi }}</div>
        <ChatNhap ref="nhap" gan-anh :dang-gui="dangGui || dangThu != null || hetLuot || !dangBat" goi-y="Hỏi về giày, hoặc gửi ảnh…" testid="thu-giay"
                  @gui="gui" @loi="m => (loi = m)" />
        <div class="tg-ghi-chu">Ảnh được lưu 30 ngày để bạn xem lại. AI có thể nhầm — hãy xem kỹ sản phẩm trước khi mua.</div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.tg { flex:1; min-height:0; display:flex; flex-direction:column; }
.tg-moi { flex:1; display:flex; flex-direction:column; align-items:center; justify-content:center; text-align:center; padding:24px; }
.tg-icon { width:56px; height:56px; border-radius:50%; margin:0 auto; background:linear-gradient(135deg,#0F52BA,#7b5cff); color:#fff;
  display:flex; align-items:center; justify-content:center; font-size:26px; }
.tg-than { flex:1; min-height:0; overflow-y:auto; padding:12px; }
.tg-gioi-thieu { text-align:center; padding:4px 8px 12px; }
.tg-goi-y { display:flex; flex-direction:column; align-items:flex-start; gap:6px; margin-bottom:8px; }
.tg-chip { border:1px solid #c9dcff; background:#f3f7ff; color:#0F52BA; border-radius:16px; padding:5px 12px; font-size:13px; text-align:left; }
.tg-chip:hover { background:#e2ecff; }
.tg-chan { flex-shrink:0; padding:6px 8px 8px; border-top:1px solid #eef0f3; }
.tg-thanh { display:flex; justify-content:space-between; align-items:center; font-size:12px; color:#65676b; padding:0 4px 6px; }
.tg-xoa { border:none; background:none; color:#65676b; font-size:12px; padding:0; }
.tg-xoa:hover { color:#d0021b; }
.tg-dang-tao { margin:8px 0 4px 36px; padding:8px 12px; border-radius:14px; background:linear-gradient(135deg,#eef3ff,#f3eeff); color:#4a3bd1;
  font-size:13px; display:inline-block; animation:tg-mo 1.2s ease-in-out infinite alternate; }
@keyframes tg-mo { from { opacity:.6 } to { opacity:1 } }
.tg-ghi-chu { font-size:11px; color:#8a8d91; text-align:center; margin-top:4px; }
</style>
