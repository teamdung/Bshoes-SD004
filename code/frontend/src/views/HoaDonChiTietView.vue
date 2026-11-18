<script setup>
// #188: "Chi tiết hóa đơn" theo mẫu — thanh tiến trình theo lịch sử, nút "Đổi trạng thái: <bước tiếp>" kèm hộp xác nhận
// + ghi chú, "Chi tiết" (lịch sử đổi trạng thái), "Xuất hóa đơn" (in). Thông tin Khách hàng / Giao nhận / Giá trị đơn,
// Lịch sử thanh toán, Sản phẩm. Các thao tác cũ của màn Đơn giao hàng (hủy, giao thất bại, nhận lại hàng, hoàn tiền,
// khách lấy hàng, trả hàng, xác nhận chuyển khoản) và hóa đơn điện tử chuyển về đây.
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import AppModal from '../components/ui/AppModal.vue'
import { hoaDonApi } from '../api/hoaDon'
import { hoaDonDienTuApi } from '../api/hoaDonDienTu'
import { useToast } from '../composables/useToast'
import { useAuth } from '../composables/useAuth'
import { vnd, ngayGio } from '../utils/format'
import { printReceipt, printHtml } from '../utils/receipt'
import { kiemTraNguoiMua, hoaDonDienTuHtml } from '../utils/hoaDonDienTu'
import { TT, thaoTac, choHoanTien, trangThaiTone } from '../utils/hoaDonTrangThai'
import { moTaHinhThuc, trangThaiThanhToan, gopTheoHinhThuc } from '../utils/thanhToan'
import { LY_DO_GIAO_THAT_BAI, loiGiaoThatBai, seChuyenHoanHang, homNay, hanXacNhanCod } from '../utils/giaoHang'
import { TEN_HANG_VC } from '../utils/vanChuyen'
import { loaiHoaDon, tenKhach, buocTiep, ghiChuMacDinh, tienTrinh } from '../utils/hoaDonQl'
import { anhDuPhong, ANH_MAC_DINH } from '../utils/cuaHang'

const route = useRoute()
const router = useRouter()
const { notify } = useToast()
const { user } = useAuth()

const hd = ref(null)
const lichSu = ref([])
const loiTai = ref('')
async function tai() {
  const id = Number(route.params.id)
  try {
    const [d, ls] = await Promise.all([hoaDonApi.findById(id), hoaDonApi.lichSu(id).catch(() => [])])
    if (!d) { loiTai.value = 'Không tìm thấy hóa đơn'; return }
    hd.value = d; lichSu.value = ls; loiTai.value = ''
  } catch (e) { loiTai.value = e?.response?.data?.message || 'Không tải được hóa đơn' }
}

const buoc = computed(() => tienTrinh(hd.value, lichSu.value))
const tiep = computed(() => buocTiep(hd.value))
const tt = computed(() => thaoTac(hd.value?.trangThaiCode, hd.value?.online))
const loai = computed(() => loaiHoaDon(hd.value))
const soSp = computed(() => (hd.value?.chiTiet || []).reduce((s, c) => s + (Number(c.soLuong) || 0), 0))
const hanCod = computed(() => hd.value?.trangThaiCode === TT.CHO_XAC_NHAN ? hanXacNhanCod(hd.value.hanXacNhan) : null)
const TONE = { warning: 'vang', info: 'xanh', success: 'luc', danger: 'do' }
const mau = (code) => TONE[trangThaiTone(code)] || 'xam'
// thanh tiến trình: bước đã qua màu xanh như mẫu; nhánh hủy đỏ, hoàn hàng / chờ khách lấy vàng
const mauBuoc = (code) => code === TT.DA_HUY ? 'do' : [TT.DANG_HOAN_HANG, TT.DA_HOAN_HANG, TT.CHO_KHACH_LAY].includes(code) ? 'vang' : 'xanh'
// NV xử lý: nhân viên của hóa đơn; đơn online chưa gán thì lấy người thao tác gần nhất trong lịch sử
const nvXuLy = computed(() => {
  if (hd.value?.nhanVien) return { ma: hd.value.maNhanVien, ten: hd.value.nhanVien }
  const l = [...lichSu.value].reverse().find(x => x.maNhanVien)
  return l ? { ma: l.maNhanVien, ten: l.tenNhanVien } : null
})
const loi = (e, fb) => notify(e?.response?.data?.message || fb, 'warning')
async function sauThaoTac(msg) { notify(msg, 'success'); await tai() }

