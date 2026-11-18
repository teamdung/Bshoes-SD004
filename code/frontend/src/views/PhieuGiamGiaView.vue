<script setup>
// #186: "Quản lý phiếu giảm giá" theo mẫu — bộ lọc thu gọn (tìm, loại giảm, trạng thái, loại phiếu, từ / đến ngày), bảng có
// loại phiếu Công khai / Cá nhân, trạng thái theo thời gian, sửa (trang riêng) + công tắc bật / tắt; bỏ xóa.
// Chương trình giảm giá (theo sản phẩm) là trang riêng trong nhóm "Khuyến mãi" ở menu trái.
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { usePhieuGiamGia } from '../composables/usePhieuGiamGia'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { phieuGiamGiaApi } from '../api/phieuGiamGia'
import { vnd } from '../utils/format'
import { stamp } from '../utils/csv'
import { LOAI_GIAM, trangThaiPhieu, giaTriPhieu, locPhieu, csvPhieu, ngayVN } from '../utils/phieuGiamGiaQl'

const router = useRouter()
const { rows, load, isDemo } = usePhieuGiamGia()
const { notify } = useToast()

const boLocMo = ref(true)
const locRong = () => ({ tuKhoa: '', loai: '', trangThai: '', loaiPhieu: '', tu: '', den: '' })
const loc = ref(locRong())
const ds = computed(() => [...locPhieu(rows.value, loc.value)].sort((a, b) => (b.id || 0) - (a.id || 0)))
const soDong = ref(10)
const { trang, dong, batDau } = usePhanTrang(ds, soDong)
const ngay = (iso) => { const d = ngayVN(iso); return d ? d.split('-').reverse().join('/') : '' }

function xuatExcel() {
  if (!ds.value.length) { notify('Không có phiếu nào để xuất', 'warning'); return }
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([csvPhieu(ds.value)], { type: 'text/csv;charset=utf-8' }))
  a.download = `phieu-giam-gia-${stamp()}.csv`; a.click(); URL.revokeObjectURL(a.href)
}
async function batTat(p, o) {
  const bat = o.checked
  try { await phieuGiamGiaApi.doiTrangThai(p.id, bat); notify(`${p.ma}: ${bat ? 'đã bật' : 'đã tạm dừng'}`, 'success') }
  catch (e) { o.checked = !bat; notify(crudErrorMessage(e), 'warning') }
  await load()
}
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="phiếu giảm giá" @retry="load" />
    <div class="pg-head">
      <h5 class="pg-title"><i class="bi bi-ticket-perforated"></i> Quản lý phiếu giảm giá</h5>
      <div class="d-flex gap-2">
        <button class="btn btn-sm btn-outline-primary" @click="xuatExcel" data-testid="pg-excel"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
        <button class="btn btn-sm btn-primary" @click="router.push('/phieu-giam-gia/them')" data-testid="pg-them"><i class="bi bi-plus-lg"></i> Thêm mới</button>
      </div>
    </div>

    <div class="card pg-card mb-3">
      <button type="button" class="pg-loc-head" :aria-expanded="boLocMo" @click="boLocMo = !boLocMo">
        <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
        <small>Nhấn để thu gọn / mở rộng</small>
      </button>
      <div v-show="boLocMo" class="pg-loc">
        <div class="pg-loc-grid">
          <div>
            <label class="form-label" for="pg-tim">Tìm kiếm</label>
            <input id="pg-tim" class="form-control form-control-sm" v-model="loc.tuKhoa" placeholder="Nhập mã / tên phiếu giảm giá..." data-testid="pg-tim">
          </div>
          <div>
            <label class="form-label" for="pg-loai">Loại giảm</label>
            <select id="pg-loai" class="form-select form-select-sm" v-model="loc.loai" data-testid="pg-loai">
              <option value="">Tất cả</option>
              <option v-for="l in LOAI_GIAM" :key="l.value" :value="l.value">{{ l.label }}</option>
            </select>
          </div>
          <div>
            <label class="form-label" for="pg-tt">Trạng thái</label>
            <select id="pg-tt" class="form-select form-select-sm" v-model="loc.trangThai" data-testid="pg-tt">
              <option value="">Tất cả</option><option value="sap">Sắp diễn ra</option><option value="dang">Đang áp dụng</option>
              <option value="ket-thuc">Kết thúc</option><option value="tam-dung">Tạm dừng</option>
            </select>
          </div>
          <div>
            <label class="form-label d-block">Loại phiếu</label>
            <div class="d-flex gap-3 small" data-testid="pg-loai-phieu">
              <label class="form-check m-0"><input class="form-check-input" type="radio" value="" v-model="loc.loaiPhieu"> Tất cả</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" :value="0" v-model="loc.loaiPhieu"> Công khai</label>
              <label class="form-check m-0"><input class="form-check-input" type="radio" :value="1" v-model="loc.loaiPhieu"> Cá nhân</label>
            </div>
          </div>
          <div><label class="form-label" for="pg-tu">Từ ngày</label><input id="pg-tu" type="date" class="form-control form-control-sm" v-model="loc.tu"></div>
          <div><label class="form-label" for="pg-den">Đến ngày</label><input id="pg-den" type="date" class="form-control form-control-sm" v-model="loc.den"></div>
        </div>
        <div class="text-end"><button class="btn btn-sm btn-link text-dark fw-semibold text-decoration-none" @click="loc = locRong()" data-testid="pg-dat-lai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button></div>
      </div>
    </div>

    <div class="card pg-card">
      <div class="table-responsive">
        <table class="table align-middle mb-0 pg-table" data-testid="pg-bang">
          <thead><tr>
            <th>STT</th><th>Mã giảm giá</th><th>Tên giảm giá</th><th>Loại phiếu</th><th>Giá trị giảm</th><th>Đơn hàng tối thiểu</th>
            <th>Số lượng</th><th>Ngày bắt đầu</th><th>Ngày kết thúc</th><th>Trạng thái</th><th>Hành động</th>
          </tr></thead>
          <tbody>
            <tr v-for="(p, i) in dong" :key="p.id">
              <td>{{ batDau + i + 1 }}</td>
              <td class="fw-semibold">{{ p.ma }}</td>
              <td>{{ p.ten }}</td>
              <td><span class="pg-lp" :class="Number(p.loaiPhieu) === 1 ? 'cn' : 'ck'">{{ Number(p.loaiPhieu) === 1 ? 'Cá nhân' : 'Công khai' }}</span></td>
              <td>{{ Number(p.loai) === 2 ? 'Freeship ' : '' }}{{ giaTriPhieu(p) }}</td>
              <td>{{ p.donToiThieu ? vnd(p.donToiThieu) : '—' }}</td>
              <td>{{ p.soLuong ?? '∞' }}</td>
              <td>{{ ngay(p.batDau) }}</td>
              <td>{{ ngay(p.ketThuc) }}</td>
              <td><span class="pg-tt" :class="trangThaiPhieu(p).ma">{{ trangThaiPhieu(p).nhan }}</span></td>
              <td>
                <div class="d-inline-flex align-items-center gap-2">
                  <button class="pg-sua" title="Sửa" :disabled="trangThaiPhieu(p).ma === 'ket-thuc'" @click="router.push(`/phieu-giam-gia/sua/${p.id}`)" data-testid="pg-sua"><i class="bi bi-pencil-square"></i></button>
                  <div class="form-check form-switch m-0">
                    <input class="form-check-input pg-switch" type="checkbox" role="switch" :checked="p.trangThai !== false" :disabled="trangThaiPhieu(p).ma === 'ket-thuc'"
                           :title="trangThaiPhieu(p).ma === 'ket-thuc' ? 'Phiếu đã kết thúc' : p.trangThai === false ? 'Bật lại' : 'Tạm dừng'" data-testid="pg-switch" @change="batTat(p, $event.target)">
                  </div>
                </div>
              </td>
            </tr>
            <tr v-if="!ds.length"><td colspan="11" class="text-center text-muted py-4">Không có phiếu giảm giá</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="ds.length" :moi-trang="soDong" don-vi="phiếu" @doi="trang = $event" />
        <select class="form-select form-select-sm pg-so-dong" v-model.number="soDong" aria-label="Số bản ghi / trang">
          <option v-for="s in [10, 15, 20, 50]" :key="s" :value="s">{{ s }} bản ghi / trang</option>
        </select>
      </div>
    </div>
  </AppShell>
