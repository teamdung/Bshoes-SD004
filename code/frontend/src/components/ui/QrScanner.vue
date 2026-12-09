<script setup>
// Hộp quét mã QR / mã vạch dùng chung cho MỌI chỗ quét: Bán tại quầy, Sản phẩm, Danh sách biến thể, form Nhân viên (QR CCCD). Quét bằng camera, hoặc #269 chọn ảnh
// có mã QR / mã vạch (ảnh tem tải về, ảnh chụp màn hình, ảnh chụp bằng điện thoại). Đọc được thì phát 'detected' như camera.
import { ref, watch, nextTick, onBeforeUnmount } from 'vue'
import { BrowserMultiFormatReader } from '@zxing/browser'
import AppModal from './AppModal.vue'
import AppButton from './AppButton.vue'

const props = defineProps({ open: Boolean })
const emit = defineEmits(['update:open', 'detected'])

const videoEl = ref(null)
const fileEl = ref(null)
const error = ref('')
const dangDoc = ref(false)
let controls = null

// Đóng hộp trước, đợi hiệu ứng đóng của bootstrap (~300ms) xong mới báo kết quả: màn nhận kết quả có thể chuyển trang ngay
// (vd Sản phẩm → chi tiết); chuyển trang lúc hộp còn đang đóng làm bootstrap lỗi "Cannot read properties of null (reading 'style')".
function xong(text) {
  stop()
  emit('update:open', false)
  setTimeout(() => emit('detected', text), 350)
}

async function start() {
  error.value = ''
  try {
    const reader = new BrowserMultiFormatReader()
    controls = await reader.decodeFromVideoDevice(undefined, videoEl.value, (result) => {
      if (result) xong(result.getText())
    })
  } catch (e) {
    error.value = 'Không truy cập được camera (' + (e && e.message ? e.message : e) + '). Bạn có thể bấm "Chọn ảnh mã QR".'
  }
}

function stop() {
  try {
    if (controls) controls.stop()
  } catch (e) { /* ignore */ }
  controls = null
  const s = videoEl.value && videoEl.value.srcObject
  if (s) {
    s.getTracks().forEach(t => t.stop())
    videoEl.value.srcObject = null
  }
}

// #269: đọc mã từ ảnh. Ảnh chụp điện thoại thường rất lớn / mã nhỏ → thử ảnh gốc rồi thu nhỏ dần.
function taiAnh(url) {
  return new Promise((resolve, reject) => {
    const img = new Image()
    img.onload = () => resolve(img)
    img.onerror = () => reject(new Error('Không mở được ảnh'))
    img.src = url
  })
}
async function docTuAnh(file) {
  const url = URL.createObjectURL(file)
  try {
    const img = await taiAnh(url)
    const reader = new BrowserMultiFormatReader()
    const canhDai = Math.max(img.naturalWidth, img.naturalHeight) || 1
    const tiLe = [1, 1600 / canhDai, 1000 / canhDai, 600 / canhDai].filter((t, i, a) => t > 0 && t <= 1 && a.indexOf(t) === i)
    for (const t of tiLe) {
      const c = document.createElement('canvas')
      c.width = Math.max(1, Math.round(img.naturalWidth * t))
      c.height = Math.max(1, Math.round(img.naturalHeight * t))
      const g = c.getContext('2d')
      g.fillStyle = '#fff'; g.fillRect(0, 0, c.width, c.height)   // ảnh PNG nền trong suốt → nền trắng
      g.drawImage(img, 0, 0, c.width, c.height)
      try { return reader.decodeFromCanvas(c).getText() } catch { /* thử cỡ khác */ }
    }
    return null
  } finally {
    URL.revokeObjectURL(url)
  }
}
async function chonAnh(ev) {
  const f = ev.target.files?.[0]
  ev.target.value = ''
  if (!f) return
  if (!/^image\//.test(f.type)) { error.value = 'Chỉ chọn file ảnh (PNG, JPG…).'; return }
  error.value = ''
  dangDoc.value = true
  try {
    const text = await docTuAnh(f)
    if (text) xong(text)
    else error.value = 'Không tìm thấy mã QR / mã vạch trong ảnh. Hãy chọn ảnh rõ nét, mã nằm trọn trong ảnh.'
  } catch (e) {
    error.value = 'Không đọc được ảnh: ' + (e && e.message ? e.message : e)
  } finally {
    dangDoc.value = false
  }
}

watch(() => props.open, (v) => { if (v) { error.value = ''; nextTick(start) } else stop() })
onBeforeUnmount(stop)
</script>

<template>
  <AppModal :open="open" @update:open="v => emit('update:open', v)" title="Quét mã QR / Barcode">
    <video ref="videoEl" style="width:100%; border-radius:8px; background:#000" muted autoplay playsinline></video>
    <p class="text-muted small mt-2 mb-0">Đưa mã QR/vạch của sản phẩm vào khung hình, hoặc chọn ảnh có mã QR.</p>
    <p class="text-danger small mb-0" v-if="error" data-testid="qr-loi">{{ error }}</p>
    <input ref="fileEl" type="file" accept="image/*" class="d-none" data-testid="qr-file" @change="chonAnh">
    <template #footer>
      <AppButton variant="outline-primary" icon="image" :disabled="dangDoc" data-testid="qr-chon-anh" @click="fileEl?.click()">
        {{ dangDoc ? 'Đang đọc ảnh…' : 'Chọn ảnh mã QR' }}
      </AppButton>
      <AppButton variant="secondary" @click="emit('update:open', false)">Đóng</AppButton>
    </template>
  </AppModal>
</template>
