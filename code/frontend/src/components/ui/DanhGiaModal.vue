<script setup>
// Khách đánh giá một sản phẩm đã mua (UC-AD-44): chọn sao, nhận xét, tối đa 5 ảnh.
// Ảnh được thu nhỏ (cạnh dài ≤ 1280px, JPEG) trên trình duyệt trước khi tải lên để dưới 1MB.
import { ref, watch } from 'vue'
import AppModal from './AppModal.vue'
import { danhGiaApi } from '../../api/danhGia'
import { kiemTraAnhDanhGia, kichThuocThuNho, DANH_GIA_TOI_DA_ANH, NHAN_SAO } from '../../utils/danhGia'

const props = defineProps({
  dong: { type: Object, default: null },     // DongDanhGia; null = đóng
  token: { type: String, default: null },
})
const emit = defineEmits(['close', 'done'])

const mo = ref(false)
const soSao = ref(5)
const noiDung = ref('')
const anh = ref([])            // url đã tải lên
const loi = ref('')
const dangTai = ref(false)
const dangGui = ref(false)
watch(() => props.dong, d => { mo.value = !!d; soSao.value = 5; noiDung.value = ''; anh.value = []; loi.value = '' })
function dongModal(v) { if (!v) emit('close') }

function thuNho(file) {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file)
    const img = new Image()
    img.onload = () => {
      const { rong, cao } = kichThuocThuNho(img.naturalWidth, img.naturalHeight)
      const c = document.createElement('canvas')
      c.width = rong; c.height = cao
      c.getContext('2d').drawImage(img, 0, 0, rong, cao)
      URL.revokeObjectURL(url)
      c.toBlob(b => (b ? resolve(new File([b], 'anh.jpg', { type: 'image/jpeg' })) : reject(new Error('thu nhỏ lỗi'))), 'image/jpeg', 0.82)
    }
    img.onerror = () => { URL.revokeObjectURL(url); reject(new Error('Ảnh hỏng hoặc không đọc được.')) }
    img.src = url
  })
}

async function chonAnh(e) {
  const files = [...(e.target.files || [])]
  e.target.value = ''
  loi.value = ''
  for (const f of files) {
    if (anh.value.length >= DANH_GIA_TOI_DA_ANH) { loi.value = `Tối đa ${DANH_GIA_TOI_DA_ANH} ảnh.`; break }
    const sai = kiemTraAnhDanhGia(f)
    if (sai) { loi.value = sai; continue }
    dangTai.value = true
    try {
      anh.value.push(await danhGiaApi.taiAnh(await thuNho(f), props.token))
    } catch (err) {
      loi.value = err?.response?.data?.message || err?.message || 'Không tải được ảnh.'
    } finally {
      dangTai.value = false
    }
  }
}

async function gui() {
  loi.value = ''
  dangGui.value = true
  try {
    const kq = await danhGiaApi.gui({ idHoaDonChiTiet: props.dong.idHoaDonChiTiet, soSao: soSao.value,
      noiDung: noiDung.value.trim() || null, anh: anh.value }, props.token)
    mo.value = false
    emit('done', kq)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không gửi được đánh giá, vui lòng thử lại'
  } finally {
    dangGui.value = false
  }
}
</script>

<template>
  <AppModal :open="mo" @update:open="dongModal" title="Đánh giá sản phẩm">
    <template v-if="dong">
      <div class="small text-muted mb-1">Đơn {{ dong.maHoaDon }}</div>
      <div class="fw-semibold">{{ dong.tenSanPham }} <span v-if="dong.phanLoai" class="text-muted fw-normal">· {{ dong.phanLoai }}</span></div>
      <div class="dg-chon-sao my-2" role="radiogroup" aria-label="Số sao">
        <button v-for="s in 5" :key="s" type="button" class="dg-sao" :class="{ on: s <= soSao }" role="radio"
                :aria-checked="s === soSao" :aria-label="`${s} sao`" @click="soSao = s">
          <i class="bi" :class="s <= soSao ? 'bi-star-fill' : 'bi-star'"></i>
        </button>
        <span class="ms-2 small fw-semibold">{{ NHAN_SAO[soSao] }}</span>
      </div>
      <textarea v-model="noiDung" class="form-control form-control-sm" rows="3" maxlength="1000"
                placeholder="Chia sẻ cảm nhận về chất lượng, kích cỡ, màu sắc… (không bắt buộc)" aria-label="Nhận xét"></textarea>
      <div class="small text-muted text-end">{{ noiDung.length }}/1000</div>
      <div class="d-flex flex-wrap gap-2 mt-1">
        <div v-for="(u, i) in anh" :key="u" class="dg-anh">
          <img :src="u" alt="Ảnh đánh giá">
          <button type="button" class="dg-xoa" aria-label="Bỏ ảnh" @click="anh.splice(i, 1)"><i class="bi bi-x"></i></button>
        </div>
        <label v-if="anh.length < DANH_GIA_TOI_DA_ANH" class="dg-them" :class="{ dis: dangTai }">
          <input type="file" accept="image/jpeg,image/png,image/webp" multiple hidden :disabled="dangTai" @change="chonAnh" data-testid="dg-file">
          <i class="bi" :class="dangTai ? 'bi-hourglass-split' : 'bi-camera'"></i>
          <span>{{ anh.length }}/{{ DANH_GIA_TOI_DA_ANH }}</span>
        </label>
      </div>
      <div class="small text-muted mt-1">Ảnh JPG, PNG, WebP; tối đa 5 ảnh.</div>
      <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0" role="alert">{{ loi }}</div>
    </template>
    <template #footer>
      <button class="btn btn-outline-secondary" @click="mo = false; emit('close')">Để sau</button>
      <button class="btn btn-success" :disabled="dangGui || dangTai" @click="gui"><i class="bi bi-send"></i> {{ dangGui ? 'Đang gửi…' : 'Gửi đánh giá' }}</button>
    </template>
  </AppModal>
</template>

<style scoped>
.dg-chon-sao { display:flex; align-items:center; }
.dg-sao { border:none; background:none; padding:0 3px; font-size:28px; color:#ced4da; line-height:1; }
.dg-sao.on { color:#f59f00; }
.dg-anh { position:relative; width:72px; height:72px; border-radius:8px; overflow:hidden; border:1px solid #e5e9ef; }
.dg-anh img { width:100%; height:100%; object-fit:cover; }
.dg-xoa { position:absolute; top:2px; right:2px; border:none; border-radius:50%; width:20px; height:20px; padding:0; line-height:1; background:rgba(0,0,0,.55); color:#fff; }
.dg-them { width:72px; height:72px; border:1px dashed #0B895A; border-radius:8px; display:flex; flex-direction:column; align-items:center; justify-content:center; color:#0B895A; cursor:pointer; font-size:12px; }
.dg-them .bi { font-size:20px; }
.dg-them.dis { opacity:.5; cursor:wait; }
</style>
