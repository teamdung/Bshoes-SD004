<script setup>
// #241: khách đã đăng nhập gửi yêu cầu trả hàng ngay trong Tài khoản — chọn sản phẩm, số lượng, lý do, ảnh / video bằng chứng.
// Đơn lấy theo tài khoản (server kiểm tra đơn đúng của khách), không phải nhập mã đơn + SĐT như trang /doi-tra.
import { ref, watch } from 'vue'
import AppModal from './AppModal.vue'
import { traHangTaiKhoanApi } from '../../api/traHang'
import { useToast } from '../../composables/useToast'
import { quaHan, dungYeuCau, LY_DO_TRA, TOI_DA_ANH, VIDEO_TOI_DA_GIAY, loaiTepBangChung } from '../../utils/traHang'
import { thuNhoAnh, thoiLuongVideo } from '../../utils/thuNhoAnh'
import { vnd } from '../../utils/format'

const props = defineProps({
  maHoaDon: { type: String, default: '' },   // có mã → mở
  token: { type: String, default: '' },
})
const emit = defineEmits(['dong', 'xong'])
const { notify } = useToast()

const hoaDon = ref(null)
const chon = ref({})
const anh = ref([])
const video = ref([])
const loi = ref('')
const dangTai = ref(false)
const dangTaiTep = ref(false)
const dangGui = ref(false)
const d = (s) => (s ? String(s).slice(0, 10).split('-').reverse().join('/') : '')

watch(() => props.maHoaDon, async (ma) => {
  hoaDon.value = null; loi.value = ''; anh.value = []; video.value = []
  if (!ma) return
  dangTai.value = true
  try {
    hoaDon.value = await traHangTaiKhoanApi.hoaDon(ma, props.token)
    chon.value = Object.fromEntries(hoaDon.value.dong.map(x => [x.idHoaDonChiTiet, { chon: false, soLuong: 1, lyDo: '', khac: '' }]))
  } catch (e) { loi.value = e?.response?.data?.message || 'Không tải được đơn hàng.' } finally { dangTai.value = false }
}, { immediate: true })

async function chonTep(e) {
  const files = [...(e.target.files || [])]
  e.target.value = ''
  loi.value = ''
  for (const f of files) {
    const loai = loaiTepBangChung(f)
    if (loai.loi) { loi.value = loai.loi; continue }
    if (loai === 'anh' && anh.value.length >= TOI_DA_ANH) { loi.value = `Tối đa ${TOI_DA_ANH} ảnh.`; continue }
    if (loai === 'video') {
      if (video.value.length) { loi.value = 'Chỉ gửi được 1 video.'; continue }
      const giay = await thoiLuongVideo(f)
      if (Number.isFinite(giay) && giay > VIDEO_TOI_DA_GIAY) { loi.value = `Video tối đa ${VIDEO_TOI_DA_GIAY} giây.`; continue }
    }
    dangTaiTep.value = true
    try {
      const tep = loai === 'anh' ? await thuNhoAnh(f) : f
      const kq = await traHangTaiKhoanApi.bangChung(hoaDon.value.ma, tep, props.token)
      ;(kq.loai === 'video' ? video : anh).value.push(kq.url)
    } catch (err) {
      loi.value = err?.response?.data?.message || err?.message || 'Không tải được tệp, vui lòng thử lại.'
    } finally { dangTaiTep.value = false }
  }
}

async function gui() {
  const r = dungYeuCau({ maHoaDon: hoaDon.value.ma, soDienThoai: '', dong: hoaDon.value.dong, chon: chon.value, anh: anh.value, video: video.value })
  if (!r.ok) { loi.value = r.message; return }
  loi.value = ''
  dangGui.value = true
  try {
    const p = await traHangTaiKhoanApi.taoPhieu(r.req, props.token)
    notify(`Đã gửi yêu cầu trả hàng ${p.ma}`, 'success')
    emit('xong', p)
  } catch (e) { loi.value = e?.response?.data?.message || 'Gửi yêu cầu thất bại, vui lòng thử lại.' } finally { dangGui.value = false }
}
</script>

