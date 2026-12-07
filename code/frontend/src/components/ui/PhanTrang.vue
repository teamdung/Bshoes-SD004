<script setup>
// Thanh phân trang cửa hàng (UC-AD-75): "Hiển thị a–b trên n" + Trước / số trang (rút gọn "…") / Sau.
// Chỉ có 1 trang thì chỉ hiện dòng đếm.
import { computed } from 'vue'
import { tongTrang, kepTrang, khoangHienThi, dsNutTrang } from '../../utils/phanTrang'

const props = defineProps({
  trang: { type: Number, default: 1 },
  soMuc: { type: Number, default: 0 },
  moiTrang: { type: Number, required: true },
  donVi: { type: String, default: 'sản phẩm' },
  nhan: { type: String, default: 'Phân trang' },     // aria-label, phân biệt khi trang có 2 thanh
})
const emit = defineEmits(['doi'])
const tong = computed(() => tongTrang(props.soMuc, props.moiTrang))
const hienTai = computed(() => kepTrang(props.trang, props.soMuc, props.moiTrang))
const kh = computed(() => khoangHienThi(hienTai.value, props.soMuc, props.moiTrang))
const nut = computed(() => dsNutTrang(hienTai.value, tong.value))
function den(t) { if (t >= 1 && t <= tong.value && t !== hienTai.value) emit('doi', t) }
</script>

<template>
  <div v-if="soMuc" class="pt d-flex align-items-center flex-wrap gap-2">
    <span class="pt-dem">Hiển thị <b>{{ kh.tu }}–{{ kh.den }}</b> trên <b>{{ kh.tong }}</b> {{ donVi }}</span>
    <nav v-if="tong > 1" class="ms-auto" :aria-label="nhan">
      <ul class="pt-ds">
        <li><button type="button" class="pt-nut" :disabled="hienTai === 1" aria-label="Trang trước" @click="den(hienTai - 1)"><i class="bi bi-chevron-left"></i><span class="d-none d-sm-inline"> Trước</span></button></li>
        <li v-for="(x, k) in nut" :key="k">
          <span v-if="x === '…'" class="pt-ba-cham">…</span>
          <button v-else type="button" class="pt-nut so" :class="{ on: x === hienTai }" :aria-current="x === hienTai ? 'page' : undefined"
                  :aria-label="`Trang ${x}`" @click="den(x)">{{ x }}</button>
        </li>
        <li><button type="button" class="pt-nut" :disabled="hienTai === tong" aria-label="Trang sau" @click="den(hienTai + 1)"><span class="d-none d-sm-inline">Sau </span><i class="bi bi-chevron-right"></i></button></li>
      </ul>
    </nav>
  </div>
</template>

<style scoped>
.pt { margin-top:18px; padding-top:14px; border-top:1px solid #EEF1F4; }
.pt-dem { font-size:13px; color:#6B7280; }
.pt-dem b { color:#1F2933; }
.pt-ds { list-style:none; display:flex; align-items:center; gap:4px; margin:0; padding:0; }
.pt-nut { min-width:36px; height:36px; padding:0 10px; border:1px solid #DCE3EC; background:#fff; color:#374151; border-radius:10px; font-size:13.5px; font-weight:600; transition:.15s; }
.pt-nut:hover:not(:disabled):not(.on) { border-color:#0F52BA; color:#0F52BA; background:#F3F7FE; }
.pt-nut.on { background:#0F52BA; border-color:#0F52BA; color:#fff; box-shadow:0 6px 14px -6px rgba(15,82,186,.6); }
.pt-nut:disabled { opacity:.45; cursor:not-allowed; }
.pt-ba-cham { display:inline-block; min-width:20px; text-align:center; color:#9AA4B2; }
@media (max-width: 576px) {
  .pt { justify-content:center; }
  .pt nav { margin-left:0 !important; }
  .pt-nut { min-width:32px; height:32px; padding:0 8px; }
}
</style>
