<script setup>
// #187: "Quản lý hoá đơn" theo mẫu (menu "Hóa Đơn") — bộ lọc thu gọn (tìm mã / khách / SĐT, loại hóa đơn, từ / đến ngày),
// tab lọc nhanh theo trạng thái kèm số đơn, bảng có loại hóa đơn + nút xem / in.
// #188: gộp màn Đơn giao hàng — nút mắt mở trang Chi tiết hóa đơn (/lich-su/:id); chọn nhiều đơn để chuyển bước tiếp
// / in phiếu giao hàng loạt; cảnh báo + lọc đơn COD cần đối soát; nhãn giao lại / boom / hạn xác nhận / chờ hoàn tiền.
import { ref, computed, watch, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useLichSu, moiNhatTruoc } from '../composables/useLichSu'
import { useDoiSoat } from '../composables/useDoiSoat'
import { useToast } from '../composables/useToast'
import { hoaDonApi } from '../api/hoaDon'
import { vnd, ngayGio } from '../utils/format'
import { stamp } from '../utils/csv'
import { printReceipt, printHtml } from '../utils/receipt'
import { chayHangLoat, moTaKetQua, phieuGiaoHtml } from '../utils/donGiao'
import { BrowserQRCodeSvgWriter } from '@zxing/browser'
import { TT, choHoanTien } from '../utils/hoaDonTrangThai'
import { moTaHinhThuc } from '../utils/thanhToan'
import { hanXacNhanCod } from '../utils/giaoHang'
import { LOAI_HOA_DON, loaiHoaDon, tenKhach, locHoaDon, tabTrangThai, csvHoaDon, buocTiep } from '../utils/hoaDonQl'

const router = useRouter()
const { rows, load, isDemo } = useLichSu()
const { ds: doiSoat, taiLai: taiLaiDoiSoat } = useDoiSoat()
const idDoiSoat = computed(() => new Set(doiSoat.value.map(d => d.id)))
taiLaiDoiSoat()
const { notify } = useToast()

const boLocMo = ref(true)
const locRong = () => ({ tuKhoa: '', loai: '', tu: '', den: '' })
const loc = ref(locRong())
const trangThai = ref('')        // '' | mã trạng thái | 'doi-soat'
const daLoc = computed(() => moiNhatTruoc(locHoaDon(rows.value, loc.value)))
const tabs = computed(() => tabTrangThai(daLoc.value))
const filtered = computed(() => trangThai.value === '' ? daLoc.value
  : trangThai.value === 'doi-soat' ? daLoc.value.filter(r => idDoiSoat.value.has(r.id))
  : daLoc.value.filter(r => r.trangThaiCode === trangThai.value))
const soDong = ref(10)
const { trang, dong, batDau } = usePhanTrang(filtered, soDong)

function xuatExcel() {
  if (!filtered.value.length) { notify('Không có hóa đơn nào để xuất', 'warning'); return }
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([csvHoaDon(filtered.value)], { type: 'text/csv;charset=utf-8' }))
  a.download = `hoa-don-${stamp()}.csv`; a.click(); URL.revokeObjectURL(a.href)
}
function datLai() { loc.value = locRong(); trangThai.value = '' }
const xem = (r) => router.push(`/lich-su/${r.id}`)

// Từ màn bán tại quầy: /lich-su?ma=HD7 mở luôn trang chi tiết hóa đơn vừa tạo.
const maMo = String(useRoute().query.ma || '')
if (maMo) loc.value.tuKhoa = maMo
let daMoTuLink = false
watch(rows, ds => {
  if (!maMo || daMoTuLink) return
  const row = (ds || []).find(x => x.ma === maMo)
  if (row) { daMoTuLink = true; router.replace(`/lich-su/${row.id}`) }
}, { immediate: true })

