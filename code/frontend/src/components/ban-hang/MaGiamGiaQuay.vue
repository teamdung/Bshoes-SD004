<script setup>
// Mã giảm giá ở quầy (UC-AD-90) — cùng cách làm với giỏ hàng online (UC-AD-29 / 35 / 54):
// gõ mã + Áp dụng, danh sách mã kèm số tiền giảm cho đơn hiện tại, nhãn "Tốt nhất", tự áp mã giảm
// nhiều nhất (trừ khi thu ngân tự chọn / bỏ mã), gợi ý "mua thêm … để dùng mã", lý do mã hết hiệu lực.
// Mã gắn với TỪNG đơn đang mở (pos.active.phieu / voucher / tuChonMa); server tính lại khi thanh toán.
import { ref, computed, watch } from 'vue'
import { gioHangApi } from '../../api/gioHang'
import { xepPhieu, phieuTotNhat, goiYMuaThem } from '../../utils/gioHang'
import { tinhGiamGia, moTaPhieu, laFreeship } from '../../utils/voucher'
import { vnd } from '../../utils/format'

const props = defineProps({
  // trạng thái useHoaDon() gói reactive: pos.active, pos.tamTinh, pos.activeId
  pos: { type: Object, required: true },
})

// Mã freeship chỉ dùng cho đơn online — ở quầy không hiện (server cũng không nhận).
const dsPhieu = ref([])
// #186: khách đã chọn ở quầy → kèm phiếu cá nhân của khách đó; đổi khách thì tải lại
async function taiPhieu() {
  try { dsPhieu.value = ((await gioHangApi.dsPhieu(null, props.pos.active?.idKhachHang || null)) || []).filter(p => !laFreeship(p)) } catch { dsPhieu.value = [] }
}
watch(() => props.pos.active?.idKhachHang, taiPhieu, { immediate: true })

const mo = ref(false)
const maNhap = ref('')
const loi = ref('')
const dangKiemTra = ref(false)
const don = computed(() => props.pos.active)
const tong = computed(() => Number(props.pos.tamTinh) || 0)
const phieu = computed(() => don.value?.phieu || null)
const tienGiam = computed(() => tinhGiamGia(tong.value, phieu.value))
const dsXep = computed(() => xepPhieu(dsPhieu.value, tong.value))
const totNhat = computed(() => phieuTotNhat(dsPhieu.value, tong.value))
const soDung = computed(() => dsPhieu.value.filter(p => p.conHieuLuc).length)
const muaThem = computed(() => (tong.value > 0 ? goiYMuaThem(dsXep.value, tienGiam.value) : null))

function gan(p) {
  don.value.phieu = p
  don.value.voucher = p ? Number(p.id) : 0
}
/** Gõ mã: hỏi server (hiệu lực, đơn tối thiểu); `tay` = thu ngân tự nhập → thôi tự áp mã tốt nhất. */
async function apDung(tay) {
  loi.value = ''
  const ma = maNhap.value.trim()
  if (!ma) return
  dangKiemTra.value = true
  try {
    const p = await gioHangApi.kiemTraPhieu(ma, tong.value, null, don.value?.idKhachHang || null)
    if (laFreeship(p)) { loi.value = `Mã ${p.ma} là mã miễn phí vận chuyển — chỉ dùng cho đơn online.`; return }
    gan(p)
    if (tay) don.value.tuChonMa = true
    maNhap.value = ''
    mo.value = false
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không kiểm tra được mã giảm giá.'
  } finally {
    dangKiemTra.value = false
  }
}
function chon(p) {
  if (!p.conHieuLuc || !(p.tienGiam > 0)) return
  loi.value = ''
  gan(p)
  don.value.tuChonMa = true
  mo.value = false
}
function bo() { gan(null); don.value.tuChonMa = true; loi.value = '' }

// Tự áp mã giảm nhiều nhất khi tiền hàng / đơn đang xem đổi — trừ khi thu ngân đã tự chọn hay bỏ mã.
// Mã đang dùng không còn giảm được (đơn dưới mức tối thiểu) thì đổi sang mã khác hoặc bỏ.
watch([totNhat, () => props.pos.activeId], ([t]) => {
  const d = don.value
  if (!d || d.tuChonMa) return
  if (!t) { if (d.phieu && tienGiam.value === 0) gan(null); return }
  if (d.phieu?.ma !== t.ma) gan(t)
}, { immediate: true })
// đổi đơn đang xem → đóng danh sách, xóa lỗi của đơn trước
watch(() => props.pos.activeId, () => { mo.value = false; loi.value = ''; maNhap.value = '' })
</script>

