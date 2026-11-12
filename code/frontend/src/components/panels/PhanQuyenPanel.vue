<script setup>
// Bảng phân quyền CHỈ XEM: dòng = nhân viên, cột = màn hình (SCREENS).
// UC-AD-17 (phương án b): CSDL mới không có nhan_vien_quyen, quyền cố định theo vai trò
// ở backend (HardcodedPermissions). Muốn đổi quyền của ai thì đổi vai trò của người đó
// ở tab Nhân viên.
import { ref, computed, onMounted } from 'vue'
import PhanTrang from '../ui/PhanTrang.vue'
import { usePhanTrang } from '../../composables/usePhanTrang'
import { nhanVienApi } from '../../api/nhanVien'
import { SCREENS } from '../../config/screens'
import { useToast } from '../../composables/useToast'
import { useAuth } from '../../composables/useAuth'

const { notify } = useToast()
const { user } = useAuth()

const rows = ref([])          // [{ idNhanVien, ma, ten, vaiTro, toanQuyen, quyen: Set }]
const kw = ref('')
const dangTai = ref(false)

const filtered = computed(() => {
  const k = kw.value.trim().toLowerCase()
  return rows.value.filter(r => !k
    || (r.ma || '').toLowerCase().includes(k)
    || (r.ten || '').toLowerCase().includes(k)
    || (r.vaiTro || '').toLowerCase().includes(k))
})
const { trang: pqTrang, dong: pqDong, batDau: pqBd } = usePhanTrang(filtered)

async function load() {
  dangTai.value = true
  try {
    const data = await nhanVienApi.bangQuyen()
    rows.value = data.map(d => ({ ...d, quyen: new Set(d.quyen || []) }))
  } catch (e) {
    notify('Không tải được bảng phân quyền (backend offline?)', 'warning')
    rows.value = []
  } finally {
    dangTai.value = false
  }
}

function has(r, key) { return r.toanQuyen || r.quyen.has(key) }

onMounted(load)
</script>

<template>
  <div>
    <div class="d-flex gap-2 mb-3 flex-wrap align-items-center">
      <input class="form-control form-control-sm" style="max-width:260px" v-model="kw"
             placeholder="Tìm mã / tên / vai trò...">
      <span class="badge bg-light text-dark border">{{ filtered.length }} nhân viên</span>
    </div>

    <div class="pq-wrap">
      <table class="table table-sm align-middle mb-0 pq-table">
        <thead>
          <tr>
            <th class="fx fx-0 text-center">STT</th>
            <th class="fx fx-1">Mã NV</th>
            <th class="fx fx-2">Tên nhân viên</th>
            <th class="fx fx-3">Vai trò</th>
            <th v-for="s in SCREENS" :key="s.key" class="th-screen" :title="s.key">
              <i class="bi d-block mb-1" :class="s.icon"></i>{{ s.label }}
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(r, i) in pqDong" :key="r.idNhanVien" :class="{ admin: r.toanQuyen }">
            <td class="fx fx-0 text-center">{{ pqBd + i + 1 }}</td>
            <td class="fx fx-1 fw-semibold">{{ r.ma }}</td>
            <td class="fx fx-2">
              {{ r.ten }}
              <span v-if="user && r.idNhanVien === user.id" class="badge bg-light text-dark border ms-1">bạn</span>
            </td>
            <td class="fx fx-3">
              <span class="badge-role" :class="{ full: r.toanQuyen }">{{ r.vaiTro || '—' }}</span>
            </td>
            <td v-for="s in SCREENS" :key="s.key" class="text-center">
              <span class="cb" :class="{ on: has(r, s.key) }" :title="has(r, s.key) ? 'Được vào ' + s.label : 'Không được vào ' + s.label">
                <i v-if="has(r, s.key)" class="bi bi-check-lg"></i>
              </span>
            </td>
          </tr>
          <tr v-if="!filtered.length">
            <td :colspan="SCREENS.length + 4" class="text-center text-muted py-4">
              {{ dangTai ? 'Đang tải...' : 'Không có nhân viên' }}
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <PhanTrang :trang="pqTrang" :so-muc="filtered.length" :moi-trang="15" don-vi="nhân viên" @doi="pqTrang = $event" />

    <div class="small text-muted mt-2">
      <i class="bi bi-info-circle"></i>
      Quyền <b>cố định theo vai trò</b>: Quản trị viên vào mọi màn; Quản lý vào mọi màn trừ Hệ thống;
      Nhân viên vào Bán hàng, Giao hàng, Đặt trước, Khách hàng, Bảo hành, Trả hàng.
      Muốn đổi quyền của một người, đổi <b>vai trò</b> của họ ở tab Nhân viên.
    </div>
  </div>
</template>

<style scoped>
.pq-wrap { overflow: auto; max-height: 560px; border: 1px solid #e5e9ef; border-radius: 8px; }
.pq-table { min-width: 900px; }
.pq-table thead th {
  position: sticky; top: 0; z-index: 3;
  background: var(--c-primary, #0F52BA); color: #fff;
  font-size: 11px; font-weight: 600; text-align: center; white-space: nowrap; vertical-align: middle;
}
.pq-table .th-screen { min-width: 76px; font-size: 10.5px; line-height: 1.2; }
.pq-table .th-screen i { font-size: 13px; }
/* đóng băng 3 cột trái để cuộn ngang vẫn biết đang xem ai */
.fx { position: sticky; background: #fff; z-index: 2; text-align: left !important; }
.fx-0 { left: 0; min-width: 48px; width: 48px; }
.fx-1 { left: 48px; min-width: 78px; }
.fx-2 { left: 126px; min-width: 160px; }
.fx-3 { left: 286px; min-width: 120px; box-shadow: 2px 0 0 #e5e9ef; }
.pq-table thead .fx { z-index: 4; background: var(--c-primary, #0F52BA); }
tbody tr.admin .fx, tbody tr.admin > td { background: #F4F7FA; }
.badge-role { font-size: 11px; font-weight: 600; padding: 3px 8px; border-radius: 999px; background: #eceff3; color: #556; }
.badge-role.full { background: #E8F0FC; color: #0B3E8F; }
.cb {
  width: 22px; height: 22px; border-radius: 6px; border: 2px solid #dde3ea;
  background: #fff; color: #fff; display: inline-flex; align-items: center; justify-content: center;
  font-size: 13px;
}
.cb.on { background: var(--c-primary, #0F52BA); border-color: var(--c-primary, #0F52BA); }
</style>
