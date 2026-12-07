<script setup>
// Hướng dẫn chọn size (UC-AD-47): bảng quy đổi EU / UK / US / cm, gợi ý size theo chiều dài
// bàn chân, cách đo chân và lưu ý theo hãng. Size sản phẩm đang có được tô đậm.
import { ref, computed } from 'vue'
import AppModal from './AppModal.vue'
import { BANG_SIZE, goiYSize, ghiChuHang, soEu, soVN } from '../../utils/bangSize'

const props = defineProps({
  open: Boolean,
  thuongHieu: { type: String, default: '' },
  sizes: { type: Array, default: () => [] },   // size đang bán của sản phẩm ("40", "41"...)
})
const emit = defineEmits(['update:open'])

const chieuDai = ref('')
const goiY = computed(() => goiYSize(chieuDai.value))
const coSize = computed(() => new Set(props.sizes.map(soEu).filter(n => n != null)))
const ghiChu = computed(() => ghiChuHang(props.thuongHieu))
const nhapSai = computed(() => chieuDai.value !== '' && goiY.value == null)
</script>

<template>
  <AppModal :open="open" @update:open="v => emit('update:open', v)" title="Hướng dẫn chọn size" size="lg">
    <div class="sg">
      <div class="sg-calc mb-3">
        <label for="sg-cm" class="fw-semibold small d-block mb-1">Chiều dài bàn chân của bạn (cm)</label>
        <div class="d-flex align-items-center gap-2 flex-wrap">
          <input id="sg-cm" v-model="chieuDai" type="text" inputmode="decimal" class="form-control form-control-sm" style="width:110px" placeholder="vd. 25,5">
          <span v-if="goiY" class="sg-goi-y">Nên chọn <b>size {{ goiY }}</b><template v-if="coSize.size && !coSize.has(goiY)"> (mẫu này chưa có size {{ goiY }})</template></span>
          <span v-else-if="nhapSai" class="small text-danger">Nhập chiều dài từ 15 đến 29 cm</span>
        </div>
      </div>

      <div class="table-responsive">
        <table class="table table-sm text-center align-middle mb-2 sg-table">
          <thead>
            <tr><th>EU</th><th>UK</th><th>US nam</th><th>US nữ</th><th>Chân dài tới (cm)</th></tr>
          </thead>
          <tbody>
            <tr v-for="r in BANG_SIZE" :key="r.eu" :class="{ 'sg-co': coSize.has(r.eu), 'sg-chon': goiY === r.eu }">
              <td class="fw-bold">{{ r.eu }}</td><td>{{ soVN(r.uk) }}</td><td>{{ soVN(r.usNam) }}</td><td>{{ soVN(r.usNu) }}</td><td>{{ soVN(r.cm) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <p class="small text-muted mb-3">
        <span class="sg-chip sg-co-chip"></span> Size mẫu này đang có
        <span class="sg-chip sg-chon-chip ms-2"></span> Size gợi ý cho bạn.
        Số liệu tham khảo, mỗi hãng có thể lệch khoảng nửa size.
      </p>

      <div v-if="ghiChu" class="alert alert-success py-2 small mb-3"><i class="bi bi-lightbulb"></i> <b>{{ thuongHieu }}:</b> {{ ghiChu }}</div>

      <h6 class="fw-bold">Cách đo chân</h6>
      <ol class="small mb-0 ps-3">
        <li>Đặt tờ giấy sát tường, đứng lên giấy, gót chân chạm tường.</li>
        <li>Đánh dấu điểm xa nhất của ngón chân dài nhất.</li>
        <li>Đo từ mép giấy (gót) tới vạch đánh dấu, đo cả hai chân và lấy số lớn hơn.</li>
        <li>Nên đo vào buổi chiều (chân hơi nở) và mang loại tất bạn hay dùng.</li>
        <li>Chân nằm giữa hai size thì chọn size lớn hơn.</li>
      </ol>
    </div>
  </AppModal>
</template>

<style scoped>
.sg-goi-y { color:#0B3E8F; font-size:14px; }
.sg-table th { font-size:12px; color:#6b7280; font-weight:600; }
.sg-table td { font-size:13px; }
.sg-table tr.sg-co td { background:#E8F0FC; }
.sg-table tr.sg-chon td { background:#0F52BA; color:#fff; }
.sg-chip { display:inline-block; width:12px; height:12px; border-radius:3px; vertical-align:-1px; }
.sg-co-chip { background:#E8F0FC; border:1px solid #b8dccd; }
.sg-chon-chip { background:#0F52BA; }
</style>
