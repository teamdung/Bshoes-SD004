<script setup>
// Lịch làm việc của tôi — mọi nhân viên. #253: chấm công (Vào ca / Tan ca theo lịch được xếp) + tổng giờ làm tháng này
// + danh sách ca của mình theo khoảng ngày (giờ vào / ra, muộn, về sớm). Ca bán hàng tách riêng (màn Bán tại quầy / Ca bán hàng).
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import AppShell from '../../components/layout/AppShell.vue'
import { useToast } from '../../composables/useToast'
import { caCuaToiApi } from '../../api/caLam'
import { stamp } from '../../utils/csv'
import { isoNgay, ngayVN, tenThu, tuanCua, csvChiTietCong, TRANG_THAI_LICH, nhanTrangThaiLich, gioPhut, gioVN, khungGio, gioCacKhoang } from '../../utils/caLam'
import { taiExcel } from '../../utils/xlsx'

const { notify } = useToast()
const homNay = isoNgay(new Date())
const tuan = tuanCua(homNay)
const loc = ref({ q: '', tuNgay: tuan[0], denNgay: tuan[6] })
const ds = ref([])
const tt = ref(null)   // { caHomNay, dangLam, thangNay }
async function taiTrangThai() {
  try { tt.value = await caCuaToiApi.trangThai() } catch { tt.value = null }
}
async function tai() {
  if (!loc.value.tuNgay || !loc.value.denNgay) return
  try { ds.value = await caCuaToiApi.lich({ tuNgay: loc.value.tuNgay, denNgay: loc.value.denNgay, q: loc.value.q.trim() || undefined }) }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được lịch', 'warning') }
}
let hen = null, henTt = null
watch(() => loc.value.q, () => { clearTimeout(hen); hen = setTimeout(tai, 300) })
watch(() => [loc.value.tuNgay, loc.value.denNgay], tai)
onMounted(() => { tai(); taiTrangThai(); henTt = setInterval(taiTrangThai, 60000) })
onBeforeUnmount(() => clearInterval(henTt))
function datLai() { loc.value = { q: '', tuNgay: tuan[0], denNgay: tuan[6] } }
const mau = (t) => TRANG_THAI_LICH[t]?.mau || 'secondary'

// ca cần thao tác: ca đang làm (kể cả hôm trước chưa tan) + ca hôm nay
const caChamCong = computed(() => {
  const kq = [...(tt.value?.caHomNay || [])]
  const d = tt.value?.dangLam
  if (d && !kq.some(l => l.id === d.id)) kq.unshift(d)
  return kq
})
const dang = ref(null)
async function vao(l) {
  dang.value = l.id
  try {
    const r = await caCuaToiApi.vaoCa(l.id)
    notify(`Đã vào ${r.tenCa} lúc ${gioVN(r.gioVao)}${r.phutMuon ? ` — muộn ${r.phutMuon} phút` : ''}`, r.phutMuon ? 'warning' : 'success')
    await Promise.all([taiTrangThai(), tai()])
  } catch (e) { notify(e?.response?.data?.message || 'Không vào ca được', 'warning') } finally { dang.value = null }
}
async function tan(l) {
  const k = l.khoang?.length > 1 && l.khoangHienTai ? l.khoang[l.khoangHienTai - 1] : null
  if (!confirm(`Tan ${l.tenCa} ${k ? `khoảng ${k.so} (${k.gioBatDau}–${k.gioKetThuc})` : khungGio(l)}?`)) return
  dang.value = l.id
  try {
    const r = await caCuaToiApi.tanCa(l.id)
    notify(`Đã tan ca lúc ${gioVN(r.gioRa)} — làm ${gioPhut(r.phutLam)}${r.phutVeSom ? ` (về sớm ${r.phutVeSom} phút)` : ''}`, r.phutVeSom ? 'warning' : 'success')
    await Promise.all([taiTrangThai(), tai()])
  } catch (e) { notify(e?.response?.data?.message || 'Không tan ca được', 'warning') } finally { dang.value = null }
}