<template>
  <AppModal :open="!!maHoaDon" :title="`Trả hàng — đơn ${maHoaDon}`" size="lg" @update:open="v => { if (!v) emit('dong') }">
    <div data-testid="tra-hang-modal">
      <div v-if="dangTai" class="text-muted small py-3 text-center">Đang tải đơn hàng…</div>
      <template v-else-if="hoaDon">
        <div v-if="!hoaDon.duocYeuCau" class="alert alert-warning py-2 small mb-0">{{ hoaDon.lyDoKhongDuoc }}</div>
        <template v-else>
          <div class="small text-muted mb-2">Mua ngày {{ d(hoaDon.ngayMua) }} · tích sản phẩm cần trả, chọn số lượng và lý do.</div>
          <div class="table-responsive"><table class="table align-middle mb-2">
            <thead><tr class="small text-muted"><th style="width:36px"></th><th>Sản phẩm</th><th class="text-end">Đơn giá</th>
              <th class="text-center" style="width:100px">Số lượng</th><th style="min-width:170px">Lý do</th></tr></thead>
            <tbody>
              <tr v-for="l in hoaDon.dong" :key="l.idHoaDonChiTiet" :class="{ 'text-muted': l.conLai === 0 }">
                <td><input v-model="chon[l.idHoaDonChiTiet].chon" type="checkbox" class="form-check-input" :disabled="l.conLai === 0 || quaHan(l)"
                           :aria-label="`Chọn ${l.tenSanPham}`" :data-testid="'th-chon-' + l.idHoaDonChiTiet"></td>
                <td>
                  <div class="fw-semibold small">{{ l.tenSanPham }}</div>
                  <div class="small text-muted">{{ l.sku }} · đã mua {{ l.soLuong }}<span v-if="l.conLai === 0"> · đã có yêu cầu</span></div>
                  <div class="small" :class="quaHan(l) ? 'text-danger' : 'text-muted'">Hạn trả: {{ d(l.hanTraHang) }}<span v-if="quaHan(l)"> (đã quá hạn)</span></div>
                </td>
                <td class="text-end small">{{ vnd(l.donGia) }}</td>
                <td><input v-model.number="chon[l.idHoaDonChiTiet].soLuong" type="number" min="1" :max="l.conLai"
                           class="form-control form-control-sm text-center" :disabled="!chon[l.idHoaDonChiTiet].chon"></td>
                <td>
                  <select v-model="chon[l.idHoaDonChiTiet].lyDo" class="form-select form-select-sm" :disabled="!chon[l.idHoaDonChiTiet].chon"
                          :data-testid="'th-ly-do-' + l.idHoaDonChiTiet">
                    <option value="">— Chọn lý do —</option>
                    <option v-for="x in LY_DO_TRA" :key="x" :value="x">{{ x }}</option>
                  </select>
                  <input v-if="chon[l.idHoaDonChiTiet].lyDo === 'Khác'" v-model="chon[l.idHoaDonChiTiet].khac" class="form-control form-control-sm mt-1"
                         maxlength="200" placeholder="Ghi rõ lý do">
                </td>
              </tr>
            </tbody>
          </table></div>
          <div class="th-bc">
            <div class="small fw-semibold mb-1">Ảnh / video sản phẩm <span class="text-danger">*</span></div>
            <div class="small text-muted mb-2">Ít nhất 1 ảnh · tối đa {{ TOI_DA_ANH }} ảnh và 1 video ≤ {{ VIDEO_TOI_DA_GIAY }} giây. Chụp rõ lỗi / tem nhãn giúp duyệt nhanh hơn.</div>
            <div class="d-flex flex-wrap gap-2">
              <div v-for="(u, i) in anh" :key="u" class="th-tep"><img :src="u" alt="Ảnh bằng chứng">
                <button type="button" class="th-xoa" aria-label="Bỏ ảnh" @click="anh.splice(i, 1)"><i class="bi bi-x"></i></button></div>
              <div v-for="(u, i) in video" :key="u" class="th-tep"><video :src="u" muted preload="metadata"></video>
                <button type="button" class="th-xoa" aria-label="Bỏ video" @click="video.splice(i, 1)"><i class="bi bi-x"></i></button></div>
              <label v-if="anh.length < TOI_DA_ANH || !video.length" class="th-them" :class="{ dis: dangTaiTep }">
                <input type="file" accept="image/jpeg,image/png,image/webp,video/mp4,video/webm,video/quicktime" multiple hidden
                       :disabled="dangTaiTep" data-testid="th-file" @change="chonTep">
                <i class="bi" :class="dangTaiTep ? 'bi-hourglass-split' : 'bi-camera'"></i><span>{{ dangTaiTep ? 'Đang tải…' : 'Thêm' }}</span>
              </label>
            </div>
          </div>
        </template>
      </template>
      <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0" data-testid="th-loi">{{ loi }}</div>
    </div>
    <template #footer>
      <button type="button" class="btn btn-outline-secondary" @click="emit('dong')">Đóng</button>
      <button v-if="hoaDon?.duocYeuCau" type="button" class="btn btn-primary" :disabled="dangGui || dangTaiTep" data-testid="th-gui" @click="gui">
        {{ dangGui ? 'Đang gửi…' : 'Gửi yêu cầu trả hàng' }}</button>
    </template>
  </AppModal>
</template>

<style scoped>
.th-bc { background:#F7F9FC; border:1px dashed #C7D7F0; border-radius:10px; padding:10px 12px; }
.th-tep { position:relative; width:72px; height:72px; border-radius:8px; overflow:hidden; border:1px solid #E4E7EC; }
.th-tep img, .th-tep video { width:100%; height:100%; object-fit:cover; }
.th-xoa { position:absolute; top:2px; right:2px; width:20px; height:20px; border-radius:50%; border:0; background:rgba(0,0,0,.6); color:#fff; font-size:12px; padding:0; }
.th-them { width:72px; height:72px; border:1px dashed #98A2B3; border-radius:8px; display:flex; flex-direction:column; align-items:center; justify-content:center; cursor:pointer; color:#475467; font-size:12px; }
.th-them.dis { opacity:.5; cursor:not-allowed; }
</style>
