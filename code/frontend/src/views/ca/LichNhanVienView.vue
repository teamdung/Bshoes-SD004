<script setup>
// #226: Xếp lịch nhân viên — Quản lý + Admin. Lịch tuần (ca × ngày) hoặc danh sách; phân ca 1 ngày / hàng loạt
// (theo tuần / tháng, tick ngày); sửa / hủy lịch chưa mở ca và chưa qua. Server chặn trùng giờ + ngày đã qua.
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../../components/layout/AppShell.vue'
import AppModal from '../../components/ui/AppModal.vue'
import PhanTrang from '../../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../../composables/usePhanTrang'
import { useToast } from '../../composables/useToast'
import { caLamApi } from '../../api/caLam'
import { stamp } from '../../utils/csv'
import { isoNgay, congNgay, ngayVN, tenThu, tuanCua, thangCua, csvLich, TRANG_THAI_LICH, nhanTrangThaiLich } from '../../utils/caLam'
import { taiExcel } from '../../utils/xlsx'

const route = useRoute()
const router = useRouter()
const { notify } = useToast()
const homNay = isoNgay(new Date())

const che = ref(route.query.xem === 'danh-sach' ? 'danh-sach' : 'lich')
watch(che, v => router.replace({ query: { ...route.query, xem: v === 'lich' ? undefined : v } }))
const dsCa = ref([])
const dsNv = ref([])
const loc = ref({ q: '', idCa: '' })
const boLocMo = ref(true)
const ngayMoc = ref(homNay)
const tuan = computed(() => tuanCua(ngayMoc.value))
const khoang = ref({ tuNgay: congNgay(homNay, -((new Date().getDate()) - 1)), denNgay: thangCua(homNay).at(-1) })
const lich = ref([])

async function taiDanhMuc() {
  try { [dsCa.value, dsNv.value] = await Promise.all([caLamApi.dsCa(), caLamApi.nhanVien()]) }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được ca / nhân viên', 'warning') }
}
async function taiLich() {
  const [tuNgay, denNgay] = che.value === 'lich' ? [tuan.value[0], tuan.value[6]] : [khoang.value.tuNgay, khoang.value.denNgay]
  if (!tuNgay || !denNgay) return
  try { lich.value = await caLamApi.dsLich({ tuNgay, denNgay, idCa: loc.value.idCa || undefined, q: loc.value.q.trim() || undefined }) }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được lịch', 'warning') }
}
let hen = null
watch(() => loc.value.q, () => { clearTimeout(hen); hen = setTimeout(taiLich, 300) })
watch([che, () => loc.value.idCa, ngayMoc, () => khoang.value.tuNgay, () => khoang.value.denNgay], taiLich)
onMounted(async () => { await taiDanhMuc(); taiLich() })
function datLai() { loc.value = { q: '', idCa: '' } }

// ---- lịch tuần: hàng = ca (đang hoạt động hoặc có lịch trong tuần)
const hangCa = computed(() => {
  const coLich = new Set(lich.value.map(l => l.idCa))
  return dsCa.value.filter(c => (c.trangThai || coLich.has(c.id)) && (!loc.value.idCa || c.id === Number(loc.value.idCa)))
})
const o = (idCa, ngay) => lich.value.filter(l => l.idCa === idCa && l.ngayLam === ngay)
function doiTuan(n) { ngayMoc.value = congNgay(ngayMoc.value, 7 * n) }

// ---- danh sách
const soDong = ref(10)
const { trang, dong, batDau } = usePhanTrang(lich, soDong)
function xuat() {
  if (!lich.value.length) { notify('Không có lịch để xuất', 'warning'); return }
  taiExcel(`lich-nhan-vien-${stamp()}.xlsx`, csvLich(lich.value), 'Lịch nhân viên')
}

