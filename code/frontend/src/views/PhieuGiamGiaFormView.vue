<script setup>
// #186: "Thêm / Sửa phiếu giảm giá" theo mẫu (/phieu-giam-gia/them, /phieu-giam-gia/sua/:id).
// Phiếu CÁ NHÂN: bảng chọn khách nhận phiếu (tìm, kỳ Tất cả / Theo tháng / Theo năm, số đơn + số tiền đã tiêu trong kỳ —
// sắp xếp được, Chọn tất cả); số lượng = số khách chọn. Lưu → phiếu vào ví từng khách + thông báo (server làm).
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import ONhapTien from '../components/ui/ONhapTien.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { phieuGiamGiaApi } from '../api/phieuGiamGia'
import { vnd } from '../utils/format'
import { LOAI_GIAM, loiPhieu, xepKhach, khoangKy, ngayVN, NHOM_KHACH, locNhomKhach } from '../utils/phieuGiamGiaQl'

const route = useRoute()
const router = useRouter()
const { notify } = useToast()
const id = computed(() => (route.params.id ? Number(route.params.id) : null))
const laSua = computed(() => id.value != null)

const homNay = new Date(Date.now() + 7 * 3600000).toISOString().slice(0, 10)
const rong = () => ({ id: null, ma: '', ten: '', soLuong: '', batDau: '', ketThuc: '', loai: 0, giaTri: '', giamToiDa: '', donToiThieu: '',
  moTa: '', loaiPhieu: 0, trangThai: true, idKhachHangs: [] })
const form = ref(rong())
const soDaDung = ref(0)
const dangLuu = ref(false)

