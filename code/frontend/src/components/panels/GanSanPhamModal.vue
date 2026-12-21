<script setup>
// #284: hộp "Gán sản phẩm" của chương trình giảm giá — tìm (không dấu) theo mã / tên / hãng / màu / size, danh sách
// nhóm theo sản phẩm: tích sản phẩm = chọn hết biến thể chưa gán của nó, mở ra để tích riêng từng biến thể.
// 1 ô giới hạn suất chung cho lần gán. Biến thể đã có trong chương trình hiện "Đã gán", không chọn lại.
import AppModal from '../ui/AppModal.vue'
import { ref, computed, watch } from 'vue'
import { chuongTrinhGiamGiaApi as api } from '../../api/chuongTrinhGiamGia'
import { useToast } from '../../composables/useToast'
import { vnd } from '../../utils/format'
import { nhomSanPham, chonDuoc, trangThaiNhom, mucGiam } from '../../utils/chuongTrinh'

const props = defineProps({ open: Boolean, chuongTrinh: { type: Object, default: null }, bienThes: { type: Array, default: () => [] }, dangTai: Boolean })
const emit = defineEmits(['update:open', 'da-gan'])
const { notify } = useToast()

const tuKhoa = ref('')
const chon = ref(new Set())
const mo = ref(new Set())
const gioiHan = ref('')
const dangGui = ref(false)

watch(() => props.open, (v) => { if (v) { tuKhoa.value = ''; chon.value = new Set(); mo.value = new Set(); gioiHan.value = '' } })

const daGan = computed(() => new Set((props.chuongTrinh?.bienThes || []).map(b => b.idSanPhamChiTiet)))
const nhoms = computed(() => nhomSanPham(props.bienThes, tuKhoa.value, daGan.value))
const tatCaKetQua = computed(() => chonDuoc(nhoms.value))
const daChonHetKetQua = computed(() => tatCaKetQua.value.length > 0 && tatCaKetQua.value.every(id => chon.value.has(id)))
const ttNhom = (g) => trangThaiNhom(g, chon.value)

function datChon(ids, bat) {
  const s = new Set(chon.value)
  ids.forEach(id => (bat ? s.add(id) : s.delete(id)))
  chon.value = s
}
const tichNhom = (g) => datChon(chonDuoc(g), ttNhom(g) !== 'het')
const tichBienThe = (b) => datChon([b.id], !chon.value.has(b.id))
const tichKetQua = () => datChon(tatCaKetQua.value, !daChonHetKetQua.value)
function doiMo(g) {
  const s = new Set(mo.value)
  s.has(g.idSanPham) ? s.delete(g.idSanPham) : s.add(g.idSanPham)
  mo.value = s
}
// đang tìm thì tự mở nhóm (thấy ngay biến thể khớp); không tìm thì theo nút mở
const dangMo = (g) => !!tuKhoa.value.trim() || mo.value.has(g.idSanPham)

async function gan() {
  if (!chon.value.size || !props.chuongTrinh) return
  const gh = gioiHan.value === '' || gioiHan.value == null ? null : Number(gioiHan.value)
  if (gh != null && (!Number.isInteger(gh) || gh < 0)) { notify('Giới hạn suất là số nguyên ≥ 0 (bỏ trống = không giới hạn)', 'warning'); return }
  dangGui.value = true
  try {
    const n = chon.value.size
    const kq = await api.ganNhieu(props.chuongTrinh.id, [...chon.value], gh)
    notify(`Đã gán ${n} biến thể vào ${props.chuongTrinh.ma}`, 'success')
    emit('da-gan', kq)
    emit('update:open', false)
  } catch (e) {
    notify(e?.response?.data?.message || 'Không gán được biến thể', 'warning')
  } finally {
    dangGui.value = false
  }
}
</script>

