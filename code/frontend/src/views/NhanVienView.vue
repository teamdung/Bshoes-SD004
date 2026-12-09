<script setup>
// #182: Danh sách nhân viên theo mẫu — bộ lọc thu gọn, bảng có ảnh / địa chỉ, xem / sửa mở trang riêng
// (NhanVienFormView), công tắc Đang làm ⇄ Đã nghỉ thay cho nút xóa (đã nghỉ = khóa đăng nhập, giữ lịch sử).
// Phân quyền / Vai trò chuyển sang trang riêng trong nhóm "Tài khoản" ở menu trái.
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useNhanVien } from '../composables/useNhanVien'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { vaiTroApi } from '../api/vaiTro'
import { nhanVienApi } from '../api/nhanVien'
import { stamp } from '../utils/csv'
import { useAuth } from '../composables/useAuth'
import { viTat, locNhanVien, csvNhanVien } from '../utils/nhanVienQl'
import { taiExcel } from '../utils/xlsx'

const router = useRouter()
const { rows, load, isDemo } = useNhanVien()
const { notify } = useToast()

const vaiTro = ref([])
onMounted(async () => {
  try { vaiTro.value = (await vaiTroApi.findAll()).map(v => ({ id: v.id, ma: v.ma, ten: v.ten })) } catch { vaiTro.value = [] }
})
// Chức vụ = tên vai trò (vai trò là nguồn sự thật duy nhất)
const tenVaiTro = (n) => vaiTro.value.find(v => v.id === n.idVaiTro)?.ten || n.vaiTro || '—'
// #270: quản trị viên thao tác mọi tài khoản; quản lý chỉ Xem / Sửa / Bật-tắt được tài khoản chức vụ Nhân viên (backend cũng chặn)
const { user } = useAuth()
const laAdmin = computed(() => (user.value?.quyen || '').trim() === '*')
const thaoTacDuoc = (n) => laAdmin.value || vaiTro.value.find(v => v.id === n.idVaiTro)?.ma === 'STAFF'
const LY_DO_KHOA = 'Quản lý chỉ thao tác được với tài khoản nhân viên'

const boLocMo = ref(true)
const locRong = () => ({ tuKhoa: '', idVaiTro: '', trangThai: '' })
const loc = ref(locRong())
const ds = computed(() => locNhanVien(rows.value, loc.value))
const soDong = ref(10)
const { trang, dong, batDau } = usePhanTrang(ds, soDong)

function xuatExcel() {
  if (!ds.value.length) { notify('Không có nhân viên nào để xuất', 'warning'); return }
  taiExcel(`nhan-vien-${stamp()}.xlsx`, csvNhanVien(ds.value, tenVaiTro), 'Nhân viên')
}

