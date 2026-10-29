<script setup>
// Thẻ "Sắp hết hàng" trên dashboard (UC-AD-58): biến thể có tồn <= tồn tối thiểu của chính nó,
// thiếu nhiều nhất xếp trước. Bấm để sang tab Nhập kho của màn Sản phẩm.
import { ref, onMounted } from 'vue'
import { khoApi } from '../../api/kho'

const ds = ref([])
const trangThai = ref('dang-tai')   // dang-tai | ok | loi
onMounted(async () => {
  try { ds.value = await khoApi.sapHet(); trangThai.value = 'ok' }
  catch (e) { ds.value = []; trangThai.value = 'loi' }
})
</script>

<template>
  <div v-if="trangThai !== 'loi'" class="sh-card mb-3">
    <div class="sh-hd">
      <span><i class="bi bi-exclamation-triangle-fill text-warning"></i> Sắp hết hàng
        <span v-if="ds.length" class="badge text-bg-warning ms-1">{{ ds.length }}</span></span>
      <router-link :to="{ path: '/san-pham', query: { tab: 'nhapkho' } }" class="btn btn-sm btn-outline-success">
        <i class="bi bi-box-arrow-in-down"></i> Nhập kho
      </router-link>
    </div>
    <div class="sh-bd">
      <div v-if="trangThai === 'dang-tai'" class="text-muted small">Đang tải…</div>
      <div v-else-if="!ds.length" class="text-muted small"><i class="bi bi-check-circle text-success"></i> Không có biến thể nào dưới mức tồn tối thiểu.</div>
      <div v-else class="sh-grid">
        <div v-for="r in ds.slice(0, 8)" :key="r.idSanPhamChiTiet" class="sh-item">
          <div class="fw-semibold text-truncate" :title="r.tenSanPham">{{ r.tenSanPham }}</div>
          <div class="small text-muted">{{ r.mau }} · size {{ r.size }}</div>
          <div class="small">Tồn <b :class="r.ton === 0 ? 'text-danger' : 'text-warning'">{{ r.ton }}</b> / tối thiểu {{ r.tonToiThieu }}</div>
        </div>
      </div>
      <div v-if="ds.length > 8" class="small text-muted mt-2">và {{ ds.length - 8 }} biến thể khác…</div>
    </div>
  </div>
</template>

<style scoped>
.sh-card { background:#fff; border:1px solid #e5e9ef; border-radius:12px; }
.sh-hd { display:flex; justify-content:space-between; align-items:center; padding:12px 16px; border-bottom:1px solid #eef1f4; font-weight:700; }
.sh-bd { padding:12px 16px; }
.sh-grid { display:grid; grid-template-columns:repeat(auto-fill, minmax(190px, 1fr)); gap:10px; }
.sh-item { border:1px solid #f3d38a; background:#fffaf0; border-radius:8px; padding:8px 10px; min-width:0; }
</style>
