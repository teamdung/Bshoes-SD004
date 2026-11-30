<script setup>
// #196: đơn COD lúc cửa hàng xác nhận thì kho không đủ hàng. Khách chọn Đợi hàng về (nút ở đây) hoặc
// Hủy đơn (nút Hủy đơn sẵn có của danh sách) trong 48 giờ; quá hạn đơn tự hủy.
// Chủ đơn: khách đăng nhập (token) hoặc vãng lai theo SĐT tra cứu.
import { ref, computed } from 'vue'
import { gioHangApi } from '../../api/gioHang'
import { useToast } from '../../composables/useToast'

const props = defineProps({
  don: { type: Object, required: true },
  token: { type: String, default: null },
  soDienThoai: { type: String, default: null },
})
const emit = defineEmits(['cap-nhat'])
const { notify } = useToast()

const choChon = computed(() => props.don.trangThaiCode === 10)
const dangDoi = computed(() => props.don.trangThaiCode === 11)
const han = computed(() => props.don.hanChonThieuHang
  ? new Date(props.don.hanChonThieuHang).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric' })
  : '')
const dangGui = ref(false)

async function doiHang() {
  dangGui.value = true
  try {
    const moi = await gioHangApi.doiHang(props.don.id, props.soDienThoai, props.token)
    notify(`${props.don.ma}: cửa hàng sẽ báo bạn khi hàng về`, 'success')
    emit('cap-nhat', moi)
  } catch (e) {
    notify(e?.response?.data?.message || 'Không gửi được lựa chọn — vui lòng thử lại', 'warning')
  } finally { dangGui.value = false }
}
</script>

<template>
  <div v-if="choChon" class="alert alert-warning py-2 px-3 mt-2 mb-0 small" data-testid="thieu-hang">
    <div class="fw-semibold"><i class="bi bi-exclamation-triangle"></i> Kho tạm không đủ hàng cho đơn {{ don.ma }}</div>
    <div>Bạn chọn <b>Đợi hàng về</b> hoặc <b>Hủy đơn</b><span v-if="han"> trước {{ han }}</span>. Quá hạn chưa chọn, đơn sẽ tự hủy.</div>
    <!-- #212: đơn đã thanh toán mà kho vừa hết -->
    <div v-if="Number(don.tongTienDaThanhToan) > 0" class="mt-1" data-testid="thieu-hang-hoan-tien">
      Cửa hàng đã nhận tiền của bạn — nếu hủy (kể cả tự hủy), cửa hàng sẽ hoàn lại tiền.</div>
    <button class="btn btn-sm btn-primary mt-2" :disabled="dangGui" data-testid="doi-hang" @click="doiHang">
      <i class="bi bi-hourglass-split"></i> {{ dangGui ? 'Đang gửi...' : 'Đợi hàng về' }}
    </button>
  </div>
  <div v-else-if="dangDoi" class="alert alert-info py-2 px-3 mt-2 mb-0 small" data-testid="dang-doi-hang">
    <i class="bi bi-hourglass-split"></i> Bạn đã chọn đợi hàng về. Khi hàng về đủ, cửa hàng sẽ xác nhận lại đơn và báo cho bạn.
  </div>
</template>
