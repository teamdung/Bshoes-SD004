<script setup>
// M-20 — Khách gửi yêu cầu trả hàng / bảo hành (UC-DT-01) và xem các yêu cầu
// đã gửi cho hóa đơn đó (UC-DT-02).
// Trang công khai: khách chưa có đăng nhập (UC-TK-02) nên xác thực bằng mã hóa
// đơn + SĐT. Không dùng AppShell — tự gắn ToastHost như GioHangView.
import BrandLogo from '../components/ui/BrandLogo.vue'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref } from 'vue'
import ToastHost from '../components/ui/ToastHost.vue'
import PhieuTraHangCard from '../components/ui/PhieuTraHangCard.vue'
import { useToast } from '../composables/useToast'
import { traHangKhachApi } from '../api/traHang'
import { LOAI_PHIEU, loiTraCuu, quaHan, dungYeuCau, LY_DO_TRA, TOI_DA_ANH, VIDEO_TOI_DA_GIAY, loaiTepBangChung } from '../utils/traHang'
import { thuNhoAnh, thoiLuongVideo } from '../utils/thuNhoAnh'
import { vnd } from '../utils/format'

const { notify } = useToast()
const PHONE_KEY = 'bshoes_sdt'   // dùng chung với GioHangView

const tim = ref({ ma: '', sdt: localStorage.getItem(PHONE_KEY) || '' })
const dangTim = ref(false)
const hoaDon = ref(null)
const loaiPhieu = ref(0)
const chon = ref({})
const loi = ref('')
const dangGui = ref(false)
const phieuVuaTao = ref(null)
const daGui = ref([])     // phiếu đã gửi cho hóa đơn đang xem (UC-DT-02)
// UC-AD-52: ảnh / video bằng chứng (đường dẫn đã tải lên)
const anh = ref([])
const video = ref([])
const dangTaiTep = ref(false)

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
      // không đọc được thời lượng (NaN / Infinity) thì để server giới hạn theo dung lượng
      if (Number.isFinite(giay) && giay > VIDEO_TOI_DA_GIAY) { loi.value = `Video tối đa ${VIDEO_TOI_DA_GIAY} giây.`; continue }
    }
    dangTaiTep.value = true
    try {
      const tep = loai === 'anh' ? await thuNhoAnh(f) : f
      const kq = await traHangKhachApi.bangChung(hoaDon.value.ma, tim.value.sdt.trim(), tep)
      ;(kq.loai === 'video' ? video : anh).value.push(kq.url)
    } catch (err) {
      loi.value = err?.response?.data?.message || err?.message || 'Không tải được tệp, vui lòng thử lại.'
    } finally {
      dangTaiTep.value = false
    }
  }
}

async function traCuu() {
  loi.value = loiTraCuu(tim.value.ma, tim.value.sdt)
  if (loi.value) return
  dangTim.value = true
  try {
    hoaDon.value = await traHangKhachApi.traCuuHoaDon(tim.value.ma.trim(), tim.value.sdt.trim())
    localStorage.setItem(PHONE_KEY, tim.value.sdt.trim())
    chon.value = Object.fromEntries(hoaDon.value.dong.map(d => [d.idHoaDonChiTiet, { chon: false, soLuong: 1, lyDo: '', khac: '' }]))
    anh.value = []
    video.value = []
    phieuVuaTao.value = null
    await taiDaGui()
  } catch (e) {
    hoaDon.value = null
    daGui.value = []
    loi.value = e?.response?.data?.message || 'Không tra cứu được hóa đơn, vui lòng thử lại.'
  } finally {
    dangTim.value = false
  }
}

async function taiDaGui() {
  try {
    daGui.value = await traHangKhachApi.danhSach(hoaDon.value.ma, tim.value.sdt.trim())
  } catch {
    daGui.value = []
  }
}

