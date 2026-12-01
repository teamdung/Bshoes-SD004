<script setup>
// #226: Lịch làm việc của tôi — mọi nhân viên. Thanh ca (mở ca / chốt ca) + danh sách ca của mình theo khoảng ngày.
import { ref, computed, watch, onMounted } from 'vue'
import AppShell from '../../components/layout/AppShell.vue'
import ThanhCa from '../../components/ca/ThanhCa.vue'
import { useToast } from '../../composables/useToast'
import { caCuaToiApi } from '../../api/caLam'
import { downloadText, stamp } from '../../utils/csv'
import { isoNgay, ngayVN, tenThu, tuanCua, csvLich, TRANG_THAI_LICH, nhanTrangThaiLich } from '../../utils/caLam'

const { notify } = useToast()
const homNay = isoNgay(new Date())
const tuan = tuanCua(homNay)
const loc = ref({ q: '', tuNgay: tuan[0], denNgay: tuan[6] })
const ds = ref([])
async function tai() {
  if (!loc.value.tuNgay || !loc.value.denNgay) return
  try { ds.value = await caCuaToiApi.lich({ tuNgay: loc.value.tuNgay, denNgay: loc.value.denNgay, q: loc.value.q.trim() || undefined }) }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được lịch', 'warning') }
}
let hen = null
watch(() => loc.value.q, () => { clearTimeout(hen); hen = setTimeout(tai, 300) })
watch(() => [loc.value.tuNgay, loc.value.denNgay], tai)
onMounted(tai)
function datLai() { loc.value = { q: '', tuNgay: tuan[0], denNgay: tuan[6] } }
const mau = (tt) => TRANG_THAI_LICH[tt]?.mau || 'secondary'
const tongGio = computed(() => ds.value.filter(l => ['DA_CHOT', 'CHO_XAC_NHAN', 'DA_XAC_NHAN', 'DANG_LAM', 'CHUA_CHOT'].includes(l.trangThai))
  .reduce((t, l) => { const [a, b] = [l.gioBatDau, l.gioKetThuc].map(x => x.split(':').map(Number)); return t + (b[0] * 60 + b[1] - a[0] * 60 - a[1]) / 60 }, 0))
function xuat() {
  if (!ds.value.length) { notify('Không có lịch để xuất', 'warning'); return }
  downloadText(`lich-cua-toi-${stamp()}.csv`, csvLich(ds.value))
}
</script>

<template>
  <AppShell>
    <div class="cl-head">
      <h5 class="cl-title"><i class="bi bi-person-badge"></i> Lịch làm việc của tôi</h5>
      <button class="btn btn-sm btn-outline-primary" @click="xuat"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
    </div>
    <ThanhCa @doi="tai" />
    <div class="card cl-card mb-3"><div class="card-body">
      <div class="row g-3 align-items-end">
        <div class="col-md-5"><label class="form-label small mb-1">Tìm kiếm tên ca</label><input v-model="loc.q" class="form-control form-control-sm" placeholder="Nhập tên ca…"></div>
        <div class="col-md-3"><label class="form-label small mb-1">Từ ngày</label><input v-model="loc.tuNgay" type="date" class="form-control form-control-sm"></div>
        <div class="col-md-3"><label class="form-label small mb-1">Đến ngày</label><input v-model="loc.denNgay" type="date" class="form-control form-control-sm"></div>
        <div class="col-md-1 text-end"><button type="button" class="btn btn-sm btn-link text-decoration-none" @click="datLai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button></div>
      </div>
    </div></div>
    <div class="card cl-card">
      <div class="table-responsive">
        <table class="table align-middle mb-0 cl-table" data-testid="ct-bang">
          <thead><tr><th>STT</th><th>Ngày</th><th>Thứ</th><th>Tên ca</th><th>Thời gian</th><th>Trạng thái</th><th>Ghi chú</th></tr></thead>
          <tbody>
            <tr v-for="(l, i) in ds" :key="l.id" :class="{ 'ct-hom-nay': l.ngayLam === homNay }">
              <td>{{ i + 1 }}</td><td>{{ ngayVN(l.ngayLam) }}</td><td>{{ tenThu(l.ngayLam) }}</td><td class="fw-semibold">{{ l.tenCa }}</td>
              <td>{{ l.gioBatDau }} – {{ l.gioKetThuc }}</td>
              <td><span class="badge" :class="'text-bg-' + mau(l.trangThai)">{{ nhanTrangThaiLich(l.trangThai) }}</span></td>
              <td class="small text-muted">{{ l.ghiChu || '' }}</td>
            </tr>
            <tr v-if="!ds.length"><td colspan="7" class="text-center text-muted py-4"><i class="bi bi-calendar-x d-block fs-4 mb-1"></i>Không có lịch làm việc trong khoảng thời gian này</td></tr>
          </tbody>
        </table>
      </div>
      <div v-if="ds.length" class="small text-muted p-2">{{ ds.length }} ca · đã / đang làm {{ Math.round(tongGio * 10) / 10 }} giờ</div>
    </div>
  </AppShell>
</template>

<style scoped>
.cl-head { display:flex; align-items:center; justify-content:space-between; margin-bottom:14px; }
.cl-title { margin:0; font-weight:700; }
.cl-card { border-radius:10px; overflow:hidden; }
.cl-table thead th { background:var(--c-primary, #0D47A1); color:#fff; font-weight:600; white-space:nowrap; }
.ct-hom-nay td { background:#FFFBEA; }
</style>
