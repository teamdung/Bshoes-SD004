<script setup>
// Tab "Đánh giá" trong màn Sản phẩm (UC-AD-44): xem mọi đánh giá, ẩn đánh giá vi phạm (kèm lý do,
// không tính vào điểm trung bình), hiện lại, trả lời khách.
import { ref, computed, onMounted } from 'vue'
import { danhGiaQlApi } from '../../api/danhGia'
import { useToast } from '../../composables/useToast'
import { boDau } from '../../utils/timKiem'
import SaoDiem from '../ui/SaoDiem.vue'

// #170: mở từ chi tiết sản phẩm → lọc sẵn theo tên sản phẩm
const props = defineProps({ tuKhoa: { type: String, default: '' } })
const { notify } = useToast()
const ds = ref([])
const dangTai = ref(true)
const loc = ref({ kw: props.tuKhoa || '', soSao: '', trangThai: '' })   // trangThai: '' | 'hien' | 'an' | 'chua-tl'
const dangSua = ref(null)       // { id, kieu: 'an' | 'tl', text }

async function tai() {
  dangTai.value = true
  try { ds.value = await danhGiaQlApi.tatCa() } catch { ds.value = [] } finally { dangTai.value = false }
}
onMounted(tai)

const dsLoc = computed(() => {
  const k = boDau(loc.value.kw.trim())
  return ds.value.filter(d =>
    (!k || boDau(`${d.tenSanPham} ${d.tenKhach} ${d.maHoaDon} ${d.noiDung || ''}`).includes(k))
    && (!loc.value.soSao || d.soSao === Number(loc.value.soSao))
    && (loc.value.trangThai !== 'hien' || !d.an)
    && (loc.value.trangThai !== 'an' || d.an)
    && (loc.value.trangThai !== 'chua-tl' || !d.traLoi))
})
const demAn = computed(() => ds.value.filter(d => d.an).length)
const demChuaTl = computed(() => ds.value.filter(d => !d.traLoi).length)

function thay(moi) { ds.value = ds.value.map(d => (d.id === moi.id ? moi : d)) }
function moAn(d) { dangSua.value = { id: d.id, kieu: 'an', text: '' } }
function moTraLoi(d) { dangSua.value = { id: d.id, kieu: 'tl', text: d.traLoi || '' } }

async function luu() {
  const s = dangSua.value
  try {
    if (s.kieu === 'an') {
      if (!s.text.trim()) { notify('Nhập lý do ẩn đánh giá', 'warning'); return }
      thay(await danhGiaQlApi.an(s.id, true, s.text.trim()))
      notify('Đã ẩn đánh giá', 'success')
    } else {
      thay(await danhGiaQlApi.traLoi(s.id, s.text))
      notify(s.text.trim() ? 'Đã gửi trả lời' : 'Đã xóa trả lời', 'success')
    }
    dangSua.value = null
  } catch (e) {
    notify(e?.response?.data?.message || 'Không lưu được', 'danger')
  }
}
async function hienLai(d) {
  try { thay(await danhGiaQlApi.an(d.id, false, null)); notify('Đã hiện lại đánh giá', 'success') }
  catch (e) { notify(e?.response?.data?.message || 'Không lưu được', 'danger') }
}
function ngay(iso) { return iso ? new Date(iso).toLocaleString('vi-VN') : '' }
</script>

