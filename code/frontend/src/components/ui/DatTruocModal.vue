<script setup>
// Modal đặt trước, dùng chung cho trang chủ và trang chi tiết sản phẩm. Chỉ mở khi khách
// đã đăng nhập (UC-AD-31) — trang gọi canDangNhap() trước.
// Truyền vào biến thể được đặt trước: { id, ten, gia, img, mauSize, ngayDuKienCoHang }.
// id = id_san_pham_chi_tiet — server chỉ cho đăng ký khi biến thể ở trạng thái
// Đặt trước hoặc tồn = 0 (xem utils/bienThe.choPhepDatTruoc).
// Phải cọc tối thiểu 15% giá trị (utils/datTruoc.tienCocToiThieu, server kiểm tra lại).
import ONhapTien from './ONhapTien.vue'
import { ref, computed, watch, onBeforeUnmount } from 'vue'
import { BrowserQRCodeSvgWriter } from '@zxing/browser'
import { gioHangApi } from '../../api/gioHang'
import { datTruocApi } from '../../api/datTruoc'
import { authApi } from '../../api/auth'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { vnd } from '../../utils/format'
import { ngayVN } from '../../utils/bienThe'
import { tienCocToiThieu } from '../../utils/datTruoc'
import { vietQrUrl, linkQrGiaLap } from '../../utils/thanhToan'

const props = defineProps({
  product: { type: Object, default: null },   // null = đóng
})
const emit = defineEmits(['close', 'done'])
const { getToken, hetPhien } = useCustomerAuth()

const form = ref(blank())
const waiting = ref(0)
const saving = ref(false)
const done = ref(null)
const error = ref('')

// #276: QR mô phỏng trả cọc (như đơn online): quét bằng điện thoại → Đã nhận cọc; khung tự hỏi lại trạng thái
const cauHinhGiaLap = ref(null)
gioHangApi.qrGiaLapCauHinh().then(c => { cauHinhGiaLap.value = c }).catch(() => { cauHinhGiaLap.value = null })
const linkCoc = computed(() => linkQrGiaLap(done.value, cauHinhGiaLap.value))
const svgCoc = computed(() => (linkCoc.value ? new BrowserQRCodeSvgWriter().write(linkCoc.value, 220, 220).outerHTML : ''))
const daNhanCoc = ref(false)
let hoiCoc = null
function dungHoiCoc() { clearInterval(hoiCoc); hoiCoc = null }
watch(done, (d) => {
  dungHoiCoc(); daNhanCoc.value = false
  if (!d?.qrGiaLap) return
  hoiCoc = setInterval(async () => {
    try {
      const t = await gioHangApi.qrGiaLapXem(d.qrGiaLap)
      if (t.trangThai === 'da-tra') { daNhanCoc.value = true; dungHoiCoc() }
    } catch { /* lần sau hỏi lại */ }
  }, 4000)
})
onBeforeUnmount(dungHoiCoc)

function blank() {
  return { tenKhachHang: '', soDienThoai: '', email: '', soLuong: 1, tienCoc: 0, diaChi: '', ghiChu: '' }
}

const tongTien = computed(() => (Number(props.product?.gia) || 0) * Math.max(1, Number(form.value.soLuong) || 1))
const cocToiThieu = computed(() => tienCocToiThieu(props.product?.gia, form.value.soLuong))
const conLai = computed(() => Math.max(0, tongTien.value - (Number(form.value.tienCoc) || 0)))
// Đổi số lượng thì cọc tự nâng lên mức tối thiểu mới (không tự hạ nếu khách muốn cọc nhiều).
watch(cocToiThieu, (m) => { if ((Number(form.value.tienCoc) || 0) < m) form.value.tienCoc = m })

// Mở modal cho SP nào thì điền sẵn hồ sơ khách và nạp số người đang chờ của đúng SP đó.
watch(() => props.product, async (p) => {
  done.value = null
  error.value = ''
  waiting.value = 0
  form.value = blank()
  if (!p) return
  form.value.tienCoc = cocToiThieu.value
  try {
    const hs = await authApi.khachMe(getToken())
    form.value.tenKhachHang = hs?.ten || ''
    form.value.soDienThoai = hs?.sdt || ''
    form.value.email = hs?.email || ''
  } catch (e) { /* để khách tự nhập */ }
  try {
    const r = await datTruocApi.demChoHang(p.id)
    waiting.value = r?.choHang ?? 0
  } catch (e) { /* backend offline — để 0 */ }
}, { immediate: true })