function inHoaDon(c) {
  const giamGia = Number(c.tienGiamGia) || 0
  const tongTien = Number(c.tongTien) || 0
  const ok = printReceipt({
    ma: c.ma, ngay: ngayGio(c.ngayTao), khach: tenKhach(c),
    hinhThuc: moTaHinhThuc(c.thanhToans) || c.phuongThucThanhToan || '',
    items: (c.chiTiet || []).map(d => ({ ten: d.ten, soLuong: d.soLuong, donGia: d.donGia, thanhTien: d.thanhTien != null ? d.thanhTien : (d.donGia || 0) * (d.soLuong || 0) })),
    tamTinh: c.tongTienBanDau != null ? Number(c.tongTienBanDau) : tongTien + giamGia - (Number(c.phiShip) || 0),
    giamGia, phiShip: Number(c.phiShip) || 0, phaiTra: tongTien, paid: Number(c.tienConThieu) === 0,
  })
  if (!ok) notify('In hoá đơn thất bại — vui lòng thử lại', 'danger')
}

// ---- UC-AD-64 (từ màn Đơn giao hàng): chọn nhiều đơn → chuyển bước tiếp / in phiếu giao ----
const chon = ref(new Set())
const daChon = computed(() => rows.value.filter(r => chon.value.has(r.id)))
const tatCaTrangDaChon = computed(() => dong.value.length > 0 && dong.value.every(r => chon.value.has(r.id)))
function doiChon(r) { const s = new Set(chon.value); s.has(r.id) ? s.delete(r.id) : s.add(r.id); chon.value = s }
function chonTrang() {
  const s = new Set(chon.value)
  if (tatCaTrangDaChon.value) dong.value.forEach(r => s.delete(r.id)); else dong.value.forEach(r => s.add(r.id))
  chon.value = s
}
const dangChay = ref(false)
const ketQuaLo = ref(null)
async function chuyenTiepLo() {
  if (!daChon.value.length || dangChay.value) return
  dangChay.value = true
  try {
    const kq = await chayHangLoat(daChon.value, r => {
      const b = buocTiep(r)
      if (!b) throw new Error(`đang ${(r.trangThai || '').toLowerCase()}, không có bước tiếp`)
      return hoaDonApi[b.api](r.id)
    })
    ketQuaLo.value = { text: moTaKetQua('Chuyển trạng thái', kq), loi: kq.loi.length > 0 }
    notify(ketQuaLo.value.text, kq.loi.length ? 'warning' : 'success')
    chon.value = new Set(kq.loi.map(l => rows.value.find(r => r.ma === l.ma)?.id).filter(Boolean))
    await load(); await taiLaiDoiSoat()
  } finally { dangChay.value = false }
}
async function inPhieuGiao() {
  if (!daChon.value.length) return
  const dons = []
  const kq = await chayHangLoat(daChon.value, async r => dons.push(await hoaDonApi.findById(r.id)))
  const qr = new BrowserQRCodeSvgWriter()
  const ok = printHtml(phieuGiaoHtml(dons, ma => qr.write(ma, 96, 96).outerHTML))
  if (!ok) notify('In phiếu giao thất bại — vui lòng thử lại', 'danger')
  else notify(moTaKetQua('In phiếu giao', kq), kq.loi.length ? 'warning' : 'success')
}