</template>

<style scoped>
.pg-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.pg-title { margin: 0; font-weight: 700; color: var(--c-text); }
.pg-card { padding: 14px 16px; border: 1px solid var(--c-border); }
.pg-loc-head { width: 100%; display: flex; justify-content: space-between; align-items: center; border: 0; border-radius: 6px; background: #1F2933; color: #fff; padding: 10px 14px; font-weight: 600; font-size: 14px; }
.pg-loc-head small { font-weight: 400; font-size: 11.5px; opacity: .85; }
.pg-loc { padding: 14px 4px 0; }
.pg-loc .form-label { font-size: 13px; margin-bottom: 4px; }
.pg-loc-grid { display: grid; grid-template-columns: 2fr 1.2fr 1.2fr; gap: 14px 20px; }
.pg-table thead th { background: #1F2933; color: #fff; font-size: 12.5px; font-weight: 600; text-align: center; white-space: nowrap; padding: 11px 6px; }
.pg-table tbody td { text-align: center; font-size: 13px; padding: 10px 6px; }
.pg-lp { display: inline-block; font-size: 11px; font-weight: 700; padding: 3px 10px; border-radius: 999px; }
.pg-lp.ck { background: #1D4ED8; color: #fff; }
.pg-lp.cn { background: #7C3AED; color: #fff; }
.pg-tt { display: inline-block; font-size: 11px; font-weight: 700; padding: 3px 8px; border-radius: 6px; white-space: nowrap; }
.pg-tt.dang { background: #1D4ED8; color: #fff; }
.pg-tt.sap { background: #FEF3C7; color: #B45309; }
.pg-tt.ket-thuc { background: #F1F5F9; color: #64748B; }
.pg-tt.tam-dung { background: #FEE2E2; color: #B91C1C; }
.pg-sua { width: 30px; height: 30px; border: 1px solid #F5B301; background: #FFFBEB; color: #B7791F; border-radius: 6px; display: inline-flex; align-items: center; justify-content: center; }
.pg-sua:disabled { opacity: .4; }
.pg-switch { width: 2.6em; height: 1.35em; cursor: pointer; }
.pg-so-dong { width: auto; margin-top: 18px; }
@media (max-width: 992px) { .pg-loc-grid { grid-template-columns: 1fr; } }
</style>
