<script setup>
// #226: Doanh thu ca làm — mỗi dòng là 1 phiên ca (mở ca → chốt ca): số đơn, doanh thu theo phương thức, đối chiếu tiền mặt.
// Quản lý / Admin xem mọi ca + xác nhận ca lệch tiền; nhân viên xem ca của mình.
import { ref, computed, watch, onMounted } from 'vue'
import AppShell from '../../components/layout/AppShell.vue'
import AppModal from '../../components/ui/AppModal.vue'
import { useToast } from '../../composables/useToast'
import { caLamApi, caCuaToiApi } from '../../api/caLam'
import { vnd } from '../../utils/format'
import { downloadText, stamp } from '../../utils/csv'
import { isoNgay, ngayVN, thangCua, csvPhien, nhanPhien } from '../../utils/caLam'

const { notify } = useToast()
const homNay = isoNgay(new Date())
const thang = thangCua(homNay)
const quanLy = ref(false)
const dsNv = ref([])
const loc = ref({ tuNgay: thang[0], denNgay: homNay, idNhanVien: '', trangThai: '', q: '' })
const kq = ref({ ds: [], tong: {} })

async function tai() {
  if (!loc.value.tuNgay || !loc.value.denNgay) return
  const p = { tuNgay: loc.value.tuNgay, denNgay: loc.value.denNgay, trangThai: loc.value.trangThai === '' ? undefined : loc.value.trangThai }
  try {
    kq.value = quanLy.value
      ? await caLamApi.dsPhien({ ...p, idNhanVien: loc.value.idNhanVien || undefined, q: loc.value.q.trim() || undefined })
      : await caCuaToiApi.phien(p)
  } catch (e) { notify(e?.response?.data?.message || 'Không tải được doanh thu ca', 'warning') }
}
watch(() => [loc.value.tuNgay, loc.value.denNgay, loc.value.idNhanVien, loc.value.trangThai], tai)
let hen = null
watch(() => loc.value.q, () => { clearTimeout(hen); hen = setTimeout(tai, 300) })
onMounted(async () => {
  try { quanLy.value = !!(await caCuaToiApi.quyen()).quanLy } catch { quanLy.value = false }
  if (quanLy.value) { try { dsNv.value = await caLamApi.nhanVien() } catch { /* bỏ qua */ } }
  tai()
})
const ds = computed(() => kq.value.ds || [])
const t = computed(() => kq.value.tong || {})
const gio = (iso) => (iso ? new Date(iso).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Ho_Chi_Minh' }) : '—')
const mau = (p) => (p.trangThai === 0 ? (p.quaGio ? 'danger' : 'success') : p.trangThai === 1 ? 'dark' : p.trangThai === 2 ? 'warning' : 'info')
function xuat() {
  if (!ds.value.length) { notify('Không có ca để xuất', 'warning'); return }
  downloadText(`doanh-thu-ca-${stamp()}.csv`, csvPhien(ds.value))
}

const ct = ref(null)
const ghiChuXn = ref('')
function moCt(p) { ct.value = p; ghiChuXn.value = '' }
async function xacNhan() {
  try {
    await caLamApi.xacNhan(ct.value.id, ghiChuXn.value.trim() || null)
    notify('Đã xác nhận ca lệch tiền — nhân viên đã được báo', 'success')
    ct.value = null; await tai()
  } catch (e) { notify(e?.response?.data?.message || 'Không xác nhận được', 'warning') }
}
</script>

<template>
  <AppShell>
    <div class="cl-head">
      <h5 class="cl-title"><i class="bi bi-cash-coin"></i> Doanh thu ca làm</h5>
      <button class="btn btn-sm btn-outline-primary" data-testid="dt-ca-excel" @click="xuat"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
    </div>

    <div class="card cl-card mb-3"><div class="card-body">
      <div class="row g-3 align-items-end">
        <div class="col-md-2"><label class="form-label small mb-1">Từ ngày</label><input v-model="loc.tuNgay" type="date" class="form-control form-control-sm"></div>
        <div class="col-md-2"><label class="form-label small mb-1">Đến ngày</label><input v-model="loc.denNgay" type="date" class="form-control form-control-sm"></div>
        <template v-if="quanLy">
          <div class="col-md-3"><label class="form-label small mb-1">Nhân viên</label>
            <select v-model="loc.idNhanVien" class="form-select form-select-sm"><option value="">Tất cả</option>
              <option v-for="n in dsNv" :key="n.id" :value="n.id">{{ n.ten }} ({{ n.ma }})</option></select></div>
        </template>
        <div class="col-md-3"><label class="form-label small mb-1">Trạng thái</label>
          <select v-model="loc.trangThai" class="form-select form-select-sm" data-testid="dt-ca-tt"><option value="">Tất cả</option>
            <option :value="0">Đang mở</option><option :value="1">Đã chốt (khớp)</option><option :value="2">Lệch — chờ xác nhận</option><option :value="3">Lệch — đã xác nhận</option></select></div>
      </div>
    </div></div>

    <div class="row g-3 mb-3">
      <div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body py-2">
        <div class="small text-muted">Doanh thu</div><div class="dc-so" data-testid="dt-ca-doanh-thu">{{ vnd(t.doanhThu || 0) }}</div>
        <div class="small text-muted">{{ t.soPhien || 0 }} ca · {{ t.soDon || 0 }} đơn</div></div></div></div>
      <div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body py-2">
        <div class="small text-muted">Tiền mặt / Chuyển khoản</div><div class="fw-semibold">{{ vnd(t.tienMat || 0) }}</div><div class="fw-semibold text-primary">{{ vnd(t.chuyenKhoan || 0) }}</div></div></div></div>
      <div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body py-2">
        <div class="small text-muted">Tổng chênh lệch tiền mặt</div>
        <div class="dc-so" :class="Number(t.chenhLech) < 0 ? 'text-danger' : Number(t.chenhLech) > 0 ? 'text-warning' : ''">{{ vnd(t.chenhLech || 0) }}</div></div></div></div>
      <div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body py-2">
        <div class="small text-muted">Cần xử lý</div>
        <div><span class="badge" :class="t.choXacNhan ? 'text-bg-warning' : 'text-bg-light border'" data-testid="dt-ca-cho-xn">{{ t.choXacNhan || 0 }} chờ xác nhận</span></div>
        <div class="mt-1"><span class="badge" :class="t.chuaChot ? 'text-bg-danger' : 'text-bg-light border'">{{ t.chuaChot || 0 }} quá giờ chưa chốt</span></div></div></div></div>
    </div>

    <div class="card cl-card"><div class="table-responsive">
      <table class="table table-sm align-middle mb-0 cl-table" data-testid="dt-ca-bang">
        <thead><tr><th>Ngày</th><th v-if="quanLy">Nhân viên</th><th>Ca</th><th>Mở / chốt</th><th class="text-end">Đơn</th><th class="text-end">Doanh thu</th>
          <th class="text-end">TM dự kiến</th><th class="text-end">TM thực tế</th><th class="text-end">Chênh lệch</th><th>Trạng thái</th><th></th></tr></thead>
        <tbody>
          <tr v-for="p in ds" :key="p.id" :data-testid="'dt-ca-dong-' + p.id">
            <td class="text-nowrap">{{ ngayVN(p.ngayLam) }}</td>
            <td v-if="quanLy">{{ p.tenNhanVien }} <span class="small text-muted">{{ p.maNhanVien }}</span></td>
            <td class="text-nowrap">{{ p.tenCa }} <span class="small text-muted">{{ p.gioBatDau }}–{{ p.gioKetThuc }}</span></td>
            <td class="small text-nowrap">{{ gio(p.gioMo) }} → {{ gio(p.gioChot) }}<span v-if="p.phutMuon" class="text-danger"> · muộn {{ p.phutMuon }}′</span></td>
            <td class="text-end">{{ p.soDon ?? 0 }}</td>
            <td class="text-end fw-semibold">{{ vnd(p.doanhThu || 0) }}</td>
            <td class="text-end">{{ vnd(p.tienMatDuKien || 0) }}</td>
            <td class="text-end">{{ p.tienMatThucTe == null ? '—' : vnd(p.tienMatThucTe) }}</td>
            <td class="text-end fw-semibold" :class="Number(p.chenhLech) < 0 ? 'text-danger' : Number(p.chenhLech) > 0 ? 'text-warning' : ''">{{ p.chenhLech == null ? '—' : vnd(p.chenhLech) }}</td>
            <td><span class="badge" :class="'text-bg-' + mau(p)">{{ nhanPhien(p) }}</span></td>
            <td class="text-end text-nowrap">
              <button v-if="quanLy && p.trangThai === 2" class="btn btn-sm btn-warning" data-testid="dt-ca-xac-nhan" @click="moCt(p)">Xác nhận</button>
              <button v-else class="btn btn-sm btn-outline-secondary" @click="moCt(p)">Chi tiết</button>
            </td>
          </tr>
          <tr v-if="!ds.length"><td :colspan="quanLy ? 11 : 10" class="text-center text-muted py-4">Không có ca nào trong khoảng này</td></tr>
        </tbody>
      </table>
    </div></div>

    <AppModal :open="!!ct" :title="ct ? `${ct.tenNhanVien} — ${ct.tenCa} ${ngayVN(ct.ngayLam)}` : ''" @update:open="v => { if (!v) ct = null }">
      <div v-if="ct" data-testid="dt-ca-ct">
        <table class="table table-sm mb-3"><tbody>
          <tr><td>Mở ca</td><td class="text-end">{{ gio(ct.gioMo) }}<span v-if="ct.phutMuon" class="text-danger"> (muộn {{ ct.phutMuon }} phút)</span></td></tr>
          <tr><td>Chốt ca</td><td class="text-end">{{ ct.gioChot ? gio(ct.gioChot) : (ct.quaGio ? 'Quá giờ — chưa chốt' : 'Đang mở') }}</td></tr>
          <tr><td>Số đơn</td><td class="text-end">{{ ct.soDon ?? 0 }}</td></tr>
          <tr><td>Tiền mặt / Chuyển khoản / Khác</td><td class="text-end">{{ vnd(ct.tienMat || 0) }} / {{ vnd(ct.chuyenKhoan || 0) }} / {{ vnd(ct.khac || 0) }}</td></tr>
          <tr class="fw-semibold"><td>Doanh thu</td><td class="text-end">{{ vnd(ct.doanhThu || 0) }}</td></tr>
          <tr><td>Tiền đầu ca</td><td class="text-end">{{ vnd(ct.tienDauCa) }}</td></tr>
          <tr><td>Tiền mặt dự kiến / thực tế</td><td class="text-end">{{ vnd(ct.tienMatDuKien || 0) }} / {{ ct.tienMatThucTe == null ? '—' : vnd(ct.tienMatThucTe) }}</td></tr>
          <tr v-if="ct.chenhLech != null" class="fw-semibold"><td>Chênh lệch</td><td class="text-end" :class="Number(ct.chenhLech) ? 'text-danger' : ''">{{ vnd(ct.chenhLech) }}</td></tr>
          <tr v-if="ct.lyDoLech"><td>Lý do</td><td class="text-end">{{ ct.lyDoLech }}</td></tr>
          <tr v-if="ct.nguoiXacNhan"><td>Xác nhận</td><td class="text-end">{{ ct.nguoiXacNhan }}<span v-if="ct.ghiChuXacNhan"> — {{ ct.ghiChuXacNhan }}</span></td></tr>
        </tbody></table>
        <template v-if="quanLy && ct.trangThai === 2">
          <label class="form-label small mb-1">Ghi chú xác nhận</label>
          <input v-model="ghiChuXn" class="form-control form-control-sm" maxlength="255" placeholder="VD: đã nhắc nhở, trừ lương…" data-testid="dt-ca-ghi-chu">
        </template>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="ct = null">Đóng</button>
        <button v-if="quanLy && ct?.trangThai === 2" class="btn btn-warning btn-sm" data-testid="dt-ca-xn-luu" @click="xacNhan">Xác nhận chênh lệch</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.cl-head { display:flex; align-items:center; justify-content:space-between; margin-bottom:14px; }
.cl-title { margin:0; font-weight:700; }
.cl-card { border-radius:10px; overflow:hidden; }
.cl-table thead th { background:var(--c-primary, #0D47A1); color:#fff; font-weight:600; white-space:nowrap; }
.dc-so { font-size:22px; font-weight:700; }
</style>