async function submit() {
  error.value = ''
  if (!form.value.tenKhachHang.trim()) { error.value = 'Vui lòng nhập họ tên.'; return }
  if (!/^0\d{8,10}$/.test(form.value.soDienThoai.trim())) { error.value = 'Số điện thoại không hợp lệ.'; return }
  if ((Number(form.value.tienCoc) || 0) < cocToiThieu.value) {
    error.value = `Tiền cọc tối thiểu là ${vnd(cocToiThieu.value)} (15% giá trị).`; return
  }
  if (Number(form.value.tienCoc) > tongTien.value) { error.value = 'Tiền cọc không được lớn hơn tổng tiền.'; return }
  saving.value = true
  try {
    const d = await datTruocApi.dangKy({ idSanPhamChiTiet: props.product.id, ...form.value }, getToken())
    done.value = d
    emit('done', d)
  } catch (e) {
    if (e?.response?.status === 401) { hetPhien(); error.value = 'Phiên đăng nhập đã hết, vui lòng đăng nhập lại.' }
    else error.value = e?.response?.data?.message || 'Đặt trước thất bại, vui lòng thử lại.'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div v-if="product" class="pre-back" @click.self="emit('close')">
    <div class="pre-modal">
      <div class="pre-head">
        <div><i class="bi bi-bookmark-star"></i> Đặt trước sản phẩm</div>
        <button class="btn-x" @click="emit('close')"><i class="bi bi-x-lg"></i></button>
      </div>

      <!-- xong: chuyển khoản tiền cọc -->
      <div v-if="done" class="pre-body text-center py-3">
        <i class="bi bi-check-circle-fill" style="font-size:40px;color:#0F52BA"></i>
        <h5 class="fw-bold mt-2 mb-1">Đã giữ chỗ cho bạn!</h5>
        <p class="text-muted mb-2">Mã phiếu: <span class="fw-bold" style="color:#0F52BA">{{ done.ma }}</span></p>
        <div v-if="daNhanCoc" class="alert alert-success py-2 mb-2" data-testid="dt-da-nhan-coc">
          <i class="bi bi-check-circle-fill"></i> Đã nhận tiền cọc <b>{{ vnd(done.tienCoc) }}</b> — cửa hàng giữ hàng cho bạn.
        </div>
        <template v-else>
          <div class="pre-step text-start mb-2">
            <b>Bước cuối:</b> chuyển khoản <b>{{ vnd(done.tienCoc) }}</b> tiền cọc, nội dung <b>{{ done.ma }}</b>.
          </div>
          <!-- #276: QR mô phỏng — quét bằng điện thoại (cùng Wi-Fi) là trả cọc xong -->
          <template v-if="svgCoc">
            <div class="pre-qr-sim mb-1" v-html="svgCoc" data-testid="dt-qr-coc"></div>
            <div class="small text-muted mb-2"><i class="bi bi-phone"></i> Quét bằng camera điện thoại để thanh toán cọc — khung này tự cập nhật.</div>
          </template>
          <img v-else :src="vietQrUrl(done.tienCoc, done.ma)" alt="Mã QR chuyển khoản tiền cọc" class="pre-qr mb-2">
        </template>
        <p class="text-muted small mb-3">
          Cửa hàng xác nhận khi nhận được tiền cọc. Khi hàng về, BShoes gọi số <b>{{ done.soDienThoai }}</b>
          <span v-if="done.ngayDuKien">(dự kiến {{ ngayVN(done.ngayDuKien) }})</span>
          và giao hàng — bạn trả nốt <b>{{ vnd((done.tongTien || 0) - (done.tienCoc || 0)) }}</b> khi nhận.
        </p>
        <button class="btn btn-pre-ok px-4" @click="emit('close')">Xong</button>
      </div>

      <!-- form -->
      <div v-else class="pre-body">
        <div class="pre-prod mb-3">
          <img :src="product.img" :alt="product.ten">
          <div>
            <div class="fw-semibold" style="font-size:14px">{{ product.ten }}</div>
            <div class="text-muted small" v-if="product.mauSize">{{ product.mauSize }}</div>
            <div class="pre-price mt-1">{{ vnd(product.gia) }}</div>
          </div>
        </div>
        <div class="pre-note mb-3">
          <i class="bi bi-info-circle"></i>
          Sản phẩm chưa mở bán. Đặt cọc <b>tối thiểu 15%</b> để giữ hàng, phần còn lại trả khi nhận hàng.
          <div v-if="product.ngayDuKienCoHang" class="mt-1">Dự kiến có hàng: <b>{{ ngayVN(product.ngayDuKienCoHang) }}</b></div>
          <div v-if="waiting > 0" class="mt-1">Hiện có <b>{{ waiting }}</b> khách đang chờ mẫu này.</div>
        </div>

        <div class="row g-2">
          <div class="col-12">
            <label class="lbl">Họ và tên <span class="text-danger">*</span></label>
            <input class="form-control form-control-sm" v-model="form.tenKhachHang" placeholder="Nguyễn Văn A">
          </div>
          <div class="col-7">
            <label class="lbl">Số điện thoại <span class="text-danger">*</span></label>
            <input class="form-control form-control-sm" v-model="form.soDienThoai" placeholder="09xxxxxxxx">
          </div>
          <div class="col-5">
            <label class="lbl">Số lượng</label>
            <input type="number" min="1" class="form-control form-control-sm" v-model.number="form.soLuong">
          </div>
          <div class="col-12">
            <label class="lbl">Email (tuỳ chọn)</label>
            <input class="form-control form-control-sm" v-model="form.email" placeholder="email@example.com">
          </div>
          <div class="col-12">
            <label class="lbl">Địa chỉ giao hàng (bỏ trống nếu nhận tại cửa hàng)</label>
            <input class="form-control form-control-sm" v-model="form.diaChi" placeholder="Số nhà, đường, phường, tỉnh">
          </div>
          <div class="col-12">
            <div class="pre-money">
              <div class="d-flex justify-content-between"><span>Tổng tiền</span><b>{{ vnd(tongTien) }}</b></div>
              <label class="lbl mt-2">Tiền cọc (tối thiểu {{ vnd(cocToiThieu) }}) <span class="text-danger">*</span></label>
              <ONhapTien class="form-control form-control-sm" v-model="form.tienCoc" />
              <div class="d-flex justify-content-between small text-muted mt-1">
                <span>Trả khi nhận hàng</span><span>{{ vnd(conLai) }}</span>
              </div>
            </div>
          </div>
          <div class="col-12">
            <label class="lbl">Ghi chú</label>
            <textarea rows="2" class="form-control form-control-sm" v-model="form.ghiChu"
                      placeholder="Ví dụ: cần đúng size 42, gọi sau 18h..."></textarea>
          </div>
        </div>

        <div class="alert alert-danger py-1 px-2 small mt-2 mb-0" v-if="error">{{ error }}</div>

        <div class="d-flex gap-2 mt-3">
          <button class="btn btn-outline-secondary flex-shrink-0" @click="emit('close')">Huỷ</button>
          <button class="btn btn-pre-ok flex-fill" :disabled="saving" @click="submit">
            <i class="bi bi-bookmark-check"></i> {{ saving ? 'Đang gửi...' : `Đặt trước – cọc ${vnd(form.tienCoc)}` }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.pre-back { position: fixed; inset: 0; background: rgba(15,28,23,.55); display: flex; align-items: center; justify-content: center; z-index: 1080; padding: 16px; }
.pre-modal { background: #fff; border-radius: 14px; width: 100%; max-width: 440px; max-height: 92vh; overflow: auto; box-shadow: 0 18px 48px rgba(0,0,0,.28); }
.pre-head { background: #0F52BA; color: #fff; padding: 12px 16px; font-weight: 700; display: flex; justify-content: space-between; align-items: center; border-radius: 14px 14px 0 0; }
.pre-head .btn-x { background: none; border: 0; color: #fff; opacity: .85; }
.pre-body { padding: 16px; }
.pre-prod { display: flex; gap: 12px; align-items: center; background: #f7f9fb; border-radius: 10px; padding: 10px; }
.pre-prod img { width: 72px; height: 72px; object-fit: contain; flex-shrink: 0; }
.pre-price { color: #0F52BA; font-weight: 800; font-size: 15px; }
.pre-note { background: #FFF4E0; color: #7a5b00; font-size: 12.5px; border-radius: 8px; padding: 8px 10px; }
.pre-money { background: #f7f9fb; border: 1px solid #e5e9ef; border-radius: 8px; padding: 10px; font-size: 13px; }
.pre-step { background: #E8F0FC; color: #0B5E3F; font-size: 13px; border-radius: 8px; padding: 8px 10px; }
.pre-qr { width: 220px; max-width: 100%; border-radius: 8px; border: 1px solid #e5e9ef; }
.pre-qr-sim { display: inline-block; padding: 8px; border-radius: 8px; border: 1px solid #e5e9ef; background: #fff; }
.lbl { font-size: 12px; font-weight: 600; color: #6b7280; margin-bottom: 2px; }
.btn-pre-ok { background: #0F52BA; color: #fff; border-radius: 8px; font-size: 13px; font-weight: 600; }
.btn-pre-ok:hover { background: #0C4399; color: #fff; }
.btn-pre-ok:disabled { background: #8FAEDF; }
</style>
