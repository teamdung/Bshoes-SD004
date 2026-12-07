<script setup>
// Mã QR cho thanh toán chuyển khoản / kết hợp ở quầy (#157, như đơn online UC-AD-69): mở hộp là server
// tạo dòng chuyển khoản chờ đúng số tiền; khách quét QR bằng điện thoại = đã trả → hộp tự báo để chốt
// hóa đơn. Thu ngân vẫn bấm tay "Đã chuyển khoản" được (khách chuyển qua app ngân hàng thật).
// Tắt QR mô phỏng / không gọi được server thì hiện VietQR như trước.
import { ref, computed, watch, onBeforeUnmount } from 'vue'
import { BrowserQRCodeSvgWriter } from '@zxing/browser'
import HopThoaiQuay from './HopThoaiQuay.vue'
import { vnd } from '../../utils/format'
import { vietQrUrl, linkQrGiaLap } from '../../utils/thanhToan'
import { hoaDonApi } from '../../api/hoaDon'
import { gioHangApi } from '../../api/gioHang'

const open = defineModel('open', { type: Boolean, default: false })
const props = defineProps({
  soTien: { type: Number, default: 0 },
  nhan: { type: String, default: '' },        // vd "Chuyển khoản phần còn lại"
  maDon: { type: String, default: '' },
  idHoaDon: { type: Number, default: null },  // id hóa đơn trên server (null = chưa có / offline)
  hoiLaiMs: { type: Number, default: 2500 },
})
const emit = defineEmits(['xac-nhan'])

const duongDan = ref(null)    // /thanh-toan-gia-lap/<id>?k=… do server trả
const idThanhToan = ref(null)
const cauHinh = ref(null)
const loi = ref('')
const daNhan = ref(false)     // khách đã quét QR
let hoi = null, daChot = false

const linkGiaLap = computed(() => linkQrGiaLap({ qrGiaLap: duongDan.value }, cauHinh.value))
const svgGiaLap = computed(() => (linkGiaLap.value ? new BrowserQRCodeSvgWriter().write(linkGiaLap.value, 220, 220).outerHTML : ''))

async function moHop() {
  duongDan.value = null; idThanhToan.value = null; loi.value = ''; daNhan.value = false; daChot = false
  if (!props.idHoaDon) return
  try {
    const [r, c] = await Promise.all([
      hoaDonApi.taoQrChuyenKhoan(props.idHoaDon, props.soTien),
      gioHangApi.qrGiaLapCauHinh().catch(() => null),
    ])
    idThanhToan.value = r.idThanhToan
    duongDan.value = r.qrGiaLap
    cauHinh.value = c
    hoi = setInterval(hoiLai, props.hoiLaiMs)
  } catch (e) {
    loi.value = e?.response?.data?.message || ''
  }
}

async function hoiLai() {
  try {
    const hd = await hoaDonApi.findById(props.idHoaDon)
    if ((hd?.thanhToans || []).some(t => t.id === idThanhToan.value && t.trangThai === 1)) {
      daNhan.value = true
      xacNhan()
    }
  } catch { /* mạng chập chờn: lần sau hỏi lại */ }
}

function dung() { clearInterval(hoi); hoi = null }

function xacNhan() {
  dung()
  daChot = true
  emit('xac-nhan')
}

// Đóng hộp (Hủy / Esc / bấm ra ngoài) mà chưa chốt: bỏ dòng chờ, giỏ hàng giữ nguyên.
watch(open, mo => {
  if (mo) { moHop(); return }
  dung()
  if (!daChot && !daNhan.value && idThanhToan.value && props.idHoaDon) {
    hoaDonApi.huyQrChuyenKhoan(props.idHoaDon).catch(() => {})
  }
})
onBeforeUnmount(dung)
</script>

<template>
  <HopThoaiQuay v-model:open="open">
    <div class="text-center" data-testid="qr-quay">
      <h5 class="mb-1">Chuyển khoản</h5>
      <div class="text-muted small mb-2">Quét mã để thanh toán <b>{{ vnd(soTien) }}</b></div>
      <div v-if="nhan" class="small mb-2" style="color:#0F52BA">{{ nhan }}</div>
      <div v-if="linkGiaLap" class="qr-gl mx-auto mb-2" role="img" aria-label="Mã QR thanh toán" data-testid="qr-gia-lap" v-html="svgGiaLap"></div>
      <img v-else :src="vietQrUrl(soTien, maDon)" alt="VietQR" style="width:240px;height:240px;object-fit:contain" @error="e => e.target.style.opacity = .2" />
      <div v-if="linkGiaLap" class="small mb-3"><i class="bi bi-phone"></i> Khách quét bằng camera điện thoại — hóa đơn tự hoàn thành khi thanh toán xong.
        <div class="text-muted mt-1"><span class="spinner-grow spinner-grow-sm text-success me-1"></span>Đang chờ khách thanh toán…</div></div>
      <div v-else class="small text-muted mb-3">BShoes • VCB • 1234567890 • ND: {{ maDon }}</div>
      <div v-if="loi" class="alert alert-warning py-1 small">{{ loi }}</div>
      <div class="d-flex gap-2">
        <button class="btn btn-outline-secondary flex-fill" @click="open = false">Huỷ</button>
        <button class="btn btn-primary flex-fill" @click="xacNhan">Đã chuyển khoản</button>
      </div>
    </div>
  </HopThoaiQuay>
</template>

<style scoped>
.qr-gl { width: 240px; padding: 8px; background: #fff; border: 1px solid #e5e9ef; border-radius: 10px; line-height: 0; }
.qr-gl :deep(svg) { width: 100%; height: auto; }
</style>
