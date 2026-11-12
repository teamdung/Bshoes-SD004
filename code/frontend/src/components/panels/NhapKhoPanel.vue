<script setup>
// Tab "Nhập kho" của màn Sản phẩm (UC-AD-58): danh sách sắp hết hàng, soạn phiếu nhập
// nhiều dòng, các phiếu nhập gần đây. Mỗi lần hàng về là một phiếu có mã PN, thay cho
// việc cộng tồn trực tiếp.
import ONhapTien from '../ui/ONhapTien.vue'
import { ref, computed, onMounted } from 'vue'
import PhanTrang from '../ui/PhanTrang.vue'
import { usePhanTrang } from '../../composables/usePhanTrang'
import { khoApi } from '../../api/kho'
import { useToast } from '../../composables/useToast'
import { crudErrorMessage } from '../../composables/useCrud'
import { vnd, ngayGio } from '../../utils/format'
import { themDong, tongPhieu, loiPhieu, yeuCauPhieu, timBienThe } from '../../utils/kho'
import LichSuTonModal from './LichSuTonModal.vue'

const props = defineProps({
  // danh sách biến thể (dạng dòng của tab "Sản phẩm chi tiết": idSpct, ma, tenSP, mau, size, ton, giaNhap…)
  bienThe: { type: Array, default: () => [] },
  // biến thể cần nhập ngay khi mở tab (từ nút "Tạo phiếu nhập" ở tab biến thể)
  themTruoc: { type: Object, default: null },
})
const emit = defineEmits(['changed'])
const { notify } = useToast()

// ---- sắp hết hàng ----
const sapHet = ref([])
const sapHetLoi = ref('')
const { trang: shTrang, dong: shDong, batDau: shBd } = usePhanTrang(sapHet)
async function taiSapHet() {
  try { sapHet.value = await khoApi.sapHet(); sapHetLoi.value = '' }
  catch (e) { sapHet.value = []; sapHetLoi.value = crudErrorMessage(e) || 'Không tải được danh sách sắp hết' }
}

// ---- phiếu đang soạn ----
const dong = ref([])
const ghiChu = ref('')
const tim = ref('')
const ketQuaTim = computed(() => timBienThe(props.bienThe.filter(v => v.idSpct != null), tim.value))
const tong = computed(() => tongPhieu(dong.value))
const dangLuu = ref(false)

function themBienThe(v, sl = 1) {
  dong.value = themDong(dong.value, v, sl)
  tim.value = ''
}
function themTuSapHet(r) {
  const v = props.bienThe.find(b => b.idSpct === r.idSanPhamChiTiet) ||
    { idSpct: r.idSanPhamChiTiet, ma: r.sku, tenSP: r.tenSanPham, mau: r.mau, size: r.size, giaNhap: r.giaNhap }
  // Gợi ý nhập đủ lên gấp đôi mức tối thiểu.
  themBienThe(v, Math.max(1, (r.tonToiThieu || 0) * 2 - (r.ton || 0)))
}
function xoaDong(i) { dong.value = dong.value.filter((_, j) => j !== i) }
function lamMoi() { dong.value = []; ghiChu.value = '' }

async function luuPhieu() {
  const loi = loiPhieu(dong.value, ghiChu.value)
  if (loi) { notify(loi, 'warning'); return }
  dangLuu.value = true
  try {
    const p = await khoApi.taoPhieuNhap(yeuCauPhieu(dong.value, ghiChu.value))
    notify(`Đã tạo phiếu ${p.ma}: nhập ${p.tongSoLuong} sản phẩm`, 'success')
    lamMoi()
    await Promise.all([taiSapHet(), taiPhieu()])
    emit('changed')
  } catch (e) {
    notify(crudErrorMessage(e) || 'Tạo phiếu nhập thất bại', 'warning')
  } finally {
    dangLuu.value = false
  }
}

// ---- phiếu gần đây ----
const phieu = ref([])
const moPhieu = ref(null)
async function taiPhieu() {
  try { phieu.value = await khoApi.phieuNhap(50) } catch (e) { phieu.value = [] }
}

// ---- lịch sử tồn ----
const lsOpen = ref(false)
const lsId = ref(null)
const lsNhan = ref('')
function xemLichSu(id, nhan) { lsId.value = id; lsNhan.value = nhan; lsOpen.value = true }

onMounted(() => {
  taiSapHet()
  taiPhieu()
  if (props.themTruoc) themBienThe(props.themTruoc)
})
defineExpose({ themBienThe })
</script>

