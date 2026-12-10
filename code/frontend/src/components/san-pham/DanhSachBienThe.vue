<script setup>
// #173: Danh sách biến thể theo mẫu — bộ lọc thu gọn, bảng có ảnh + QR biến thể, sửa bằng hộp thoại,
// công tắc Đang bán / Ngừng bán. Mặc định ẩn biến thể Ngừng bán (prop dayDu = "Hiển thị đầy đủ biến thể").
// Thêm biến thể mới làm ở trang Chi tiết sản phẩm (#172).
import { ref, computed } from 'vue'
import AppModal from '../ui/AppModal.vue'
import AppSelect from '../ui/AppSelect.vue'
import ONhapTien from '../ui/ONhapTien.vue'
import ImagePicker from '../ui/ImagePicker.vue'
import PhanTrang from '../ui/PhanTrang.vue'
import QrScanner from '../ui/QrScanner.vue'
import ThungRacModal from './ThungRacModal.vue'
import LichSuTonModal from '../panels/LichSuTonModal.vue'
import { usePhanTrang } from '../../composables/usePhanTrang'
import { useToast } from '../../composables/useToast'
import { crudErrorMessage } from '../../composables/useCrud'
import { bienTheApi } from '../../api/bienThe'
import { uploadApi } from '../../api/upload'
import { validateImageFile } from '../../utils/upload'
import { vnd } from '../../utils/format'
import { stamp } from '../../utils/csv'
import { LOC_SO_LUONG, luaChonLoc } from '../../utils/sanPhamQl'
import { TRANG_THAI_BIEN_THE, TT_DANG_BAN, TT_NGUNG_BAN } from '../../utils/bienThe'
import { traiPhang, locBienThe, nhanBang, trangThaiKhiBat, csvBienThe, loiDatTruoc } from '../../utils/bienTheQl'
import { qrSvg, taiPngQr } from '../../utils/qrBienThe'
import { ANH_MAC_DINH as PLACEHOLDER } from '../../utils/cuaHang'
import { taiExcel as taiFileExcel } from '../../utils/xlsx'

const props = defineProps({
  sanPhams: { type: Array, default: () => [] },
  maus: { type: Array, default: () => [] },
  sizes: { type: Array, default: () => [] },
  mauHoatDong: { type: Array, default: () => [] },    // #265: màu / size đang hoạt động — ô lọc luôn hiện đủ
  sizeHoatDong: { type: Array, default: () => [] },
  dayDu: { type: Boolean, default: false },
})
const idSanPham = defineModel('idSanPham', { type: Number, default: null })   // lọc theo 1 sản phẩm (chip)
const emit = defineEmits(['changed', 'nhap-kho'])
const { notify } = useToast()

const tatCa = computed(() => traiPhang(props.sanPhams))
const tenSpLoc = computed(() => props.sanPhams.find(p => p.id === idSanPham.value)?.ten || '')

// ---- bộ lọc ----
const boLocMo = ref(true)
const locRong = () => ({ tuKhoa: '', mau: '', size: '', soLuong: '', trangThai: '', giaTu: 0, giaDen: null })
const loc = ref(locRong())
const giaMax = computed(() => tatCa.value.reduce((m, r) => Math.max(m, Number(r.gia) || 0), 0))
const giaDen = computed(() => (loc.value.giaDen == null ? giaMax.value : Math.min(loc.value.giaDen, giaMax.value)))
const buoc = computed(() => (giaMax.value > 2000000 ? 50000 : 10000))
function keoTu(v) { loc.value.giaTu = Math.min(Number(v), giaDen.value) }
function keoDen(v) { loc.value.giaDen = Math.max(Number(v), loc.value.giaTu) }
function datLai() { loc.value = locRong() }
const dsMau = computed(() => luaChonLoc(props.mauHoatDong, tatCa.value.map(r => r.mau)))
const dsSize = computed(() => luaChonLoc(props.sizeHoatDong, tatCa.value.map(r => r.size)))
const rows = computed(() => locBienThe(tatCa.value, { ...loc.value, giaDen: giaDen.value, giaMax: giaMax.value, idSanPham: idSanPham.value, dayDu: props.dayDu }))
const soDong = ref(10)
const { trang, dong, batDau } = usePhanTrang(rows, soDong)

