<script setup>
// Vai trò và các màn hình mỗi vai trò được vào — CHỈ XEM.
// UC-AD-17 (phương án b): CSDL mới không có vai_tro.quyen, quyền cố định theo ma_vai_tro
// ở backend (HardcodedPermissions). Đổi quyền = sửa code + review, không sửa trên giao diện.
import { ref, computed, onMounted } from 'vue'
import { vaiTroApi } from '../../api/vaiTro'
import { SCREENS } from '../../config/screens'
import { useToast } from '../../composables/useToast'

const { notify } = useToast()
const roles = ref([])
const selected = ref(null)

const allKeys = SCREENS.map(s => s.key)
const checked = computed(() => {
  const q = (selected.value?.quyen || '').trim()
  return new Set(q === '*' ? allKeys : q.split(',').map(s => s.trim()).filter(Boolean))
})

async function load() {
  try { roles.value = await vaiTroApi.quyen() }
  catch (e) { notify('Không tải được vai trò (backend offline?)', 'warning'); roles.value = [] }
  if (roles.value.length) selected.value = roles.value[0]
}
onMounted(load)
</script>

<template>
  <div>
    <div class="alert alert-light border small py-2 mb-3">
      <i class="bi bi-info-circle" style="color:#0F52BA"></i>
      Quyền <b>cố định theo vai trò</b> (CSDL không lưu quyền riêng). Muốn một nhân viên vào màn khác,
      đổi <b>vai trò</b> của nhân viên đó ở tab Nhân viên.
    </div>
    <div class="pq-grid">
      <!-- roles -->
      <div class="card"><div class="card-body">
        <h6 class="fw-bold mb-3">Vai trò</h6>
        <div class="list-group">
          <button v-for="r in roles" :key="r.id" class="list-group-item list-group-item-action d-flex justify-content-between align-items-center"
                  :class="{ active: selected && r.id === selected.id }" @click="selected = r">
            <span><i class="bi bi-person-badge me-2"></i>{{ r.ten }}</span>
            <span class="badge bg-light text-dark">{{ r.quyen === '*' ? 'Tất cả' : (r.quyen || '').split(',').filter(Boolean).length + ' màn' }}</span>
          </button>
          <div v-if="roles.length === 0" class="text-muted text-center py-3">Không có vai trò</div>
        </div>
      </div></div>

      <!-- screens for selected role -->
      <div class="card"><div class="card-body">
        <div v-if="!selected" class="text-muted text-center py-5"><i class="bi bi-shield-lock fs-1 d-block mb-2 opacity-50"></i>Chọn một vai trò để xem quyền</div>
        <div v-else>
          <h6 class="fw-bold mb-3">Màn hình được vào — <span style="color:#0F52BA">{{ selected.ten }}</span></h6>
          <div class="row row-cols-1 row-cols-md-2 g-2">
            <div class="col" v-for="s in SCREENS" :key="s.key">
              <div class="pq-item" :class="{ on: checked.has(s.key) }">
                <i class="bi" :class="checked.has(s.key) ? 'bi-check-circle-fill' : 'bi-dash-circle'"></i>
                <i class="bi" :class="s.icon"></i>
                <span>{{ s.label }}</span>
                <small class="text-muted ms-auto">{{ s.key }}</small>
              </div>
            </div>
          </div>
        </div>
      </div></div>
    </div>
  </div>
</template>

<style scoped>
.pq-grid { display: grid; grid-template-columns: 300px minmax(0, 1fr); gap: 16px; align-items: start; }
.list-group-item.active { background: var(--c-primary, #0F52BA); border-color: var(--c-primary, #0F52BA); }
.pq-item { display: flex; align-items: center; gap: 8px; width: 100%; padding: 8px 12px; border: 1px solid #e5e9ef; border-radius: 8px; font-size: 14px; color: #9aa4b2; }
.pq-item.on { border-color: #0F52BA; background: #E8F0FC; color: inherit; }
.pq-item.on i { color: #0F52BA; }
@media (max-width: 992px) { .pq-grid { grid-template-columns: 1fr; } }
</style>