async function tai() {
  form.value = rong(); soDaDung.value = 0
  if (!laSua.value) return
  try {
    const p = await phieuGiamGiaApi.findById(id.value)
    if (!p) { notify('Không tìm thấy phiếu', 'warning'); router.push('/phieu-giam-gia'); return }
    form.value = { ...rong(), ...p, batDau: ngayVN(p.batDau), ketThuc: ngayVN(p.ketThuc), moTa: p.moTa || '',
      loaiPhieu: Number(p.loaiPhieu) || 0, idKhachHangs: p.idKhachHangs || [], giamToiDa: p.giamToiDa ?? '', donToiThieu: p.donToiThieu ?? '' }
    soDaDung.value = p.soDaDung || 0
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
}
watch(id, tai, { immediate: true })
const caNhan = computed(() => Number(form.value.loaiPhieu) === 1)
// phiếu cá nhân: số lượng = số khách được chọn (sửa: số khách chưa dùng)
watch([caNhan, () => form.value.idKhachHangs.length], ([cn, n]) => { if (cn) form.value.soLuong = Math.max(0, n - soDaDung.value) })

// ---- bảng chọn khách ----
const dsKhach = ref([])
const tim = ref('')
const ky = ref('tat-ca')
const thang = ref(homNay.slice(0, 7))
const nam = ref(homNay.slice(0, 4))
const xep = ref({ cot: null, chieu: 'giam' })
// #199: chọn theo nhóm khách — bảng chỉ còn khách thuộc nhóm (đã loại khách bị hạn chế COD), rồi "Chọn tất cả" / bỏ bớt
const nhom = ref('')
const soNgayNhom = ref('')
const nhomChon = computed(() => NHOM_KHACH.find(n => n.value === nhom.value))
watch(nhom, () => { soNgayNhom.value = nhomChon.value?.soNgay || '' })
async function taiKhach() {
  const k = khoangKy(ky.value, ky.value === 'thang' ? thang.value : nam.value)
  try { dsKhach.value = await phieuGiamGiaApi.khachChon(k?.tu, k?.den) } catch (e) { dsKhach.value = []; notify(crudErrorMessage(e), 'warning') }
}
watch([caNhan, ky, thang, nam], ([cn]) => { if (cn) taiKhach() }, { immediate: true })
const khachLoc = computed(() => {
  const k = tim.value.trim().toLowerCase()
  const ds = locNhomKhach(dsKhach.value, nhom.value, { soNgay: soNgayNhom.value })
    .filter(x => !k || [x.ma, x.ten, x.sdt, x.email].some(v => (v || '').toLowerCase().includes(k)))
  return xepKhach(ds, xep.value.cot, xep.value.chieu)
})
const { trang, dong } = usePhanTrang(khachLoc, 10)
const chon = computed(() => new Set(form.value.idKhachHangs))
function batKhach(k) {
  form.value.idKhachHangs = chon.value.has(k.id) ? form.value.idKhachHangs.filter(x => x !== k.id) : [...form.value.idKhachHangs, k.id]
}
const chonHetLoc = computed(() => khachLoc.value.length > 0 && khachLoc.value.every(k => chon.value.has(k.id)))
function chonTatCa() {
  const ids = khachLoc.value.map(k => k.id)
  form.value.idKhachHangs = chonHetLoc.value ? form.value.idKhachHangs.filter(x => !ids.includes(x)) : [...new Set([...form.value.idKhachHangs, ...ids])]
}
function doiXep(cot) { xep.value = { cot, chieu: xep.value.cot === cot && xep.value.chieu === 'giam' ? 'tang' : 'giam' } }
const muiTen = (cot) => (xep.value.cot !== cot ? 'bi-arrow-down-up' : xep.value.chieu === 'giam' ? 'bi-sort-down' : 'bi-sort-up')
const ngay = (s) => (s ? s.split('-').reverse().join('/') : '-')

async function luu() {
  const f = form.value
  const loi = loiPhieu(f)
  if (loi) { notify(loi, 'warning'); return }
  const dto = {
    ...f, ma: (f.ma || '').trim() || null, ten: f.ten.trim(), loai: Number(f.loai), loaiPhieu: Number(f.loaiPhieu),
    giaTri: Number(f.giaTri), soLuong: Number(f.soLuong) || 0,
    giamToiDa: Number(f.loai) === 0 && f.giamToiDa !== '' ? Number(f.giamToiDa) : (f.giamToiDa === '' ? null : Number(f.giamToiDa)),
    donToiThieu: f.donToiThieu === '' || f.donToiThieu == null ? null : Number(f.donToiThieu),
    idKhachHangs: caNhan.value ? f.idKhachHangs : null,
  }
  dangLuu.value = true
  try {
    const kq = laSua.value ? await phieuGiamGiaApi.update(dto) : await phieuGiamGiaApi.create({ ...dto, id: null })
    notify(laSua.value ? `Đã cập nhật phiếu ${kq.ma}` : `Đã thêm phiếu ${kq.ma}${caNhan.value ? ` — đã gửi vào ví ${f.idKhachHangs.length} khách` : ''}`, 'success')
    router.push('/phieu-giam-gia')
  } catch (e) { notify(crudErrorMessage(e), 'warning') } finally { dangLuu.value = false }
}
</script>

<template>
  <AppShell>
    <div class="pgf-head">
      <h5 class="pgf-title" data-testid="pgf-tieu-de">{{ laSua ? `Sửa phiếu giảm giá ${form.ma}` : 'Thêm phiếu giảm giá' }}</h5>
      <button class="btn btn-sm btn-outline-secondary" @click="router.push('/phieu-giam-gia')" data-testid="pgf-quay-lai"><i class="bi bi-arrow-left"></i> Quay lại danh sách</button>
    </div>

    <div class="card pgf-card">
      <div class="pgf-luoi">
        <div><label class="form-label" for="pgf-ten">Tên phiếu giảm giá <span class="text-danger">*</span></label><input id="pgf-ten" class="form-control" v-model="form.ten" maxlength="100" data-testid="pgf-ten"></div>
        <div>
          <label class="form-label" for="pgf-sl">Số lượng <span class="text-danger">*</span></label>
          <input id="pgf-sl" type="number" min="1" class="form-control" v-model.number="form.soLuong" :readonly="caNhan" data-testid="pgf-sl"
                 :title="caNhan ? 'Phiếu cá nhân: số lượng = số khách được chọn' : ''">
        </div>
        <div><label class="form-label" for="pgf-ma">Mã giảm giá</label><input id="pgf-ma" class="form-control text-uppercase" v-model="form.ma" maxlength="20" placeholder="Bỏ trống để hệ thống tự sinh (VC-XXXXXX)" data-testid="pgf-ma"></div>
        <div></div>
        <div><label class="form-label" for="pgf-bd">Ngày bắt đầu <span class="text-danger">*</span></label><input id="pgf-bd" type="date" class="form-control" v-model="form.batDau" data-testid="pgf-bd"></div>
        <div><label class="form-label" for="pgf-kt">Ngày kết thúc <span class="text-danger">*</span></label><input id="pgf-kt" type="date" class="form-control" v-model="form.ketThuc" data-testid="pgf-kt"></div>
        <div>
          <label class="form-label" for="pgf-loai">Loại giảm</label>
          <select id="pgf-loai" class="form-select" v-model.number="form.loai" data-testid="pgf-loai">
            <option v-for="l in LOAI_GIAM" :key="l.value" :value="l.value">{{ l.label }}</option>
          </select>
        </div>
        <div>
          <label class="form-label" for="pgf-gt">Giá trị giảm <span class="text-danger">*</span></label>
          <div class="input-group">
            <input v-if="form.loai === 0" id="pgf-gt" type="number" min="1" max="100" class="form-control" v-model.number="form.giaTri" data-testid="pgf-gt">
            <ONhapTien v-else id="pgf-gt" class="form-control" v-model="form.giaTri" data-testid="pgf-gt" />
            <span class="input-group-text">{{ form.loai === 0 ? '%' : 'VND' }}</span>
          </div>
        </div>
        <div>
          <label class="form-label">Giảm tối đa (VND) <span v-if="form.loai === 0" class="text-danger">*</span></label>
          <div class="input-group"><ONhapTien class="form-control" v-model="form.giamToiDa" data-testid="pgf-gtd" /><span class="input-group-text">VND</span></div>
        </div>
        <div>
          <label class="form-label">Đơn hàng tối thiểu</label>
          <div class="input-group"><ONhapTien class="form-control" v-model="form.donToiThieu" data-testid="pgf-dtt" /><span class="input-group-text">VND</span></div>
        </div>
        <div class="pgf-full"><label class="form-label" for="pgf-mt">Mô tả</label><textarea id="pgf-mt" class="form-control" rows="3" maxlength="500" v-model="form.moTa" placeholder="Nhập mô tả..."></textarea></div>
        <div class="pgf-full">
          <label class="form-label d-block">Loại phiếu <span class="text-danger">*</span></label>
          <div class="d-flex gap-4" data-testid="pgf-loai-phieu">
            <label class="form-check m-0"><input class="form-check-input" type="radio" :value="0" v-model.number="form.loaiPhieu" :disabled="laSua"> Công khai</label>
            <label class="form-check m-0"><input class="form-check-input" type="radio" :value="1" v-model.number="form.loaiPhieu" :disabled="laSua"> Cá nhân</label>
          </div>
          <small v-if="laSua" class="text-muted">Không đổi loại phiếu sau khi tạo.</small>
        </div>
      </div>

      <!-- phiếu cá nhân: chọn khách nhận phiếu -->
      <div v-if="caNhan" class="pgf-kh mt-3" data-testid="pgf-kh">
        <div class="d-flex align-items-center gap-2 flex-wrap mb-2">
          <div class="me-auto">
            <div class="fw-bold">Danh sách khách hàng nhận phiếu</div>
            <div class="small text-muted" data-testid="pgf-da-chon">Đã chọn: {{ form.idKhachHangs.length }} khách hàng<template v-if="soDaDung"> ({{ soDaDung }} đã dùng)</template></div>
          </div>
          <select class="form-select form-select-sm" style="width:auto" v-model="nhom" data-testid="pgf-nhom" title="Chọn theo nhóm khách — đã loại khách đang bị hạn chế COD">
            <option value="">Tất cả khách</option>
            <option v-for="n in NHOM_KHACH" :key="n.value" :value="n.value">{{ n.label }}</option>
          </select>
          <template v-if="nhomChon?.soNgay">
            <span class="small text-muted">{{ nhom === 'KHACH_MOI' ? 'đăng ký trong' : 'không mua quá' }}</span>
            <input type="number" min="1" class="form-control form-control-sm" style="width:80px" v-model.number="soNgayNhom" data-testid="pgf-nhom-ngay">
            <span class="small text-muted">ngày</span>
          </template>
          <input class="form-control form-control-sm" style="max-width:240px" v-model="tim" placeholder="Tìm theo mã / tên / SĐT / email..." data-testid="pgf-kh-tim">
          <span class="small text-muted">Bộ lọc:</span>
          <select class="form-select form-select-sm" style="width:auto" v-model="ky" data-testid="pgf-ky">
            <option value="tat-ca">Tất cả thời gian</option><option value="thang">Theo tháng</option><option value="nam">Theo năm</option>
          </select>
          <input v-if="ky === 'thang'" type="month" class="form-control form-control-sm" style="width:auto" v-model="thang" data-testid="pgf-thang">
          <input v-if="ky === 'nam'" type="number" min="2000" max="2100" class="form-control form-control-sm" style="width:90px" v-model="nam">
          <button type="button" class="btn btn-sm btn-outline-secondary" @click="chonTatCa" data-testid="pgf-chon-het">{{ chonHetLoc ? 'Bỏ chọn tất cả' : 'Chọn tất cả' }}</button>
        </div>
        <div class="table-responsive">
          <table class="table table-sm align-middle mb-0 pgf-bang" data-testid="pgf-kh-bang">
            <thead><tr>
              <th style="width:34px"></th><th>Mã KH</th><th>Tên KH</th><th>SĐT</th><th>Email</th><th>Ngày sinh</th><th>Ngày mua gần nhất</th>
              <th class="pgf-xep" @click="doiXep('soDon')" data-testid="pgf-xep-don">Số đơn <i class="bi" :class="muiTen('soDon')"></i></th>
              <th class="pgf-xep" @click="doiXep('soTien')" data-testid="pgf-xep-tien">Số tiền đã tiêu <i class="bi" :class="muiTen('soTien')"></i></th>
            </tr></thead>
            <tbody>
              <tr v-for="k in dong" :key="k.id" :class="{ chon: chon.has(k.id) }" @click="batKhach(k)" style="cursor:pointer" data-testid="pgf-kh-dong">
                <td><input class="form-check-input" type="checkbox" :checked="chon.has(k.id)" @click.stop="batKhach(k)" :aria-label="`Chọn ${k.ten}`"></td>
                <td>{{ k.ma }}</td><td class="fw-semibold">{{ k.ten }}</td><td>{{ k.sdt || '-' }}</td><td>{{ k.email || '-' }}</td>
                <td>{{ ngay(k.ngaySinh) }}</td><td>{{ ngay(k.ngayMuaGanNhat) }}</td><td>{{ k.soDon }}</td><td>{{ vnd(k.soTien) }}</td>
              </tr>
              <tr v-if="!khachLoc.length"><td colspan="9" class="text-center text-muted py-3">Không có khách hàng</td></tr>
            </tbody>
          </table>
        </div>
        <PhanTrang :trang="trang" :so-muc="khachLoc.length" :moi-trang="10" don-vi="khách" @doi="trang = $event" />
      </div>

      <div class="d-flex justify-content-end gap-2 mt-3">
        <button class="btn btn-outline-secondary" @click="router.push('/phieu-giam-gia')">Hủy</button>
        <button class="btn btn-primary fw-semibold" :disabled="dangLuu" @click="luu" data-testid="pgf-luu">{{ dangLuu ? 'Đang lưu…' : 'Lưu phiếu giảm giá' }}</button>
      </div>
    </div>
  </AppShell>
</template>

<style scoped>
.pgf-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.pgf-title { margin: 0; font-weight: 700; color: var(--c-text); }
.pgf-card { padding: 22px 26px; border: 1px solid var(--c-border); }
.pgf-luoi { display: grid; grid-template-columns: 1fr 1fr; gap: 14px 20px; }
.pgf-luoi .form-label { font-size: 13.5px; margin-bottom: 4px; }
.pgf-full { grid-column: 1 / -1; }
.pgf-kh { border: 1px solid var(--c-border); border-radius: 10px; padding: 14px; }
.pgf-bang thead th { background: #1F2933; color: #fff; font-size: 12px; font-weight: 600; white-space: nowrap; padding: 9px 6px; }
.pgf-bang tbody td { font-size: 12.5px; padding: 8px 6px; }
.pgf-bang tr.chon > td { background: #EEF4FD; }
.pgf-xep { cursor: pointer; user-select: none; }
@media (max-width: 768px) { .pgf-luoi { grid-template-columns: 1fr; } }
</style>
