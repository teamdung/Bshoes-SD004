<script setup>
// #230: 1 quà đã trúng — mã nhận / voucher, hạn, trạng thái; quà hiện vật chọn cách nhận:
// 1 đến cửa hàng lấy · 2 gửi kèm đơn online tiếp theo · 3 shop gửi ship (khách trả phí ship).
// Khách đăng nhập gửi idLuot + token; khách vãng lai gửi SĐT + mã nhận quà.
import { ref, computed } from 'vue'
import ChonDiaChi from '../ui/ChonDiaChi.vue'
import { vongQuayKhachApi } from '../../api/vongQuay'
import { useToast } from '../../composables/useToast'
import { vnd } from '../../utils/format'
import { TRANG_THAI_NHAN } from '../../utils/vongQuay'

const props = defineProps({
  luot: { type: Object, required: true },
  sdt: { type: String, default: '' },          // khách vãng lai
  token: { type: String, default: '' },        // khách đăng nhập
})
const emit = defineEmits(['doi'])
const { notify } = useToast()
const ngay = (iso) => (iso ? String(iso).slice(0, 10).split('-').reverse().join('/') : '')
const laHienVat = computed(() => props.luot.loai === 'HIEN_VAT')
const coTheChon = computed(() => !props.luot.daThuHoi && laHienVat.value && props.luot.trangThaiNhan < 4 && !props.luot.maHoaDonKem
  && !String(props.luot.maNhan || '').includes('*'))
const moShip = ref(false)
const f = ref({ ten: '', sdt: props.sdt || '', chiTiet: '', tinh: '', phuong: '', maTinh: null, maPhuong: null })
const dang = ref(false)

async function chon(cach) {
  const body = { idLuot: props.luot.id, maNhan: props.luot.maNhan, soDienThoai: props.sdt, cach }
  if (cach === 3) {
    if (!f.value.ten.trim() || !f.value.chiTiet.trim() || !f.value.tinh) { notify('Nhập người nhận, số nhà / đường và chọn tỉnh / phường', 'warning'); return }
    Object.assign(body, { tenNguoiNhan: f.value.ten.trim(), sdtNguoiNhan: f.value.sdt,
      diaChi: [f.value.chiTiet.trim(), f.value.phuong, f.value.tinh].filter(Boolean).join(', ') })
  }
  dang.value = true
  try {
    const l = await vongQuayKhachApi.cachNhan(body, props.token)
    notify(cach === 3 ? `Đã gửi yêu cầu — phí ship ${vnd(l.phiShip)} trả khi nhận quà` : 'Đã lưu cách nhận quà', 'success')
    moShip.value = false
    emit('doi', l)
  } catch (e) { notify(e?.response?.data?.message || 'Không lưu được', 'warning') } finally { dang.value = false }
}
</script>