async function gui() {
  const r = dungYeuCau({
    maHoaDon: hoaDon.value.ma, soDienThoai: tim.value.sdt, loaiPhieu: loaiPhieu.value,
    dong: hoaDon.value.dong, chon: chon.value, anh: anh.value, video: video.value,
  })
  if (!r.ok) { loi.value = r.message; return }
  loi.value = ''
  dangGui.value = true
  try {
    phieuVuaTao.value = await traHangKhachApi.taoPhieu(r.req)
    notify(`Đã gửi yêu cầu ${phieuVuaTao.value.ma}`, 'success')
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Gửi yêu cầu thất bại, vui lòng thử lại.'
  } finally {
    dangGui.value = false
  }
}

function lamLai() {
  hoaDon.value = null
  phieuVuaTao.value = null
  tim.value.ma = ''
}

function d(s) { return s ? String(s).slice(0, 10) : '' }
</script>

<template>
  <div class="store">
    <ToastHost />
    <header class="shop-head py-3"><div class="container d-flex align-items-center gap-4">
      <router-link to="/home" class="brand text-nowrap"><BrandLogo :size="36" /></router-link>
      <div class="flex-grow-1"></div>
      <router-link to="/home" class="btn btn-sm btn-outline-primary"><i class="bi bi-arrow-left"></i> Tiếp tục mua sắm</router-link>
    </div></header>

    <div class="container py-4" style="max-width:1000px">
      <h5 class="fw-bold mb-1">Đổi trả &amp; bảo hành</h5>
      <p class="text-muted small mb-3">Trả hàng trong 30 ngày kể từ ngày mua; bảo hành theo thời hạn của từng sản phẩm.</p>

      <!-- ===== gửi thành công ===== -->
      <div v-if="phieuVuaTao" class="sec p-4 text-center">
        <i class="bi bi-check-circle-fill" style="font-size:44px;color:#0F52BA"></i>
        <h5 class="fw-bold mt-2 mb-1">Đã gửi yêu cầu {{ phieuVuaTao.loaiPhieuText.toLowerCase() }}</h5>
        <p class="text-muted mb-1">Mã phiếu: <b style="color:#0F52BA">{{ phieuVuaTao.ma }}</b> — {{ phieuVuaTao.trangThaiText }}</p>
        <p class="text-muted small mb-3">Cửa hàng sẽ kiểm tra sản phẩm và liên hệ số {{ tim.sdt }}.</p>
        <router-link class="btn btn-cart px-4 me-2" :to="{ path: `/doi-tra/${phieuVuaTao.ma}` }">Theo dõi yêu cầu</router-link>
        <button class="btn btn-outline-secondary px-4" @click="lamLai">Gửi yêu cầu khác</button>
      </div>

      <template v-else>
        <!-- ===== bước 1: tra hóa đơn ===== -->
        <div class="sec p-3 mb-3">
          <div class="row g-2 align-items-end">
            <div class="col-sm-4">
              <label class="lbl">Mã hóa đơn</label>
              <input class="form-control form-control-sm" v-model="tim.ma" placeholder="HD12112026-1126" @keyup.enter="traCuu">
            </div>
            <div class="col-sm-4">
              <label class="lbl">Số điện thoại mua hàng</label>
              <input class="form-control form-control-sm" v-model="tim.sdt" placeholder="09xxxxxxxx" @keyup.enter="traCuu">
            </div>
            <div class="col-sm-4">
              <button class="btn btn-cart btn-sm w-100" :disabled="dangTim" @click="traCuu">
                <i class="bi bi-search"></i> {{ dangTim ? 'Đang tra...' : 'Tra cứu hóa đơn' }}
              </button>
            </div>
          </div>
          <div class="alert alert-danger py-1 px-2 small mt-2 mb-0" v-if="loi && !hoaDon">{{ loi }}</div>
        </div>

        <!-- ===== bước 2: chọn sản phẩm ===== -->
        <div v-if="hoaDon" class="sec p-3">
          <div class="d-flex flex-wrap justify-content-between mb-2">
            <div><b>{{ hoaDon.ma }}</b> · {{ hoaDon.tenKhach }} · mua ngày {{ d(hoaDon.ngayMua) }}</div>
          </div>

          <div v-if="!hoaDon.duocYeuCau" class="alert alert-warning py-2 small mb-0">{{ hoaDon.lyDoKhongDuoc }}</div>

          <template v-else>
            <div class="mb-3">
              <label class="lbl d-block">Loại yêu cầu</label>
              <div class="btn-group btn-group-sm">
                <button v-for="l in LOAI_PHIEU" :key="l.value" type="button" class="btn"
                        :class="loaiPhieu === l.value ? 'btn-primary' : 'btn-outline-secondary'"
                        @click="loaiPhieu = l.value">{{ l.label }}</button>
              </div>
            </div>

            <table class="table align-middle mb-2">
              <thead><tr class="small text-muted">
                <th style="width:36px"></th><th>Sản phẩm</th><th class="text-end">Đơn giá</th>
                <th class="text-center" style="width:110px">Số lượng</th><th>Lý do</th>
              </tr></thead>
              <tbody>
                <tr v-for="l in hoaDon.dong" :key="l.idHoaDonChiTiet" :class="{ 'text-muted': l.conLai === 0 }">
                  <td><input type="checkbox" class="form-check-input" v-model="chon[l.idHoaDonChiTiet].chon"
                             :disabled="l.conLai === 0 || (loaiPhieu === 0 && quaHan(l, 0))" :aria-label="`Chọn ${l.tenSanPham}`"></td>
                  <td>
                    <div class="fw-semibold" style="font-size:13.5px">{{ l.tenSanPham }}</div>
                    <div class="small text-muted">{{ l.sku }} · đã mua {{ l.soLuong }}
                      <span v-if="l.conLai === 0"> · đã có yêu cầu</span>
                    </div>
                    <div class="small" :class="quaHan(l, loaiPhieu) ? 'text-danger' : 'text-muted'">
                      Hạn {{ loaiPhieu === 1 ? 'bảo hành' : 'trả hàng' }}: {{ d(loaiPhieu === 1 ? l.hanBaoHanh : l.hanTraHang) }}
                      <span v-if="quaHan(l, loaiPhieu)">{{ loaiPhieu === 0 ? '(đã quá hạn — không gửi được yêu cầu trả hàng)' : '(đã quá hạn — cửa hàng sẽ xem xét)' }}</span>
                    </div>
                  </td>
                  <td class="text-end">{{ vnd(l.donGia) }}</td>
                  <td>
                    <input type="number" min="1" :max="l.conLai" class="form-control form-control-sm text-center"
                           v-model.number="chon[l.idHoaDonChiTiet].soLuong" :disabled="!chon[l.idHoaDonChiTiet].chon">
                  </td>
                  <td>
                    <template v-if="loaiPhieu === 0">
                      <select class="form-select form-select-sm" v-model="chon[l.idHoaDonChiTiet].lyDo"
                              :disabled="!chon[l.idHoaDonChiTiet].chon" :aria-label="`Lý do trả ${l.tenSanPham}`">
                        <option value="">— Chọn lý do —</option>
                        <option v-for="x in LY_DO_TRA" :key="x" :value="x">{{ x }}</option>
                      </select>
                      <input v-if="chon[l.idHoaDonChiTiet].lyDo === 'Khác'" class="form-control form-control-sm mt-1" maxlength="200"
                             placeholder="Ghi rõ lý do" v-model="chon[l.idHoaDonChiTiet].khac" :aria-label="`Lý do khác cho ${l.tenSanPham}`">
                    </template>
                    <input v-else class="form-control form-control-sm" maxlength="255" placeholder="Bong keo, hở đế..."
                           v-model="chon[l.idHoaDonChiTiet].lyDo" :disabled="!chon[l.idHoaDonChiTiet].chon">
                  </td>
                </tr>
              </tbody>
            </table>

            <!-- UC-AD-52: ảnh / video bằng chứng -->
            <div class="bc mb-3">
              <label class="lbl d-block">Ảnh / video sản phẩm <span v-if="loaiPhieu === 0" class="text-danger">*</span></label>
              <div class="small text-muted mb-2">
                {{ loaiPhieu === 0 ? 'Bắt buộc ít nhất 1 ảnh' : 'Không bắt buộc' }} · tối đa {{ TOI_DA_ANH }} ảnh (JPG, PNG, WebP) và 1 video ngắn
                (MP4 / WebM / MOV, ≤ {{ VIDEO_TOI_DA_GIAY }} giây, ≤ 15MB). Chụp rõ lỗi / tem nhãn giúp cửa hàng duyệt nhanh hơn.
              </div>
              <div class="d-flex flex-wrap gap-2">
                <div v-for="(u, i) in anh" :key="u" class="bc-tep">
                  <img :src="u" alt="Ảnh bằng chứng">
                  <button type="button" class="bc-xoa" aria-label="Bỏ ảnh" @click="anh.splice(i, 1)"><i class="bi bi-x"></i></button>
                </div>
                <div v-for="(u, i) in video" :key="u" class="bc-tep">
                  <video :src="u" muted preload="metadata"></video>
                  <span class="bc-nhan"><i class="bi bi-play-fill"></i></span>
                  <button type="button" class="bc-xoa" aria-label="Bỏ video" @click="video.splice(i, 1)"><i class="bi bi-x"></i></button>
                </div>
                <label v-if="anh.length < TOI_DA_ANH || !video.length" class="bc-them" :class="{ dis: dangTaiTep }">
                  <input type="file" accept="image/jpeg,image/png,image/webp,video/mp4,video/webm,video/quicktime" multiple hidden
                         :disabled="dangTaiTep" @change="chonTep" data-testid="bc-file">
                  <i class="bi" :class="dangTaiTep ? 'bi-hourglass-split' : 'bi-camera'"></i>
                  <span>{{ dangTaiTep ? 'Đang tải…' : 'Thêm' }}</span>
                </label>
              </div>
            </div>

            <div class="alert alert-danger py-1 px-2 small" v-if="loi">{{ loi }}</div>
            <div class="text-end">
              <button class="btn btn-cart px-4" :disabled="dangGui || dangTaiTep" @click="gui">
                <i class="bi bi-send"></i> {{ dangGui ? 'Đang gửi...' : 'Gửi yêu cầu' }}
              </button>
            </div>
          </template>
        </div>

        <!-- ===== yêu cầu đã gửi cho hóa đơn này (UC-DT-02) ===== -->
        <div v-if="hoaDon && daGui.length" class="sec p-3 mt-3">
          <h6 class="fw-bold mb-2">Yêu cầu đã gửi cho {{ hoaDon.ma }}</h6>
          <div class="d-grid gap-2">
            <PhieuTraHangCard v-for="p in daGui" :key="p.id" :phieu="p" />
          </div>
        </div>
      </template>
    </div>
    <StoreFooter />
  </div>
