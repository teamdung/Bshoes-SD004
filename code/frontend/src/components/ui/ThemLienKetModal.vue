<script setup>
// #215: thêm ngân hàng / thẻ liên kết (mô phỏng). Chỉ gửi lên để kiểm tra; server chỉ lưu ngân hàng / loại thẻ, chủ tài
// khoản, 4 số cuối, hạn thẻ — không lưu số đầy đủ, không lưu CVV.
import { ref, computed, watch } from 'vue'
import AppModal from './AppModal.vue'
import { lienKetApi } from '../../api/lienKet'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { MAU_NGAN_HANG, TEN_THE, loaiThe, dinhDangSoThe, dinhDangHetHan, tenIn, loiThemLienKet } from '../../utils/lienKet'

const props = defineProps({
  open: { type: Boolean, default: false },
  loai: { type: String, default: 'NGAN_HANG' },   // NGAN_HANG | THE
  nganHang: { type: Object, default: () => ({}) }, // { VCB: 'Vietcombank', … }
})
const emit = defineEmits(['update:open', 'xong'])
const { getToken } = useCustomerAuth()

const trong = () => ({ loai: props.loai, maNganHang: '', soTaiKhoan: '', chuTaiKhoan: '', hetHan: '', cvv: '', macDinh: false })
const f = ref(trong())
const loi = ref('')
const dangGui = ref(false)
watch(() => props.open, v => { if (v) { f.value = trong(); loi.value = '' } })

const theLoai = computed(() => loaiThe(f.value.soTaiKhoan))
const tieuDe = computed(() => f.value.loai === 'THE' ? 'Thêm thẻ tín dụng / ghi nợ' : 'Liên kết ngân hàng')

async function luu() {
  loi.value = loiThemLienKet(f.value) || ''
  if (loi.value) return
  dangGui.value = true
  try {
    const lk = await lienKetApi.them(getToken(), { ...f.value, chuTaiKhoan: tenIn(f.value.chuTaiKhoan).trim() })
    emit('update:open', false)
    emit('xong', lk)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không liên kết được — vui lòng thử lại'
  } finally { dangGui.value = false }
}
</script>