<template>
  <AppModal :open="open" size="lg" :title="chuongTrinh ? `Gán sản phẩm vào ${chuongTrinh.ma} — ${chuongTrinh.ten}` : 'Gán sản phẩm'" @update:open="v => emit('update:open', v)">
    <div v-if="chuongTrinh" data-testid="gsp-hop">
      <div class="small text-muted mb-2">Mức giảm: <b>{{ mucGiam(chuongTrinh, vnd) }}</b>. Tích sản phẩm để chọn hết màu / size, hoặc mở ra chọn riêng.</div>
      <div class="d-flex gap-2 mb-2">
        <div class="input-group input-group-sm">
          <span class="input-group-text"><i class="bi bi-search"></i></span>
          <input v-model="tuKhoa" class="form-control" placeholder="Tìm mã / tên / hãng / màu / size (gõ không dấu được)" data-testid="gsp-tim" data-khong-enter>
        </div>
        <button class="btn btn-sm btn-outline-primary text-nowrap" :disabled="!tatCaKetQua.length" data-testid="gsp-chon-ket-qua" @click="tichKetQua">
          <i :class="daChonHetKetQua ? 'bi bi-dash-square' : 'bi bi-check2-square'"></i> {{ daChonHetKetQua ? 'Bỏ chọn kết quả' : 'Chọn tất cả kết quả' }}
        </button>
      </div>
      <div class="small text-muted mb-1" data-testid="gsp-dem">{{ nhoms.length }} sản phẩm · đã chọn <b class="text-body">{{ chon.size }}</b> biến thể</div>

      <div class="gsp-ds border rounded">
        <div v-if="dangTai" class="text-center text-muted py-4 small" data-testid="gsp-dang-tai"><span class="spinner-border spinner-border-sm me-1"></span> Đang tải sản phẩm…</div>
        <div v-else-if="!nhoms.length" class="text-center text-muted py-4 small">{{ tuKhoa.trim() ? `Không có sản phẩm nào khớp "${tuKhoa}"` : 'Không có sản phẩm nào để gán' }}</div>
        <div v-for="g in (dangTai ? [] : nhoms)" :key="g.idSanPham" class="gsp-nhom" :data-testid="'gsp-sp-' + g.ma">
          <div class="gsp-dong-sp">
            <input type="checkbox" class="form-check-input m-0" :checked="ttNhom(g) === 'het'" :indeterminate="ttNhom(g) === 'mot-phan'"
                   :disabled="!chonDuoc(g).length" :data-testid="'gsp-tich-sp-' + g.ma" @change="tichNhom(g)">
            <img v-if="g.anh" :src="g.anh" alt="" class="gsp-anh">
            <button type="button" class="btn btn-link p-0 text-start text-decoration-none text-body flex-grow-1 min-w-0" @click="doiMo(g)">
              <span class="fw-semibold">{{ g.ma }}</span> — {{ g.ten }} <span v-if="g.thuongHieu" class="text-muted small">· {{ g.thuongHieu }}</span>
            </button>
            <span class="small text-muted text-nowrap">{{ chonDuoc(g).filter(id => chon.has(id)).length }}/{{ g.bienThes.length }}</span>
            <button type="button" class="btn btn-sm btn-link py-0 px-1" :title="dangMo(g) ? 'Thu gọn' : 'Xem màu / size'" @click="doiMo(g)">
              <i :class="dangMo(g) ? 'bi bi-chevron-up' : 'bi bi-chevron-down'"></i></button>
          </div>
          <div v-if="dangMo(g)" class="gsp-bt">
            <label v-for="b in g.bienThes" :key="b.id" class="gsp-dong-bt" :class="{ 'text-muted': b.daGan }" :data-testid="'gsp-bt-' + b.id">
              <input type="checkbox" class="form-check-input m-0" :checked="b.daGan || chon.has(b.id)" :disabled="b.daGan" @change="tichBienThe(b)">
              <span class="small text-truncate" style="min-width:0">{{ b.sku }}</span>
              <span>{{ b.mau }} / {{ b.size }}</span>
              <span class="small text-muted">tồn {{ b.ton }}</span>
              <span class="ms-auto text-nowrap">{{ vnd(b.giaGoc) }}</span>
              <span v-if="b.daGan" class="badge text-bg-secondary">Đã gán</span>
              <span v-else-if="b.chuongTrinhKhac" class="badge text-bg-warning" :title="'Đang áp dụng: ' + b.chuongTrinhKhac">CT khác</span>
            </label>
          </div>
        </div>
      </div>

      <div class="d-flex align-items-center gap-2 mt-3">
        <label class="small text-nowrap mb-0" for="gsp-gioi-han">Giới hạn suất mỗi biến thể</label>
        <input id="gsp-gioi-han" v-model="gioiHan" type="number" min="0" step="1" class="form-control form-control-sm" style="width:130px" placeholder="Không giới hạn" data-testid="gsp-gioi-han">
        <span class="small text-muted">Bỏ trống = không giới hạn</span>
      </div>
    </div>
    <template #footer>
      <button class="btn btn-secondary btn-sm" @click="emit('update:open', false)">Hủy</button>
      <button class="btn btn-primary btn-sm" :disabled="!chon.size || dangGui" data-testid="gsp-gan" @click="gan">
        <i class="bi bi-plus-lg"></i> {{ dangGui ? 'Đang gán...' : `Gán ${chon.size} biến thể` }}</button>
    </template>
  </AppModal>
</template>

<style scoped>
.gsp-ds { max-height: 52vh; overflow-y: auto; }
.gsp-nhom + .gsp-nhom { border-top: 1px solid #e5e9ef; }
.gsp-dong-sp { display: flex; align-items: center; gap: 10px; padding: 8px 10px; background: #fafbfc; }
.gsp-anh { width: 32px; height: 32px; object-fit: cover; border-radius: 6px; }
.gsp-bt { padding: 2px 10px 6px 36px; }
.gsp-dong-bt { display: flex; align-items: center; gap: 10px; padding: 5px 4px; cursor: pointer; border-radius: 6px; margin: 0; }
.gsp-dong-bt:hover { background: #f3f6fa; }
.min-w-0 { min-width: 0; }
</style>
