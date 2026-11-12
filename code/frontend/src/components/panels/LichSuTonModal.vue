<script setup>
// Lịch sử biến động tồn của một biến thể (UC-AD-58): nhập, bán / giữ hàng, hủy / trả, điều chỉnh.
import { ref, watch } from 'vue'
import AppModal from '../ui/AppModal.vue'
import { khoApi } from '../../api/kho'
import { ngayGio } from '../../utils/format'
import { LOAI_BIEN_DONG, soCoDau } from '../../utils/kho'

const props = defineProps({
  open: Boolean,
  idSpct: { type: Number, default: null },
  nhan: { type: String, default: '' },
})
const emit = defineEmits(['update:open'])

const ls = ref(null)
const dangTai = ref(false)
const loi = ref('')

async function tai() {
  if (!props.idSpct) return
  dangTai.value = true
  loi.value = ''
  try { ls.value = await khoApi.lichSuTon(props.idSpct) }
  catch (e) { ls.value = null; loi.value = e?.response?.data?.message || 'Không tải được lịch sử tồn' }
  finally { dangTai.value = false }
}
watch(() => [props.open, props.idSpct], ([o]) => { if (o) tai() })
</script>

<template>
  <AppModal :open="open" @update:open="v => emit('update:open', v)" size="lg" :title="`Lịch sử tồn kho${nhan ? ' — ' + nhan : ''}`">
    <div v-if="dangTai" class="text-muted py-3">Đang tải…</div>
    <div v-else-if="loi" class="alert alert-warning py-2 mb-0">{{ loi }} — <button class="btn btn-sm btn-link p-0 align-baseline" @click="tai">thử lại</button></div>
    <template v-else-if="ls">
      <div class="ls-tong mb-3">
        <div><span>Tồn ban đầu</span><b>{{ ls.tongKhoiTao }}</b></div>
        <div><span>Nhập kho</span><b class="text-success">+{{ ls.tongNhap }}</b></div>
        <div><span>Xuất</span><b class="text-danger">−{{ ls.tongXuat }}</b></div>
        <div><span>Hoàn kho</span><b class="text-info">+{{ ls.tongHoan }}</b></div>
        <div><span>Điều chỉnh</span><b>{{ soCoDau(ls.tongDieuChinh) }}</b></div>
        <div class="ls-hien-tai"><span>Tồn hiện tại</span><b>{{ ls.tonHienTai }}</b></div>
      </div>
      <p class="small mb-2" :class="ls.khop ? 'text-success' : 'text-danger'">
        <i class="bi" :class="ls.khop ? 'bi-check-circle-fill' : 'bi-exclamation-triangle-fill'"></i>
        {{ ls.khop ? 'Tổng các lần biến động khớp với tồn hiện tại.' : 'Tổng biến động KHÔNG khớp tồn hiện tại — kiểm tra lại dữ liệu.' }}
      </p>
      <div class="table-responsive" style="max-height:50vh">
        <table class="table table-sm align-middle mb-0">
          <thead class="sticky-top bg-white"><tr>
            <th class="text-center">STT</th><th>Thời gian</th><th>Loại</th><th class="text-end">Thay đổi</th><th class="text-end">Tồn</th><th>Tham chiếu</th><th>Người</th>
          </tr></thead>
          <tbody>
            <tr v-for="(d, i) in ls.dong" :key="i">
              <td class="text-center">{{ i + 1 }}</td>
              <td class="text-nowrap small">{{ ngayGio(d.thoiGian) }}</td>
              <td><span class="badge" :class="`text-bg-${LOAI_BIEN_DONG[d.loai]?.mau || 'light'}`">{{ d.nhan }}</span></td>
              <td class="text-end fw-semibold" :class="d.soLuongThayDoi > 0 ? 'text-success' : 'text-danger'">{{ soCoDau(d.soLuongThayDoi) }}</td>
              <td class="text-end text-nowrap small">{{ d.tonTruoc }} → <b>{{ d.tonSau }}</b></td>
              <td class="small">{{ d.thamChieu || '—' }}</td>
              <td class="small">{{ d.nguoi || '—' }}</td>
            </tr>
            <tr v-if="!ls.dong.length"><td colspan="7" class="text-center text-muted py-3">Chưa có biến động nào</td></tr>
          </tbody>
        </table>
      </div>
    </template>
  </AppModal>
</template>

<style scoped>
.ls-tong { display:grid; grid-template-columns:repeat(auto-fit, minmax(110px, 1fr)); gap:8px; }
.ls-tong > div { border:1px solid var(--c-border); border-radius:8px; padding:6px 10px; display:flex; flex-direction:column; }
.ls-tong span { font-size:12px; color:#6b7280; }
.ls-tong b { font-size:18px; }
.ls-hien-tai { background: var(--c-primary-subtle); }
</style>
