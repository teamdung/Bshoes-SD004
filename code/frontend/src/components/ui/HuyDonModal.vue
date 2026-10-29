<script setup>
// Khách tự hủy đơn Chờ xác nhận (UC-AD-41) — dùng chung cho /tai-khoan (tab Đơn hàng) và /gio-hang (tra cứu).
// Có `token` thì server xét chủ đơn theo phiên khách; không thì theo `soDienThoai`.
import { ref, computed, watch } from 'vue'
import { gioHangApi } from '../../api/gioHang'
import { vnd } from '../../utils/format'
import { lyDoHuyGui } from '../../utils/gioHang'

const props = defineProps({
  don: { type: Object, default: null },        // null = đóng
  soDienThoai: { type: String, default: '' },
  token: { type: String, default: '' },
})
const emit = defineEmits(['close', 'done'])

// Dùng khi chưa tải được danh sách từ server; cùng nội dung với HoaDonService.LY_DO_KHACH_HUY.
const MAC_DINH = ['Đổi ý, không muốn mua nữa', 'Đặt nhầm size / màu', 'Muốn đổi địa chỉ nhận hàng', 'Tìm được giá tốt hơn', 'Khác']
const dsLyDo = ref(MAC_DINH)
const chon = ref('')
const ghiThem = ref('')
const dangGui = ref(false)
const loi = ref('')
const lyDo = computed(() => lyDoHuyGui(chon.value, ghiThem.value))
// Đã thu tiền (chuyển khoản / cọc) thì hủy xong cửa hàng phải hoàn lại.
const daThu = computed(() => (props.don?.thanhToans || []).some(t => t.trangThai === 1))

watch(() => props.don, async (d) => {
  if (!d) return
  chon.value = ''; ghiThem.value = ''; loi.value = ''
  try { dsLyDo.value = (await gioHangApi.lyDoHuy()) || MAC_DINH } catch { dsLyDo.value = MAC_DINH }
})

async function xacNhan() {
  if (!lyDo.value) { loi.value = chon.value === 'Khác' ? 'Ghi rõ lý do khác.' : 'Chọn lý do hủy đơn.'; return }
  dangGui.value = true
  loi.value = ''
  try {
    const kq = await gioHangApi.huyDon(props.don.id, { soDienThoai: props.soDienThoai, lyDo: lyDo.value }, props.token || null)
    emit('done', kq)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không hủy được đơn, vui lòng thử lại.'
  } finally {
    dangGui.value = false
  }
}
</script>

<template>
  <div v-if="don" class="hd-back" @click.self="emit('close')">
    <div class="hd-modal" role="dialog" aria-modal="true" :aria-label="`Hủy đơn ${don.ma}`">
      <div class="hd-head">
        <div><i class="bi bi-x-octagon"></i> Hủy đơn {{ don.ma }}</div>
        <button class="btn-x" aria-label="Đóng" @click="emit('close')"><i class="bi bi-x-lg"></i></button>
      </div>
      <div class="hd-body">
        <p class="small text-muted mb-2">Đơn {{ vnd(don.tongTien) }} đang chờ cửa hàng xác nhận. Chọn lý do hủy:</p>
        <div class="d-flex flex-column gap-1 mb-2">
          <label v-for="l in dsLyDo" :key="l" class="form-check small mb-0">
            <input class="form-check-input" type="radio" name="ly-do-huy" :value="l" v-model="chon">
            <span class="form-check-label">{{ l }}</span>
          </label>
        </div>
        <textarea v-if="chon === 'Khác'" v-model="ghiThem" rows="2" maxlength="190" class="form-control form-control-sm mb-2"
                  placeholder="Ghi rõ lý do..." aria-label="Lý do khác"></textarea>
        <div v-if="daThu" class="alert alert-warning py-1 px-2 small mb-2">
          Đơn đã thanh toán trước — cửa hàng sẽ liên hệ để hoàn tiền sau khi hủy.
        </div>
        <div v-if="loi" class="alert alert-danger py-1 px-2 small mb-2">{{ loi }}</div>
        <div class="d-flex gap-2">
          <button class="btn btn-outline-secondary flex-fill" @click="emit('close')">Giữ đơn</button>
          <button class="btn btn-danger flex-fill" :disabled="dangGui || !lyDo" @click="xacNhan">
            {{ dangGui ? 'Đang hủy...' : 'Xác nhận hủy' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.hd-back { position: fixed; inset: 0; background: rgba(15,28,23,.55); display: flex; align-items: center; justify-content: center; z-index: 1080; padding: 16px; }
.hd-modal { background: #fff; border-radius: 14px; width: 100%; max-width: 420px; max-height: 92vh; overflow: auto; box-shadow: 0 18px 48px rgba(0,0,0,.28); }
.hd-head { background: #B42318; color: #fff; padding: 12px 16px; font-weight: 700; display: flex; justify-content: space-between; align-items: center; border-radius: 14px 14px 0 0; }
.hd-head .btn-x { background: none; border: 0; color: #fff; opacity: .85; }
.hd-body { padding: 16px; }
</style>