// ---- thanh công cụ (màn cha gọi qua ref) ----
const quetMo = ref(false)
function daQuet(ma) {
  const r = tatCa.value.find(x => (x.ma || '').toLowerCase() === String(ma).trim().toLowerCase())
  datLai(); idSanPham.value = null
  loc.value.tuKhoa = r ? r.ma : String(ma).trim()
  if (!r) notify('Không tìm thấy biến thể có mã ' + ma, 'warning')
}
function taiExcel() {
  if (!rows.value.length) { notify('Không có biến thể nào để tải', 'warning'); return }
  taiFileExcel(`bien-the-${stamp()}.xlsx`, csvBienThe(rows.value), 'Biến thể')
}
const thungRac = ref(null)
defineExpose({ moQuet: () => { quetMo.value = true }, taiExcel, moThungRac: () => thungRac.value?.mo() })

// ---- QR ----
const qrMo = ref(false)
const qrDong = ref(null)
const qrAnh = computed(() => (qrDong.value ? qrSvg(qrDong.value.ma, 260) : ''))
function xemQr(r) { qrDong.value = r; qrMo.value = true }
async function taiQr(r) { try { await taiPngQr(r.ma) } catch { notify('Không tạo được ảnh QR', 'warning') } }

// ---- sửa biến thể (hộp thoại) ----
const suaMo = ref(false)
const f = ref({})
const goc = ref(null)   // #275: giá trị trước khi sửa (chỉ kiểm hàng Đặt trước khi đổi trạng thái / ngày ra mắt)
function moSua(r) { f.value = { ...r }; goc.value = { ...r }; suaMo.value = true }
function loi(x) {
  if (!x.mau) return 'Chọn màu sắc cho biến thể'
  if (!x.size) return 'Chọn kích cỡ cho biến thể'
  if (!(Number(x.gia) > 0)) return 'Đơn giá bán phải lớn hơn 0'
  if (x.giaNhap !== '' && x.giaNhap != null && Number(x.giaNhap) < 0) return 'Giá nhập không được âm'
  if (Number(x.ton) < 0) return 'Số lượng tồn không được âm'
  if (!(Number(x.tonToiThieu) >= 0)) return 'Tồn tối thiểu phải là số không âm'
  const d = new Date(), pad = n => String(n).padStart(2, '0')
  return loiDatTruoc(x, goc.value, `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`)
}
// Gửi đủ trường: API sửa coi null là xóa giá nhập / ngày dự kiến.
function dto(x) {
  return {
    mau: x.mau, size: x.size, gia: x.gia, ton: x.ton, tonToiThieu: Number(x.tonToiThieu),
    giaNhap: x.giaNhap === '' || x.giaNhap == null ? null : Number(x.giaNhap), trangThai: x.trangThai, imageUrl: x.imageUrl,
    ngayDuKienRaMat: x.ngayDuKienRaMat || null, ngayDuKienCoHang: x.ngayDuKienCoHang || null,
  }
}
async function luu() {
  const l = loi(f.value)
  if (l) { notify(l, 'warning'); return }
  try { await bienTheApi.update(f.value.idSpct, dto(f.value)); notify('Đã cập nhật biến thể', 'success'); suaMo.value = false; emit('changed') }
  catch (e) { notify(crudErrorMessage(e), 'warning') }
}
async function an() {
  if (!confirm('Ẩn (xóa mềm) biến thể ' + f.value.ma + '?')) return
  try { await bienTheApi.remove(f.value.idSpct); notify('Đã ẩn biến thể', 'success'); suaMo.value = false; emit('changed') }
  catch (e) { notify(crudErrorMessage(e), 'warning') }
}
const lsMo = ref(false)
function nhapKho() { suaMo.value = false; emit('nhap-kho', { ...f.value }) }
const anhMo = ref(false)
const fileAnh = ref(null)
async function taiAnh(ev) {
  const file = ev.target.files?.[0]; ev.target.value = ''
  if (!file) return
  const { ok, error } = validateImageFile(file)
  if (!ok) { notify(error, 'warning'); return }
  try { f.value.imageUrl = (await uploadApi.image(file)).url; notify('Đã tải ảnh lên', 'success') }
  catch (e) { notify(crudErrorMessage(e) || 'Tải ảnh thất bại', 'warning') }
}

