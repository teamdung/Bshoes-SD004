<script setup>
// Báo cáo kinh doanh (UC-AD-65): doanh thu theo kênh, tỉ lệ hủy / trả hàng, bán chậm, giá trị tồn.
import { ref, onMounted } from 'vue'
import { thongKeApi } from '../api/thongKe'
import { vnd } from '../utils/format'
import { baoCaoCsv, baoCaoXlsHtml } from '../utils/baoCao'
import { taiExcel, sheetTuHtml } from '../utils/xlsx'

const iso = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
const hom = new Date()
const tuNgay = ref(iso(new Date(hom.getFullYear(), hom.getMonth(), 1)))
const denNgay = ref(iso(hom))
const nhom = ref('ngay')
const bc = ref(null)
const loi = ref('')
const dangTai = ref(false)

async function tai() {
  dangTai.value = true
  try { bc.value = await thongKeApi.baoCao(tuNgay.value, denNgay.value, nhom.value); loi.value = '' }
  catch (e) { bc.value = null; loi.value = e?.response?.data?.message || 'Không tải được báo cáo.' }
  finally { dangTai.value = false }
}

function taiXuong(noiDung, type, ten) {
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([noiDung], { type }))
  a.download = ten; a.click(); URL.revokeObjectURL(a.href)
}
const tenFile = ext => `BShoes-BaoCao-${tuNgay.value}_${denNgay.value}.${ext}`
const xuatCsv = () => taiXuong(baoCaoCsv(bc.value), 'text/csv;charset=utf-8', tenFile('csv'))
const xuatExcel = () => taiExcel(tenFile('xlsx'), sheetTuHtml(baoCaoXlsHtml(bc.value), 'Báo cáo kinh doanh'))

onMounted(tai)
</script>