// ---- phân ca 1 ngày / hàng loạt
const hl = ref(null)   // { cheDo: 'tuan'|'thang', moc, idNhanVien, idCa, ghiChu, chon: Set }
const dangLuu = ref(false)
const caHd = computed(() => dsCa.value.filter(c => c.trangThai))
function moPhanCa(idCa = '', ngay = null) {
  hl.value = { mot: true, cheDo: 'tuan', moc: ngay || homNay, idNhanVien: '', idCa: idCa || '', ghiChu: '', chon: new Set(ngay ? [ngay] : [homNay]) }
}
function moHangLoat() {
  hl.value = { mot: false, cheDo: 'tuan', moc: che.value === 'lich' ? ngayMoc.value : homNay, idNhanVien: '', idCa: '', ghiChu: '', chon: new Set() }
}
const ngayHl = computed(() => (!hl.value ? [] : hl.value.cheDo === 'tuan' ? tuanCua(hl.value.moc) : thangCua(hl.value.moc)))
const daQua = (ngay) => ngay < homNay
function tick(ngay) {
  if (daQua(ngay)) return
  const s = new Set(hl.value.chon)
  s.has(ngay) ? s.delete(ngay) : s.add(ngay)
  hl.value.chon = s
}
function chonNhanh(kieu) {
  const ds = ngayHl.value.filter(n => !daQua(n))
  hl.value.chon = new Set(kieu === 'het' ? ds : kieu === 't2t6' ? ds.filter(n => { const t = new Date(n).getDay(); return t >= 1 && t <= 5 }) : [])
}
watch(() => hl.value && [hl.value.cheDo, hl.value.moc], () => { if (hl.value && !hl.value.mot) hl.value.chon = new Set() })
async function luuPhanCa() {
  const f = hl.value
  if (!f.idNhanVien) { notify('Chọn nhân viên', 'warning'); return }
  if (!f.idCa) { notify('Chọn ca làm việc', 'warning'); return }
  const ngays = f.mot ? [f.moc] : [...f.chon].sort()
  if (!ngays.length) { notify('Tick ít nhất 1 ngày', 'warning'); return }
  dangLuu.value = true
  try {
    const r = await caLamApi.themLich({ idNhanVien: Number(f.idNhanVien), idCa: Number(f.idCa), ngays, ghiChu: f.ghiChu.trim() || null })
    notify(`Đã phân ${r.soNgay} ca — nhân viên đã được báo`, 'success')
    hl.value = null
    await taiLich()
  } catch (e) { notify(e?.response?.data?.message || 'Không phân được ca', 'warning') } finally { dangLuu.value = false }
}

// ---- sửa / hủy
const sua = ref(null)
function moSua(l) { sua.value = { ...l, idCaMoi: l.idCa, ngayMoi: l.ngayLam, ghiChuMoi: l.ghiChu || '' } }
async function luuSua() {
  dangLuu.value = true
  try {
    await caLamApi.suaLich(sua.value.id, { idCa: Number(sua.value.idCaMoi), ngayLam: sua.value.ngayMoi, ghiChu: sua.value.ghiChuMoi.trim() || null })
    notify('Đã cập nhật lịch', 'success'); sua.value = null; await taiLich()
  } catch (e) { notify(e?.response?.data?.message || 'Không sửa được lịch', 'warning') } finally { dangLuu.value = false }
}
async function huy(l) {
  if (!confirm(`Hủy ${l.tenCa} ngày ${ngayVN(l.ngayLam)} của ${l.tenNhanVien}? Nhân viên sẽ được báo.`)) return
  try { await caLamApi.huyLich(l.id); notify('Đã hủy lịch', 'success'); sua.value = null; await taiLich() }
  catch (e) { notify(e?.response?.data?.message || 'Không hủy được lịch', 'warning') }
}
const mauTt = (tt) => TRANG_THAI_LICH[tt]?.mau || 'secondary'
</script>