<template>
  <div class="nk">
    <div class="row g-3">
      <!-- sắp hết hàng -->
      <div class="col-lg-5">
        <div class="card nk-card h-100">
          <div class="nk-head"><i class="bi bi-exclamation-triangle-fill text-warning"></i> Sắp hết hàng
            <span class="badge text-bg-warning ms-1">{{ sapHet.length }}</span></div>
          <div v-if="sapHetLoi" class="alert alert-warning py-2 m-2 small">{{ sapHetLoi }}</div>
          <div class="table-responsive nk-scroll">
            <table class="table table-sm align-middle mb-0">
              <thead><tr><th class="text-center">STT</th><th>Biến thể</th><th class="text-end">Tồn / tối thiểu</th><th></th></tr></thead>
              <tbody>
                <tr v-for="(r, i) in shDong" :key="r.idSanPhamChiTiet">
                  <td class="text-center">{{ shBd + i + 1 }}</td>
                  <td class="small"><b>{{ r.tenSanPham }}</b><div class="text-muted">{{ r.sku }} · {{ r.mau }} · size {{ r.size }}</div></td>
                  <td class="text-end text-nowrap"><b :class="r.ton === 0 ? 'text-danger' : 'text-warning'">{{ r.ton }}</b> / {{ r.tonToiThieu }}</td>
                  <td class="text-end text-nowrap">
                    <button class="btn btn-sm btn-outline-primary py-0" @click="themTuSapHet(r)" :aria-label="`Thêm ${r.sku} vào phiếu nhập`"><i class="bi bi-plus-lg"></i> Nhập</button>
                    <button class="btn btn-sm btn-light py-0 ms-1" @click="xemLichSu(r.idSanPhamChiTiet, r.sku)" :aria-label="`Lịch sử tồn ${r.sku}`"><i class="bi bi-clock-history"></i></button>
                  </td>
                </tr>
                <tr v-if="!sapHet.length && !sapHetLoi"><td colspan="4" class="text-center text-muted py-3">Không có biến thể nào dưới mức tồn tối thiểu</td></tr>
              </tbody>
            </table>
          </div>
          <PhanTrang :trang="shTrang" :so-muc="sapHet.length" :moi-trang="15" don-vi="biến thể" @doi="shTrang = $event" />
        </div>
      </div>

      <!-- soạn phiếu nhập -->
      <div class="col-lg-7">
        <div class="card nk-card h-100">
          <div class="nk-head"><i class="bi bi-box-arrow-in-down text-success"></i> Tạo phiếu nhập kho</div>
          <div class="p-3">
            <div class="nk-tim mb-2">
              <input class="form-control form-control-sm" v-model="tim" placeholder="Tìm biến thể theo mã, tên, màu, size… (không dấu)" aria-label="Tìm biến thể để nhập">
              <div v-if="ketQuaTim.length" class="nk-goi-y">
                <button v-for="v in ketQuaTim" :key="v.idSpct" type="button" class="nk-goi-y-dong" @click="themBienThe(v)">
                  <b>{{ v.ma }}</b> {{ v.tenSP }} · {{ v.mau }} · size {{ v.size }} <span class="text-muted ms-auto">tồn {{ v.ton }}</span>
                </button>
              </div>
              <div v-else-if="tim.trim()" class="small text-muted mt-1">Không tìm thấy biến thể</div>
            </div>
            <div class="table-responsive">
              <table class="table table-sm align-middle mb-2">
                <thead><tr><th class="text-center">STT</th><th>Biến thể</th><th style="width:110px" class="text-end">Số lượng</th><th style="width:150px" class="text-end">Giá nhập (đ)</th><th></th></tr></thead>
                <tbody>
                  <tr v-for="(d, i) in dong" :key="d.idSanPhamChiTiet">
                    <td class="text-center">{{ i + 1 }}</td>
                    <td class="small">{{ d.nhan }}</td>
                    <td><input type="number" min="1" class="form-control form-control-sm text-end" v-model.number="d.soLuong" :aria-label="`Số lượng ${d.nhan}`"></td>
                    <td><ONhapTien class="form-control form-control-sm text-end" v-model="d.giaNhap" placeholder="Giữ giá cũ" :aria-label="`Giá nhập ${d.nhan}`" /></td>
                    <td class="text-end"><button class="btn btn-sm btn-light text-danger py-0" @click="xoaDong(i)" :aria-label="`Bỏ ${d.nhan}`"><i class="bi bi-x-lg"></i></button></td>
                  </tr>
                  <tr v-if="!dong.length"><td colspan="5" class="text-center text-muted small py-3">Chưa có dòng nào — tìm biến thể ở trên hoặc bấm "Nhập" ở danh sách sắp hết</td></tr>
                </tbody>
              </table>
            </div>
            <input class="form-control form-control-sm mb-2" v-model="ghiChu" maxlength="255" placeholder="Ghi chú (nhà cung cấp, số hóa đơn…)" aria-label="Ghi chú phiếu nhập">
            <div class="d-flex align-items-center gap-2 flex-wrap">
              <span class="small">Tổng: <b>{{ tong.tongSl }}</b> sản phẩm<template v-if="tong.tongTien"> · <b>{{ vnd(tong.tongTien) }}</b></template></span>
              <button class="btn btn-sm btn-outline-secondary ms-auto" :disabled="!dong.length" @click="lamMoi">Làm mới</button>
              <button class="btn btn-sm btn-primary" :disabled="dangLuu || !dong.length" @click="luuPhieu"><i class="bi bi-check-lg"></i> Lưu phiếu nhập</button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- phiếu gần đây -->
    <div class="card nk-card mt-3">
      <div class="nk-head"><i class="bi bi-journal-text"></i> Phiếu nhập gần đây</div>
      <div class="table-responsive">
        <table class="table table-sm align-middle mb-0">
          <thead><tr><th class="text-center">STT</th><th>Mã phiếu</th><th>Ngày nhập</th><th>Người nhập</th><th class="text-end">Số lượng</th><th class="text-end">Tổng tiền</th><th>Ghi chú</th><th></th></tr></thead>
          <tbody>
            <template v-for="(p, i) in phieu" :key="p.id">
              <tr>
                <td class="text-center">{{ i + 1 }}</td>
                <td class="fw-semibold">{{ p.ma }}</td>
                <td class="small text-nowrap">{{ ngayGio(p.ngayNhap) }}</td>
                <td class="small">{{ p.nguoiTao || '—' }}</td>
                <td class="text-end">{{ p.tongSoLuong }}</td>
                <td class="text-end">{{ p.tongTien > 0 ? vnd(p.tongTien) : '—' }}</td>
                <td class="small">{{ p.ghiChu || '' }}</td>
                <td class="text-end"><button class="btn btn-sm btn-light py-0" @click="moPhieu = moPhieu === p.id ? null : p.id" :aria-expanded="moPhieu === p.id" :aria-label="`Xem dòng của ${p.ma}`">
                  <i class="bi" :class="moPhieu === p.id ? 'bi-chevron-up' : 'bi-chevron-down'"></i></button></td>
              </tr>
              <tr v-if="moPhieu === p.id" class="nk-dong">
                <td colspan="8">
                  <div v-for="d in p.dong" :key="d.idSanPhamChiTiet" class="small d-flex gap-2">
                    <span class="flex-grow-1">{{ d.sku }} — {{ d.tenSanPham }} · {{ d.mau }} · size {{ d.size }}</span>
                    <span>× <b>{{ d.soLuong }}</b></span>
                    <span class="text-muted" style="min-width:110px;text-align:right">{{ d.giaNhap != null ? vnd(d.giaNhap) : 'giữ giá cũ' }}</span>
                    <button class="btn btn-sm btn-link py-0" @click="xemLichSu(d.idSanPhamChiTiet, d.sku)">Lịch sử tồn</button>
                  </div>
                </td>
              </tr>
            </template>
            <tr v-if="!phieu.length"><td colspan="8" class="text-center text-muted py-3">Chưa có phiếu nhập nào</td></tr>
          </tbody>
        </table>
      </div>
    </div>

    <LichSuTonModal v-model:open="lsOpen" :id-spct="lsId" :nhan="lsNhan" />
  </div>
</template>

<style scoped>
.nk-card { border:1px solid var(--c-border); }
.nk-head { padding:10px 14px; border-bottom:1px solid var(--c-border); font-weight:700; }
.nk-scroll { max-height:420px; overflow:auto; }
.nk-tim { position:relative; }
.nk-goi-y { position:absolute; z-index:20; left:0; right:0; top:calc(100% + 2px); background:#fff; border:1px solid var(--c-border); border-radius:8px; box-shadow:0 10px 24px rgba(16,24,40,.12); overflow:hidden; }
.nk-goi-y-dong { display:flex; gap:6px; width:100%; text-align:left; border:0; background:#fff; padding:7px 12px; font-size:13px; }
.nk-goi-y-dong:hover { background: var(--c-primary-subtle); }
.nk-dong td { background:#f9fbfa; }
</style>
