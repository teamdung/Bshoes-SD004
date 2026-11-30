<script setup>
// #215: chọn phương thức thanh toán kiểu Shopee — danh sách các ô: COD · Chuyển khoản (VietQR) · VNPay ·
// Ngân hàng liên kết · Thẻ tín dụng / ghi nợ. Hai mục liên kết chỉ cho khách đã đăng nhập: chọn ngân hàng / thẻ đã lưu
// hoặc "Thêm" ngay tại đây. v-model = 'COD' | 'BANK' | 'VNPAY' | 'CARD'; v-model:id-lien-ket = id ngân hàng / thẻ.
import { ref, computed, watch, onMounted } from 'vue'
import { lienKetApi } from '../../api/lienKet'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import ThemLienKetModal from './ThemLienKetModal.vue'
import { MAU_NGAN_HANG } from '../../utils/lienKet'

const props = defineProps({
  modelValue: { type: String, default: 'COD' },
  idLienKet: { type: Number, default: null },
  codDuoc: { type: Boolean, default: true },
})
const emit = defineEmits(['update:modelValue', 'update:idLienKet'])
const { isAuthed, getToken } = useCustomerAuth()

const ds = ref([])
const nganHang = ref({})
const nhom = ref(null)          // 'NGAN_HANG' | 'THE' đang mở
const moThem = ref(false)
const loaiThem = ref('NGAN_HANG')

const dsNganHang = computed(() => ds.value.filter(x => x.loai === 'NGAN_HANG'))
const dsThe = computed(() => ds.value.filter(x => x.loai === 'THE'))
const dangChon = computed(() => ds.value.find(x => x.id === props.idLienKet) || null)

async function tai() {
  if (!isAuthed.value) { ds.value = []; return }
  try {
    const r = await lienKetApi.danhSach(getToken())
    ds.value = r.lienKet || []
    nganHang.value = r.nganHang || {}
  } catch { ds.value = [] }
}
onMounted(tai)
watch(isAuthed, tai)

function chon(ma) {
  if (ma === 'COD' && !props.codDuoc) return
  emit('update:modelValue', ma)
  if (ma !== 'CARD') { nhom.value = null; emit('update:idLienKet', null) }
}
function moNhom(loai) {
  if (!isAuthed.value) return
  nhom.value = nhom.value === loai ? null : loai
  const list = loai === 'THE' ? dsThe.value : dsNganHang.value
  const md = list.find(x => x.macDinh) || list[0]
  if (md) chonLienKet(md)
}
function chonLienKet(lk) {
  emit('update:modelValue', 'CARD')
  emit('update:idLienKet', lk.id)
  nhom.value = lk.loai
}
function themMoi(loai) {
  loaiThem.value = loai
  moThem.value = true
}
async function daThem(lk) {
  await tai()
  chonLienKet(lk)
}
const laNhomDangChon = (loai) => props.modelValue === 'CARD' && dangChon.value?.loai === loai
</script>

