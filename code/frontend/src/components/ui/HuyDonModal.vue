<script setup>
// Khách tự hủy đơn còn Chờ xác nhận (UC-AD-41): chọn lý do, "Khác" thì ghi rõ.
// Đơn đã thanh toán (chuyển khoản / VNPay) thì báo trước là cửa hàng sẽ hoàn tiền.
import { ref, computed, watch } from 'vue'
import AppModal from './AppModal.vue'
import { gioHangApi } from '../../api/gioHang'
import { LY_DO_HUY, loiHuy, daThanhToan } from '../../utils/huyDon'
import { vnd } from '../../utils/format'

const props = defineProps({
  don: { type: Object, default: null },          // HoaDonDto; null = đóng
  soDienThoai: { type: String, default: '' },     // khách chưa đăng nhập: SĐT đã tra cứu
  token: { type: String, default: null },         // khách đã đăng nhập
})
const emit = defineEmits(['close', 'done'])

const mo = ref(false)
const lyDo = ref('')
const chiTiet = ref('')
const loi = ref('')
const dangGui = ref(false)
watch(() => props.don, d => { mo.value = !!d; lyDo.value = ''; chiTiet.value = ''; loi.value = '' })
function dong(v) { if (!v) emit('close') }
const tienDaTra = computed(() => daThanhToan(props.don))

async function xacNhan() {
  loi.value = loiHuy(lyDo.value, chiTiet.value)
  if (loi.value) return
  dangGui.value = true
  try {
    const kq = await gioHangApi.huyDon(props.don.id, { lyDo: lyDo.value, chiTiet: chiTiet.value.trim() || null },
      props.soDienThoai || null, props.token)
    mo.value = false
    emit('done', kq)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không hủy được đơn, vui lòng thử lại'
  } finally {
    dangGui.value = false
  }
}
</script>

<template>
  <AppModal :open="mo" @update:open="dong" :title="don ? `Hủy đơn ${don.ma}` : 'Hủy đơn'">
    <template v-if="don">
      <p class="small mb-2">Chọn lý do hủy đơn. Sau khi hủy, đơn không khôi phục lại được.</p>
      <div class="d-flex flex-column gap-1 mb-2" role="radiogroup" aria-label="Lý do hủy đơn">
        <label v-for="l in LY_DO_HUY" :key="l" class="hd-ly-do" :class="{ on: lyDo === l }">
          <input type="radio" name="ly-do-huy" :value="l" v-model="lyDo"> {{ l }}
        </label>
      </div>
      <textarea v-if="lyDo" v-model="chiTiet" class="form-control form-control-sm" rows="2" maxlength="200"
                :placeholder="lyDo === 'Khác' ? 'Ghi rõ lý do (bắt buộc)' : 'Ghi thêm (không bắt buộc)'" aria-label="Chi tiết lý do"></textarea>
      <div v-if="tienDaTra > 0" class="alert alert-info py-2 small mt-2 mb-0">
        <i class="bi bi-cash-coin"></i> Bạn đã thanh toán <b>{{ vnd(tienDaTra) }}</b> — cửa hàng sẽ liên hệ hoàn tiền sau khi hủy.
      </div>
      <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0" role="alert">{{ loi }}</div>
    </template>
    <template #footer>
      <button class="btn btn-outline-secondary" @click="mo = false; emit('close')">Giữ đơn</button>
      <button class="btn btn-danger" :disabled="dangGui" @click="xacNhan"><i class="bi bi-x-circle"></i> {{ dangGui ? 'Đang hủy…' : 'Hủy đơn' }}</button>
    </template>
  </AppModal>
</template>

<style scoped>
.hd-ly-do { border:1px solid #e5e9ef; border-radius:8px; padding:7px 10px; font-size:14px; cursor:pointer; }
.hd-ly-do.on { border-color:#0F52BA; background:#E8F0FC; }
.hd-ly-do input { margin-right:6px; }
</style>
