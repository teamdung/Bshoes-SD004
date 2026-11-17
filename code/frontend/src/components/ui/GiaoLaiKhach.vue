<script setup>
// #163 UC-AD-97: đơn của khách giao không thành công — báo lần gần nhất, cho khách tự cập nhật SĐT nhận,
// địa chỉ cụ thể (giữ tỉnh / thành nên phí ship không đổi) và ngày hẹn giao lại. Đơn đã chuyển hoàn hàng thì chỉ báo.
// Chủ đơn: khách đăng nhập (token) hoặc vãng lai theo SĐT đang ghi trên đơn (SĐT dùng để tra cứu đơn).
import { ref, computed, watch } from 'vue'
import { gioHangApi } from '../../api/gioHang'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { tachDiaChi, loiCapNhatGiaoLai, homNay, TOI_DA_LAN_GIAO } from '../../utils/giaoHang'

const props = defineProps({ don: { type: Object, required: true } })
const emit = defineEmits(['cap-nhat'])
const { isAuthed, getToken } = useCustomerAuth()

const thatBai = computed(() => (props.don.lanGiao || []).filter(l => l.ketQua === 'THAT_BAI'))
const cuoi = computed(() => thatBai.value[thatBai.value.length - 1])
const choGiaoLai = computed(() => props.don.trangThaiCode === 2 && thatBai.value.length > 0)
const dangHoan = computed(() => props.don.trangThaiCode === 5)
const daHoan = computed(() => props.don.trangThaiCode === 6 && Number(props.don.tienHoan) > 0)   // #165
const choLay = computed(() => props.don.trangThaiCode === 7)
const ngay = s => (s ? new Date(s).toLocaleDateString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) : '')
const vnd = n => Number(n || 0).toLocaleString('vi-VN') + ' ₫'
const tinh = computed(() => tachDiaChi(props.don.diaChi).tinh)

const mo = ref(false)
const f = ref({ soDienThoai: '', diaChiCuThe: '', ngayHen: '' })
const loi = ref('')
const dangGui = ref(false)
function moForm() {
  f.value = { soDienThoai: props.don.soDienThoai || '', diaChiCuThe: tachDiaChi(props.don.diaChi).cuThe, ngayHen: '' }
  loi.value = ''
  mo.value = true
}
watch(() => props.don.id, () => { mo.value = false })

async function gui() {
  loi.value = loiCapNhatGiaoLai(props.don, f.value)
  if (loi.value) return
  dangGui.value = true
  try {
    const moi = await gioHangApi.capNhatGiaoLai(props.don.id, {
      soDienThoaiMoi: f.value.soDienThoai.trim(),
      diaChiCuThe: f.value.diaChiCuThe.trim(),
      ngayHenGiaoLai: f.value.ngayHen || null,
    }, isAuthed.value ? null : props.don.soDienThoai, isAuthed.value ? getToken() : null)
    mo.value = false
    emit('cap-nhat', moi)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không cập nhật được, vui lòng thử lại.'
  } finally { dangGui.value = false }
}
</script>

<template>
  <div v-if="choLay" class="gl-khach small mb-2" data-testid="gl-cho-lay">
    <i class="bi bi-shop"></i> Đơn giao không thành công nên cửa hàng đang <b>giữ hàng cho bạn tới hết ngày {{ ngay(don.hanLayHang) }}</b>.
    Mời bạn đến cửa hàng nhận hàng; quá hạn, đơn sẽ bị hủy và cửa hàng hoàn lại số tiền bạn đã trả.
  </div>
  <div v-else-if="daHoan" class="gl-khach hoan small mb-2" data-testid="gl-tien-hoan">
    <i class="bi bi-cash-coin"></i> Đơn đã hoàn về cửa hàng.
    <template v-if="don.ngayHoanTien">Cửa hàng <b>đã hoàn {{ vnd(don.tienHoan) }}</b> cho bạn.</template>
    <template v-else>Cửa hàng sẽ hoàn <b>{{ vnd(don.tienHoan) }}</b> cho bạn.</template>
  </div>
  <div v-else-if="dangHoan" class="gl-khach hoan small mb-2" data-testid="gl-hoan">
    <i class="bi bi-arrow-return-left"></i> Đơn không giao được và đang được hoàn về cửa hàng. Nếu bạn đã thanh toán trước, cửa hàng sẽ liên hệ hoàn tiền.
  </div>
  <div v-else-if="choGiaoLai" class="gl-khach small mb-2" data-testid="gl-khach">
    <div class="fw-semibold"><i class="bi bi-exclamation-triangle-fill"></i> Giao không thành công lần {{ thatBai.length }}: {{ cuoi.lyDoText }}</div>
    <div>Cửa hàng sẽ giao lại (còn {{ TOI_DA_LAN_GIAO - thatBai.length }} lần).
      <template v-if="cuoi.ngayHenGiaoLai"> Hẹn giao lại ngày <b>{{ cuoi.ngayHenGiaoLai.split('-').reverse().join('/') }}</b>.</template>
      Bạn có thể cập nhật số điện thoại, địa chỉ nhận hoặc chọn ngày giao lại.</div>
    <div v-if="cuoi.khachCapNhat" class="text-success mt-1"><i class="bi bi-check-circle"></i> Đã gửi cập nhật: {{ cuoi.khachCapNhat }}</div>
    <button v-if="!mo" class="btn btn-sm btn-warning mt-2" @click="moForm">Cập nhật thông tin giao lại</button>
    <div v-else class="mt-2" data-testid="gl-form">
      <label class="form-label mb-0">Số điện thoại nhận hàng</label>
      <input v-model="f.soDienThoai" class="form-control form-control-sm mb-1" inputmode="tel" aria-label="Số điện thoại nhận hàng">
      <label class="form-label mb-0">Số nhà, tên đường, phường / xã</label>
      <input v-model="f.diaChiCuThe" class="form-control form-control-sm" maxlength="200" aria-label="Địa chỉ cụ thể">
      <div class="text-muted mb-1">Tỉnh / thành giữ nguyên: <b>{{ tinh || '—' }}</b> (phí vận chuyển không đổi)</div>
      <label class="form-label mb-0">Ngày hẹn giao lại</label>
      <input v-model="f.ngayHen" type="date" :min="homNay()" class="form-control form-control-sm mb-1" aria-label="Ngày hẹn giao lại">
      <div v-if="loi" class="text-danger mb-1">{{ loi }}</div>
      <div class="d-flex gap-2">
        <button class="btn btn-sm btn-outline-secondary" @click="mo = false">Hủy</button>
        <button class="btn btn-sm btn-primary" :disabled="dangGui" @click="gui">Gửi cập nhật</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gl-khach { background: #FFF8E6; border: 1px solid #F5D78A; border-radius: 10px; padding: 10px 12px; color: #6B4E00; }
.gl-khach.hoan { background: #F3F4F6; border-color: #E5E7EB; color: #374151; }
</style>