<template>
  <div class="card-x mb-3 bao-cao">
    <div class="hd flex-wrap gap-2">
      <span><i class="bi bi-clipboard-data text-success"></i> Báo cáo kinh doanh</span>
      <div class="d-flex flex-wrap gap-2 align-items-center small fw-normal">
        <input type="date" class="form-control form-control-sm" style="width:140px" v-model="tuNgay" aria-label="Từ ngày">
        <span>→</span>
        <input type="date" class="form-control form-control-sm" style="width:140px" v-model="denNgay" aria-label="Đến ngày">
        <select class="form-select form-select-sm" style="width:110px" v-model="nhom" aria-label="Nhóm theo">
          <option value="ngay">Theo ngày</option><option value="thang">Theo tháng</option>
        </select>
        <button class="btn btn-sm btn-outline-secondary" :disabled="dangTai" @click="tai">Xem</button>
        <button class="btn btn-sm btn-green" :disabled="!bc" @click="xuatExcel"><i class="bi bi-file-earmark-excel"></i> Excel</button>
        <button class="btn btn-sm btn-outline-primary" :disabled="!bc" @click="xuatCsv"><i class="bi bi-filetype-csv"></i> CSV</button>
      </div>
    </div>
    <div class="bd">
      <div v-if="loi" class="alert alert-danger py-2 small mb-0">{{ loi }}</div>
      <template v-else-if="bc">
        <div class="row g-2 mb-3 tiles">
          <div class="col-6 col-md-3"><div class="tile"><div class="lbl">Tại quầy</div><div class="val">{{ vnd(bc.tong.taiQuay) }}</div><div class="sub">{{ bc.tong.soDonTaiQuay }} đơn</div></div></div>
          <div class="col-6 col-md-3"><div class="tile"><div class="lbl">Online</div><div class="val">{{ vnd(bc.tong.online) }}</div><div class="sub">{{ bc.tong.soDonOnline }} đơn</div></div></div>
          <div class="col-6 col-md-3"><div class="tile"><div class="lbl">Doanh thu thuần</div><div class="val">{{ vnd(bc.tong.thuan) }}</div><div class="sub">Hoàn trả {{ vnd(bc.tong.hoanTra) }}</div></div></div>
          <div class="col-6 col-md-3"><div class="tile"><div class="lbl">Giá trị tồn kho</div><div class="val">{{ vnd(bc.tonKho.giaTriGiaBan) }}</div>
            <div class="sub">{{ bc.tonKho.soLuong }} đôi · giá nhập {{ vnd(bc.tonKho.giaTriGiaNhap) }}<span v-if="bc.tonKho.soThieuGiaNhap"> ({{ bc.tonKho.soThieuGiaNhap }} biến thể thiếu giá nhập)</span></div></div></div>
        </div>

        <div class="row g-3">
          <div class="col-lg-7">
            <div class="sec">Doanh thu theo kênh</div>
            <div style="max-height:300px;overflow:auto">
              <table class="table table-sm mb-0 kenh">
                <thead><tr><th class="text-center">STT</th><th>{{ bc.nhom === 'thang' ? 'Tháng' : 'Ngày' }}</th><th class="text-end">Tại quầy</th><th class="text-end">Online</th><th class="text-end">Hoàn trả</th><th class="text-end">Thuần</th></tr></thead>
                <tbody>
                  <tr v-for="(k, i) in bc.theoKy" :key="k.ky"><td class="text-center">{{ i + 1 }}</td><td>{{ k.ky }}</td><td class="text-end">{{ vnd(k.taiQuay) }}</td><td class="text-end">{{ vnd(k.online) }}</td><td class="text-end">{{ vnd(k.hoanTra) }}</td><td class="text-end fw-semibold">{{ vnd(k.thuan) }}</td></tr>
                  <tr v-if="!bc.theoKy.length"><td colspan="6" class="text-center text-muted py-3">Không có đơn hoàn thành trong khoảng này</td></tr>
                </tbody>
                <tfoot><tr class="fw-bold"><td></td><td>Tổng</td><td class="text-end">{{ vnd(bc.tong.taiQuay) }}</td><td class="text-end">{{ vnd(bc.tong.online) }}</td><td class="text-end">{{ vnd(bc.tong.hoanTra) }}</td><td class="text-end">{{ vnd(bc.tong.thuan) }}</td></tr></tfoot>
              </table>
            </div>
          </div>
          <div class="col-lg-5">
            <div class="sec">Tỉ lệ hủy đơn</div>
            <table class="table table-sm mb-3 huy">
              <thead><tr><th class="text-center">STT</th><th>Kênh</th><th class="text-end">Số đơn</th><th class="text-end">Đã hủy</th><th class="text-end">Tỉ lệ</th></tr></thead>
              <tbody><tr v-for="(h, i) in bc.huy" :key="h.kenh" :class="{ 'fw-semibold': h.kenh === 'Tất cả' }"><td class="text-center">{{ i + 1 }}</td><td>{{ h.kenh }}</td><td class="text-end">{{ h.soDon }}</td><td class="text-end">{{ h.soHuy }}</td><td class="text-end">{{ h.tiLe }}%</td></tr></tbody>
            </table>
            <div v-if="bc.giaoThatBai" class="gtb small mb-3" data-testid="bc-giao-that-bai">
              <i class="bi bi-truck"></i> Chi phí giao thất bại (ship 2 chiều, đơn COD hoàn về):
              <b>{{ vnd(bc.giaoThatBai.chiPhi) }}</b> · {{ bc.giaoThatBai.soDon }} đơn
            </div>
            <div class="sec">Trả hàng theo lý do</div>
            <table class="table table-sm mb-0 ly-do">
              <thead><tr><th class="text-center">STT</th><th>Lý do</th><th class="text-end">SL</th><th class="text-end">Phiếu</th></tr></thead>
              <tbody>
                <tr v-for="(l, i) in bc.traTheoLyDo" :key="l.lyDo"><td class="text-center">{{ i + 1 }}</td><td>{{ l.lyDo }}</td><td class="text-end">{{ l.soLuong }}</td><td class="text-end">{{ l.soPhieu }}</td></tr>
                <tr v-if="!bc.traTheoLyDo.length"><td colspan="4" class="text-center text-muted">Chưa có yêu cầu trả hàng</td></tr>
              </tbody>
            </table>
          </div>
          <div class="col-lg-5">
            <div class="sec">Tỉ lệ trả hàng theo sản phẩm</div>
            <div style="max-height:260px;overflow:auto">
              <table class="table table-sm mb-0 tra-sp">
                <thead><tr><th class="text-center">STT</th><th>Sản phẩm</th><th class="text-end">Bán</th><th class="text-end">Trả</th><th class="text-end">Tỉ lệ</th></tr></thead>
                <tbody>
                  <tr v-for="(s, i) in bc.traTheoSanPham" :key="s.tenSanPham"><td class="text-center">{{ i + 1 }}</td><td>{{ s.tenSanPham }}</td><td class="text-end">{{ s.daBan }}</td><td class="text-end">{{ s.daTra }}</td><td class="text-end">{{ s.tiLe }}%</td></tr>
                  <tr v-if="!bc.traTheoSanPham.length"><td colspan="5" class="text-center text-muted">Không có sản phẩm bán ra</td></tr>
                </tbody>
              </table>
            </div>
          </div>
          <div class="col-lg-7">
            <div class="sec">Sản phẩm bán chậm (còn tồn, bán ít, lâu chưa bán)</div>
            <div style="max-height:260px;overflow:auto">
              <table class="table table-sm mb-0 ban-cham">
                <thead><tr><th class="text-center">STT</th><th>SKU</th><th>Sản phẩm</th><th class="text-end">Tồn</th><th class="text-end">Bán kỳ</th><th class="text-end">Chưa bán</th><th class="text-end">Giá trị tồn</th></tr></thead>
                <tbody>
                  <tr v-for="(b, i) in bc.banCham" :key="b.idSanPhamChiTiet"><td class="text-center">{{ i + 1 }}</td><td class="small">{{ b.sku }}</td><td>{{ b.tenSanPham }} <span class="text-muted small">{{ b.mauSac }} / {{ b.kichCo }}</span></td>
                    <td class="text-end">{{ b.soLuongTon }}</td><td class="text-end">{{ b.daBan }}</td><td class="text-end">{{ b.soNgayChuaBan }} ngày</td><td class="text-end">{{ vnd(b.giaTriTon) }}</td></tr>
                  <tr v-if="!bc.banCham.length"><td colspan="7" class="text-center text-muted">Không còn hàng tồn</td></tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </template>
      <div v-else class="text-muted small py-3 text-center">Đang tải…</div>
    </div>
  </div>
</template>

<style scoped>
.card-x { background:#fff; border:1px solid #e9edf2; border-radius:12px; box-shadow:0 1px 2px rgba(16,24,40,.05); }
.card-x .hd { padding:12px 16px; border-bottom:1px solid #eef1f4; font-weight:700; font-size:14px; display:flex; justify-content:space-between; align-items:center; }
.card-x .bd { padding:14px 16px; }
.btn-green { background:#0F52BA; color:#fff; } .btn-green:hover { background:#0C4399; color:#fff; }
.tile { border:1px solid #eef1f4; border-left:4px solid #0F52BA; border-radius:10px; padding:8px 12px; height:100%; }
.tile .lbl { color:#6b7280; font-size:12px; font-weight:600; text-transform:uppercase; }
.tile .val { font-size:18px; font-weight:800; font-variant-numeric:tabular-nums; }
.tile .sub { color:#6b7280; font-size:12px; }
.sec { font-weight:700; font-size:13px; margin-bottom:4px; }
.gtb { background:#FDECEA; color:#B42318; border-radius:8px; padding:6px 10px; }
table { font-size:13px; font-variant-numeric:tabular-nums; }
</style>
