<script setup>
// #215: tab "Ngân hàng / Thẻ" ở trang Tài khoản — danh sách ngân hàng / thẻ đã liên kết (mô phỏng), thêm, xóa, đặt mặc định.
import { ref, computed, onMounted } from 'vue'
import { lienKetApi } from '../../api/lienKet'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { useToast } from '../../composables/useToast'
import ThemLienKetModal from './ThemLienKetModal.vue'
import { MAU_NGAN_HANG } from '../../utils/lienKet'

const { getToken } = useCustomerAuth()
const { notify } = useToast()
const ds = ref([])
const nganHang = ref({})
const moThem = ref(false)
const loaiThem = ref('NGAN_HANG')
const dangTai = ref(true)

const dsNganHang = computed(() => ds.value.filter(x => x.loai === 'NGAN_HANG'))
const dsThe = computed(() => ds.value.filter(x => x.loai === 'THE'))

async function tai() {
  try {
    const r = await lienKetApi.danhSach(getToken())
    ds.value = r.lienKet || []
    nganHang.value = r.nganHang || {}
  } catch (e) {
    notify(e?.response?.data?.message || 'Không tải được ngân hàng / thẻ', 'warning')
  } finally { dangTai.value = false }
}
onMounted(tai)

function them(loai) { loaiThem.value = loai; moThem.value = true }
async function daThem(lk) { notify(`Đã liên kết ${lk.tenNganHang} •••• ${lk.soCuoi}`, 'success'); await tai() }
async function macDinh(lk) {
  try { await lienKetApi.macDinh(getToken(), lk.id); await tai() } catch (e) { notify(e?.response?.data?.message || 'Không đặt được mặc định', 'warning') }
}
async function xoa(lk) {
  if (!confirm(`Hủy liên kết ${lk.tenNganHang} •••• ${lk.soCuoi}?`)) return
  try { await lienKetApi.xoa(getToken(), lk.id); notify('Đã hủy liên kết', 'success'); await tai() } catch (e) { notify(e?.response?.data?.message || 'Không hủy được', 'warning') }
}
</script>

<template>
  <div class="nht" data-testid="ngan-hang-the">
    <div v-if="dangTai" class="text-muted py-4 text-center">Đang tải...</div>
    <template v-else>
      <section v-for="nhom in [{ loai: 'NGAN_HANG', ten: 'Tài khoản ngân hàng', list: dsNganHang, nut: 'Liên kết ngân hàng' },
                                { loai: 'THE', ten: 'Thẻ tín dụng / ghi nợ', list: dsThe, nut: 'Thêm thẻ' }]" :key="nhom.loai" class="mb-4">
        <div class="d-flex align-items-center justify-content-between mb-2">
          <h6 class="fw-bold mb-0">{{ nhom.ten }}</h6>
          <button type="button" class="btn btn-sm btn-primary" :data-testid="'nht-them-' + nhom.loai" @click="them(nhom.loai)">
            <i class="bi bi-plus-lg"></i> {{ nhom.nut }}</button>
        </div>
        <div v-if="!nhom.list.length" class="nht-trong">Bạn chưa {{ nhom.loai === 'THE' ? 'thêm thẻ nào' : 'liên kết ngân hàng nào' }}.</div>
        <div v-for="lk in nhom.list" :key="lk.id" class="nht-dong" :data-testid="'nht-lk-' + lk.id">
          <span class="nht-logo" :style="{ background: MAU_NGAN_HANG[lk.maNganHang] || '#6c757d' }">{{ lk.maNganHang === 'MASTERCARD' ? 'MC' : lk.maNganHang }}</span>
          <div class="flex-grow-1">
            <div class="fw-semibold">{{ lk.tenNganHang }} <span v-if="lk.macDinh" class="badge text-bg-primary ms-1">Mặc định</span></div>
            <div class="small text-muted">{{ lk.chuTaiKhoan }} · •••• {{ lk.soCuoi }}<template v-if="lk.hetHan"> · Hết hạn {{ lk.hetHan }}</template></div>
          </div>
          <button v-if="!lk.macDinh" type="button" class="btn btn-sm btn-outline-secondary" @click="macDinh(lk)">Đặt mặc định</button>
          <button type="button" class="btn btn-sm btn-link text-danger" :data-testid="'nht-xoa-' + lk.id" @click="xoa(lk)">Hủy liên kết</button>
        </div>
      </section>
      <div class="small text-muted"><i class="bi bi-shield-lock"></i> Mô phỏng (đồ án): thanh toán bằng ngân hàng / thẻ liên kết xác thực bằng mã OTP hiện trên màn hình, không trừ tiền thật.
        BShoes chỉ lưu 4 số cuối, không lưu số đầy đủ hay CVV.</div>
    </template>
    <ThemLienKetModal v-model:open="moThem" :loai="loaiThem" :ngan-hang="nganHang" @xong="daThem" />
  </div>
</template>

<style scoped>
.nht-trong { border:1px dashed #dee2e6; border-radius:8px; padding:14px; text-align:center; color:#6c757d; font-size:14px; }
.nht-dong { display:flex; align-items:center; gap:12px; border:1px solid #e9ecef; border-radius:8px; padding:10px 12px; margin-bottom:8px; background:#fff; }
.nht-logo { min-width:48px; padding:4px 6px; border-radius:6px; color:#fff; font-size:12px; font-weight:700; text-align:center; }
</style>