<template>
  <AppShell>
    <div class="cl-head">
      <h5 class="cl-title"><i class="bi bi-calendar-check"></i> Xếp lịch nhân viên</h5>
      <div class="d-flex gap-2 flex-wrap">
        <div class="btn-group btn-group-sm">
          <button class="btn" :class="che === 'lich' ? 'btn-primary' : 'btn-outline-primary'" data-testid="ln-xem-lich" @click="che = 'lich'"><i class="bi bi-calendar3"></i> Lịch biểu</button>
          <button class="btn" :class="che === 'danh-sach' ? 'btn-primary' : 'btn-outline-primary'" data-testid="ln-xem-ds" @click="che = 'danh-sach'"><i class="bi bi-list-ul"></i> Danh sách</button>
        </div>
        <button v-if="che === 'danh-sach'" class="btn btn-sm btn-outline-primary" @click="xuat"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
        <button class="btn btn-sm btn-outline-primary" data-testid="ln-hang-loat" @click="moHangLoat"><i class="bi bi-grid-3x3-gap"></i> Phân ca hàng loạt</button>
        <button class="btn btn-sm btn-primary" data-testid="ln-phan-ca" @click="moPhanCa()"><i class="bi bi-plus-lg"></i> Phân ca mới</button>
      </div>
    </div>

    <div class="card cl-card mb-3">
      <button type="button" class="cl-loc-head" :aria-expanded="boLocMo" @click="boLocMo = !boLocMo">
        <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
        <span class="small fw-normal">Nhấn để thu gọn / mở rộng</span>
      </button>
      <div v-show="boLocMo" class="card-body">
        <div class="row g-3 align-items-end">
          <div class="col-md-4"><label class="form-label small mb-1">Tìm nhân viên</label>
            <input v-model="loc.q" class="form-control form-control-sm" placeholder="Tên hoặc mã NV…" data-testid="ln-tim"></div>
          <div class="col-md-3"><label class="form-label small mb-1">Ca làm việc</label>
            <select v-model="loc.idCa" class="form-select form-select-sm"><option value="">Tất cả ca</option>
              <option v-for="c in dsCa" :key="c.id" :value="c.id">{{ c.tenCa }} ({{ c.gioBatDau }}–{{ c.gioKetThuc }})</option></select></div>
          <template v-if="che === 'danh-sach'">
            <div class="col-md-2"><label class="form-label small mb-1">Từ ngày</label><input v-model="khoang.tuNgay" type="date" class="form-control form-control-sm"></div>
            <div class="col-md-2"><label class="form-label small mb-1">Đến ngày</label><input v-model="khoang.denNgay" type="date" class="form-control form-control-sm"></div>
          </template>
          <div class="col text-end"><button type="button" class="btn btn-sm btn-link text-decoration-none" @click="datLai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button></div>
        </div>
      </div>
    </div>

    <!-- ===== lịch tuần ===== -->
    <template v-if="che === 'lich'">
      <div class="card cl-card mb-3"><div class="card-body d-flex align-items-center gap-2 flex-wrap py-2">
        <button class="btn btn-sm btn-outline-secondary" aria-label="Tuần trước" @click="doiTuan(-1)"><i class="bi bi-chevron-left"></i></button>
        <input v-model="ngayMoc" type="date" class="form-control form-control-sm" style="width:auto">
        <button class="btn btn-sm btn-outline-secondary" aria-label="Tuần sau" @click="doiTuan(1)"><i class="bi bi-chevron-right"></i></button>
        <button class="btn btn-sm btn-outline-primary" @click="ngayMoc = homNay">Hôm nay</button>
        <span class="ms-auto small border rounded px-2 py-1">Tuần từ: <b>{{ ngayVN(tuan[0]) }}</b> đến <b>{{ ngayVN(tuan[6]) }}</b></span>
      </div></div>
      <div class="card cl-card"><div class="table-responsive">
        <table class="table mb-0 ln-luoi" data-testid="ln-luoi">
          <thead><tr><th class="ln-ca">Ca / Ngày</th>
            <th v-for="n in tuan" :key="n" :class="{ 'ln-hom-nay': n === homNay }">{{ tenThu(n) }}<div class="small fw-normal">{{ ngayVN(n) }}</div></th></tr></thead>
          <tbody>
            <tr v-for="c in hangCa" :key="c.id">
              <td class="ln-ca"><div class="fw-semibold">{{ c.tenCa }}</div><div class="small text-muted">{{ c.gioBatDau }} – {{ c.gioKetThuc }}</div>
                <span v-if="!c.trangThai" class="badge text-bg-light border">Ngừng</span></td>
              <td v-for="n in tuan" :key="n" class="ln-o" :class="{ 'ln-qua': n < homNay, 'ln-hom-nay': n === homNay }"
                  :data-testid="`ln-o-${c.id}-${n}`" @click.self="n >= homNay && c.trangThai && moPhanCa(c.id, n)">
                <button v-for="l in o(c.id, n)" :key="l.id" type="button" class="ln-the" :class="'tt-' + mauTt(l.trangThai)"
                        :title="nhanTrangThaiLich(l.trangThai) + (l.ghiChu ? ' · ' + l.ghiChu : '')" :data-testid="'ln-the-' + l.id" @click="moSua(l)">
                  <span class="ln-avatar">{{ l.tenNhanVien.split(' ').slice(-1)[0][0] }}</span>
                  <span class="text-truncate"><b>{{ l.tenNhanVien }}</b><br><small>{{ l.maNhanVien }}</small></span>
                </button>
                <button v-if="n >= homNay && c.trangThai" type="button" class="ln-them" title="Phân ca vào ô này" @click="moPhanCa(c.id, n)"><i class="bi bi-plus"></i></button>
              </td>
            </tr>
            <tr v-if="!hangCa.length"><td colspan="8" class="text-center text-muted py-4">Chưa có ca làm việc — thêm ở màn Ca làm việc.</td></tr>
          </tbody>
        </table>
      </div></div>
      <div class="d-flex flex-wrap gap-3 small mt-2">
        <span v-for="(v, k) in TRANG_THAI_LICH" :key="k" class="d-flex align-items-center gap-1"><span class="ln-cham" :class="'tt-' + v.mau"></span>{{ v.nhan }}</span>
      </div>
    </template>

    <!-- ===== danh sách ===== -->
    <div v-else class="card cl-card">
      <div class="table-responsive">
        <table class="table align-middle mb-0 cl-table" data-testid="ln-bang">
          <thead><tr><th>STT</th><th>Ngày làm</th><th>Thứ</th><th>Mã NV</th><th>Tên nhân viên</th><th>Ca</th><th>Khung giờ</th><th>Trạng thái</th><th>Ghi chú</th><th class="text-end">Hành động</th></tr></thead>
          <tbody>
            <tr v-for="(l, i) in dong" :key="l.id">
              <td>{{ batDau + i + 1 }}</td><td>{{ ngayVN(l.ngayLam) }}</td><td>{{ tenThu(l.ngayLam) }}</td>
              <td><span class="badge text-bg-light border">{{ l.maNhanVien }}</span></td><td>{{ l.tenNhanVien }}</td>
              <td><span class="badge text-bg-primary">{{ l.tenCa }}</span></td><td>{{ l.gioBatDau }} – {{ l.gioKetThuc }}</td>
              <td><span class="badge" :class="'text-bg-' + mauTt(l.trangThai)">{{ nhanTrangThaiLich(l.trangThai) }}</span></td>
              <td class="text-muted small">{{ l.ghiChu || '' }}</td>
              <td class="text-end text-nowrap">
                <template v-if="l.suaDuoc">
                  <button class="cl-nut me-1" title="Sửa" @click="moSua(l)"><i class="bi bi-pencil-square"></i></button>
                  <button class="cl-nut xoa" title="Hủy lịch" @click="huy(l)"><i class="bi bi-x-lg"></i></button>
                </template>
                <span v-else class="small text-muted">Chỉ xem</span>
              </td>
            </tr>
            <tr v-if="!lich.length"><td colspan="10" class="text-center text-muted py-4">Không có lịch trong khoảng này</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap p-2">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="lich.length" :moi-trang="soDong" don-vi="lịch" @doi="trang = $event" />
        <select v-model.number="soDong" class="form-select form-select-sm" style="width:auto"><option v-for="s in [10, 20, 50]" :key="s" :value="s">{{ s }} / trang</option></select>
      </div>
    </div>

    <!-- phân ca (1 ngày / hàng loạt) -->
    <AppModal :open="!!hl" :title="hl?.mot ? 'Phân ca mới' : 'Phân ca hàng loạt'" :size="hl?.mot ? '' : 'xl'" @update:open="v => { if (!v) hl = null }">
      <div v-if="hl" class="row g-3" data-testid="ln-form">
        <div :class="hl.mot ? 'col-12' : 'col-lg-4'">
          <template v-if="!hl.mot">
            <label class="form-label small mb-1">Chế độ</label>
            <div class="btn-group btn-group-sm w-100 mb-2">
              <button class="btn" :class="hl.cheDo === 'tuan' ? 'btn-primary' : 'btn-outline-primary'" @click="hl.cheDo = 'tuan'">Theo tuần</button>
              <button class="btn" :class="hl.cheDo === 'thang' ? 'btn-primary' : 'btn-outline-primary'" data-testid="ln-theo-thang" @click="hl.cheDo = 'thang'">Theo tháng</button>
            </div>
          </template>
          <label class="form-label small mb-1">{{ hl.mot ? 'Ngày làm' : (hl.cheDo === 'tuan' ? 'Ngày mốc (lấy thứ 2 – CN của tuần)' : 'Ngày mốc (lấy cả tháng)') }} <span class="text-danger">*</span></label>
          <input v-model="hl.moc" type="date" class="form-control form-control-sm mb-3" :min="hl.mot ? homNay : undefined" data-testid="ln-moc">
          <label class="form-label small mb-1">Nhân viên <span class="text-danger">*</span></label>
          <select v-model="hl.idNhanVien" class="form-select form-select-sm mb-3" data-testid="ln-nv">
            <option value="">— Chọn nhân viên —</option>
            <option v-for="n in dsNv" :key="n.id" :value="n.id">{{ n.ten }} ({{ n.ma }}) · {{ n.vaiTro }}</option></select>
          <label class="form-label small mb-1">Ca làm việc <span class="text-danger">*</span></label>
          <select v-model="hl.idCa" class="form-select form-select-sm mb-3" data-testid="ln-ca">
            <option value="">— Chọn ca —</option>
            <option v-for="c in caHd" :key="c.id" :value="c.id">{{ c.tenCa }} ({{ c.gioBatDau }} – {{ c.gioKetThuc }})</option></select>
          <label class="form-label small mb-1">Ghi chú</label>
          <input v-model="hl.ghiChu" class="form-control form-control-sm mb-3" maxlength="255" placeholder="VD: tăng ca, trực thay…">
          <template v-if="!hl.mot">
            <div class="d-flex align-items-center justify-content-between mb-1"><span class="small fw-semibold">Đang chọn</span><span class="badge text-bg-light border">{{ hl.chon.size }} ngày</span></div>
            <div class="d-flex gap-1 flex-wrap">
              <button class="btn btn-sm btn-outline-secondary" data-testid="ln-chon-het" @click="chonNhanh('het')">Chọn tất cả</button>
              <button class="btn btn-sm btn-outline-secondary" data-testid="ln-chon-t2t6" @click="chonNhanh('t2t6')">Chỉ T2–T6</button>
              <button class="btn btn-sm btn-outline-secondary" @click="chonNhanh('bo')">Bỏ chọn</button>
            </div>
          </template>
        </div>
        <div v-if="!hl.mot" class="col-lg-8">
          <div class="small fw-semibold mb-2">Chọn ngày {{ hl.cheDo === 'tuan' ? 'theo tuần' : 'theo tháng' }}</div>
          <div class="ln-ngay-luoi" :class="hl.cheDo">
            <label v-for="n in ngayHl" :key="n" class="ln-ngay" :class="{ on: hl.chon.has(n), qua: daQua(n) }" :data-testid="'ln-ngay-' + n">
              <input type="checkbox" :checked="hl.chon.has(n)" :disabled="daQua(n)" @change="tick(n)">
              <span><b>{{ tenThu(n) }}</b><br><small>{{ ngayVN(n) }}</small></span>
            </label>
          </div>
          <div class="small text-muted mt-2">Ngày đã qua không chọn được. Ngày nào trùng giờ với ca đã xếp thì cả lần phân bị từ chối và báo rõ ngày lỗi.</div>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="hl = null">Hủy</button>
        <button class="btn btn-primary btn-sm" :disabled="dangLuu" data-testid="ln-luu" @click="luuPhanCa">
          {{ dangLuu ? 'Đang lưu…' : (hl?.mot ? 'Phân ca' : `Thêm mới (${hl?.chon.size || 0})`) }}</button>
      </template>
    </AppModal>

    <!-- sửa / xem 1 lịch -->
    <AppModal :open="!!sua" :title="sua ? `${sua.tenNhanVien} — ${sua.tenCa} ${ngayVN(sua.ngayLam)}` : ''" @update:open="v => { if (!v) sua = null }">
      <div v-if="sua" data-testid="ln-sua">
        <div class="mb-3"><span class="badge" :class="'text-bg-' + mauTt(sua.trangThai)">{{ nhanTrangThaiLich(sua.trangThai) }}</span>
          <span class="small text-muted ms-2">{{ sua.maNhanVien }} · {{ sua.gioBatDau }}–{{ sua.gioKetThuc }}</span></div>
        <template v-if="sua.suaDuoc">
          <label class="form-label small mb-1">Ca</label>
          <select v-model="sua.idCaMoi" class="form-select form-select-sm mb-2">
            <option v-for="c in dsCa.filter(x => x.trangThai || x.id === sua.idCa)" :key="c.id" :value="c.id">{{ c.tenCa }} ({{ c.gioBatDau }} – {{ c.gioKetThuc }})</option></select>
          <label class="form-label small mb-1">Ngày làm</label>
          <input v-model="sua.ngayMoi" type="date" class="form-control form-control-sm mb-2" :min="homNay">
          <label class="form-label small mb-1">Ghi chú</label>
          <input v-model="sua.ghiChuMoi" class="form-control form-control-sm" maxlength="255">
        </template>
        <div v-else class="small text-muted">{{ sua.ghiChu || 'Không có ghi chú.' }}<br>Lịch đã mở ca hoặc ngày đã qua — chỉ xem.</div>
      </div>
      <template #footer>
        <button v-if="sua?.suaDuoc" class="btn btn-outline-danger btn-sm me-auto" data-testid="ln-huy" @click="huy(sua)">Hủy lịch</button>
        <button class="btn btn-secondary btn-sm" @click="sua = null">Đóng</button>
        <button v-if="sua?.suaDuoc" class="btn btn-primary btn-sm" :disabled="dangLuu" data-testid="ln-luu-sua" @click="luuSua">Lưu</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.cl-head { display:flex; align-items:center; justify-content:space-between; gap:10px; flex-wrap:wrap; margin-bottom:14px; }