<template>
  <!-- #215: gắn vào body — mở từ trong khung giỏ hàng / chi tiết đơn vẫn nổi giữa màn hình -->
  <Teleport to="body">
  <AppModal :open="open" :title="tieuDe" @update:open="v => emit('update:open', v)">
    <div class="tlk" data-testid="them-lien-ket">
      <div class="tlk-loai mb-3" role="tablist">
        <button type="button" :class="{ on: f.loai === 'NGAN_HANG' }" data-testid="tlk-ngan-hang" @click="f.loai = 'NGAN_HANG'">
          <i class="bi bi-bank"></i> Ngân hàng (ATM / tài khoản)</button>
        <button type="button" :class="{ on: f.loai === 'THE' }" data-testid="tlk-the" @click="f.loai = 'THE'">
          <i class="bi bi-credit-card"></i> Thẻ tín dụng / ghi nợ</button>
      </div>

      <template v-if="f.loai === 'NGAN_HANG'">
        <label class="form-label small mb-1">Ngân hàng</label>
        <div class="tlk-nh mb-3" role="radiogroup" aria-label="Chọn ngân hàng">
          <button v-for="(ten, ma) in nganHang" :key="ma" type="button" class="tlk-nh-o" :class="{ on: f.maNganHang === ma }"
                  :data-testid="'nh-' + ma" @click="f.maNganHang = ma">
            <span class="tlk-logo" :style="{ background: MAU_NGAN_HANG[ma] || '#6c757d' }">{{ ma }}</span>
            <span class="small">{{ ten }}</span>
          </button>
        </div>
        <label class="form-label small mb-1" for="tlk-so">Số tài khoản / số thẻ ATM</label>
        <input id="tlk-so" v-model="f.soTaiKhoan" class="form-control mb-2" inputmode="numeric" maxlength="23" placeholder="VD: 0011 0023 4567 89" data-testid="tlk-so">
      </template>

      <template v-else>
        <label class="form-label small mb-1" for="tlk-so-the">Số thẻ</label>
        <div class="position-relative mb-2">
          <input id="tlk-so-the" :value="f.soTaiKhoan" class="form-control pe-5" inputmode="numeric" maxlength="23"
                 placeholder="1234 5678 9012 3456" data-testid="tlk-so" @input="e => (f.soTaiKhoan = dinhDangSoThe(e.target.value))">
          <span v-if="theLoai" class="tlk-loai-the" :style="{ background: MAU_NGAN_HANG[theLoai] }" data-testid="tlk-loai-the">{{ TEN_THE[theLoai] }}</span>
        </div>
        <div class="row g-2 mb-2">
          <div class="col-6">
            <label class="form-label small mb-1" for="tlk-hh">Ngày hết hạn</label>
            <input id="tlk-hh" :value="f.hetHan" class="form-control" inputmode="numeric" placeholder="MM/YY" maxlength="5" data-testid="tlk-het-han"
                   @input="e => (f.hetHan = dinhDangHetHan(e.target.value))">
          </div>
          <div class="col-6">
            <label class="form-label small mb-1" for="tlk-cvv">Mã CVV</label>
            <input id="tlk-cvv" v-model="f.cvv" class="form-control" type="password" inputmode="numeric" maxlength="4" placeholder="3 số mặt sau" data-testid="tlk-cvv" autocomplete="off">
          </div>
        </div>
      </template>

      <label class="form-label small mb-1" for="tlk-ten">{{ f.loai === 'THE' ? 'Tên in trên thẻ' : 'Tên chủ tài khoản' }}</label>
      <input id="tlk-ten" :value="f.chuTaiKhoan" class="form-control mb-2 text-uppercase" placeholder="NGUYEN VAN A" maxlength="50" data-testid="tlk-ten"
             @input="e => (f.chuTaiKhoan = tenIn(e.target.value))">
      <label class="form-check-label small d-flex align-items-center gap-2 mb-2">
        <input v-model="f.macDinh" type="checkbox" class="form-check-input mt-0"> Đặt làm phương thức thanh toán mặc định
      </label>
      <div class="small text-muted"><i class="bi bi-shield-lock"></i> Mô phỏng (đồ án): BShoes chỉ lưu 4 số cuối và tên ngân hàng / loại thẻ, không lưu số đầy đủ hay CVV.</div>
      <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0" role="alert" data-testid="tlk-loi">{{ loi }}</div>
    </div>
    <template #footer>
      <button class="btn btn-outline-secondary" @click="emit('update:open', false)">Hủy</button>
      <button class="btn btn-primary" :disabled="dangGui" data-testid="tlk-luu" @click="luu">{{ dangGui ? 'Đang liên kết…' : 'Liên kết' }}</button>
    </template>
  </AppModal>
  </Teleport>
</template>

<style scoped>
.tlk-loai { display:flex; gap:6px; }
.tlk-loai button { flex:1; border:1px solid #dee2e6; background:#fff; border-radius:8px; padding:8px; font-size:14px; }
.tlk-loai button.on { border-color:#0F52BA; color:#0F52BA; background:#e7f0ff; }
.tlk-nh { display:grid; grid-template-columns:repeat(3, 1fr); gap:6px; }
.tlk-nh-o { display:flex; flex-direction:column; align-items:center; gap:4px; border:1px solid #dee2e6; background:#fff; border-radius:8px; padding:8px 4px; }
.tlk-nh-o.on { border-color:#0F52BA; background:#e7f0ff; }
.tlk-logo { min-width:44px; padding:2px 6px; border-radius:4px; color:#fff; font-size:11px; font-weight:700; text-align:center; }
.tlk-loai-the { position:absolute; right:8px; top:50%; transform:translateY(-50%); color:#fff; font-size:11px; font-weight:700; padding:2px 6px; border-radius:4px; }
</style>