// #174: hạn xác nhận đơn COD — cập nhật nhãn "Còn n giờ" mỗi phút
const bayGio = ref(Date.now())
const henGio = setInterval(() => { bayGio.value = Date.now() }, 60000)
onUnmounted(() => clearInterval(henGio))
const hanCod = (r) => r.trangThaiCode === TT.CHO_XAC_NHAN ? hanXacNhanCod(r.hanXacNhan, bayGio.value) : null
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="hoá đơn" @retry="load" />
    <div class="hd-head">
      <h5 class="hd-title"><i class="bi bi-receipt"></i> Quản lý hoá đơn</h5>
    </div>

    <div class="card hd-card mb-3">
      <button type="button" class="hd-loc-head" :aria-expanded="boLocMo" @click="boLocMo = !boLocMo">
        <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
        <small>Nhấn để thu gọn / mở rộng</small>
      </button>
      <div v-show="boLocMo" class="hd-loc">
        <div class="hd-loc-grid">
          <div>
            <label class="form-label" for="hd-tim">Tìm kiếm</label>
            <input id="hd-tim" class="form-control form-control-sm" v-model="loc.tuKhoa" placeholder="Nhập mã hóa đơn, tên khách hàng, số điện thoại..." data-testid="hd-tim">
          </div>
          <div>
            <label class="form-label" for="hd-loai">Loại hóa đơn</label>
            <select id="hd-loai" class="form-select form-select-sm" v-model="loc.loai" data-testid="hd-loai">
              <option value="">Tất cả</option>
              <option v-for="l in LOAI_HOA_DON" :key="l.value" :value="l.value">{{ l.label }}</option>
            </select>
          </div>
          <div><label class="form-label" for="hd-tu">Từ ngày</label><input id="hd-tu" type="date" class="form-control form-control-sm" v-model="loc.tu" :max="loc.den || undefined" data-testid="hd-tu"></div>
          <div><label class="form-label" for="hd-den">Đến ngày</label><input id="hd-den" type="date" class="form-control form-control-sm" v-model="loc.den" :min="loc.tu || undefined" data-testid="hd-den"></div>
        </div>
        <div class="d-flex justify-content-end gap-2 mt-3">
          <button class="btn btn-sm btn-outline-secondary" @click="datLai" data-testid="hd-dat-lai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button>
          <button class="btn btn-sm btn-success" @click="xuatExcel" data-testid="hd-excel"><i class="bi bi-file-earmark-excel"></i> Xuất Excel trang HĐ</button>
        </div>
      </div>
    </div>

    <div v-if="doiSoat.length && trangThai !== 'doi-soat'" class="alert alert-warning py-2 small d-flex align-items-center gap-2" data-testid="canh-bao-doi-soat">
      <i class="bi bi-exclamation-triangle-fill"></i>
      <span><b>{{ doiSoat.length }} đơn COD</b> đang giao quá hạn nhưng chưa ghi nhận thu tiền — hệ thống không tự hoàn thành. Gọi khách / đơn vị vận chuyển để đối soát.</span>
      <button class="btn btn-sm btn-warning ms-auto" @click="trangThai = 'doi-soat'">Xem đơn</button>
    </div>

    <div class="card hd-card">
      <div class="hd-ds-head">
        <h6 class="m-0 fw-bold"><i class="bi bi-list-ul"></i> Danh sách hóa đơn</h6>
        <small class="text-muted">Lọc nhanh theo trạng thái</small>
      </div>
      <div class="hd-tabs" role="tablist" data-testid="hd-tabs">
        <button v-for="t in tabs" :key="t.value" type="button" role="tab" class="hd-tab" :class="{ on: trangThai === t.value }"
                :aria-selected="trangThai === t.value" @click="trangThai = t.value">
          {{ t.label }} <span class="hd-so">{{ t.so }}</span>
        </button>
        <button v-if="doiSoat.length" type="button" role="tab" class="hd-tab" :class="{ on: trangThai === 'doi-soat' }" :aria-selected="trangThai === 'doi-soat'"
                @click="trangThai = 'doi-soat'" data-testid="hd-tab-doi-soat">Cần đối soát <span class="hd-so">{{ doiSoat.length }}</span></button>
      </div>
      <div v-if="daChon.length" class="hd-lo" data-testid="hd-lo">
        <span class="small fw-semibold">Đã chọn {{ daChon.length }} đơn</span>
        <button class="btn btn-sm btn-primary" :disabled="dangChay" @click="chuyenTiepLo" data-testid="hd-lo-tiep"><i class="bi bi-arrow-right-circle"></i> Chuyển trạng thái tiếp</button>
        <button class="btn btn-sm btn-outline-secondary" :disabled="dangChay" @click="inPhieuGiao" data-testid="hd-lo-in"><i class="bi bi-printer"></i> In phiếu giao</button>
        <button class="btn btn-sm btn-link" @click="chon = new Set(); ketQuaLo = null">Bỏ chọn</button>
      </div>
      <div v-if="ketQuaLo" class="alert py-1 px-2 small mb-2" :class="ketQuaLo.loi ? 'alert-warning' : 'alert-success'">{{ ketQuaLo.text }}</div>
      <div class="table-responsive">
        <table class="table align-middle mb-0 hd-table" data-testid="hd-bang">
          <thead><tr>
            <th><input type="checkbox" class="form-check-input" aria-label="Chọn cả trang" :checked="tatCaTrangDaChon" @change="chonTrang" data-testid="hd-chon-trang"></th>
            <th>STT</th><th>Mã hóa đơn</th><th>Tên nhân viên</th><th>Khách hàng</th><th>Số điện thoại</th>
            <th>Loại hóa đơn</th><th>Tổng tiền</th><th>Ngày tạo</th><th>Trạng thái</th><th>Hành động</th>
          </tr></thead>
          <tbody>
            <tr v-for="(r, i) in dong" :key="r.id">
              <td><input type="checkbox" class="form-check-input" :aria-label="'Chọn ' + r.ma" :checked="chon.has(r.id)" @change="doiChon(r)" data-testid="hd-chon"></td>
              <td>{{ batDau + i + 1 }}</td>
              <td class="fw-semibold">{{ r.ma }}</td>
              <td>
                <div>{{ r.nhanVien || '—' }}</div>
                <small v-if="r.maNhanVien" class="text-muted">{{ r.maNhanVien }}</small>
              </td>
              <td>{{ tenKhach(r) }}</td>
              <td>{{ r.soDienThoai || '—' }}</td>
              <td><span class="hd-loai" :class="loaiHoaDon(r).value">{{ loaiHoaDon(r).label }}</span></td>
              <td class="hd-tien">{{ vnd(r.tongTien) }}</td>
              <td class="text-nowrap">{{ ngayGio(r.ngayTao) }}</td>
              <td><span class="hd-tt" :class="'tt' + r.trangThaiCode">{{ r.trangThai }}</span>
                <div class="hd-nhan">
                  <span v-if="r.trangThaiCode === TT.DANG_GIAO && r.soLanGiaoThatBai" class="do" data-testid="giao-lai">Giao lại lần {{ r.soLanGiaoThatBai + 1 }}</span>
                  <span v-if="r.trangThaiCode === TT.DANG_GIAO && r.khachDaCapNhat" class="luc" data-testid="khach-cap-nhat">Khách đã cập nhật</span>
                  <span v-if="idDoiSoat.has(r.id)" class="do">Cần đối soát</span>
                  <span v-if="choHoanTien(r)" class="do" data-testid="cho-hoan-tien">Chờ hoàn tiền</span>
                  <span v-if="r.soLanBoom > 0" class="do" data-testid="boom" :title="`Khách / SĐT này đã ${r.soLanBoom} lần không nhận hàng`">Boom {{ r.soLanBoom }}</span>
                  <span v-if="hanCod(r)" :class="hanCod(r).sapHet ? 'do' : 'vang'" data-testid="han-xac-nhan" :title="`Đơn COD: quá hạn chưa xác nhận hệ thống tự hủy (hạn ${ngayGio(r.hanXacNhan)})`"><i class="bi bi-hourglass-split"></i> {{ hanCod(r).nhan }}</span>
                </div></td>
              <td>
                <div class="d-inline-flex gap-2">
                  <button class="hd-nut xem" title="Xem chi tiết" @click="xem(r)" data-testid="hd-xem"><i class="bi bi-eye"></i></button>
                  <button class="hd-nut in" title="In hóa đơn" @click="inHoaDon(r)" data-testid="hd-in"><i class="bi bi-printer"></i></button>
                </div>
              </td>
            </tr>
            <tr v-if="!filtered.length"><td colspan="11" class="text-center text-muted py-4">Không có hóa đơn</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="filtered.length" :moi-trang="soDong" don-vi="hóa đơn" @doi="trang = $event" />
        <select class="form-select form-select-sm hd-so-dong" v-model.number="soDong" aria-label="Số bản ghi / trang" data-testid="hd-so-dong">
          <option v-for="s in [10, 15, 20, 50]" :key="s" :value="s">{{ s }} bản ghi / trang</option>
        </select>
      </div>
    </div>
  </AppShell>