<template>
  <div class="mgg">
    <button type="button" class="mgg-gon" :class="{ mo }" :aria-expanded="mo" data-testid="mgg-gon" @click="mo = !mo">
      <i class="bi bi-ticket-perforated"></i>
      <span v-if="phieu" class="flex-grow-1 text-truncate"><b>{{ phieu.ma }}</b> <span class="text-danger">−{{ vnd(tienGiam) }}</span></span>
      <span v-else-if="totNhat" class="flex-grow-1 text-truncate">Tốt nhất: <b>{{ totNhat.ma }}</b> <span class="text-danger">−{{ vnd(totNhat.tienGiam) }}</span></span>
      <span v-else class="flex-grow-1 text-truncate text-muted">{{ soDung ? `${soDung} mã có thể dùng` : 'Nhập hoặc chọn mã' }}</span>
      <i class="bi" :class="mo ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
    </button>
    <div v-if="muaThem" class="mgg-goi-y" data-testid="mgg-mua-them">
      <i class="bi bi-lightbulb"></i> Mua thêm {{ vnd(muaThem.thieu) }} để dùng mã <b>{{ muaThem.ma }}</b> (giảm {{ vnd(muaThem.giam) }})
    </div>
    <div v-if="loi && !mo" class="mgg-loi">{{ loi }}</div>

    <div v-if="mo" class="mgg-hop">
      <div class="input-group input-group-sm mb-1">
        <input class="form-control" v-model="maNhap" placeholder="Nhập mã, vd: SALE10" aria-label="Mã giảm giá"
               :disabled="dangKiemTra" data-enter-rieng @keyup.enter="apDung(true)">
        <button class="btn btn-outline-primary" :disabled="!maNhap.trim() || dangKiemTra" @click="apDung(true)">Áp dụng</button>
        <button v-if="phieu" class="btn btn-outline-secondary" @click="bo">Bỏ mã</button>
      </div>
      <div v-if="loi" class="mgg-loi mb-1">{{ loi }}</div>
      <div v-else-if="phieu" class="text-success small mb-1"><i class="bi bi-check-circle"></i> {{ phieu.ten }}</div>
      <div v-if="dsXep.length" class="mgg-ds">
        <div v-for="p in dsXep" :key="p.id" class="mgg-dong" :class="{ het: !p.conHieuLuc, chon: phieu && phieu.ma === p.ma }">
          <div class="flex-grow-1 small">
            <div><b>{{ p.ma }}</b> · {{ p.ten }}
              <span v-if="totNhat && totNhat.ma === p.ma" class="badge text-bg-success ms-1">Tốt nhất</span></div>
            <div class="text-muted">{{ moTaPhieu(p) }}</div>
            <div v-if="p.tienGiam > 0" class="text-success">Giảm {{ vnd(p.tienGiam) }} cho đơn này</div>
            <div v-else-if="p.thieu > 0" class="text-warning-emphasis">Mua thêm {{ vnd(p.thieu) }} để dùng</div>
            <div v-if="!p.conHieuLuc" class="text-danger">{{ p.lyDo }}</div>
          </div>
          <span v-if="phieu && phieu.ma === p.ma" class="badge text-bg-success">Đang dùng</span>
          <button v-else-if="p.conHieuLuc" class="btn btn-sm btn-outline-primary" :disabled="!(p.tienGiam > 0)" @click="chon(p)">Dùng</button>
          <span v-else class="badge text-bg-secondary">Hết hiệu lực</span>
        </div>
      </div>
      <div v-else class="text-muted small py-1">Chưa có mã giảm giá nào.</div>
    </div>
  </div>
</template>

<style scoped>
.mgg { color: var(--c-text); }
.mgg-gon { width: 100%; display: flex; align-items: center; gap: 8px; padding: 5px 10px; border: 0; border-radius: var(--radius-sm);
  background: #fff; color: var(--c-text); font-size: 13px; text-align: left; }
.mgg-gon .bi-ticket-perforated { color: var(--c-primary); }
.mgg-gon.mo { border-bottom-left-radius: 0; border-bottom-right-radius: 0; }
.mgg-goi-y { margin-top: 4px; font-size: 12px; color: #FFE08A; }
.mgg-loi { margin-top: 4px; font-size: 12px; color: #ffdede; }
.mgg-hop .mgg-loi { color: var(--c-danger); }
.mgg-hop { background: #fff; border-radius: 0 0 var(--radius-sm) var(--radius-sm); padding: 8px; border-top: 1px solid var(--c-border); }
.mgg-ds { max-height: 230px; overflow: auto; display: flex; flex-direction: column; gap: 6px; }
.mgg-dong { display: flex; align-items: center; gap: 8px; padding: 6px 8px; border: 1px dashed var(--c-border); border-radius: 8px; }
.mgg-dong.chon { border-style: solid; border-color: var(--c-success, #198754); background: #f0faf4; }
.mgg-dong.het { opacity: .6; }
</style>
