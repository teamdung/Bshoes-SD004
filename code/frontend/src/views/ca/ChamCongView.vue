<script setup>
// #253: Bảng chấm công — Quản lý + Admin. Khoảng ngày (tuần / tháng / tùy chọn), lọc nhân viên + tìm tên.
// Bảng tổng theo nhân viên: số ca xếp / đi làm / vắng / muộn / về sớm / chưa tan ca, giờ theo lịch, giờ làm thực tế.
// Bấm 1 nhân viên → chi tiết từng ca (giờ vào / ra, muộn, về sớm), sửa chấm công khi nhân viên quên bấm (bắt buộc lý do).
import { ref, computed, watch, onMounted } from 'vue'
import AppShell from '../../components/layout/AppShell.vue'
import AppModal from '../../components/ui/AppModal.vue'
import { useToast } from '../../composables/useToast'
import { caLamApi } from '../../api/caLam'
import { stamp } from '../../utils/csv'
import { isoNgay, ngayVN, tenThu, tuanCua, thangCua, gioPhut, gioVN, csvChamCong, csvChiTietCong, TRANG_THAI_LICH, nhanTrangThaiLich, khungGio, gioCacKhoang } from '../../utils/caLam'
import { taiExcel } from '../../utils/xlsx'

const { notify } = useToast()
const homNay = isoNgay(new Date())
const thang = thangCua(homNay)
const loc = ref({ kieu: 'thang', tuNgay: thang[0], denNgay: thang[thang.length - 1], idNhanVien: '', q: '' })
const dsNv = ref([])
const bang = ref({ nhanVien: [], chiTiet: [], tong: null })
const chon = ref(null)   // idNhanVien đang xem chi tiết
const dangTai = ref(false)

function datKieu(k) {
  loc.value.kieu = k
  if (k === 'tuan') { const t = tuanCua(homNay); loc.value.tuNgay = t[0]; loc.value.denNgay = t[6] }
  if (k === 'thang') { loc.value.tuNgay = thang[0]; loc.value.denNgay = thang[thang.length - 1] }
}
async function tai() {
  if (!loc.value.tuNgay || !loc.value.denNgay) return
  dangTai.value = true
  try {
    bang.value = await caLamApi.chamCong({ tuNgay: loc.value.tuNgay, denNgay: loc.value.denNgay,
      idNhanVien: loc.value.idNhanVien || undefined, q: loc.value.q.trim() || undefined })
    if (chon.value && !bang.value.nhanVien.some(d => d.idNhanVien === chon.value)) chon.value = null
  } catch (e) { notify(e?.response?.data?.message || 'Không tải được bảng chấm công', 'warning') } finally { dangTai.value = false }
}
let hen = null
watch(() => loc.value.q, () => { clearTimeout(hen); hen = setTimeout(tai, 300) })
watch(() => [loc.value.tuNgay, loc.value.denNgay, loc.value.idNhanVien], tai)
onMounted(async () => {
  try { dsNv.value = await caLamApi.nhanVien() } catch { /* bỏ qua */ }
  tai()
})

const chiTietNv = computed(() => (chon.value ? bang.value.chiTiet.filter(l => l.idNhanVien === chon.value) : []))
const tenChon = computed(() => bang.value.nhanVien.find(d => d.idNhanVien === chon.value)?.tenNhanVien || '')
const mau = (t) => TRANG_THAI_LICH[t]?.mau || 'secondary'
const tiLe = (d) => (d.phutLich ? Math.round((d.phutLam / d.phutLich) * 100) : 0)

