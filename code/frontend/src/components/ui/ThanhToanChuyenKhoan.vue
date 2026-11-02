<script setup>
// UC-AD-68: khối thanh toán chuyển khoản của đơn online — mã QR (số tiền + nội dung = mã đơn),
// đồng hồ đếm ngược tới hạn (60 phút), tự hỏi lại server để đổi sang "Đặt hàng thành công" khi cửa
// hàng nhận được tiền, hoặc "Đơn hàng đã hủy" khi quá hạn. Dùng ở màn đặt hàng xong và chi tiết đơn.
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { vnd } from '../../utils/format'
import { vietQrUrl, dongChoXacNhan, trangThaiChuyenKhoan, demNguoc, linkQrGiaLap } from '../../utils/thanhToan'
import { BrowserQRCodeSvgWriter } from '@zxing/browser'
import { gioHangApi } from '../../api/gioHang'

const props = defineProps({
  don: { type: Object, required: true },
  // () => Promise<HoaDonDto> — tải lại đơn này; không truyền thì chỉ đếm ngược, không tự cập nhật
  taiLai: { type: Function, default: null },
  hoiLaiMs: { type: Number, default: 10000 },
})
const emit = defineEmits(['cap-nhat'])

const bayGio = ref(Date.now())
const tt = computed(() => trangThaiChuyenKhoan(props.don))
const dong = computed(() => dongChoXacNhan(props.don))
const dem = computed(() => demNguoc(props.don, bayGio.value))

// UC-AD-69: đồ án — QR mô phỏng, quét bằng điện thoại là thanh toán xong (tắt thì dùng VietQR)
const cauHinhGiaLap = ref(null)
gioHangApi.qrGiaLapCauHinh().then(c => { cauHinhGiaLap.value = c }).catch(() => { cauHinhGiaLap.value = null })
const linkGiaLap = computed(() => linkQrGiaLap(props.don, cauHinhGiaLap.value))
const svgGiaLap = computed(() => (linkGiaLap.value ? new BrowserQRCodeSvgWriter().write(linkGiaLap.value, 200, 200).outerHTML : ''))

let dongHo = null, hoi = null, dangHoi = false
async function hoiLai() {
  if (!props.taiLai || dangHoi || tt.value !== 'cho') return
  dangHoi = true
  try {
    const moi = await props.taiLai()
    if (moi) emit('cap-nhat', moi)
  } catch { /* mạng chập chờn: lần sau hỏi lại */ } finally { dangHoi = false }
}
function batDau() {
  dungLai()
  if (tt.value !== 'cho') return
  dongHo = setInterval(() => { bayGio.value = Date.now() }, 1000)
  // hỏi lại server định kỳ: cửa hàng xác nhận tiền về / job tự hủy (chạy mỗi 30 giây) hủy đơn quá hạn
  hoi = setInterval(hoiLai, props.hoiLaiMs)
}
function dungLai() { clearInterval(dongHo); clearInterval(hoi) }
onMounted(batDau)
onBeforeUnmount(dungLai)
watch(tt, batDau)
</script>

<template>
  <div v-if="tt" class="tt-ck" :class="tt" data-testid="tt-ck">
    <!-- chờ chuyển khoản -->
    <template v-if="tt === 'cho'">
      <div class="d-flex align-items-center justify-content-between gap-2 flex-wrap mb-2">
        <div class="fw-semibold"><i class="bi bi-qr-code-scan"></i> Chờ thanh toán chuyển khoản</div>
        <div v-if="dem" class="tt-dem" :class="{ het: dem.quaHan }" role="timer" aria-live="off" data-testid="dem-nguoc">
          <i class="bi bi-stopwatch"></i> {{ dem.text }}
        </div>
      </div>
      <div class="d-flex gap-3 flex-wrap align-items-center">
        <div v-if="linkGiaLap" class="tt-qr tt-qr-gl" role="img" aria-label="Mã QR thanh toán mô phỏng" data-testid="qr-gia-lap" v-html="svgGiaLap"></div>
        <img v-else :src="vietQrUrl(dong?.soTien ?? don.tongTien, don.ma)" alt="Mã VietQR chuyển khoản" class="tt-qr">
        <div class="small flex-grow-1">
          <div>Số tiền: <b class="text-danger">{{ vnd(dong?.soTien ?? don.tongTien) }}</b></div>
          <div>Nội dung chuyển khoản: <b>{{ don.ma }}</b></div>
          <div v-if="linkGiaLap" class="tt-gl small mt-1">
            <i class="bi bi-phone"></i> <b>Thanh toán mô phỏng (đồ án):</b> mở camera điện thoại quét mã là đơn được tính đã thanh toán.
            <a :href="linkGiaLap" target="_blank" rel="noopener" class="d-block" data-testid="link-gia-lap">Hoặc mở trang thanh toán trên máy này</a>
          </div>
          <div v-else class="text-muted">Ngân hàng: Vietcombank · STK 1234567890 · BShoes</div>
          <div v-if="dem && !dem.quaHan" class="mt-2">{{ linkGiaLap ? 'Quét mã bằng camera điện thoại để thanh toán.' : '' }}
            <template v-if="!linkGiaLap">Quét mã bằng app ngân hàng và chuyển <b>đúng số tiền, đúng nội dung</b>.</template>
            Đơn sẽ <b>tự hủy sau {{ dem.text }}</b> nếu cửa hàng chưa nhận được tiền.</div>
          <div v-else-if="dem" class="mt-2 text-danger fw-semibold">Đã hết thời gian thanh toán — đơn đang được hủy…</div>
        </div>
      </div>
    </template>
    <!-- đã nhận tiền -->
    <div v-else-if="tt === 'da-tra'" class="d-flex gap-2 align-items-center" data-testid="tt-thanh-cong">
      <i class="bi bi-check-circle-fill fs-4"></i>
      <div><div class="fw-bold">Đặt hàng thành công</div>
        <div class="small">Cửa hàng đã nhận tiền chuyển khoản cho đơn {{ don.ma }}.</div></div>
    </div>
    <!-- đã hủy -->
    <div v-else class="d-flex gap-2 align-items-center" data-testid="tt-da-huy">
      <i class="bi bi-x-circle-fill fs-4"></i>
      <div><div class="fw-bold">Đơn hàng đã hủy</div>
        <div class="small">Quá thời hạn thanh toán mà chưa nhận được tiền chuyển khoản. Nếu bạn đã chuyển, cửa hàng sẽ liên hệ hoàn tiền.</div></div>
    </div>
  </div>
</template>

<style scoped>
.tt-ck { border-radius: 10px; padding: 12px 14px; text-align: left; }
.tt-ck.cho { background: #FFF8E6; border: 1px solid #FFE3A3; }
.tt-ck.da-tra { background: #E6F4EA; border: 1px solid #b7e1c4; color: #157347; }
.tt-ck.da-huy { background: #FDECEA; border: 1px solid #f5c2bd; color: #B42318; }
.tt-qr { width: 180px; max-width: 100%; background: #fff; border-radius: 8px; }
.tt-qr-gl { padding: 6px; line-height: 0; }
.tt-qr-gl :deep(svg) { width: 100%; height: auto; }
.tt-gl { background: #fff; border-radius: 6px; padding: 6px 8px; }
.tt-dem { font-variant-numeric: tabular-nums; font-weight: 800; font-size: 20px; color: #9A6700; background: #fff; border-radius: 8px; padding: 2px 10px; }
.tt-dem.het { color: #B42318; }
</style>