<template>
  <div class="dgp">
    <div class="d-flex flex-wrap gap-2 align-items-center mb-3">
      <input v-model="loc.kw" class="form-control form-control-sm" style="max-width:280px" placeholder="Tìm sản phẩm, khách, mã HĐ, nội dung" aria-label="Tìm đánh giá">
      <select v-model="loc.soSao" class="form-select form-select-sm" style="width:120px" aria-label="Lọc số sao">
        <option value="">Mọi số sao</option>
        <option v-for="s in [5, 4, 3, 2, 1]" :key="s" :value="s">{{ s }} sao</option>
      </select>
      <select v-model="loc.trangThai" class="form-select form-select-sm" style="width:170px" aria-label="Lọc trạng thái">
        <option value="">Tất cả</option>
        <option value="hien">Đang hiện</option>
        <option value="an">Đã ẩn ({{ demAn }})</option>
        <option value="chua-tl">Chưa trả lời ({{ demChuaTl }})</option>
      </select>
      <span class="ms-auto small text-muted">{{ dsLoc.length }} / {{ ds.length }} đánh giá</span>
    </div>
    <div v-if="dangTai" class="text-muted py-4 text-center">Đang tải…</div>
    <div v-else-if="!dsLoc.length" class="text-muted py-4 text-center">Không có đánh giá.</div>
    <div v-for="d in dsLoc" :key="d.id" class="dgp-muc" :class="{ an: d.an }">
      <div class="d-flex flex-wrap align-items-center gap-2">
        <SaoDiem :diem="d.soSao" />
        <b>{{ d.tenSanPham }}</b><span v-if="d.phanLoai" class="text-muted small">· {{ d.phanLoai }}</span>
        <span class="small text-muted">— {{ d.tenKhach }} ({{ d.soDienThoai }}) · {{ d.maHoaDon }} · {{ ngay(d.ngayTao) }}</span>
        <span v-if="d.an" class="badge text-bg-secondary">Đã ẩn: {{ d.lyDoAn }}</span>
        <div class="ms-auto d-flex gap-1">
          <button class="btn btn-sm btn-outline-primary" @click="moTraLoi(d)"><i class="bi bi-reply"></i> {{ d.traLoi ? 'Sửa trả lời' : 'Trả lời' }}</button>
          <button v-if="!d.an" class="btn btn-sm btn-outline-danger" @click="moAn(d)"><i class="bi bi-eye-slash"></i> Ẩn</button>
          <button v-else class="btn btn-sm btn-outline-primary" @click="hienLai(d)"><i class="bi bi-eye"></i> Hiện lại</button>
        </div>
      </div>
      <div v-if="d.noiDung" class="small mt-1 dgp-nd">{{ d.noiDung }}</div>
      <div v-if="d.anh.length" class="d-flex gap-2 mt-1">
        <a v-for="u in d.anh" :key="u" :href="u" target="_blank" class="dgp-anh"><img :src="u" alt="Ảnh đánh giá"></a>
      </div>
      <div v-if="d.traLoi" class="small mt-1 dgp-tl"><b>Shop ({{ d.nguoiTraLoi }}):</b> {{ d.traLoi }}</div>
      <div v-if="dangSua && dangSua.id === d.id" class="mt-2 d-flex gap-2 align-items-start">
        <textarea v-model="dangSua.text" class="form-control form-control-sm" rows="2" maxlength="1000"
                  :placeholder="dangSua.kieu === 'an' ? 'Lý do ẩn (vd: ngôn từ không phù hợp, quảng cáo)' : 'Nội dung trả lời khách (để trống = xóa trả lời)'"
                  :aria-label="dangSua.kieu === 'an' ? 'Lý do ẩn' : 'Nội dung trả lời'"></textarea>
        <button class="btn btn-sm" :class="dangSua.kieu === 'an' ? 'btn-danger' : 'btn-primary'" @click="luu">{{ dangSua.kieu === 'an' ? 'Ẩn' : 'Gửi' }}</button>
        <button class="btn btn-sm btn-outline-secondary" @click="dangSua = null">Hủy</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dgp-muc { background:#fff; border:1px solid var(--c-border, #e5e9ef); border-radius:10px; padding:10px 12px; margin-bottom:8px; }
.dgp-muc.an { background:#f8f9fa; opacity:.8; }
.dgp-nd { white-space:pre-line; }
.dgp-anh { width:56px; height:56px; border-radius:6px; overflow:hidden; border:1px solid #e5e9ef; }
.dgp-anh img { width:100%; height:100%; object-fit:cover; }
.dgp-tl { background:#f1f8ff; border-radius:6px; padding:4px 8px; }
</style>