// ---- sửa chấm công
const sua = ref(null)
const dangLuu = ref(false)
// #272: ca gãy — sửa từng khoảng (chọn khoảng 1 / 2)
function giaTriKhoang(l, so) {
  const k = l.khoang?.[so - 1]
  if (!k) return { gioVao: gioVN(l.gioVao) || l.gioBatDau, gioRa: gioVN(l.gioRa) || (l.gioVao ? '' : l.gioKetThuc) }
  return { gioVao: gioVN(k.gioVao) || k.gioBatDau, gioRa: gioVN(k.gioRa) || (k.gioVao ? '' : k.gioKetThuc) }
}
function batSua(l) {
  sua.value = { l, khoang: 1, ...giaTriKhoang(l, 1), lyDo: '', vang: false }
}
function doiKhoangSua(so) { sua.value = { ...sua.value, khoang: so, ...giaTriKhoang(sua.value.l, so) } }
async function luuSua() {
  const s = sua.value
  if (!s.lyDo.trim()) { notify('Nhập lý do sửa chấm công', 'warning'); return }
  if (!s.vang && !s.gioVao) { notify('Nhập giờ vào (hoặc chọn "Đánh dấu vắng")', 'warning'); return }
  if (!s.vang && s.gioRa && s.gioRa <= s.gioVao) { notify('Giờ ra phải sau giờ vào', 'warning'); return }
  dangLuu.value = true
  try {
    await caLamApi.suaChamCong(s.l.id, { gioVao: s.vang ? '' : s.gioVao, gioRa: s.vang ? '' : (s.gioRa || ''), lyDo: s.lyDo.trim(), khoang: s.khoang })
    notify('Đã cập nhật chấm công', 'success')
    sua.value = null
    await tai()
  } catch (e) { notify(e?.response?.data?.message || 'Không lưu được', 'warning') } finally { dangLuu.value = false }
}

function xuat() {
  if (!bang.value.nhanVien.length) { notify('Không có dữ liệu để xuất', 'warning'); return }
  if (chon.value) taiExcel(`cham-cong-${tenChon.value}-${stamp()}.xlsx`, csvChiTietCong(chiTietNv.value), 'Chấm công')
  else taiExcel(`bang-cham-cong-${stamp()}.xlsx`, csvChamCong(bang.value.nhanVien), 'Bảng chấm công')
}
</script>

