<script setup>
// #184: Danh sách khách hàng theo mẫu (cùng kiểu màn Nhân viên #182) — bộ lọc thu gọn, bảng có ảnh, xem / sửa mở trang
// riêng (KhachHangFormView, địa chỉ quản lý ngay trong trang đó), công tắc Hoạt động ⇄ Không hoạt động thay cho xóa.
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useKhachHang } from '../composables/useKhachHang'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { khachHangApi } from '../api/khachHang'
import { diemThuongQlApi } from '../api/diemThuongQl'
import { MAU_HANG } from '../utils/diemThuong'
import { stamp } from '../utils/csv'
import { viTat } from '../utils/nhanVienQl'
import { locKhachHang, csvKhachHang } from '../utils/khachHangQl'

const router = useRouter()
const { rows, load, isDemo } = useKhachHang()
const { notify } = useToast()

// #221: hạng thành viên + điểm thưởng của từng khách
const hangDiem = ref({})
onMounted(async () => {
  try { hangDiem.value = Object.fromEntries((await diemThuongQlApi.hangDiemKhach()).map(h => [h.id, h])) } catch { /* không có quyền / lỗi → ẩn cột */ }
})

const boLocMo = ref(true)
// #261 (TC-KH-03-01): mặc định chỉ hiện khách đang hoạt động; khách đã tắt (xóa mềm) xem ở "Không hoạt động" / "Tất cả".
const locRong = () => ({ tuKhoa: '', gioiTinh: '', trangThai: 'hd' })
const loc = ref(locRong())
const ds = computed(() => locKhachHang(rows.value, loc.value))
const soDong = ref(10)
const { trang, dong, batDau } = usePhanTrang(ds, soDong)

function xuatExcel() {
  if (!ds.value.length) { notify('Không có khách hàng nào để xuất', 'warning'); return }
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([csvKhachHang(ds.value)], { type: 'text/csv;charset=utf-8' }))
  a.download = `khach-hang-${stamp()}.csv`; a.click(); URL.revokeObjectURL(a.href)
}

async function batTat(k, o) {
  const hoatDong = o.checked
  if (!hoatDong && !confirm(`Ngừng hoạt động khách ${k.ten} (${k.ma})? Khách sẽ không đăng nhập được nữa.`)) { o.checked = true; return }
  try {
    await khachHangApi.doiTrangThai(k.id, hoatDong)
    notify(`${k.ten}: ${hoatDong ? 'Hoạt động' : 'Không hoạt động'}`, 'success')
  } catch (e) { o.checked = !hoatDong; notify(crudErrorMessage(e), 'warning') }
  await load()
}
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="danh sách khách hàng" @retry="load" />
    <div class="kh-head">
      <h5 class="kh-title"><i class="bi bi-people"></i> Quản lý khách hàng</h5>
      <div class="d-flex gap-2">
        <button class="btn btn-sm btn-outline-primary" @click="xuatExcel" data-testid="kh-excel"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
        <button class="btn btn-sm btn-primary" @click="router.push('/khach-hang/them')" data-testid="kh-them"><i class="bi bi-plus-lg"></i> Thêm mới</button>
      </div>
    </div>

    <div class="card kh-card mb-3">
      <button type="button" class="kh-loc-head" :aria-expanded="boLocMo" @click="boLocMo = !boLocMo">
        <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
        <small>Nhấn để thu gọn / mở rộng</small>
      </button>
      <div v-show="boLocMo" class="kh-loc">
        <div class="kh-loc-grid">
          <div>
            <label class="form-label" for="kh-tim">Tìm kiếm</label>
            <input id="kh-tim" class="form-control form-control-sm" v-model="loc.tuKhoa" placeholder="Tìm theo mã, tên, SĐT, email..." data-testid="kh-tim">
          </div>
          <div>
            <label class="form-label" for="kh-gt">Giới tính</label>
            <select id="kh-gt" class="form-select form-select-sm" v-model="loc.gioiTinh" data-testid="kh-gt">
              <option value="">Tất cả</option><option value="Nam">Nam</option><option value="Nữ">Nữ</option>
            </select>
          </div>
          <div>
            <label class="form-label d-block">Trạng thái</label>
            <div class="d-flex gap-3 small" data-testid="kh-tt">
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="" v-model="loc.trangThai"> Tất cả</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="hd" v-model="loc.trangThai"> Hoạt động</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="khd" v-model="loc.trangThai"> Không hoạt động</label>
            </div>
          </div>
        </div>
        <div class="text-end"><button class="btn btn-sm btn-link text-dark fw-semibold text-decoration-none" @click="loc = locRong()"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button></div>
      </div>
    </div>

    <div class="card kh-card">
      <div class="table-responsive">
        <table class="table align-middle mb-0 kh-table" data-testid="kh-bang">
          <thead><tr>
            <th>#</th><th>Ảnh</th><th>Mã KH</th><th>Họ tên</th><th>Giới tính</th><th>SĐT</th><th>Email</th><th>Địa chỉ</th><th>Hạng / Điểm</th>
            <th>Trạng thái</th><th>Hành động</th>
          </tr></thead>
          <tbody>
            <tr v-for="(k, i) in dong" :key="k.id">
              <td>{{ batDau + i + 1 }}</td>
              <td><img v-if="k.anh" :src="k.anh" class="kh-anh" :alt="k.ten"><span v-else class="kh-anh kh-chu">{{ viTat(k.ten) }}</span></td>
              <td>{{ k.ma }}</td>
              <td class="fw-semibold">{{ k.ten }}</td>
              <td>{{ k.gioiTinh || '—' }}</td>
              <td>{{ k.sdt || '—' }}</td>
              <td>{{ k.email || '—' }}</td>
              <td class="kh-dc" :title="k.diaChi">{{ k.diaChi || '—' }}</td>
              <td class="text-nowrap" data-testid="kh-hang-diem">
                <template v-if="hangDiem[k.id]"><span class="kh-hang" :style="{ background: MAU_HANG[hangDiem[k.id].maHang] }">{{ hangDiem[k.id].tenHang }}</span>
                  <span class="small ms-1">{{ hangDiem[k.id].diem.toLocaleString('vi-VN') }} điểm</span></template>
                <span v-else class="text-muted">—</span>
              </td>
              <td><span class="kh-tt" :class="k.trangThai === false ? 'khd' : 'hd'">{{ k.trangThai === false ? 'Không hoạt động' : 'Hoạt động' }}</span></td>
              <td>
                <div class="d-inline-flex align-items-center gap-2">
                  <button class="kh-nut xem" title="Xem" @click="router.push(`/khach-hang/xem/${k.id}`)" data-testid="kh-xem"><i class="bi bi-eye"></i></button>
                  <button class="kh-nut sua" title="Sửa" @click="router.push(`/khach-hang/sua/${k.id}`)" data-testid="kh-sua"><i class="bi bi-pencil-square"></i></button>
                  <div class="form-check form-switch m-0">
                    <input class="form-check-input kh-switch" type="checkbox" role="switch" :checked="k.trangThai !== false"
                           :title="k.trangThai === false ? 'Bật = hoạt động lại' : 'Tắt = ngừng hoạt động (khóa đăng nhập)'" data-testid="kh-switch" @change="batTat(k, $event.target)">
                  </div>
                </div>
              </td>
            </tr>
            <tr v-if="!ds.length"><td colspan="11" class="text-center text-muted py-4">Không có khách hàng</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="ds.length" :moi-trang="soDong" don-vi="khách hàng" @doi="trang = $event" />
        <select class="form-select form-select-sm kh-so-dong" v-model.number="soDong" aria-label="Số bản ghi / trang">
          <option v-for="s in [10, 15, 20, 50]" :key="s" :value="s">{{ s }} / trang</option>
        </select>
      </div>
    </div>
  </AppShell>
