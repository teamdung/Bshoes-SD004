<script setup>
// Thêm nhiều biến thể một lúc (UC-AD-93): chọn sản phẩm, tích nhiều màu + size → bảng mọi tổ hợp,
// điền giá / tồn chung rồi chỉnh từng dòng; tổ hợp đã có tự bỏ qua. Server lưu cả lô hoặc không gì cả.
import { ref, computed, watch } from 'vue'
import AppModal from '../ui/AppModal.vue'
import { bienTheApi } from '../../api/bienThe'
import { useToast } from '../../composables/useToast'
import { crudErrorMessage } from '../../composables/useCrud'
import { TRANG_THAI_BIEN_THE, TT_DANG_BAN } from '../../utils/bienThe'
import { toHop, apChung, loiDong, dongGui } from '../../utils/bienTheHangLoat'

const open = defineModel('open', { type: Boolean, default: false })
const props = defineProps({
  sanPhams: { type: Array, default: () => [] },      // [{ id, ten, ma, bienThe: [{ mau, size }] }]
  idSanPham: { type: Number, default: null },        // sản phẩm chọn sẵn (đang lọc / đang sửa)
  maus: { type: Array, default: () => [] },
  sizes: { type: Array, default: () => [] },
})
const emit = defineEmits(['xong'])
const { notify } = useToast()

const sp = ref(null)
const mauChon = ref([])
const sizeChon = ref([])
const chung = ref({ gia: '', giaNhap: '', ton: 10, tonToiThieu: 5, trangThai: TT_DANG_BAN })
const ds = ref([])
const dangLuu = ref(false)
const loiServer = ref('')

watch(open, mo => {
  if (!mo) return
  sp.value = props.idSanPham ?? null
  mauChon.value = []
  sizeChon.value = []
  ds.value = []
  loiServer.value = ''
  chung.value = { gia: '', giaNhap: '', ton: 10, tonToiThieu: 5, trangThai: TT_DANG_BAN }
})
const sanPham = computed(() => props.sanPhams.find(p => p.id === sp.value) || null)
// giá gợi ý: giá thấp nhất của biến thể đang có
watch(sanPham, p => {
  const gias = (p?.bienThe || []).map(v => Number(v.gia)).filter(g => g > 0)
  if (gias.length && !chung.value.gia) chung.value.gia = Math.min(...gias)
})
watch([mauChon, sizeChon, sp], () => {
  ds.value = toHop(mauChon.value, sizeChon.value, sanPham.value?.bienThe || [], { ...chung.value }, ds.value)
}, { deep: true })

function apDung() { ds.value = apChung(ds.value, chung.value) }
function chonHet(gt) { ds.value = ds.value.map(r => (r.daCo ? r : { ...r, chon: gt })) }
function batTatMau(m) { mauChon.value = mauChon.value.includes(m) ? mauChon.value.filter(x => x !== m) : [...mauChon.value, m] }
function batTatSize(s) { sizeChon.value = sizeChon.value.includes(s) ? sizeChon.value.filter(x => x !== s) : [...sizeChon.value, s] }

const soMoi = computed(() => ds.value.filter(r => r.chon && !r.daCo).length)
const soDaCo = computed(() => ds.value.filter(r => r.daCo).length)
const loiDongs = computed(() => ds.value.map(r => (r.chon && !r.daCo ? loiDong(r) : '')))
const coLoi = computed(() => loiDongs.value.some(Boolean))

async function luu() {
  loiServer.value = ''
  if (!sp.value) { notify('Chọn sản phẩm', 'warning'); return }
  if (!soMoi.value) { notify('Chưa có biến thể mới nào được chọn', 'warning'); return }
  if (coLoi.value) { notify('Có dòng chưa hợp lệ — xem cột Lỗi', 'warning'); return }
  dangLuu.value = true
  try {
    const kq = await bienTheApi.createMany(sp.value, dongGui(ds.value))
    notify(`Đã thêm ${kq.length} biến thể cho ${sanPham.value?.ten || 'sản phẩm'}`, 'success')
    open.value = false
    emit('xong', sp.value)
  } catch (e) {
    loiServer.value = crudErrorMessage(e) || 'Không thêm được biến thể'
  } finally {
    dangLuu.value = false
  }
}
</script>