.cl-title { margin:0; font-weight:700; }
.cl-card { border-radius:10px; overflow:hidden; }
.cl-loc-head { display:flex; justify-content:space-between; align-items:center; width:100%; border:0; background:var(--c-primary, #0D47A1); color:#fff; padding:10px 16px; font-weight:600; }
.cl-table thead th, .ln-luoi thead th { background:var(--c-primary, #0D47A1); color:#fff; font-weight:600; white-space:nowrap; text-align:center; }
.cl-nut { border:1px solid #F5B301; background:#FFF8E1; color:#B7791F; border-radius:6px; width:30px; height:30px; }
.cl-nut.xoa { border-color:#F04438; background:#FEF3F2; color:#B42318; }
.ln-luoi { table-layout:fixed; min-width:980px; }
.ln-luoi th.ln-ca, .ln-luoi td.ln-ca { width:150px; text-align:left; }
.ln-o { vertical-align:top; min-height:90px; height:96px; cursor:default; position:relative; padding:6px; }
.ln-o.ln-qua { background:#F7F8FA; }
.ln-luoi th.ln-hom-nay { background:#F5B301; color:#1F2933; }
.ln-o.ln-hom-nay { background:#FFFBEA; }
.ln-the { display:flex; align-items:center; gap:6px; width:100%; text-align:left; border:1px solid #E4E7EC; border-left:4px solid; border-radius:8px; background:#fff; padding:4px 6px; margin-bottom:4px; font-size:12px; line-height:1.2; }
.ln-the:hover { box-shadow:0 1px 4px rgba(0,0,0,.12); }
.ln-avatar { flex:none; width:24px; height:24px; border-radius:50%; background:#E3ECFB; color:#0D47A1; font-weight:700; display:flex; align-items:center; justify-content:center; }
.ln-them { border:1px dashed #C7D7F0; background:transparent; color:#5B7BB5; border-radius:6px; width:100%; font-size:13px; line-height:1.4; opacity:0; }
.ln-o:hover .ln-them { opacity:1; }
.tt-secondary { border-left-color:#98A2B3; } .tt-primary { border-left-color:#1570EF; } .tt-success { border-left-color:#12B76A; }
.tt-danger { border-left-color:#F04438; } .tt-dark { border-left-color:#344054; } .tt-warning { border-left-color:#F79009; } .tt-info { border-left-color:#06AED4; }
.ln-cham { width:12px; height:12px; border-radius:3px; border-left:6px solid; display:inline-block; }
.ln-ngay-luoi { display:grid; gap:8px; grid-template-columns:repeat(2, 1fr); }
.ln-ngay-luoi.thang { grid-template-columns:repeat(7, 1fr); }
.ln-ngay { display:flex; gap:8px; align-items:flex-start; border:1px solid #E4E7EC; border-radius:8px; padding:8px 10px; cursor:pointer; font-size:13px; }
.ln-ngay-luoi.thang .ln-ngay { padding:6px; font-size:12px; }
.ln-ngay.on { border-color:#1570EF; background:#EFF5FF; }
.ln-ngay.qua { opacity:.45; cursor:not-allowed; }
</style>
