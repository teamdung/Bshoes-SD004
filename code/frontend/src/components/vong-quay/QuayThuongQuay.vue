<script setup>
// #230: tại quầy — nhân viên nhập SĐT khách, xem số lượt, bấm quay cho khách; xem quà của SĐT đó và trao quà hiện vật
// (đúng SĐT + mã nhận). Hóa đơn tại quầy chỉ được tính khi có chọn khách (SĐT) lúc bán.
import { ref } from 'vue'
import AppModal from '../ui/AppModal.vue'
import VongQuaySvg from './VongQuaySvg.vue'
import { vongQuayQuayApi } from '../../api/vongQuay'
import { useToast } from '../../composables/useToast'
import { vnd } from '../../utils/format'
import { sdtSach, sdtHopLe, TRANG_THAI_NHAN } from '../../utils/vongQuay'

const { notify } = useToast()
const mo = ref(false)
const sdt = ref('')
const tt = ref(null)
const qua = ref([])
const kq = ref(null)
const wheel = ref(null)
const o = ref([])

function batMo() { mo.value = true; kq.value = null }
async function kiemTra() {
  if (!sdtHopLe(sdt.value)) { notify('Nhập SĐT khách (10 số)', 'warning'); return }
  kq.value = null
  try {
    tt.value = await vongQuayQuayApi.trangThai(sdtSach(sdt.value)); o.value = tt.value.o
    qua.value = await vongQuayQuayApi.qua(sdtSach(sdt.value))
  } catch (e) { tt.value = null; notify(e?.response?.data?.message || 'Không kiểm tra được', 'warning') }
}
async function quay() {
  try {
    const r = await vongQuayQuayApi.quay(sdtSach(sdt.value))
    await wheel.value.quayDen(r.viTriO)
    kq.value = r.luot; tt.value = r.trangThai
    qua.value = await vongQuayQuayApi.qua(sdtSach(sdt.value))
  } catch (e) { notify(e?.response?.data?.message || 'Không quay được', 'warning') }
}
async function trao(l) {
  if (!confirm(`Trao ${l.tenQua} (mã ${l.maNhan}) cho khách ${l.soDienThoai}?`)) return
  try { await vongQuayQuayApi.trao(l.maNhan, l.soDienThoai); notify('Đã trao quà', 'success'); qua.value = await vongQuayQuayApi.qua(sdtSach(sdt.value)) }
  catch (e) { notify(e?.response?.data?.message || 'Không trao được', 'warning') }
}
</script>

<template>
  <button type="button" class="btn btn-sm btn-danger" data-testid="pos-quay-thuong" @click="batMo"><i class="bi bi-gift"></i> Quay thưởng</button>
  <AppModal :open="mo" title="Vòng quay may mắn — tại quầy" size="lg" @update:open="v => (mo = v)">
    <div class="row g-3" data-testid="pos-vq">
      <div class="col-md-6">
        <div class="d-flex gap-2 mb-2">
          <input v-model="sdt" class="form-control form-control-sm" placeholder="SĐT khách" data-testid="pos-vq-sdt" data-enter-rieng @keyup.enter="kiemTra">
          <button class="btn btn-sm btn-primary" data-testid="pos-vq-kiem-tra" @click="kiemTra">Kiểm tra</button>
        </div>
        <div v-if="tt" class="small mb-2 p-2 rounded" style="background:#FFF8E1">
          Đã tính <b>{{ vnd(tt.daMua) }}</b> · được {{ tt.soLuotDuoc }} lượt · đã quay {{ tt.daQuay }} · còn <b class="text-danger" data-testid="pos-vq-con">{{ tt.conLai }}</b>
          <div>Mua thêm {{ vnd(tt.conThieu) }} để có lượt tiếp.</div>
        </div>
        <div class="small text-muted mb-2">Hóa đơn tại quầy chỉ tính khi có chọn khách (SĐT) lúc thanh toán.</div>
        <VongQuaySvg ref="wheel" :o="o" :khoa="!tt || tt.conLai <= 0" :kich-thuoc="260" @quay="quay" />
        <div v-if="kq" class="text-center mt-2 fw-bold" :class="kq.loai === 'KHONG_TRUNG' ? '' : 'text-danger'" data-testid="pos-vq-kq">
          {{ kq.loai === 'KHONG_TRUNG' ? 'Chúc may mắn lần sau!' : '🎉 Trúng ' + kq.tenQua }}
          <div v-if="kq.maNhan" class="small">Mã nhận quà: <span class="font-monospace">{{ kq.maNhan }}</span></div>
          <div v-if="kq.maPhieu" class="small">Voucher {{ kq.maPhieu }} đã vào ví của khách</div>
        </div>
      </div>
      <div class="col-md-6">
        <div class="fw-semibold small mb-1">Quà của SĐT này</div>
        <div v-if="!qua.length" class="small text-muted">Chưa có quà.</div>
        <div v-for="l in qua" :key="l.id" class="border rounded p-2 mb-2 small">
          <div class="fw-semibold">{{ l.tenQua }}</div>
          <div class="font-monospace">{{ l.maNhan || l.maPhieu }}</div>
          <div class="text-muted">{{ l.loai === 'HIEN_VAT' ? TRANG_THAI_NHAN[l.trangThaiNhan] : (l.phieuDaDung ? 'Voucher đã dùng' : 'Voucher trong ví') }}<span v-if="l.maHoaDonKem"> · kèm đơn {{ l.maHoaDonKem }}</span></div>
          <div v-if="l.daThuHoi" class="text-danger">Đã thu hồi — không trao</div>
          <button v-if="!l.daThuHoi && l.loai === 'HIEN_VAT' && l.trangThaiNhan < 4 && !l.maHoaDonKem" class="btn btn-sm btn-outline-danger mt-1" :data-testid="'pos-trao-' + l.id" @click="trao(l)">Trao quà</button>
        </div>
      </div>
    </div>
    <template #footer><button class="btn btn-secondary btn-sm" @click="mo = false">Đóng</button></template>
  </AppModal>
</template>