<template>
  <AppShell>
    <div class="cc-head">
      <h5 class="cc-title"><i class="bi bi-person-check"></i> Bảng chấm công</h5>
      <button class="btn btn-sm btn-outline-primary" data-testid="cc-xuat" @click="xuat"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
    </div>

    <div class="card cc-card mb-3"><div class="card-body">
      <div class="row g-3 align-items-end">
        <div class="col-md-3">
          <label class="form-label small mb-1">Khoảng thời gian</label>
          <div class="btn-group btn-group-sm w-100">
            <button class="btn" :class="loc.kieu === 'tuan' ? 'btn-primary' : 'btn-outline-primary'" @click="datKieu('tuan')">Tuần này</button>
            <button class="btn" :class="loc.kieu === 'thang' ? 'btn-primary' : 'btn-outline-primary'" @click="datKieu('thang')">Tháng này</button>
            <button class="btn" :class="loc.kieu === 'khac' ? 'btn-primary' : 'btn-outline-primary'" @click="loc.kieu = 'khac'">Tùy chọn</button>
          </div>
        </div>
        <div class="col-md-2"><label class="form-label small mb-1">Từ ngày</label><input v-model="loc.tuNgay" type="date" class="form-control form-control-sm" @input="loc.kieu = 'khac'"></div>
        <div class="col-md-2"><label class="form-label small mb-1">Đến ngày</label><input v-model="loc.denNgay" type="date" class="form-control form-control-sm" @input="loc.kieu = 'khac'"></div>
        <div class="col-md-2">
          <label class="form-label small mb-1">Nhân viên</label>
          <select v-model="loc.idNhanVien" class="form-select form-select-sm">
            <option value="">Tất cả</option>
            <option v-for="n in dsNv" :key="n.id" :value="n.id">{{ n.ma }} — {{ n.ten }}</option>
          </select>
        </div>
        <div class="col-md-3"><label class="form-label small mb-1">Tìm kiếm</label><input v-model="loc.q" class="form-control form-control-sm" placeholder="Tên / mã nhân viên…"></div>
      </div>
    </div></div>

    <div class="card cc-card mb-3">
      <div class="table-responsive">
        <table class="table align-middle mb-0 cc-table" data-testid="cc-bang-tong">
          <thead><tr><th>STT</th><th>Nhân viên</th><th class="text-center">Ca xếp</th><th class="text-center">Đi làm</th><th class="text-center">Vắng</th>
            <th class="text-center">Đi muộn</th><th class="text-center">Về sớm</th><th class="text-center">Chưa tan ca</th><th class="text-end">Giờ theo lịch</th>
            <th class="text-end">Giờ làm thực tế</th><th style="width:130px"></th></tr></thead>
          <tbody>
            <tr v-for="(d, i) in bang.nhanVien" :key="d.idNhanVien" class="cc-dong" :class="{ chon: chon === d.idNhanVien }"
                :data-testid="'cc-nv-' + d.idNhanVien" @click="chon = chon === d.idNhanVien ? null : d.idNhanVien">
              <td>{{ i + 1 }}</td>
              <td><div class="fw-semibold">{{ d.tenNhanVien }}</div><div class="small text-muted">{{ d.maNhanVien }}</div></td>
              <td class="text-center">{{ d.soCaXep }}</td><td class="text-center">{{ d.soCaLam }}</td>
              <td class="text-center" :class="{ 'text-danger fw-semibold': d.soVang }">{{ d.soVang }}</td>
              <td class="text-center" :class="{ 'text-danger fw-semibold': d.soMuon }">{{ d.soMuon }}</td>
              <td class="text-center" :class="{ 'text-warning fw-semibold': d.soVeSom }">{{ d.soVeSom }}</td>
              <td class="text-center" :class="{ 'text-warning fw-semibold': d.soChuaRa }">{{ d.soChuaRa }}</td>
              <td class="text-end">{{ gioPhut(d.phutLich) }}</td>
              <td class="text-end fw-semibold">{{ gioPhut(d.phutLam) }}</td>
              <td><div class="progress" style="height:6px" :title="tiLe(d) + '% giờ theo lịch'"><div class="progress-bar" :style="{ width: Math.min(100, tiLe(d)) + '%' }"></div></div></td>
            </tr>
            <tr v-if="bang.tong" class="cc-tong">
              <td></td><td>Tổng</td><td class="text-center">{{ bang.tong.soCaXep }}</td><td class="text-center">{{ bang.tong.soCaLam }}</td>
              <td class="text-center">{{ bang.tong.soVang }}</td><td class="text-center">{{ bang.tong.soMuon }}</td><td class="text-center">{{ bang.tong.soVeSom }}</td>
              <td class="text-center">{{ bang.tong.soChuaRa }}</td><td class="text-end">{{ gioPhut(bang.tong.phutLich) }}</td>
              <td class="text-end">{{ gioPhut(bang.tong.phutLam) }}</td><td></td>
            </tr>
            <tr v-if="!bang.nhanVien.length"><td colspan="11" class="text-center text-muted py-4">
              <i class="bi bi-calendar-x d-block fs-4 mb-1"></i>{{ dangTai ? 'Đang tải…' : 'Không có lịch làm việc trong khoảng thời gian này' }}</td></tr>
          </tbody>
        </table>
      </div>
      <div class="small text-muted p-2">Bấm một nhân viên để xem chi tiết từng ca. Đi muộn / về sớm tính khi lệch quá 5 phút.</div>
    </div>

    <div v-if="chon" class="card cc-card" data-testid="cc-chi-tiet">
      <div class="card-header bg-white fw-bold d-flex align-items-center">
        Chi tiết chấm công — {{ tenChon }}
        <button class="btn btn-sm btn-link ms-auto text-decoration-none" @click="chon = null"><i class="bi bi-x-lg"></i></button>
      </div>
      <div class="table-responsive">
        <table class="table table-sm align-middle mb-0">
          <thead class="table-light"><tr><th>Ngày</th><th>Ca</th><th>Vào</th><th>Ra</th><th>Muộn</th><th>Về sớm</th><th>Giờ làm</th><th>Trạng thái</th><th>Ghi chú sửa</th><th></th></tr></thead>
          <tbody>
            <tr v-for="l in chiTietNv" :key="l.id" :data-testid="'cc-lich-' + l.id">
              <td>{{ tenThu(l.ngayLam) }} {{ ngayVN(l.ngayLam) }}</td><td>{{ l.tenCa }} <span class="small text-muted">{{ khungGio(l) }}</span></td>
              <td>{{ gioCacKhoang(l, 'gioVao') }}</td><td>{{ gioCacKhoang(l, 'gioRa') }}</td>
              <td :class="{ 'text-danger': l.phutMuon }">{{ l.phutMuon ? l.phutMuon + ' phút' : '' }}</td>
              <td :class="{ 'text-warning': l.phutVeSom }">{{ l.phutVeSom ? l.phutVeSom + ' phút' : '' }}</td>
              <td>{{ l.phutLam ? gioPhut(l.phutLam) : '' }}</td>
              <td><span class="badge" :class="'text-bg-' + mau(l.trangThai)">{{ nhanTrangThaiLich(l.trangThai) }}</span></td>
              <td class="small text-muted">{{ l.lyDoSua ? `${l.lyDoSua} (${l.nguoiSua || ''})` : '' }}</td>
              <td class="text-end">
                <button v-if="l.ngayLam <= homNay" class="btn btn-sm btn-outline-primary" :data-testid="'cc-sua-' + l.id" @click="batSua(l)">
                  <i class="bi bi-pencil"></i> Sửa</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <AppModal :open="!!sua" :title="sua ? `Sửa chấm công — ${sua.l.tenNhanVien}` : ''" @update:open="v => { if (!v) sua = null }">
      <div v-if="sua" data-testid="cc-modal-sua">
        <div class="small text-muted mb-2">{{ sua.l.tenCa }} {{ khungGio(sua.l) }} · {{ tenThu(sua.l.ngayLam) }} {{ ngayVN(sua.l.ngayLam) }}</div>
        <div v-if="sua.l.khoang?.length > 1" class="btn-group btn-group-sm mb-2" role="group" data-testid="cc-chon-khoang">
          <button v-for="k in sua.l.khoang" :key="k.so" type="button" class="btn" :class="sua.khoang === k.so ? 'btn-primary' : 'btn-outline-primary'"
                  @click="doiKhoangSua(k.so)">Khoảng {{ k.so }} ({{ k.gioBatDau }}–{{ k.gioKetThuc }})</button>
        </div>
        <div class="form-check mb-2">
          <input id="cc-vang" v-model="sua.vang" class="form-check-input" type="checkbox">
          <label for="cc-vang" class="form-check-label">Đánh dấu vắng (xóa giờ vào / ra)</label>
        </div>
        <div v-if="!sua.vang" class="row g-2">
          <div class="col-6"><label class="form-label small mb-1">Giờ vào</label><input v-model="sua.gioVao" type="time" class="form-control form-control-sm" data-testid="cc-gio-vao"></div>
          <div class="col-6"><label class="form-label small mb-1">Giờ ra (để trống nếu chưa tan ca)</label><input v-model="sua.gioRa" type="time" class="form-control form-control-sm" data-testid="cc-gio-ra"></div>
        </div>
        <label class="form-label small mb-1 mt-2">Lý do sửa (bắt buộc)</label>
        <input v-model="sua.lyDo" class="form-control form-control-sm" maxlength="255" placeholder="VD: nhân viên quên bấm Vào ca" data-testid="cc-ly-do">
        <div class="small text-muted mt-2">Nhân viên sẽ nhận thông báo khi chấm công được điều chỉnh.</div>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="sua = null">Hủy</button>
        <button class="btn btn-primary btn-sm" :disabled="dangLuu" data-testid="cc-luu" @click="luuSua">{{ dangLuu ? 'Đang lưu…' : 'Lưu' }}</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.cc-head { display:flex; align-items:center; justify-content:space-between; margin-bottom:14px; }
.cc-title { margin:0; font-weight:700; }
.cc-card { border-radius:10px; overflow:hidden; }
.cc-table thead th { background:var(--c-primary, #0D47A1); color:#fff; font-weight:600; white-space:nowrap; }
.cc-dong { cursor:pointer; }
.cc-dong:hover td { background:#F5F8FD; }
.cc-dong.chon td { background:#E8F0FE; }
.cc-tong td { font-weight:700; background:#F8F9FB; border-top:2px solid #D0D5DD; }
</style>