// ---- đổi trạng thái (bước tiếp theo) ----
const doi = ref(null)          // { moi, nhan, api, ghiChu }
const dangDoi = ref(false)
function moDoi() { doi.value = { ...tiep.value, ghiChu: ghiChuMacDinh(hd.value.trangThaiCode, tiep.value.moi) } }
async function xacNhanDoi() {
  dangDoi.value = true
  try {
    await hoaDonApi[doi.value.api](hd.value.id, doi.value.ghiChu.trim() || null)
    const nhan = doi.value.nhan
    doi.value = null
    await sauThaoTac(`${hd.value.ma}: đã chuyển sang ${nhan}`)
  } catch (e) { loi(e, 'Không đổi được trạng thái') }
  finally { dangDoi.value = false }
}

const moLichSu = ref(false)

// ---- thao tác khác ----
async function huy() {
  if (!confirm(`Hủy đơn ${hd.value.ma}? Kho sẽ được hoàn lại.`)) return
  try { await hoaDonApi.huyHoaDon(hd.value.id, user.value?.id); await sauThaoTac('Đã hủy ' + hd.value.ma) } catch (e) { loi(e, 'Không hủy được đơn') }
}
async function traHang() {
  if (!confirm(`Trả hàng ${hd.value.ma}? Kho sẽ được hoàn lại và hóa đơn chuyển Đã hủy.`)) return
  try { await hoaDonApi.traHang(hd.value.id, user.value?.id); await sauThaoTac('Đã trả hàng ' + hd.value.ma) } catch (e) { loi(e, 'Chỉ hóa đơn Hoàn thành mới trả hàng được') }
}
async function nhanLaiHang() {
  if (!confirm(`Đã nhận lại hàng của đơn ${hd.value.ma} và kiểm hàng xong?\nTồn kho sẽ được cộng lại; voucher, suất khuyến mãi và điểm khách đã dùng được trả.`)) return
  try { await hoaDonApi.nhanLaiHang(hd.value.id); await sauThaoTac(`${hd.value.ma}: đã nhận lại hàng`) } catch (e) { loi(e, 'Không nhận lại hàng được') }
}
async function xacNhanHoanTien() {
  if (!confirm(`Đã hoàn ${vnd(hd.value.tienHoan)} cho khách của đơn ${hd.value.ma}?`)) return
  try { await hoaDonApi.xacNhanHoanTien(hd.value.id); await sauThaoTac(`${hd.value.ma}: đã hoàn tiền`) } catch (e) { loi(e, 'Không xác nhận hoàn tiền được') }
}
async function khachLayHang() {
  const thieu = Number(hd.value.tienConThieu) || 0
  if (!confirm(`Khách đã đến lấy hàng đơn ${hd.value.ma}?${thieu > 0 ? `\nThu nốt ${vnd(thieu)} tiền mặt.` : ''}`)) return
  try { await hoaDonApi.khachLayHang(hd.value.id); await sauThaoTac(`${hd.value.ma}: khách đã lấy hàng`) } catch (e) { loi(e, 'Không hoàn thành được') }
}
async function xacNhanCK(t) {
  const ma = prompt(`Đã nhận ${vnd(t.soTien)}? Nhập mã giao dịch ngân hàng (có thể bỏ trống):`, '')
  if (ma === null) return
  try { await hoaDonApi.xacNhanThanhToan(t.id, ma.trim()); await sauThaoTac('Đã xác nhận thanh toán') } catch (e) { loi(e, 'Không xác nhận được thanh toán') }
}
async function ckThatBai(t) {
  if (!confirm('Không nhận được chuyển khoản? Đơn sẽ thu tiền khi giao (COD).')) return
  try { await hoaDonApi.thanhToanThatBai(t.id); await sauThaoTac('Đã chuyển sang thu khi giao') } catch (e) { loi(e, 'Không cập nhật được thanh toán') }
}

// ---- giao thất bại (#162) ----
const gtb = ref(null)
const gtbLoi = ref('')
const gtbDangGui = ref(false)
function moGiaoThatBai() { gtb.value = { lyDo: '', ghiChu: '', ngayHenGiaoLai: '' }; gtbLoi.value = '' }
const gtbHoanHang = computed(() => gtb.value && seChuyenHoanHang(hd.value.soLanGiaoThatBai, gtb.value.lyDo))
async function guiGiaoThatBai() {
  const f = gtb.value
  gtbLoi.value = loiGiaoThatBai(f)
  if (gtbLoi.value) return
  gtbDangGui.value = true
  try {
    const kq = await hoaDonApi.giaoThatBai(hd.value.id, { lyDo: f.lyDo, ghiChu: f.ghiChu.trim() || null, ngayHenGiaoLai: f.ngayHenGiaoLai || null })
    gtb.value = null
    notify(kq.trangThaiCode === TT.DANG_HOAN_HANG ? `${kq.ma}: giao thất bại lần ${kq.soLanGiaoThatBai} — đơn chuyển Đang hoàn hàng`
      : `${kq.ma}: đã ghi giao thất bại lần ${kq.soLanGiaoThatBai}, chờ giao lại`, kq.trangThaiCode === TT.DANG_HOAN_HANG ? 'warning' : 'success')
    await tai()
  } catch (e) { gtbLoi.value = e?.response?.data?.message || 'Không ghi được giao thất bại' }
  finally { gtbDangGui.value = false }
}