</template>

<style scoped>
.kh-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.kh-title { margin: 0; font-weight: 700; color: var(--c-text); }
.kh-card { padding: 14px 16px; border: 1px solid var(--c-border); }
.kh-loc-head { width: 100%; display: flex; justify-content: space-between; align-items: center; border: 0; border-radius: 6px; background: #1F2933; color: #fff; padding: 10px 14px; font-weight: 600; font-size: 14px; }
.kh-loc-head small { font-weight: 400; font-size: 11.5px; opacity: .85; }
.kh-loc { padding: 14px 4px 0; }
.kh-loc .form-label { font-size: 13px; margin-bottom: 4px; }
.kh-loc-grid { display: grid; grid-template-columns: 2fr 1.2fr 1.6fr; gap: 14px 20px; }
.kh-table thead th { background: #1F2933; color: #fff; font-size: 13px; font-weight: 600; text-align: center; white-space: nowrap; padding: 11px 6px; }
.kh-table tbody td { text-align: center; font-size: 13px; padding: 10px 6px; }
.kh-anh { width: 34px; height: 34px; border-radius: 50%; object-fit: cover; display: inline-flex; align-items: center; justify-content: center; }
.kh-chu { background: #EEF4FD; color: #0F52BA; font-weight: 700; font-size: 12px; border: 1px solid #DCE6F7; }
.kh-dc { max-width: 220px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.kh-tt { display: inline-block; font-size: 11.5px; font-weight: 600; padding: 3px 10px; border-radius: 6px; white-space: nowrap; }
.kh-tt.hd { background: #15803D; color: #fff; }
.kh-tt.khd { background: #F1F5F9; color: #64748B; }
.kh-nut { width: 30px; height: 30px; border-radius: 6px; display: inline-flex; align-items: center; justify-content: center; background: #fff; }
.kh-nut.xem { border: 1px solid var(--c-primary); color: var(--c-primary); }
.kh-nut.sua { border: 1px solid #F5B301; color: #B7791F; background: #FFFBEB; }
.kh-switch { width: 2.6em; height: 1.35em; cursor: pointer; }
.kh-so-dong { width: auto; margin-top: 18px; }
@media (max-width: 992px) { .kh-loc-grid { grid-template-columns: 1fr; } }
.kh-hang { display:inline-block; color:#fff; font-size:11px; font-weight:600; padding:1px 7px; border-radius:9px; }
</style>
