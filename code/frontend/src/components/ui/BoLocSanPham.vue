<script setup>
// Thanh lọc sản phẩm ở cửa hàng (UC-SP-02, UC-AD-74/75): Loại giày, Thương hiệu, Màu sắc, Size, khoảng giá.
// Dùng cho lưới sản phẩm đang bán và khối hàng đặt trước. Loại giày tách riêng (v-model:loai) vì ở lưới đang bán
// nó đi theo đường dẫn /home?danh-muc=.
import { computed } from 'vue'

const props = defineProps({
  modelValue: { type: Object, required: true },        // { thuongHieu, mau, size, giaMin, giaMax }
  loai: { type: Number, default: 0 },                  // id danh mục, 0 = tất cả
  danhMuc: { type: Array, default: () => [] },         // [{ id, name }]
  thuongHieu: { type: Array, default: () => [] },
  mau: { type: Array, default: () => [] },
  size: { type: Array, default: () => [] },
})
const emit = defineEmits(['update:modelValue', 'update:loai', 'xoa'])
const dat = (k, v) => emit('update:modelValue', { ...props.modelValue, [k]: v })
const giaSai = computed(() => {
  const { giaMin, giaMax } = props.modelValue
  return giaMin !== '' && giaMax !== '' && giaMin != null && giaMax != null && Number(giaMin) > Number(giaMax)
})
const dangLoc = computed(() => props.loai !== 0 || Object.values(props.modelValue).some(v => v !== '' && v != null))
</script>

<template>
  <div class="filterbar d-flex align-items-center gap-2 mb-3 flex-wrap">
    <span class="text-muted small"><i class="bi bi-funnel"></i> Lọc:</span>
    <select class="form-select form-select-sm" style="width:170px" :value="loai" @change="emit('update:loai', Number($event.target.value))" aria-label="Loại giày">
      <option :value="0">Loại giày</option>
      <option v-for="c in danhMuc" :key="c.id" :value="c.id">{{ c.name }}</option>
    </select>
    <select class="form-select form-select-sm" style="width:150px" :value="modelValue.thuongHieu" @change="dat('thuongHieu', $event.target.value)" aria-label="Thương hiệu">
      <option value="">Thương hiệu</option>
      <option v-for="b in thuongHieu" :key="b" :value="b">{{ b }}</option>
    </select>
    <select class="form-select form-select-sm" style="width:130px" :value="modelValue.mau" @change="dat('mau', $event.target.value)" aria-label="Màu sắc">
      <option value="">Màu sắc</option>
      <option v-for="m in mau" :key="m" :value="m">{{ m }}</option>
    </select>
    <select class="form-select form-select-sm" style="width:110px" :value="modelValue.size" @change="dat('size', $event.target.value)" aria-label="Kích cỡ">
      <option value="">Size</option>
      <option v-for="s in size" :key="s" :value="String(s)">{{ s }}</option>
    </select>
    <input type="number" min="0" step="10000" class="form-control form-control-sm" style="width:120px" :class="{ 'is-invalid': giaSai }"
           :value="modelValue.giaMin" @input="dat('giaMin', $event.target.value)" placeholder="Giá từ" aria-label="Giá từ">
    <span class="text-muted">–</span>
    <input type="number" min="0" step="10000" class="form-control form-control-sm" style="width:120px" :class="{ 'is-invalid': giaSai }"
           :value="modelValue.giaMax" @input="dat('giaMax', $event.target.value)" placeholder="Giá đến" aria-label="Giá đến">
    <button v-if="dangLoc" type="button" class="btn btn-sm btn-outline-secondary" @click="emit('xoa')">Xóa lọc</button>
    <span v-if="giaSai" class="small text-danger">Giá từ lớn hơn giá đến</span>
  </div>
</template>