<template>
  <div class="cpt" data-testid="chon-phuong-thuc">
    <!-- 3 phương thức không cần liên kết -->
    <div class="cpt-hang">
      <button type="button" class="cpt-o" :class="{ on: modelValue === 'COD', khoa: !codDuoc }" :disabled="!codDuoc" data-testid="ht-cod" @click="chon('COD')">
        <i class="bi bi-cash-stack"></i><span>Thanh toán khi nhận hàng</span></button>
      <button type="button" class="cpt-o" :class="{ on: modelValue === 'BANK' }" data-testid="ht-bank" @click="chon('BANK')">
        <i class="bi bi-qr-code"></i><span>Chuyển khoản (VietQR)</span></button>
      <button type="button" class="cpt-o" :class="{ on: modelValue === 'VNPAY' }" data-testid="ht-vnpay" @click="chon('VNPAY')">
        <i class="bi bi-wallet2"></i><span>Ví VNPay</span></button>
      <button type="button" class="cpt-o" :class="{ on: laNhomDangChon('NGAN_HANG'), khoa: !isAuthed }" :disabled="!isAuthed" data-testid="ht-ngan-hang" @click="moNhom('NGAN_HANG')">
        <i class="bi bi-bank"></i><span>Ngân hàng liên kết</span></button>
      <button type="button" class="cpt-o" :class="{ on: laNhomDangChon('THE'), khoa: !isAuthed }" :disabled="!isAuthed" data-testid="ht-the" @click="moNhom('THE')">
        <i class="bi bi-credit-card"></i><span>Thẻ tín dụng / ghi nợ</span></button>
    </div>
    <div v-if="!isAuthed" class="small text-muted mt-1" data-testid="cpt-can-dang-nhap">
      <i class="bi bi-lock"></i> <router-link :to="{ path: '/dang-nhap', query: { redirect: '/gio-hang' } }">Đăng nhập</router-link> để thanh toán bằng ngân hàng / thẻ đã liên kết.
    </div>

    <!-- danh sách ngân hàng / thẻ của nhóm đang mở -->
    <div v-if="isAuthed && nhom" class="cpt-ds mt-2" data-testid="cpt-ds">
      <label v-for="lk in (nhom === 'THE' ? dsThe : dsNganHang)" :key="lk.id" class="cpt-lk" :class="{ on: modelValue === 'CARD' && idLienKet === lk.id }"
             :data-testid="'lk-' + lk.id">
        <input type="radio" name="cpt-lk" :checked="modelValue === 'CARD' && idLienKet === lk.id" @change="chonLienKet(lk)">
        <span class="cpt-logo" :style="{ background: MAU_NGAN_HANG[lk.maNganHang] || '#6c757d' }">{{ lk.maNganHang === 'MASTERCARD' ? 'MC' : lk.maNganHang }}</span>
        <span class="flex-grow-1">{{ lk.tenNganHang }} <span class="text-muted">•••• {{ lk.soCuoi }}</span>
          <span v-if="lk.macDinh" class="badge text-bg-light border ms-1">Mặc định</span></span>
        <span v-if="lk.hetHan" class="small text-muted">HH {{ lk.hetHan }}</span>
      </label>
      <button type="button" class="cpt-them" :data-testid="'cpt-them-' + (nhom === 'THE' ? 'the' : 'ngan-hang')" @click="themMoi(nhom)">
        <i class="bi bi-plus-circle"></i> {{ nhom === 'THE' ? 'Thêm thẻ mới' : 'Liên kết ngân hàng mới' }}</button>
    </div>

    <ThemLienKetModal v-model:open="moThem" :loai="loaiThem" :ngan-hang="nganHang" @xong="daThem" />
  </div>
</template>

<style scoped>
.cpt-hang { display:flex; flex-wrap:wrap; gap:8px; }
.cpt-o { position:relative; display:flex; align-items:center; gap:6px; border:1px solid #dee2e6; background:#fff; border-radius:6px;
  padding:8px 12px; font-size:14px; color:#212529; }
.cpt-o .bi { font-size:17px; color:#0F52BA; }
.cpt-o:hover:not(:disabled) { border-color:#0F52BA; }
.cpt-o.on { border-color:#0F52BA; color:#0F52BA; background:#e7f0ff; }
.cpt-o.on::after { content:'✓'; position:absolute; right:-1px; bottom:-1px; background:#0F52BA; color:#fff; font-size:10px; line-height:1;
  padding:2px 3px; border-top-left-radius:6px; border-bottom-right-radius:5px; }
.cpt-o.khoa { color:#adb5bd; background:#f8f9fa; }
.cpt-o.khoa .bi { color:#adb5bd; }
.cpt-ds { border:1px solid #e9ecef; border-radius:8px; padding:6px; background:#fafbfc; }
.cpt-lk { display:flex; align-items:center; gap:10px; padding:8px; border-radius:6px; cursor:pointer; font-size:14px; }
.cpt-lk:hover { background:#f1f3f5; }
.cpt-lk.on { background:#e7f0ff; }
.cpt-logo { min-width:40px; padding:2px 6px; border-radius:4px; color:#fff; font-size:11px; font-weight:700; text-align:center; }
.cpt-them { border:none; background:none; color:#0F52BA; font-size:14px; padding:8px; }
</style>