</template>

<style scoped>
.hd-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.hd-title { margin: 0; font-weight: 700; color: var(--c-text); }
.hd-card { padding: 14px 16px; border: 1px solid var(--c-border); }
.hd-loc-head { width: 100%; display: flex; justify-content: space-between; align-items: center; border: 0; border-radius: 6px; background: #1F2933; color: #fff; padding: 10px 14px; font-weight: 600; font-size: 14px; }
.hd-loc-head small { font-weight: 400; font-size: 11.5px; opacity: .85; }
.hd-loc { padding: 14px 4px 0; }
.hd-loc .form-label { font-size: 13px; margin-bottom: 4px; }
.hd-loc-grid { display: grid; grid-template-columns: 2fr 1.2fr 1fr 1fr; gap: 14px 20px; }
.hd-ds-head { display: flex; align-items: baseline; gap: 10px; margin-bottom: 10px; }
.hd-tabs { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 12px; }
.hd-tab { border: 1px solid var(--c-border); background: #fff; color: var(--c-text); border-radius: 999px; padding: 5px 14px; font-size: 13px; font-weight: 500; }
.hd-tab.on { background: #1F2933; border-color: #1F2933; color: #fff; }
.hd-so { display: inline-block; min-width: 20px; margin-left: 4px; padding: 0 6px; border-radius: 999px; background: #F1F5F9; color: #475569; font-size: 11px; font-weight: 700; }
.hd-tab.on .hd-so { background: #fff; color: #1F2933; }
.hd-table thead th { background: #1F2933; color: #fff; font-size: 12.5px; font-weight: 600; text-align: center; white-space: nowrap; padding: 11px 6px; }
.hd-table tbody td { text-align: center; font-size: 13px; padding: 10px 6px; }
.hd-tien { color: #DC2626; font-weight: 700; white-space: nowrap; }
.hd-loai { display: inline-block; font-size: 11px; font-weight: 700; padding: 3px 10px; border-radius: 999px; white-space: nowrap; color: #fff; }
.hd-loai.quay { background: #2563EB; }
.hd-loai.quay-giao { background: #0891B2; }
.hd-loai.online { background: #7C3AED; }
.hd-tt { display: inline-block; font-size: 11px; font-weight: 700; padding: 3px 8px; border-radius: 6px; white-space: nowrap; background: #F1F5F9; color: #475569; }
.hd-tt.tt0, .hd-tt.tt5, .hd-tt.tt7 { background: #FEF3C7; color: #B45309; }
.hd-tt.tt1, .hd-tt.tt8 { background: #DBEAFE; color: #1D4ED8; }
.hd-tt.tt9 { background: #D1FAE5; color: #047857; }
.hd-tt.tt2 { background: #CFFAFE; color: #0E7490; }
.hd-tt.tt3 { background: #DCFCE7; color: #15803D; }
.hd-tt.tt4 { background: #FEE2E2; color: #B91C1C; }
.hd-nut { width: 30px; height: 30px; border-radius: 6px; display: inline-flex; align-items: center; justify-content: center; }
.hd-nut.xem { border: 1px solid #F5B301; background: #FFFBEB; color: #B7791F; }
.hd-nut.in { border: 1px solid #94A3B8; background: #F8FAFC; color: #334155; }
.hd-lo { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-bottom: 10px; padding: 8px 10px; border-radius: 6px; background: #EFF6FF; }
.hd-nhan { display: flex; flex-wrap: wrap; justify-content: center; gap: 3px; margin-top: 3px; }
.hd-nhan span { font-size: 10.5px; font-weight: 600; padding: 1px 6px; border-radius: 999px; white-space: nowrap; }
.hd-nhan .do { background: #FEE2E2; color: #B91C1C; } .hd-nhan .vang { background: #FEF3C7; color: #B45309; } .hd-nhan .luc { background: #DCFCE7; color: #15803D; }
.hd-so-dong { width: auto; margin-top: 18px; }
@media (max-width: 992px) { .hd-loc-grid { grid-template-columns: 1fr 1fr; } }
@media (max-width: 576px) { .hd-loc-grid { grid-template-columns: 1fr; } }
</style>