<template>
  <AppModal v-model:open="open" size="lg" title="Thêm nhiều biến thể">
    <div class="tnb">
      <div class="row g-2 mb-2">
        <div class="col-md-6">
          <label class="form-label small mb-1" for="tnb-sp">Sản phẩm</label>
          <select id="tnb-sp" class="form-select form-select-sm" v-model="sp">
            <option :value="null" disabled>— Chọn sản phẩm —</option>
            <option v-for="p in sanPhams" :key="p.id" :value="p.id">{{ p.ma }} · {{ p.ten }}</option>
          </select>
        </div>
        <div class="col-md-6 small text-muted d-flex align-items-end" v-if="sanPham">
          Đang có {{ (sanPham.bienThe || []).length }} biến thể
        </div>
      </div>

      <div class="mb-2">
        <div class="small fw-semibold mb-1">Màu sắc <span class="text-muted fw-normal">({{ mauChon.length }} đã chọn)</span></div>
        <div class="chips" role="group" aria-label="Màu sắc">
          <button v-for="m in maus" :key="m" type="button" class="chip" :class="{ on: mauChon.includes(m) }" :aria-pressed="mauChon.includes(m)"
                  :disabled="!sp" @click="batTatMau(m)">{{ m }}</button>
        </div>
      </div>
      <div class="mb-2">
        <div class="small fw-semibold mb-1">Kích cỡ <span class="text-muted fw-normal">({{ sizeChon.length }} đã chọn)</span></div>
        <div class="chips" role="group" aria-label="Kích cỡ">
          <button v-for="s in sizes" :key="s" type="button" class="chip" :class="{ on: sizeChon.includes(s) }" :aria-pressed="sizeChon.includes(s)"
                  :disabled="!sp" @click="batTatSize(s)">{{ s }}</button>
        </div>
      </div>

      <div class="ap-chung row g-2 align-items-end mb-2">
        <div class="col-6 col-md"><label class="form-label small mb-1" for="tnb-gia">Giá bán</label>
          <input id="tnb-gia" type="number" min="0" step="1000" class="form-control form-control-sm text-end" v-model.number="chung.gia"></div>
        <div class="col-6 col-md"><label class="form-label small mb-1" for="tnb-gn">Giá nhập</label>
          <input id="tnb-gn" type="number" min="0" step="1000" class="form-control form-control-sm text-end" v-model.number="chung.giaNhap" placeholder="(tùy chọn)"></div>
        <div class="col-4 col-md-2"><label class="form-label small mb-1" for="tnb-ton">Tồn</label>
          <input id="tnb-ton" type="number" min="0" class="form-control form-control-sm text-end" v-model.number="chung.ton"></div>
        <div class="col-8 col-md"><label class="form-label small mb-1" for="tnb-tt">Trạng thái</label>
          <select id="tnb-tt" class="form-select form-select-sm" v-model.number="chung.trangThai">
            <option v-for="t in TRANG_THAI_BIEN_THE" :key="t.value" :value="t.value">{{ t.label }}</option>
          </select></div>
        <div class="col-12 col-md-auto"><button type="button" class="btn btn-sm btn-outline-primary w-100" :disabled="!ds.length" @click="apDung">Áp cho tất cả</button></div>
      </div>

      <div v-if="!ds.length" class="text-muted small py-3 text-center border rounded">Chọn sản phẩm, rồi tích màu và kích cỡ để tạo bảng biến thể.</div>
      <div v-else class="bang">
        <table class="table table-sm align-middle mb-0">
          <thead><tr>
            <th style="width:34px"><input type="checkbox" class="form-check-input" aria-label="Chọn tất cả" :checked="soMoi > 0 && soMoi === ds.length - soDaCo" @change="chonHet($event.target.checked)"></th>
            <th class="text-center">STT</th><th>Màu</th><th>Size</th><th class="text-end">Giá bán</th><th class="text-end">Giá nhập</th><th class="text-end" style="width:80px">Tồn</th><th>Trạng thái</th><th>Lỗi</th>
          </tr></thead>
          <tbody>
            <tr v-for="(r, i) in ds" :key="r.mau + '|' + r.size" :class="{ 'da-co': r.daCo, 'bo': !r.daCo && !r.chon }">
              <td><input v-if="!r.daCo" type="checkbox" class="form-check-input" v-model="r.chon" :aria-label="`Chọn ${r.mau} ${r.size}`"></td>
              <td class="text-center">{{ i + 1 }}</td>
              <td>{{ r.mau }}</td><td>{{ r.size }}</td>
              <template v-if="r.daCo"><td colspan="5" class="text-muted small fst-italic">Đã có — bỏ qua</td></template>
              <template v-else>
                <td><input type="number" min="0" step="1000" class="form-control form-control-sm text-end" v-model.number="r.gia" :disabled="!r.chon" :aria-label="`Giá ${r.mau} ${r.size}`"></td>
                <td><input type="number" min="0" step="1000" class="form-control form-control-sm text-end" v-model.number="r.giaNhap" :disabled="!r.chon"></td>
                <td><input type="number" min="0" class="form-control form-control-sm text-end" v-model.number="r.ton" :disabled="!r.chon" :aria-label="`Tồn ${r.mau} ${r.size}`"></td>
                <td><select class="form-select form-select-sm" v-model.number="r.trangThai" :disabled="!r.chon">
                  <option v-for="t in TRANG_THAI_BIEN_THE" :key="t.value" :value="t.value">{{ t.label }}</option></select></td>
                <td class="small text-danger loi">{{ loiDongs[i] }}</td>
              </template>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loiServer" class="alert alert-danger py-2 small mt-2 mb-0" role="alert">{{ loiServer }}</div>
    </div>
    <template #footer>
      <span class="me-auto small text-muted">{{ soMoi }} biến thể mới<span v-if="soDaCo"> · {{ soDaCo }} đã có</span></span>
      <button class="btn btn-outline-secondary" @click="open = false">Đóng</button>
      <button class="btn btn-primary" :disabled="!soMoi || coLoi || dangLuu" @click="luu">
        {{ dangLuu ? 'Đang lưu...' : `Tạo ${soMoi} biến thể` }}
      </button>
    </template>
  </AppModal>
</template>

<style scoped>
.chips { display: flex; flex-wrap: wrap; gap: 6px; }
.chip { border: 1px solid var(--c-border); background: #fff; border-radius: 999px; padding: 3px 12px; font-size: 13px; }
.chip.on { background: var(--c-primary); border-color: var(--c-primary); color: #fff; }
.chip:disabled { opacity: .5; }
.ap-chung { background: #F6F8FB; border-radius: 8px; padding: 8px 4px; margin-left: 0; margin-right: 0; }
.bang { max-height: 360px; overflow: auto; border: 1px solid var(--c-border); border-radius: 8px; }
.bang thead th { position: sticky; top: 0; z-index: 1; background: var(--c-primary); color: #fff; font-size: 12px; white-space: nowrap; }
.bang td { font-size: 13px; }
.bang input.form-control { min-width: 90px; }
tr.da-co td { background: #F3F4F6; }
tr.bo td { opacity: .55; }
.loi { max-width: 180px; }
</style>