async function batTat(n, o) {
  const dangLam = o.checked
  if (!dangLam && !confirm(`Cho ${n.ten} (${n.ma}) nghỉ việc? Tài khoản sẽ bị khóa đăng nhập ngay.`)) { o.checked = true; return }
  try {
    await nhanVienApi.doiTrangThai(n.id, dangLam)
    notify(`${n.ten}: ${dangLam ? 'Đang làm' : 'Đã nghỉ'}`, 'success')
  } catch (e) { o.checked = !dangLam; notify(crudErrorMessage(e), 'warning') }
  await load()
}
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="danh sách nhân viên" @retry="load" />
    <div class="nv-head">
      <h5 class="nv-title"><i class="bi bi-people"></i> Danh sách nhân viên</h5>
      <div class="d-flex gap-2">
        <button class="btn btn-sm btn-outline-primary" @click="xuatExcel" data-testid="nv-excel"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
        <button class="btn btn-sm btn-primary" @click="router.push('/nhan-vien/them')" data-testid="nv-them"><i class="bi bi-plus-lg"></i> Thêm mới</button>
      </div>
    </div>

    <div class="card nv-card mb-3">
      <button type="button" class="nv-loc-head" :aria-expanded="boLocMo" data-testid="nv-bo-loc" @click="boLocMo = !boLocMo">
        <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
        <small>Nhấn để thu gọn / mở rộng</small>
      </button>
      <div v-show="boLocMo" class="nv-loc">
        <div class="nv-loc-grid">
          <div>
            <label class="form-label" for="nv-tim">Tìm kiếm</label>
            <input id="nv-tim" class="form-control form-control-sm" v-model="loc.tuKhoa" placeholder="Tìm theo mã, tên, email, SĐT..." data-testid="nv-tim">
          </div>
          <div>
            <label class="form-label" for="nv-cv">Chức vụ</label>
            <select id="nv-cv" class="form-select form-select-sm" v-model="loc.idVaiTro" data-testid="nv-cv">
              <option value="">Tất cả</option>
              <option v-for="v in vaiTro" :key="v.id" :value="v.id">{{ v.ten }}</option>
            </select>
          </div>
          <div>
            <label class="form-label d-block">Trạng thái</label>
            <div class="d-flex gap-3 small" data-testid="nv-tt">
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="" v-model="loc.trangThai"> Tất cả</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="lam" v-model="loc.trangThai"> Đang làm</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="nghi" v-model="loc.trangThai"> Đã nghỉ</label>
            </div>
          </div>
        </div>
        <div class="text-end"><button class="btn btn-sm btn-link text-dark fw-semibold text-decoration-none" @click="loc = locRong()" data-testid="nv-dat-lai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button></div>
      </div>
    </div>

    <div class="card nv-card">
      <div class="table-responsive">
        <table class="table align-middle mb-0 nv-table" data-testid="nv-bang">
          <thead><tr>
            <th>#</th><th>Ảnh</th><th>Mã NV</th><th>Họ tên</th><th>Email</th><th>SĐT</th><th>Địa chỉ</th>
            <th>Chức vụ</th><th>Trạng thái</th><th>Hành động</th>
          </tr></thead>
          <tbody>
            <tr v-for="(n, i) in dong" :key="n.id">
              <td>{{ batDau + i + 1 }}</td>
              <td><img v-if="n.anh" :src="n.anh" class="nv-anh" :alt="n.ten"><span v-else class="nv-anh nv-chu">{{ viTat(n.ten) }}</span></td>
              <td>{{ n.ma }}</td>
              <td class="fw-semibold">{{ n.ten }}</td>
              <td>{{ n.email || '—' }}</td>
              <td>{{ n.sdt }}</td>
              <td class="nv-dc" :title="n.diaChi">{{ n.diaChi || '—' }}</td>
              <td><span class="nv-cv">{{ tenVaiTro(n) }}</span></td>
              <td><span class="nv-tt" :class="n.trangThai === false ? 'nghi' : 'lam'">{{ n.trangThai === false ? 'Đã nghỉ' : 'Đang làm' }}</span></td>
              <td>
                <div class="d-inline-flex align-items-center gap-2">
                  <button class="nv-nut xem" :disabled="!thaoTacDuoc(n)" :title="thaoTacDuoc(n) ? 'Xem' : LY_DO_KHOA" @click="router.push(`/nhan-vien/xem/${n.id}`)" data-testid="nv-xem"><i class="bi bi-eye"></i></button>
                  <button class="nv-nut sua" :disabled="!thaoTacDuoc(n)" :title="thaoTacDuoc(n) ? 'Sửa' : LY_DO_KHOA" @click="router.push(`/nhan-vien/sua/${n.id}`)" data-testid="nv-sua"><i class="bi bi-pencil-square"></i></button>
                  <div class="form-check form-switch m-0">
                    <input class="form-check-input nv-switch" type="checkbox" role="switch" :checked="n.trangThai !== false" :disabled="!thaoTacDuoc(n)"
                           :title="!thaoTacDuoc(n) ? LY_DO_KHOA : n.trangThai === false ? 'Bật = đi làm lại' : 'Tắt = đã nghỉ (khóa đăng nhập)'" data-testid="nv-switch" @change="batTat(n, $event.target)">
                  </div>
                </div>
              </td>
            </tr>
            <tr v-if="!ds.length"><td colspan="10" class="text-center text-muted py-4">Không có nhân viên</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="ds.length" :moi-trang="soDong" don-vi="nhân viên" @doi="trang = $event" />
        <select class="form-select form-select-sm nv-so-dong" v-model.number="soDong" aria-label="Số bản ghi / trang" data-testid="nv-so-dong">
          <option v-for="s in [10, 15, 20, 50]" :key="s" :value="s">{{ s }} / trang</option>
        </select>
      </div>
    </div>
  </AppShell>
</template>

<style scoped>
.nv-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.nv-title { margin: 0; font-weight: 700; color: var(--c-text); }
.nv-card { padding: 14px 16px; border: 1px solid var(--c-border); }
.nv-loc-head { width: 100%; display: flex; justify-content: space-between; align-items: center; border: 0; border-radius: 6px; background: #1F2933; color: #fff; padding: 10px 14px; font-weight: 600; font-size: 14px; }
.nv-loc-head small { font-weight: 400; font-size: 11.5px; opacity: .85; }
.nv-loc { padding: 14px 4px 0; }
.nv-loc .form-label { font-size: 13px; margin-bottom: 4px; }
.nv-loc-grid { display: grid; grid-template-columns: 2fr 1.3fr 1.3fr; gap: 14px 20px; }
.nv-table thead th { background: #1F2933; color: #fff; font-size: 13px; font-weight: 600; text-align: center; white-space: nowrap; padding: 11px 6px; }
.nv-table tbody td { text-align: center; font-size: 13px; padding: 10px 6px; }
.nv-anh { width: 34px; height: 34px; border-radius: 50%; object-fit: cover; display: inline-flex; align-items: center; justify-content: center; }
.nv-chu { background: #EEF4FD; color: #0F52BA; font-weight: 700; font-size: 12px; border: 1px solid #DCE6F7; }
.nv-dc { max-width: 220px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.nv-cv { border: 1px solid #E5E9EF; border-radius: 6px; padding: 2px 8px; font-size: 11.5px; background: #F8FAFC; }
.nv-tt { display: inline-block; font-size: 11.5px; font-weight: 600; padding: 3px 10px; border-radius: 6px; }
.nv-tt.lam { background: #15803D; color: #fff; }
.nv-tt.nghi { background: #F1F5F9; color: #64748B; }
.nv-nut { width: 30px; height: 30px; border-radius: 6px; display: inline-flex; align-items: center; justify-content: center; background: #fff; }
.nv-nut.xem { border: 1px solid var(--c-primary); color: var(--c-primary); }
.nv-nut.sua { border: 1px solid #F5B301; color: #B7791F; background: #FFFBEB; }
.nv-nut:disabled, .nv-switch:disabled { opacity: .35; cursor: not-allowed; }
.nv-switch { width: 2.6em; height: 1.35em; cursor: pointer; }
.nv-so-dong { width: auto; margin-top: 18px; }
@media (max-width: 992px) { .nv-loc-grid { grid-template-columns: 1fr; } }
</style>