// ---- in / xuất hóa đơn ----
function inHoaDon() {
  const c = hd.value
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

// ---- hóa đơn điện tử mô phỏng (UC-AD-67) ----
const hddt = ref(null)
const hddtForm = ref({ tenDonVi: '', maSoThue: '', diaChi: '', email: '' })
const hddtLoi = ref('')
const dangLap = ref(false)
async function taiHddt() {
  hddt.value = null; hddtLoi.value = ''
  try { hddt.value = await hoaDonDienTuApi.theoHoaDon(Number(route.params.id)) } catch { /* chưa có */ }
}
async function lapHddt() {
  hddtLoi.value = kiemTraNguoiMua(hddtForm.value)
  if (hddtLoi.value) return
  dangLap.value = true
  try {
    hddt.value = await hoaDonDienTuApi.lap(hd.value.id, hddtForm.value)
    notify(`Đã xuất hóa đơn điện tử (mô phỏng) cho ${hd.value.ma} — mã tra cứu ${hddt.value.maTraCuu}`, 'success')
  } catch (e) { hddtLoi.value = e?.response?.data?.message || 'Không xuất được hóa đơn điện tử.' }
  finally { dangLap.value = false }
}
const inHddt = () => printHtml(hoaDonDienTuHtml(hddt.value))
const ngayDmy = (s) => (s ? String(s).slice(0, 10).split('-').reverse().join('/') : '')

// tải sau khi mọi ref đã khai báo (watch immediate chạy ngay)
watch(() => route.params.id, () => { hd.value = null; tai(); taiHddt() }, { immediate: true })
</script>

<template>
  <AppShell>
    <div class="ct-head">
      <h5 class="ct-title"><i class="bi bi-receipt"></i> Chi tiết hóa đơn</h5>
      <button class="btn btn-sm btn-outline-secondary" @click="router.push('/lich-su')" data-testid="ct-quay-lai"><i class="bi bi-arrow-left"></i> Quay lại</button>
    </div>
    <div v-if="loiTai" class="alert alert-warning">{{ loiTai }}</div>
    <div v-else-if="!hd" class="text-muted py-5 text-center">Đang tải...</div>
    <template v-else>
      <!-- Thanh tiến trình -->
      <div class="card ct-card mb-3">
        <div class="ct-buoc" data-testid="ct-tien-trinh" :style="{ '--n': buoc.length }">
          <div v-for="(b, i) in buoc" :key="b.code + '-' + i" class="ct-moc" :class="mauBuoc(b.code)">
            <div class="ct-moc-ten">{{ b.nhan }}</div>
            <div class="ct-moc-gio">{{ b.thoiGian ? ngayGio(b.thoiGian) : '' }}</div>
            <div class="ct-moc-cham"><i class="bi" :class="b.code === TT.DA_HUY ? 'bi-x-lg' : 'bi-check-lg'"></i></div>
          </div>
        </div>
      </div>

      <div class="d-flex flex-wrap align-items-center gap-2 mb-3">
        <button v-if="tiep" class="btn btn-sm btn-primary" @click="moDoi" data-testid="ct-doi-tt"><i class="bi bi-arrow-right-circle"></i> Đổi trạng thái: {{ tiep.nhan }}</button>
        <button v-if="tt.giaoThatBai" class="btn btn-sm btn-outline-warning" @click="moGiaoThatBai" data-testid="ct-giao-that-bai"><i class="bi bi-exclamation-octagon"></i> Giao thất bại</button>
        <button v-if="tt.nhanLaiHang" class="btn btn-sm btn-primary" @click="nhanLaiHang" data-testid="ct-nhan-lai"><i class="bi bi-box-arrow-in-down"></i> Đã nhận lại hàng</button>
        <button v-if="tt.khachLayHang" class="btn btn-sm btn-primary" @click="khachLayHang" data-testid="ct-khach-lay"><i class="bi bi-bag-check"></i> Khách đã lấy hàng</button>
        <button v-if="choHoanTien(hd)" class="btn btn-sm btn-outline-danger" @click="xacNhanHoanTien" data-testid="ct-hoan-tien"><i class="bi bi-cash-coin"></i> Đã hoàn tiền</button>
        <button v-if="tt.huy" class="btn btn-sm btn-outline-danger" @click="huy" data-testid="ct-huy"><i class="bi bi-x-circle"></i> Hủy đơn</button>
        <button v-if="tt.traHang" class="btn btn-sm btn-outline-danger" @click="traHang" data-testid="ct-tra-hang"><i class="bi bi-arrow-return-left"></i> Trả hàng</button>
        <div class="ms-auto d-flex gap-2">
          <button class="btn btn-sm btn-outline-secondary" @click="moLichSu = true" data-testid="ct-lich-su"><i class="bi bi-clock-history"></i> Chi tiết</button>
          <button class="btn btn-sm btn-outline-success" @click="inHoaDon" data-testid="ct-in"><i class="bi bi-printer"></i> Xuất hóa đơn</button>
        </div>
      </div>

      <!-- Thông tin đơn hàng -->
      <div class="card ct-card mb-3">
        <div class="d-flex flex-wrap justify-content-between gap-3 pb-3 border-bottom">
          <div>
            <h6 class="fw-bold mb-1 d-flex flex-wrap align-items-center gap-2">Thông tin đơn hàng
              <span class="ct-tt" :class="mau(hd.trangThaiCode)" data-testid="ct-trang-thai">{{ hd.trangThai }}</span>
              <span class="ct-loai">Đơn hàng {{ loai.label }}</span>
              <span v-if="Number(hd.tienCoc) > 0" class="ct-tt vang" data-testid="ct-nhan-coc">COD cọc {{ vnd(hd.tienCoc) }}</span>
              <span v-if="hd.soLanGiaoThatBai && hd.trangThaiCode === TT.DANG_GIAO" class="ct-tt do">Giao lại lần {{ hd.soLanGiaoThatBai + 1 }}</span>
              <span v-if="hd.soLanBoom > 0" class="ct-tt do" :title="`Khách / SĐT này đã ${hd.soLanBoom} lần không nhận hàng`">Boom {{ hd.soLanBoom }}</span>
              <span v-if="hanCod" class="ct-tt" :class="hanCod.sapHet ? 'do' : 'vang'" data-testid="han-xac-nhan"><i class="bi bi-hourglass-split"></i> {{ hanCod.nhan }}</span>
            </h6>
            <div class="small text-muted">Mã: <b>{{ hd.ma }}</b> · Tạo lúc: <b>{{ ngayGio(hd.ngayTao) }}</b>
              · NV xử lý: <b data-testid="ct-nv">{{ nvXuLy ? (nvXuLy.ma ? nvXuLy.ma + ' - ' : '') + nvXuLy.ten : '—' }}</b></div>
          </div>
          <div class="text-end">
            <div class="small text-muted">Tổng thanh toán</div>
            <div class="ct-tong" data-testid="ct-tong">{{ vnd(hd.tongTien) }}</div>
            <div class="small text-muted">Đã thanh toán: {{ vnd(hd.tongTienDaThanhToan) }}</div>
          </div>
        </div>
        <div class="ct-3cot mt-3">
          <div class="ct-o">
            <div class="ct-o-tieu"><i class="bi bi-person"></i> Khách hàng</div>
            <dl><dt>Họ tên</dt><dd>{{ tenKhach(hd) }}</dd>
              <dt>SĐT</dt><dd>{{ hd.soDienThoai || '—' }}</dd>
              <dt>Email</dt><dd>{{ hd.emailKhach || '—' }}</dd></dl>
          </div>
          <div class="ct-o">
            <div class="ct-o-tieu"><i class="bi bi-truck"></i> Giao nhận</div>
            <dl v-if="hd.diaChi"><dt>Người nhận</dt><dd>{{ hd.tenNguoiNhan || tenKhach(hd) }}</dd>
              <dt>SĐT nhận</dt><dd>{{ hd.soDienThoai || '—' }}</dd>
              <dt>Địa chỉ nhận</dt><dd>{{ hd.diaChi }}</dd>
              <dt>Phí vận chuyển</dt><dd>{{ vnd(hd.phiShip) }}</dd>
              <template v-if="hd.donViVanChuyen"><dt>Đơn vị vận chuyển</dt><dd>{{ TEN_HANG_VC[hd.donViVanChuyen] || hd.donViVanChuyen }}</dd></template>
              <template v-if="hd.ngayGiaoDuKien"><dt>Giao dự kiến</dt><dd>{{ ngayDmy(hd.ngayGiaoDuKien) }}</dd></template>
              <template v-if="hd.ghiChu"><dt>Ghi chú</dt><dd>{{ hd.ghiChu }}</dd></template></dl>
            <p v-else class="small text-muted mb-0">Mua tại quầy, không giao hàng.</p>
          </div>
          <div class="ct-o">
            <div class="ct-o-tieu"><i class="bi bi-cash-stack"></i> Giá trị đơn</div>
            <dl><dt>Tổng tiền</dt><dd>{{ vnd(hd.tongTienBanDau) }}</dd>
              <dt>Giảm giá</dt><dd>{{ vnd(hd.tienGiamGia) }}</dd>
              <template v-if="Number(hd.tienGiamDiem) > 0"><dt>Giảm điểm ({{ hd.diemSuDung }} điểm)</dt><dd>{{ vnd(hd.tienGiamDiem) }}</dd></template>
              <dt>Phí vận chuyển</dt><dd>{{ vnd(hd.phiShip) }}</dd>
              <dt>Phải trả</dt><dd class="text-danger fw-bold">{{ vnd(hd.tongTien) }}</dd>
              <template v-if="Number(hd.tienCoc) > 0"><dt>Tiền cọc (đơn COD)</dt><dd data-testid="ct-coc">{{ vnd(hd.tienCoc) }}</dd></template>
              <template v-if="hd.chiPhiHoanHang != null"><dt>Chi phí giao thất bại</dt><dd class="text-danger">{{ vnd(hd.chiPhiHoanHang) }}</dd></template>
              <template v-if="Number(hd.tienHoan) > 0"><dt>Hoàn cho khách</dt><dd :class="hd.ngayHoanTien ? 'text-success' : 'text-danger'">{{ vnd(hd.tienHoan) }} ({{ hd.ngayHoanTien ? 'đã hoàn' : 'chưa hoàn' }})</dd></template></dl>
          </div>
        </div>
        <div class="ct-4o mt-3">
          <div><small>Trạng thái hiện tại</small><b>{{ hd.trangThai }}</b></div>
          <div><small>Số SP</small><b>{{ soSp }}</b></div>
          <div><small>Đơn giá trị</small><b>{{ vnd(hd.tongTienBanDau) }}</b></div>
          <div><small>Còn lại</small><b :class="{ 'text-danger': Number(hd.tienConThieu) > 0 }">{{ vnd(hd.tienConThieu) }}</b></div>
        </div>
        <div v-if="hd.trangThaiCode === TT.CHO_KHACH_LAY && hd.hanLayHang" class="small mt-2" data-testid="han-lay"><b>Giữ hàng chờ khách lấy tới:</b> {{ ngayGio(hd.hanLayHang) }} — quá hạn tự hủy, hoàn tiền đã trả</div>
        <div v-if="(hd.lanGiao || []).length" class="mt-3" data-testid="lan-giao">
          <div class="small fw-bold mb-1"><i class="bi bi-truck"></i> Các lần giao</div>
          <ol class="lan-giao small mb-0">
            <li v-for="l in hd.lanGiao" :key="l.lanThu" :class="l.ketQua === 'THANH_CONG' ? 'ok' : 'tb'">
              <b>Lần {{ l.lanThu }}: {{ l.ketQua === 'THANH_CONG' ? 'Giao thành công' : 'Thất bại — ' + l.lyDoText }}</b>
              <span class="text-muted"> · {{ ngayGio(l.thoiGian) }} · {{ l.nguoiGhi || '—' }}<template v-if="l.ngayHenGiaoLai"> · hẹn giao lại {{ ngayDmy(l.ngayHenGiaoLai) }}</template></span>
              <div v-if="l.ghiChu">{{ l.ghiChu }}</div>
              <div v-if="l.khachCapNhat" class="text-success"><i class="bi bi-person-check"></i> Khách đã cập nhật: {{ l.khachCapNhat }}</div>
            </li>
          </ol>
        </div>
      </div>

      <!-- Lịch sử thanh toán -->
      <div class="card ct-card mb-3">
        <h6 class="fw-bold mb-2">Lịch sử thanh toán
          <span v-if="gopTheoHinhThuc(hd.thanhToans).length > 1" class="badge text-bg-info ms-1">Kết hợp {{ gopTheoHinhThuc(hd.thanhToans).length }} hình thức</span></h6>
        <div class="table-responsive">
          <table class="table align-middle mb-0 ct-bang" data-testid="ct-thanh-toan">
            <thead><tr><th>Số tiền</th><th>Thời gian</th><th>Mã giao dịch</th><th>Phương thức</th><th>Trạng thái</th><th>Ghi chú</th></tr></thead>
            <tbody>
              <tr v-for="t in hd.thanhToans || []" :key="t.id">
                <td>{{ vnd(t.soTien) }}</td>
                <td>{{ t.thoiGian ? ngayGio(t.thoiGian) : '—' }}</td>
                <td>{{ t.maGiaoDich || '—' }}</td>
                <td>{{ t.phuongThuc || t.maPhuongThuc }}</td>
                <td>{{ trangThaiThanhToan(t.trangThai) }}
                  <span v-if="t.trangThai === 0" class="d-inline-flex gap-1 ms-1">
                    <button class="btn btn-sm btn-primary py-0 px-2" @click="xacNhanCK(t)">Đã nhận tiền</button>
                    <button class="btn btn-sm btn-outline-secondary py-0 px-2" @click="ckThatBai(t)">Không nhận được</button>
                  </span></td>
                <td class="small">{{ t.ghiChu || '—' }}</td>
              </tr>
              <tr v-if="!(hd.thanhToans || []).length"><td colspan="6" class="text-center text-muted py-3">Chưa có lần thanh toán nào</td></tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Sản phẩm -->
      <div class="card ct-card mb-3">
        <h6 class="fw-bold mb-2">Sản phẩm</h6>
        <div class="table-responsive">
          <table class="table align-middle mb-0 ct-bang" data-testid="ct-san-pham">
            <thead><tr><th>STT</th><th>Ảnh</th><th class="text-start">Sản phẩm</th><th>Đơn giá</th><th>Số lượng</th><th>Thành tiền</th></tr></thead>
            <tbody>
              <tr v-for="(c, i) in hd.chiTiet || []" :key="c.id || i">
                <td>{{ i + 1 }}</td>
                <td><img class="ct-anh" :src="c.anh || ANH_MAC_DINH" :alt="c.ten" loading="lazy" @error="anhDuPhong"></td>
                <td class="text-start">{{ c.ten }}<div v-if="c.sku" class="small text-muted">{{ c.sku }}</div></td>
                <td>{{ vnd(c.donGia) }}</td>
                <td>{{ c.soLuong }}</td>
                <td class="fw-semibold">{{ vnd(c.thanhTien != null ? c.thanhTien : c.donGia * c.soLuong) }}</td>
              </tr>
              <tr v-if="!(hd.chiTiet || []).length"><td colspan="6" class="text-center text-muted py-3">Không có sản phẩm</td></tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Hóa đơn điện tử mô phỏng (UC-AD-67) -->
      <div class="card ct-card mb-3">
        <h6 class="fw-bold mb-2">Hóa đơn điện tử <span class="badge text-bg-warning">Mô phỏng</span></h6>
        <div v-if="hddt" class="small">
          <div>Ký hiệu <b>{{ hddt.kyHieu }}</b> · số <b>{{ String(hddt.soHoaDon).padStart(7, '0') }}</b> · mã tra cứu <b class="ma-tra-cuu">{{ hddt.maTraCuu }}</b></div>
          <div>{{ hddt.tenDonVi }} · MST {{ hddt.maSoThue }} · {{ hddt.email }} <span class="text-muted">({{ hddt.trangThaiEmail }})</span></div>
          <div>Tổng thanh toán {{ vnd(hddt.tongThanhToan) }} (thuế GTGT {{ hddt.thueSuat }}%: {{ vnd(hddt.tienThue) }})</div>
          <div :class="hddt.trangThai === 'Hợp lệ' ? 'text-success' : 'text-danger fw-semibold'">Trạng thái: {{ hddt.trangThai }}</div>
          <div class="d-flex gap-2 mt-1">
            <button class="btn btn-sm btn-outline-secondary" @click="inHddt">In / Lưu PDF</button>
            <router-link class="btn btn-sm btn-outline-primary" :to="`/hoa-don-dien-tu/${hddt.maTraCuu}`" target="_blank">Trang tra cứu</router-link>
          </div>
        </div>
        <div v-else-if="hd.trangThaiCode === TT.HOAN_THANH">
          <div class="row g-2 small">
            <div class="col-md-6"><input class="form-control form-control-sm" v-model="hddtForm.tenDonVi" placeholder="Tên đơn vị" aria-label="Tên đơn vị"></div>
            <div class="col-md-6"><input class="form-control form-control-sm" v-model="hddtForm.maSoThue" placeholder="Mã số thuế" aria-label="Mã số thuế"></div>
            <div class="col-md-6"><input class="form-control form-control-sm" v-model="hddtForm.diaChi" placeholder="Địa chỉ đơn vị" aria-label="Địa chỉ đơn vị"></div>
            <div class="col-md-6"><input class="form-control form-control-sm" v-model="hddtForm.email" placeholder="Email nhận hóa đơn" aria-label="Email nhận hóa đơn"></div>
          </div>
          <div v-if="hddtLoi" class="text-danger small mt-1">{{ hddtLoi }}</div>
          <button class="btn btn-sm btn-success mt-2" :disabled="dangLap" @click="lapHddt">Xuất hóa đơn điện tử</button>
        </div>
        <p v-else class="small text-muted mb-0">Chỉ hóa đơn Hoàn thành mới xuất được hóa đơn điện tử.</p>
      </div>
    </template>

    <!-- Hộp xác nhận đổi trạng thái -->
    <AppModal :open="!!doi" title="Xác nhận đổi trạng thái" @update:open="v => { if (!v) doi = null }">
      <div v-if="doi && hd" data-testid="hop-doi-tt">
        <p class="mb-2">Hóa đơn: <b>{{ hd.ma }}</b></p>
        <label class="form-label fw-semibold" for="ct-ghi-chu">Ghi chú</label>
        <textarea id="ct-ghi-chu" v-model="doi.ghiChu" class="form-control mb-2" rows="3" maxlength="255" data-testid="ct-ghi-chu"></textarea>
        <div class="small d-flex flex-wrap align-items-center gap-2">
          Trạng thái hiện tại: <span class="ct-tt" :class="mau(hd.trangThaiCode)">{{ hd.trangThai }}</span>
          <i class="bi bi-arrow-right"></i>
          Trạng thái mới: <span class="ct-tt" :class="mau(doi.moi)">{{ doi.nhan }}</span>
        </div>
        <div class="small text-muted mt-1">Hành động này sẽ cập nhật trạng thái và ghi lịch sử hóa đơn.</div>
      </div>
      <template #footer>
        <button class="btn btn-light" @click="doi = null">Hủy</button>
        <button class="btn btn-primary" :disabled="dangDoi" @click="xacNhanDoi" data-testid="ct-xac-nhan-doi">Xác nhận</button>
      </template>
    </AppModal>

    <!-- Lịch sử đổi trạng thái -->
    <AppModal v-model:open="moLichSu" size="xl" title="Chi tiết lịch sử">
      <div class="table-responsive">
        <table class="table align-middle mb-0 small" data-testid="ct-bang-lich-su">
          <thead><tr><th>Trạng thái</th><th>Thời gian</th><th>Mã NV</th><th>Tên NV</th><th>Hành động</th><th>Mô tả</th></tr></thead>
          <tbody>
            <tr v-for="l in [...lichSu].reverse()" :key="l.id">
              <td><span class="ct-tt" :class="mau(l.trangThaiMoi)">{{ l.trangThai }}</span></td>
              <td class="text-nowrap">{{ l.thoiGian ? ngayGio(l.thoiGian) : '—' }}</td>
              <td>{{ l.maNhanVien || '—' }}</td>
              <td>{{ l.tenNhanVien || '—' }}</td>
              <td>{{ l.trangThaiCu === l.trangThaiMoi ? 'Cập nhật đơn' : 'Chuyển sang ' + (l.trangThai || '').toLowerCase() }}</td>
              <td>{{ l.moTa || '—' }}</td>
            </tr>
            <tr v-if="!lichSu.length"><td colspan="6" class="text-center text-muted py-3">Chưa có lịch sử</td></tr>
          </tbody>
        </table>
      </div>
      <template #footer><button class="btn btn-light" @click="moLichSu = false">Đóng</button></template>
    </AppModal>

    <!-- Giao thất bại (#162) -->
    <AppModal :open="!!gtb" :title="hd ? `Giao thất bại — ${hd.ma}` : ''" @update:open="v => { if (!v) gtb = null }">
      <div v-if="gtb && hd" data-testid="hop-giao-that-bai">
        <p class="small mb-2">Đã giao thất bại <b>{{ hd.soLanGiaoThatBai || 0 }}</b> / 3 lần. Đơn vẫn <b>Đang giao</b> để giao lại.</p>
        <label class="form-label small mb-1">Lý do <span class="text-danger">*</span></label>
        <select v-model="gtb.lyDo" class="form-select form-select-sm mb-2" aria-label="Lý do giao thất bại">
          <option value="">— Chọn lý do —</option>
          <option v-for="x in LY_DO_GIAO_THAT_BAI" :key="x.value" :value="x.value">{{ x.label }}</option>
        </select>
        <label class="form-label small mb-1">Ghi chú <span v-if="gtb.lyDo === 'KHAC'" class="text-danger">*</span></label>
        <textarea v-model="gtb.ghiChu" class="form-control form-control-sm mb-2" rows="2" maxlength="255" aria-label="Ghi chú giao thất bại"></textarea>
        <label class="form-label small mb-1">Ngày hẹn giao lại</label>
        <input v-model="gtb.ngayHenGiaoLai" type="date" :min="homNay()" class="form-control form-control-sm mb-2" aria-label="Ngày hẹn giao lại">
        <div v-if="gtbHoanHang" class="alert alert-warning py-1 px-2 small mb-2" data-testid="canh-bao-hoan-hang">
          <i class="bi bi-arrow-return-left"></i> {{ gtb.lyDo === 'TU_CHOI_NHAN' ? 'Khách từ chối nhận' : 'Đây là lần thất bại thứ 3' }} — đơn sẽ chuyển <b>Đang hoàn hàng</b>, không giao lại nữa.
        </div>
        <div v-if="gtbLoi" class="text-danger small mb-2">{{ gtbLoi }}</div>
      </div>
      <template #footer>
        <button class="btn btn-light" @click="gtb = null">Hủy</button>
        <button class="btn btn-warning" :disabled="gtbDangGui" @click="guiGiaoThatBai">Ghi giao thất bại</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.ct-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.ct-title { margin: 0; font-weight: 700; color: var(--c-text); }
.ct-card { padding: 16px 18px; border: 1px solid var(--c-border); }
.ct-buoc { display: grid; grid-template-columns: repeat(var(--n), 1fr); position: relative; padding: 4px 0; }
.ct-moc { text-align: center; position: relative; }
.ct-moc:not(:first-child)::before { content: ''; position: absolute; left: -50%; right: 50%; bottom: 13px; height: 3px; background: #1D4ED8; }
.ct-moc-ten { font-weight: 600; font-size: 13px; }
.ct-moc-gio { font-size: 11px; color: var(--c-text-muted, #6b7280); min-height: 16px; margin-bottom: 8px; }
.ct-moc-cham { position: relative; z-index: 1; width: 28px; height: 28px; margin: 0 auto; border-radius: 50%; background: #1D4ED8; color: #fff; display: flex; align-items: center; justify-content: center; font-size: 14px; }
.ct-moc.do .ct-moc-cham { background: #DC2626; }
.ct-moc.vang .ct-moc-cham { background: #D97706; }
.ct-tt { display: inline-block; font-size: 11px; font-weight: 700; padding: 3px 9px; border-radius: 999px; white-space: nowrap; background: #F1F5F9; color: #475569; }
.ct-tt.vang { background: #FEF3C7; color: #B45309; }
.ct-tt.xanh { background: #DBEAFE; color: #1D4ED8; }
.ct-tt.luc { background: #DCFCE7; color: #15803D; }
.ct-tt.do { background: #FEE2E2; color: #B91C1C; }
.ct-loai { font-size: 11px; font-weight: 600; padding: 3px 9px; border-radius: 999px; background: #F1F5F9; color: #334155; }
.ct-tong { font-size: 22px; font-weight: 800; color: #DC2626; }
.ct-3cot { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.ct-o { border: 1px solid var(--c-border); border-radius: 8px; padding: 12px 14px; }
.ct-o-tieu { font-weight: 700; font-size: 14px; margin-bottom: 8px; }
.ct-o dl { display: grid; grid-template-columns: auto 1fr; gap: 6px 12px; margin: 0; font-size: 13px; }
.ct-o dt { font-weight: 400; color: var(--c-text-muted, #6b7280); }
.ct-o dd { margin: 0; text-align: right; font-weight: 600; word-break: break-word; }
.ct-4o { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }
.ct-4o > div { border: 1px solid var(--c-border); border-radius: 8px; padding: 8px 12px; display: flex; flex-direction: column; font-size: 13px; }
.ct-4o small { color: var(--c-text-muted, #6b7280); }
.ct-bang thead th { background: #1F2933; color: #fff; font-size: 12.5px; font-weight: 600; text-align: center; white-space: nowrap; }
.ct-bang tbody td { text-align: center; font-size: 13px; }
.ct-anh { width: 48px; height: 48px; object-fit: cover; border-radius: 6px; border: 1px solid var(--c-border); }
.lan-giao { padding-left: 18px; }
.lan-giao li { margin-bottom: 6px; }
.lan-giao li.tb b { color: #B42318; } .lan-giao li.ok b { color: #157347; }
@media (max-width: 992px) { .ct-3cot, .ct-4o { grid-template-columns: 1fr; } .ct-buoc { grid-template-columns: 1fr 1fr 1fr; row-gap: 12px; } .ct-moc::before { display: none; } }
</style>