</template>

<style scoped>
.store { background: var(--bg-store); min-height:100vh; }
.store a { text-decoration:none; }
.shop-head { background:#fff; border-bottom:1px solid #e5e9ef; }
.brand { color:#0F52BA; font-weight:800; font-size:24px; }
.sec { background:rgba(255,255,255,.86); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); border-radius:12px; box-shadow:0 1px 2px rgba(16,24,40,.06); }
.lbl { font-size:12px; font-weight:600; color:#6b7280; margin-bottom:2px; }
.btn-cart { background:#0F52BA; color:#fff; border-radius:8px; font-size:13px; font-weight:600; }
.btn-cart:hover { background:#0C4399; color:#fff; }
.btn-cart:disabled { background:#8FAEDF; }
.bc-tep { position:relative; width:80px; height:80px; border-radius:8px; overflow:hidden; border:1px solid #e5e9ef; background:#000; }
.bc-tep img, .bc-tep video { width:100%; height:100%; object-fit:cover; }
.bc-nhan { position:absolute; inset:0; display:flex; align-items:center; justify-content:center; color:#fff; font-size:26px; pointer-events:none; }
.bc-xoa { position:absolute; top:2px; right:2px; border:none; border-radius:50%; width:20px; height:20px; padding:0; line-height:1; background:rgba(0,0,0,.55); color:#fff; }
.bc-them { width:80px; height:80px; border:1px dashed #0F52BA; border-radius:8px; display:flex; flex-direction:column; align-items:center; justify-content:center; color:#0F52BA; cursor:pointer; font-size:12px; }
.bc-them .bi { font-size:22px; }
.bc-them.dis { opacity:.5; cursor:wait; }
</style>
