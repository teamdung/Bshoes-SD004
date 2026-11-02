<script setup>
// UC-AD-50: dòng thời gian trạng thái đơn cho khách. Lấy theo token khách (tab Đơn hàng) hoặc
// theo SĐT đặt hàng (tra cứu đơn). Server chỉ trả nhãn cho khách, không có tên nhân viên.
import { ref, watch } from 'vue'
import { gioHangApi } from '../api/gioHang'
import { ngayGio } from '../utils/format'

const props = defineProps({
  idHoaDon: { type: Number, required: true },
  token: { type: String, default: null },
  soDienThoai: { type: String, default: '' },
})

const moc = ref([])
const dangTai = ref(false)
const loi = ref('')
const ICON = { 'trang-thai': 'bi-circle-fill', 'thanh-toan': 'bi-cash-coin', 'doi-tra': 'bi-arrow-return-left' }

async function tai() {
  dangTai.value = true
  loi.value = ''
  try {
    moc.value = props.token
      ? await gioHangApi.dongThoiGianCuaToi(props.idHoaDon, props.token)
      : await gioHangApi.dongThoiGian(props.idHoaDon, props.soDienThoai)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không tải được hành trình đơn hàng.'
  } finally {
    dangTai.value = false
  }
}
watch(() => props.idHoaDon, tai, { immediate: true })
</script>

<template>
  <div class="dtg">
    <div class="dtg-title">Hành trình đơn hàng</div>
    <div v-if="dangTai" class="small text-muted">Đang tải...</div>
    <div v-else-if="loi" class="small text-danger">{{ loi }}</div>
    <ol v-else class="dtg-list">
      <li v-for="(m, i) in moc" :key="i" :class="['dtg-item', m.loai, { cuoi: i === moc.length - 1 }]">
        <i class="bi" :class="ICON[m.loai] || 'bi-circle'"></i>
        <div>
          <div class="dtg-tieu-de">{{ m.tieuDe }}</div>
          <div class="small text-muted">{{ ngayGio(m.thoiGian) }}<span v-if="m.moTa"> · {{ m.moTa }}</span></div>
        </div>
      </li>
    </ol>
  </div>
</template>

<style scoped>
.dtg { margin-top: 10px; }
.dtg-title { font-weight: 600; font-size: 13px; margin-bottom: 6px; }
.dtg-list { list-style: none; padding: 0; margin: 0; }
.dtg-item { display: flex; gap: 10px; padding: 4px 0 4px 2px; position: relative; }
.dtg-item > .bi { color: #9aa3ad; font-size: 11px; margin-top: 4px; width: 14px; text-align: center; }
.dtg-item.trang-thai > .bi { color: #0F52BA; }
.dtg-item.thanh-toan > .bi { color: #c58b00; font-size: 13px; margin-top: 2px; }
.dtg-item.doi-tra > .bi { color: #b42318; font-size: 13px; margin-top: 2px; }
.dtg-item.cuoi .dtg-tieu-de { font-weight: 700; }
.dtg-tieu-de { font-size: 13.5px; }
</style>