// ---- công tắc Đang bán / Ngừng bán ----
async function batTat(r, bat) {
  const moi = trangThaiKhiBat(r, bat)
  try {
    await bienTheApi.update(r.idSpct, dto({ ...r, trangThai: moi }))
    notify(`${r.ma}: ${moi === TT_NGUNG_BAN ? 'Ngừng bán' : moi === TT_DANG_BAN ? 'Đang bán' : 'Hết hàng'}`, 'success')
    emit('changed')
  } catch (e) { notify(crudErrorMessage(e), 'warning'); emit('changed') }
}
</script>

<template>
  <div>
    <div class="card ds-card mb-3">
      <button type="button" class="ds-loc-head" :aria-expanded="boLocMo" data-testid="bt-bo-loc" @click="boLocMo = !boLocMo">
        <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
        <small>Nhấn để thu gọn / mở rộng</small>
      </button>
      <div v-show="boLocMo" class="ds-loc">
        <div class="ds-loc-grid">
          <div>
            <label class="form-label" for="bt-tim">Tìm kiếm</label>
            <input id="bt-tim" class="form-control form-control-sm" v-model="loc.tuKhoa" placeholder="Tìm theo mã SP, mã biến thể, tên, màu, kích cỡ..." data-testid="bt-tim">
          </div>
          <div>
            <label class="form-label" for="bt-mau">Màu sắc</label>
            <select id="bt-mau" class="form-select form-select-sm" v-model="loc.mau" data-testid="bt-mau">
              <option value="">-- Chọn màu sắc --</option>
              <option v-for="v in dsMau" :key="v" :value="v">{{ v }}</option>
            </select>
          </div>
          <div>
            <label class="form-label" for="bt-sl">Số lượng tồn</label>
            <select id="bt-sl" class="form-select form-select-sm" v-model="loc.soLuong" data-testid="bt-sl">
              <option value="">-- Chọn số lượng tồn --</option>
              <option v-for="o in LOC_SO_LUONG" :key="o.value" :value="o.value">{{ o.label }}</option>
            </select>
          </div>
          <div>
            <label class="form-label mb-0">Khoảng giá: <b class="ds-gia" data-testid="bt-gia-nhan">{{ vnd(loc.giaTu) }} - {{ vnd(giaDen) }}</b></label>
            <div class="ds-range">
              <div class="ds-range-ray"></div>
              <div class="ds-range-chon" :style="{ left: (giaMax ? loc.giaTu / giaMax * 100 : 0) + '%', right: (giaMax ? 100 - giaDen / giaMax * 100 : 0) + '%' }"></div>
              <input type="range" min="0" :max="giaMax" :step="buoc" :value="loc.giaTu" aria-label="Giá từ" @input="keoTu($event.target.value)">
              <input type="range" min="0" :max="giaMax" :step="buoc" :value="giaDen" aria-label="Giá đến" data-testid="bt-gia-den" @input="keoDen($event.target.value)">
            </div>
          </div>
          <div>
            <label class="form-label" for="bt-size">Kích cỡ</label>
            <select id="bt-size" class="form-select form-select-sm" v-model="loc.size" data-testid="bt-size">
              <option value="">-- Chọn kích cỡ --</option>
              <option v-for="v in dsSize" :key="v" :value="v">{{ v }}</option>
            </select>
          </div>
          <div>
            <label class="form-label d-block">Trạng thái</label>
            <div class="d-flex gap-3 small align-items-center" data-testid="bt-tt">
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="" v-model="loc.trangThai"> Tất cả</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="con" v-model="loc.trangThai"> Còn hàng</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="het" v-model="loc.trangThai"> Hết hàng</label>
              <button class="btn btn-sm btn-link text-dark fw-semibold text-decoration-none ms-auto" @click="datLai" data-testid="bt-dat-lai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="card ds-card">
      <div class="d-flex align-items-center gap-2 flex-wrap mb-2">
        <span class="ds-tong">Tổng số biến thể <span data-testid="bt-tong">{{ rows.length }}</span></span>
        <span v-if="idSanPham != null" class="badge bg-primary-subtle text-primary-emphasis border" data-testid="bt-chip-sp">
          Sản phẩm: {{ tenSpLoc }} <button type="button" class="ct-chip-x" title="Bỏ lọc theo sản phẩm" @click="idSanPham = null">✕</button>
        </span>
        <span v-if="!dayDu" class="small text-muted ms-auto">Đang ẩn biến thể ngừng bán</span>
      </div>
      <div class="table-responsive">
        <table class="table align-middle mb-0 ds-table" data-testid="bt-bang">
          <thead><tr>
            <th>STT</th><th>Ảnh</th><th>Mã sản phẩm</th><th>Tên sản phẩm</th><th>Mã SP chi tiết</th><th>Màu sắc</th><th>Kích cỡ</th>
            <th>Số lượng tồn</th><th>Giá bán</th><th>Trạng thái</th><th>QR biến thể</th><th>Hành động</th>
          </tr></thead>
          <tbody>
            <tr v-for="(r, i) in dong" :key="r.key">
              <td>{{ batDau + i + 1 }}</td>
              <td><img class="bt-anh" :src="r.imageUrl || r.anh || PLACEHOLDER" :alt="`${r.tenSP} ${r.mau}`" loading="lazy" @error="e => (e.target.src = PLACEHOLDER)"></td>
              <td>{{ r.maSP }}</td>
              <td class="fw-semibold">{{ r.tenSP }}</td>
              <td class="text-nowrap">{{ r.ma }}</td>
              <td class="text-nowrap"><i class="bi bi-circle-fill bt-cham"></i> {{ r.mau }}</td>
              <td>{{ r.size }}</td>
              <td>{{ r.ton }}</td>
              <td class="text-nowrap">{{ vnd(r.gia) }}</td>
              <td><span class="ds-tt" :class="nhanBang(r).loai">{{ nhanBang(r).nhan }}</span></td>
              <td class="text-nowrap">
                <button class="btn btn-sm btn-outline-dark bt-nho" @click="xemQr(r)" data-testid="bt-xem-qr"><i class="bi bi-qr-code"></i> Xem QR</button>
                <button class="btn btn-sm btn-outline-primary bt-nho ms-1" @click="taiQr(r)" data-testid="bt-tai-qr"><i class="bi bi-download"></i> Tải PNG</button>
              </td>
              <td>
                <div class="d-inline-flex align-items-center gap-2">
                  <button class="bt-sua" title="Sửa biến thể" @click="moSua(r)" data-testid="bt-sua"><i class="bi bi-pencil-square"></i></button>
                  <div class="form-check form-switch m-0">
                    <input class="form-check-input bt-switch" type="checkbox" role="switch" :checked="r.trangThai !== TT_NGUNG_BAN"
                           :title="r.trangThai !== TT_NGUNG_BAN ? 'Tắt = Ngừng bán' : 'Bật = mở bán lại'" @change="batTat(r, $event.target.checked)" data-testid="bt-switch">
                  </div>
                </div>
              </td>
            </tr>
            <tr v-if="rows.length === 0"><td colspan="12" class="text-center text-muted py-4">Không có biến thể</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="rows.length" :moi-trang="soDong" don-vi="biến thể" nhan="Phân trang biến thể" @doi="trang = $event" />
        <select class="form-select form-select-sm ds-so-dong" v-model.number="soDong" aria-label="Số bản ghi / trang" data-testid="bt-so-dong">
          <option v-for="n in [10, 15, 20, 50]" :key="n" :value="n">{{ n }} bản ghi / trang</option>
        </select>
      </div>
    </div>

    <QrScanner v-model:open="quetMo" @detected="daQuet" />

    <AppModal v-model:open="qrMo" :title="qrDong ? `QR biến thể ${qrDong.ma}` : ''">
      <div v-if="qrDong" class="text-center" data-testid="bt-qr-hop">
        <div class="bt-qr" v-html="qrAnh"></div>
        <div class="fw-bold mt-2">{{ qrDong.ma }}</div>
        <div class="small text-muted">{{ qrDong.tenSP }} · {{ qrDong.mau }} · {{ qrDong.size }}</div>
      </div>
      <template #footer>
        <button class="btn btn-outline-secondary" @click="qrMo = false">Đóng</button>
        <button class="btn btn-primary" @click="taiQr(qrDong)"><i class="bi bi-download"></i> Tải PNG</button>
      </template>
    </AppModal>

    <AppModal v-model:open="suaMo" size="lg" :title="f.ma ? `Sửa biến thể ${f.ma}` : 'Sửa biến thể'">
      <div class="row g-3" data-testid="bt-form">
        <div class="col-md-4 text-center">
          <img class="bt-form-anh" :src="f.imageUrl || f.anh || PLACEHOLDER" alt="Ảnh biến thể" @error="e => (e.target.src = PLACEHOLDER)">
          <div class="d-flex gap-1 justify-content-center mt-2">
            <button type="button" class="btn btn-sm btn-outline-secondary" @click="anhMo = true"><i class="bi bi-images"></i> Thư viện</button>
            <button type="button" class="btn btn-sm btn-outline-secondary" @click="fileAnh?.click()"><i class="bi bi-upload"></i> Tải lên</button>
            <input ref="fileAnh" type="file" accept="image/png,image/jpeg" class="d-none" @change="taiAnh">
          </div>
          <div class="small text-muted mt-2">{{ f.tenSP }}</div>
        </div>
        <div class="col-md-8">
          <div class="row g-2">
            <div class="col-6"><label class="form-label small mb-1">Màu sắc *</label><AppSelect v-model="f.mau" :options="maus" /></div>
            <div class="col-6"><label class="form-label small mb-1">Kích cỡ *</label><AppSelect v-model="f.size" :options="sizes" /></div>
            <div class="col-6"><label class="form-label small mb-1">Đơn giá (bán) *</label><ONhapTien class="form-control form-control-sm text-end" v-model="f.gia" data-testid="bt-f-gia" /></div>
            <div class="col-6"><label class="form-label small mb-1">Giá nhập (vốn)</label><ONhapTien class="form-control form-control-sm text-end" v-model="f.giaNhap" placeholder="Bỏ trống nếu chưa có" /></div>
            <div class="col-6"><label class="form-label small mb-1">Số lượng tồn</label><input type="number" min="0" class="form-control form-control-sm text-end" v-model.number="f.ton"></div>
            <div class="col-6"><label class="form-label small mb-1">Tồn tối thiểu</label><input type="number" min="0" class="form-control form-control-sm text-end" v-model.number="f.tonToiThieu"></div>
            <div class="col-6"><label class="form-label small mb-1">Trạng thái</label>
              <select class="form-select form-select-sm" v-model.number="f.trangThai"><option v-for="t in TRANG_THAI_BIEN_THE" :key="t.value" :value="t.value">{{ t.label }}</option></select>
            </div>
            <div class="col-6"></div>
            <div class="col-6"><label class="form-label small mb-1">Dự kiến ra mắt<span v-if="f.trangThai === 3" class="text-danger"> *</span></label><input type="date" class="form-control form-control-sm" v-model="f.ngayDuKienRaMat" data-testid="bt-f-ra-mat">
              <div v-if="f.trangThai === 3" class="form-text small">Hàng Đặt trước: chọn ngày sau hôm nay — tới ngày này sản phẩm tự rời khối Đặt trước của cửa hàng.</div></div>
            <div class="col-6"><label class="form-label small mb-1">Dự kiến có hàng</label><input type="date" class="form-control form-control-sm" v-model="f.ngayDuKienCoHang"></div>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-outline-danger me-auto" @click="an" data-testid="bt-f-an"><i class="bi bi-eye-slash"></i> Ẩn</button>
        <button class="btn btn-outline-secondary" @click="lsMo = true"><i class="bi bi-clock-history"></i> Lịch sử tồn</button>
        <button class="btn btn-outline-primary" @click="nhapKho" data-testid="bt-f-nhap-kho"><i class="bi bi-box-arrow-in-down"></i> Tạo phiếu nhập</button>
        <button class="btn btn-primary" @click="luu" data-testid="bt-f-luu">Lưu</button>
      </template>
    </AppModal>
    <ImagePicker v-model:open="anhMo" v-model="f.imageUrl" />
    <LichSuTonModal v-model:open="lsMo" :id-spct="f.idSpct" :nhan="f.ma" />

    <ThungRacModal ref="thungRac" tieu-de="Biến thể đã ẩn" rong="Không có biến thể nào bị ẩn."
                   loi-tai="Không tải được danh sách biến thể bị ẩn" :tai="bienTheApi.recycle" :khoi-phuc="r => bienTheApi.restore(r.id)" @da-khoi-phuc="emit('changed')">
      <template #dau><th>Mã biến thể</th><th>Sản phẩm</th><th>Màu</th><th>Cỡ</th><th class="text-end">Đơn giá</th><th class="text-end">Tồn</th></template>
      <template #dong="{ r }">
        <td class="fw-semibold">{{ r.ma }}</td><td>{{ r.tenSanPham || '—' }}</td>
        <td>{{ r.mau || '—' }}</td><td>{{ r.size || '—' }}</td>
        <td class="text-end">{{ vnd(r.gia) }}</td><td class="text-end">{{ r.ton }}</td>
      </template>
    </ThungRacModal>
  </div>