<template>
  <div class="tq" :class="{ 'tq-voucher': !laHienVat }" :data-testid="'the-qua-' + luot.id">
    <div class="d-flex align-items-start gap-2">
      <div class="tq-ic"><i class="bi" :class="laHienVat ? 'bi-gift-fill' : 'bi-ticket-perforated-fill'"></i></div>
      <div class="flex-grow-1 min-w-0">
        <div class="fw-bold">{{ luot.tenQua }} <span v-if="luot.daThuHoi" class="badge text-bg-secondary" data-testid="da-thu-hoi">Đã thu hồi</span></div>
        <div v-if="luot.daThuHoi" class="small text-danger">{{ luot.ghiChuThuHoi || 'Đơn hàng hủy / hoàn nên quà bị thu hồi.' }}</div>
        <div v-if="laHienVat" class="small">Mã nhận quà: <b class="tq-ma" data-testid="ma-nhan">{{ luot.maNhan }}</b></div>
        <div v-else class="small">Mã voucher: <b class="tq-ma">{{ luot.maPhieu }}</b>
          <span class="badge ms-1" :class="luot.phieuDaDung || luot.daThuHoi ? 'text-bg-secondary' : 'text-bg-success'">{{ luot.phieuDaDung ? 'Đã dùng' : luot.daThuHoi ? 'Đã vô hiệu' : 'Trong ví voucher' }}</span></div>
        <div class="small text-muted">Hạn {{ laHienVat ? 'nhận' : 'dùng' }}: {{ ngay(luot.hanQua) }}<span v-if="laHienVat"> · {{ TRANG_THAI_NHAN[luot.trangThaiNhan] }}</span></div>
        <div v-if="luot.maHoaDonKem" class="small text-success">Gửi kèm đơn {{ luot.maHoaDonKem }}</div>
        <div v-if="luot.trangThaiNhan === 3 && luot.phiShip != null" class="small">Phí ship (trả khi nhận): <b>{{ vnd(luot.phiShip) }}</b></div>
        <div v-if="luot.maVanDon" class="small">Mã vận đơn: {{ luot.maVanDon }}</div>
      </div>
    </div>
    <div v-if="!laHienVat && !luot.phieuDaDung && !luot.daThuHoi" class="small text-muted mt-1">
      Voucher thuộc về số điện thoại trúng thưởng: đăng nhập bằng SĐT đó (mã OTP) khi đặt online, hoặc đọc SĐT cho nhân viên khi mua tại quầy.
    </div>
    <template v-if="coTheChon">
      <div class="small fw-semibold mt-2 mb-1">Chọn cách nhận quà</div>
      <div class="d-flex flex-wrap gap-1">
        <button type="button" class="btn btn-sm" :class="luot.trangThaiNhan === 1 ? 'btn-danger' : 'btn-outline-danger'" :disabled="dang" data-testid="cach-1" @click="chon(1)">
          <i class="bi bi-shop"></i> Đến cửa hàng lấy</button>
        <button type="button" class="btn btn-sm" :class="luot.trangThaiNhan === 2 ? 'btn-danger' : 'btn-outline-danger'" :disabled="dang" data-testid="cach-2" @click="chon(2)">
          <i class="bi bi-box-seam"></i> Gửi kèm đơn tiếp theo</button>
        <button type="button" class="btn btn-sm" :class="luot.trangThaiNhan === 3 || moShip ? 'btn-danger' : 'btn-outline-danger'" :disabled="dang" data-testid="cach-3" @click="moShip = !moShip">
          <i class="bi bi-truck"></i> Shop gửi ship (tôi trả phí)</button>
      </div>
      <div v-if="luot.trangThaiNhan === 2" class="small text-muted mt-1">Đặt đơn online tiếp theo (đăng nhập bằng SĐT trúng thưởng) — quà được đóng gói gửi kèm.</div>
      <div v-if="luot.trangThaiNhan === 1" class="small text-muted mt-1">Đến cửa hàng, đọc SĐT + mã nhận quà cho nhân viên.</div>
      <div v-if="moShip" class="tq-ship mt-2" data-testid="form-ship" data-enter-form>
        <div class="row g-2">
          <div class="col-6"><input v-model="f.ten" class="form-control form-control-sm" placeholder="Tên người nhận" data-testid="ship-ten"></div>
          <div class="col-6"><input v-model="f.sdt" class="form-control form-control-sm" placeholder="SĐT người nhận" data-testid="ship-sdt"></div>
          <div class="col-12"><ChonDiaChi id-prefix="vq-ship" size="sm" v-model:ma-tinh="f.maTinh" v-model:ma-phuong="f.maPhuong" @doi="x => { f.tinh = x.tinh || ''; f.phuong = x.phuong || '' }" /></div>
          <div class="col-12"><input v-model="f.chiTiet" class="form-control form-control-sm" placeholder="Số nhà, đường" data-testid="ship-chi-tiet"></div>
        </div>
        <button type="button" class="btn btn-sm btn-danger mt-2" :disabled="dang" data-testid="ship-gui" @click="chon(3)">Gửi yêu cầu ship</button>
        <span class="small text-muted ms-2">Phí ship tính theo bảng phí của cửa hàng, trả khi nhận.</span>
      </div>
    </template>
    <div v-else-if="laHienVat && String(luot.maNhan || '').includes('*')" class="small text-muted mt-1">
      Mã đã được che — đăng nhập bằng SĐT này (OTP) để xem mã và chọn cách nhận.
    </div>
  </div>
</template>

<style scoped>
.tq { border:1px solid #FFCDD2; background:#FFF8F6; border-radius:12px; padding:10px 12px; }
.tq-voucher { border-color:#FFE082; background:#FFFDF3; }
.tq-ic { width:36px; height:36px; border-radius:10px; background:#C62828; color:#FFD54F; display:flex; align-items:center; justify-content:center; font-size:18px; flex:none; }
.tq-voucher .tq-ic { background:#F9A825; color:#fff; }
.tq-ma { font-family:ui-monospace, monospace; letter-spacing:.5px; color:#B71C1C; }
.tq-ship { background:#fff; border:1px dashed #EF9A9A; border-radius:10px; padding:8px; }
</style>