const tongPhut = computed(() => ds.value.reduce((t, l) => t + (l.phutLam || 0), 0))
function xuat() {
  if (!ds.value.length) { notify('Không có lịch để xuất', 'warning'); return }
  taiExcel(`lich-cua-toi-${stamp()}.xlsx`, csvChiTietCong(ds.value), 'Lịch của tôi')
}
</script>

<template>
  <AppShell>
    <div class="cl-head">
      <h5 class="cl-title"><i class="bi bi-person-badge"></i> Lịch làm việc của tôi</h5>
      <button class="btn btn-sm btn-outline-primary" @click="xuat"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
    </div>

    <div class="row g-3 mb-3">
      <div class="col-lg-8">
        <div class="card cl-card h-100" data-testid="cham-cong-hom-nay"><div class="card-body">
          <div class="fw-bold mb-2"><i class="bi bi-fingerprint text-primary"></i> Chấm công hôm nay</div>
          <div v-if="!caChamCong.length" class="text-muted small py-2">Hôm nay bạn không có ca nào.</div>
          <div v-for="l in caChamCong" :key="l.id" class="cc-dong" :data-testid="'cc-' + l.id">
            <div class="flex-grow-1 min-w-0">
              <div class="fw-semibold">{{ l.tenCa }} {{ khungGio(l) }}
                <span v-if="l.ngayLam !== homNay" class="small text-danger">({{ ngayVN(l.ngayLam) }})</span>
                <span class="badge ms-1" :class="'text-bg-' + mau(l.trangThai)">{{ nhanTrangThaiLich(l.trangThai) }}</span></div>
              <div class="small text-muted">
                <!-- #272 ca gãy: từng khoảng một dòng -->
                <template v-if="l.khoang?.length > 1">
                  <div v-for="k in l.khoang" :key="k.so" :data-testid="'cc-khoang-' + k.so">
                    Khoảng {{ k.so }} ({{ k.gioBatDau }}–{{ k.gioKetThuc }}):
                    <template v-if="k.gioVao">vào {{ gioVN(k.gioVao) }}<span v-if="k.phutMuon" class="text-danger"> (muộn {{ k.phutMuon }}′)</span></template>
                    <template v-if="k.gioRa"> · ra {{ gioVN(k.gioRa) }}<span v-if="k.phutVeSom" class="text-danger"> (về sớm {{ k.phutVeSom }}′)</span></template>
                    <template v-if="!k.gioVao">{{ nhanTrangThaiLich(k.trangThai) }}</template>
                  </div>
                  <div v-if="l.phutLam">Tổng giờ làm {{ gioPhut(l.phutLam) }}</div>
                </template>
                <template v-else>
                  <template v-if="l.gioVao">Vào {{ gioVN(l.gioVao) }}<span v-if="l.phutMuon" class="text-danger"> (muộn {{ l.phutMuon }}′)</span></template>
                  <template v-if="l.gioRa"> · Ra {{ gioVN(l.gioRa) }}<span v-if="l.phutVeSom" class="text-danger"> (về sớm {{ l.phutVeSom }}′)</span> · làm {{ gioPhut(l.phutLam) }}</template>
                </template>
                <div v-if="l.trangThai === 'SAP_TOI' && l.gioVaoTu">Vào {{ l.khoang?.length > 1 ? 'khoảng ' + l.khoangHienTai : 'ca' }} từ {{ l.gioVaoTu }}</div>
                <template v-if="l.trangThai === 'VANG'">Không chấm công — nhờ quản lý bổ sung nếu bạn có đi làm</template>
              </div>
            </div>
            <button v-if="l.trangThai === 'CO_THE_VAO'" class="btn btn-sm btn-primary" :disabled="dang === l.id" data-testid="nut-vao-ca" @click="vao(l)">
              <i class="bi bi-box-arrow-in-right"></i> Vào ca</button>
            <button v-if="l.trangThai === 'DANG_LAM' || l.trangThai === 'CHUA_RA'" class="btn btn-sm"
                    :class="l.trangThai === 'CHUA_RA' ? 'btn-danger' : 'btn-outline-dark'" :disabled="dang === l.id" data-testid="nut-tan-ca" @click="tan(l)">
              <i class="bi bi-box-arrow-right"></i> Tan ca</button>
          </div>
        </div></div>
      </div>
      <div class="col-lg-4">
        <div class="card cl-card h-100 cc-thang" data-testid="gio-lam-thang"><div class="card-body">
          <div class="small text-muted">Giờ làm tháng này</div>
          <div class="cc-so">{{ gioPhut(tt?.thangNay?.phutLam || 0) }}</div>
          <div class="small">
            {{ tt?.thangNay?.soCaLam || 0 }}/{{ tt?.thangNay?.soCaXep || 0 }} ca đã làm
            <span v-if="tt?.thangNay?.soMuon" class="text-danger"> · muộn {{ tt.thangNay.soMuon }}</span>
            <span v-if="tt?.thangNay?.soVang" class="text-danger"> · vắng {{ tt.thangNay.soVang }}</span>
          </div>
        </div></div>
      </div>
    </div>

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
          <thead><tr><th>STT</th><th>Ngày</th><th>Thứ</th><th>Tên ca</th><th>Thời gian</th><th>Vào</th><th>Ra</th><th>Giờ làm</th><th>Trạng thái</th><th>Ghi chú</th></tr></thead>
          <tbody>
            <tr v-for="(l, i) in ds" :key="l.id" :class="{ 'ct-hom-nay': l.ngayLam === homNay }">
              <td>{{ i + 1 }}</td><td>{{ ngayVN(l.ngayLam) }}</td><td>{{ tenThu(l.ngayLam) }}</td><td class="fw-semibold">{{ l.tenCa }}</td>
              <td>{{ khungGio(l) }}</td>
              <td>{{ gioCacKhoang(l, 'gioVao') }}<span v-if="l.phutMuon" class="small text-danger"> +{{ l.phutMuon }}′</span></td>
              <td>{{ gioCacKhoang(l, 'gioRa') }}<span v-if="l.phutVeSom" class="small text-danger"> −{{ l.phutVeSom }}′</span></td>
              <td>{{ l.phutLam ? gioPhut(l.phutLam) : '' }}</td>
              <td><span class="badge" :class="'text-bg-' + mau(l.trangThai)">{{ nhanTrangThaiLich(l.trangThai) }}</span></td>
              <td class="small text-muted">{{ l.ghiChu || '' }}<span v-if="l.lyDoSua" class="d-block" :title="'Sửa bởi ' + (l.nguoiSua || '')">QL sửa: {{ l.lyDoSua }}</span></td>
            </tr>
            <tr v-if="!ds.length"><td colspan="10" class="text-center text-muted py-4"><i class="bi bi-calendar-x d-block fs-4 mb-1"></i>Không có lịch làm việc trong khoảng thời gian này</td></tr>
          </tbody>
        </table>
      </div>
      <div v-if="ds.length" class="small text-muted p-2">{{ ds.length }} ca · giờ làm thực tế {{ gioPhut(tongPhut) }}</div>
    </div>
  </AppShell>
</template>

<style scoped>
.cl-head { display:flex; align-items:center; justify-content:space-between; margin-bottom:14px; }
.cl-title { margin:0; font-weight:700; }
.cl-card { border-radius:10px; overflow:hidden; }
.cl-table thead th { background:var(--c-primary, #0D47A1); color:#fff; font-weight:600; white-space:nowrap; }
.ct-hom-nay td { background:#FFFBEA; }
.cc-dong { display:flex; align-items:center; gap:12px; padding:10px 12px; border:1px solid #E4E7EC; border-radius:10px; margin-top:8px; }
.cc-thang { background:linear-gradient(135deg, #F2F6FC, #fff); }
.cc-so { font-size:1.8rem; font-weight:800; color:#0D47A1; line-height:1.2; margin:4px 0; }
</style>