</template>

<style scoped>
.ds-card { padding: 14px 16px; border: 1px solid var(--c-border); }
.ds-loc-head { width: 100%; display: flex; justify-content: space-between; align-items: center; border: 0; border-radius: 6px; background: #1F2933; color: #fff; padding: 10px 14px; font-weight: 600; font-size: 14px; }
.ds-loc-head small { font-weight: 400; font-size: 11.5px; opacity: .85; }
.ds-loc { padding: 14px 4px 4px; }
.ds-loc .form-label { font-size: 13px; margin-bottom: 4px; }
.ds-loc-grid { display: grid; grid-template-columns: 2fr 1.2fr 1.2fr; gap: 14px 20px; }
.ds-gia { color: var(--c-primary); }
.ds-range { position: relative; height: 26px; }
.ds-range-ray, .ds-range-chon { position: absolute; top: 11px; height: 4px; border-radius: 2px; }
.ds-range-ray { left: 0; right: 0; background: #E5E9EF; }
.ds-range-chon { background: var(--c-primary); }
.ds-range input[type=range] { position: absolute; left: 0; top: 4px; width: 100%; margin: 0; background: none; pointer-events: none; -webkit-appearance: none; appearance: none; height: 18px; }
.ds-range input[type=range]::-webkit-slider-thumb { pointer-events: auto; -webkit-appearance: none; width: 16px; height: 16px; border-radius: 50%; background: #fff; border: 2px solid var(--c-primary); cursor: pointer; }
.ds-range input[type=range]::-moz-range-thumb { pointer-events: auto; width: 14px; height: 14px; border-radius: 50%; background: #fff; border: 2px solid var(--c-primary); cursor: pointer; }
.ds-tong { font-weight: 700; }
.ds-table thead th { background: #1F2933; color: #fff; font-size: 12.5px; font-weight: 600; text-align: center; white-space: nowrap; padding: 11px 6px; }
.ds-table tbody td { text-align: center; font-size: 13px; padding: 8px 6px; }
.ds-tt { display: inline-block; font-size: 11.5px; font-weight: 600; padding: 3px 10px; border-radius: 6px; white-space: nowrap; }
.ds-tt.con { background: #DCFCE7; color: #15803D; }
.ds-tt.het { background: #FEE2E2; color: #B91C1C; }
.ds-tt.ngung { background: #F1F5F9; color: #64748B; }
.ds-tt.dat { background: #FEF3C7; color: #B45309; }
.ds-so-dong { width: auto; margin-top: 18px; }
.bt-anh { width: 64px; height: 64px; object-fit: cover; border-radius: 6px; border: 1px solid var(--c-border); background: #FAFAFA; }
.bt-cham { font-size: 8px; vertical-align: middle; color: #64748B; }
.bt-nho { font-size: 12px; padding: 2px 8px; }
.bt-sua { width: 30px; height: 30px; border: 1px solid #F5B301; background: #FFFBEB; color: #B7791F; border-radius: 6px; display: inline-flex; align-items: center; justify-content: center; }
.bt-switch { width: 2.6em; height: 1.35em; cursor: pointer; }
.bt-qr :deep(svg) { width: 260px; height: 260px; }
.bt-form-anh { width: 100%; max-width: 220px; aspect-ratio: 1; object-fit: cover; border-radius: 8px; border: 1px solid var(--c-border); }
.ct-chip-x { border: 0; background: none; padding: 0 0 0 4px; color: inherit; }
@media (max-width: 992px) { .ds-loc-grid { grid-template-columns: 1fr; } }
</style>
