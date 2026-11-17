<script setup>
// #172: trang Thêm sản phẩm (/san-pham/them) và Chi tiết sản phẩm (/san-pham/chi-tiet/:id) theo mẫu.
// Thêm: Hoàn tất lưu sản phẩm + mọi biến thể trong MỘT giao dịch (POST /san-pham-ql/kem-bien-the).
// Chi tiết: sửa thông tin + giá, thêm biến thể mới, ẩn biến thể; tồn của biến thể đã có chỉ xem — nhập thêm qua
// phiếu nhập (nút Nhập kho), để lịch sử tồn và giá vốn đúng.
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import AppModal from '../components/ui/AppModal.vue'
import ChonNhieu from '../components/ui/ChonNhieu.vue'
import ONhapTien from '../components/ui/ONhapTien.vue'
import ImagePicker from '../components/ui/ImagePicker.vue'
import { useSanPham } from '../composables/useSanPham'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { sanPhamApi } from '../api/sanPham'
import { bienTheApi } from '../api/bienThe'
import { catalogApi } from '../api/catalog'
import { uploadApi } from '../api/upload'
import { validateImageFile } from '../utils/upload'
import { vnd } from '../utils/format'
import { nhanTrangThai } from '../utils/bienThe'
import {
  THUOC_TINH_SP, taoBienThe, nhomTheoMau, apDung, loiSanPham, dtoBienTheMoi, anhCuaMau, ganAnhMau,
} from '../utils/sanPhamForm'

const route = useRoute()
const router = useRouter()
const { notify } = useToast()
const lists = useSanPham()
const { mauSacList, kichThuocList, loadAttributes } = lists

const id = computed(() => (route.params.id ? Number(route.params.id) : null))
const laSua = computed(() => id.value != null)
const dangTai = ref(false)
const dangLuu = ref(false)

const rong = () => ({ id: null, ma: '', ten: '', loaiSP: '', thuongHieu: '', chatLieu: '', kieuDang: '', coGiay: '', dayGiay: '', xuatXu: '', thoiHanBaoHanh: 12, moTa: '', anh: [] })
const form = ref(rong())
const goc = ref(null)            // bản đã lưu (chi tiết) — so sánh để biết biến thể nào đổi giá
const bienThe = ref([])          // dòng: biến thể đã lưu { id, ma, mau, size, ton, gia, trangThai } hoặc mới { moi: true, ... }
const anChon = ref([])           // id biến thể đã lưu người dùng bấm ẩn (thực hiện khi Hoàn tất)
const mauChon = ref([])
const sizeChon = ref([])

async function tai() {
  anChon.value = []
  if (!laSua.value) { form.value = rong(); goc.value = null; bienThe.value = []; mauChon.value = []; sizeChon.value = []; return }
  dangTai.value = true
  try {
    const p = await sanPhamApi.findById(id.value)
    if (!p) { notify('Không tìm thấy sản phẩm', 'warning'); router.push('/san-pham'); return }
    goc.value = p
    form.value = { ...rong(), ...JSON.parse(JSON.stringify(p)), anh: (p.anh || []).map(a => ({ url: a.url, mau: a.mau || '' })) }
    bienThe.value = (p.bienThe || []).map(v => ({ id: v.id, ma: v.ma, mau: v.mau, size: v.size, ton: v.ton, gia: Number(v.gia), trangThai: v.trangThai }))
    mauChon.value = [...new Set(bienThe.value.map(v => v.mau))]
    sizeChon.value = [...new Set(bienThe.value.map(v => v.size))]
  } catch (e) { notify(crudErrorMessage(e), 'warning') } finally { dangTai.value = false }
}
watch(id, tai, { immediate: true })

// màu / cỡ đã có biến thể lưu rồi thì không bỏ khỏi ô chọn được (ẩn biến thể ở danh sách bên dưới)
const mauKhoa = computed(() => [...new Set(bienThe.value.filter(v => v.id).map(v => v.mau))])
const sizeKhoa = computed(() => [...new Set(bienThe.value.filter(v => v.id).map(v => v.size))])
const nhom = computed(() => nhomTheoMau(bienThe.value))

function taoTuDong() {
  if (!mauChon.value.length || !sizeChon.value.length) { notify('Chọn ít nhất 1 màu sắc và 1 kích cỡ', 'warning'); return }
  const { ds, soMoi } = taoBienThe(bienThe.value, mauChon.value, sizeChon.value, { ton: 10 })
  bienThe.value = ds
  notify(soMoi ? `Đã tạo ${soMoi} biến thể` : 'Các tổ hợp này đã có đủ', soMoi ? 'success' : 'info')
}
function xoaDong(i) {
  const r = bienThe.value[i]
  if (r.id) {
    if (!confirm(`Ẩn biến thể ${r.ma}? (Khách không còn thấy; khôi phục được ở Danh sách biến thể → Biến thể bị ẩn)`)) return
    anChon.value = [...anChon.value, r.id]
  }
  bienThe.value = bienThe.value.filter((_, j) => j !== i)
}
function xoaTatCa() {
  const cu = bienThe.value.filter(r => r.id)
  if (cu.length && !confirm(`Ẩn cả ${cu.length} biến thể đã lưu của sản phẩm này?`)) return
  anChon.value = [...anChon.value, ...cu.map(r => r.id)]
  bienThe.value = []
}

// áp dụng giá / số lượng cho 1 nhóm màu (mau) hoặc tất cả (mau = null)
const apMo = ref(false)
const apMau = ref(null)
const apGt = ref({ ton: '', gia: '' })
function moApDung(mau) { apMau.value = mau; apGt.value = { ton: '', gia: '' }; apMo.value = true }
function xacNhanAp() {
  if (apGt.value.ton === '' && (apGt.value.gia === '' || apGt.value.gia == null)) { notify('Nhập số lượng hoặc đơn giá', 'warning'); return }
  if (apGt.value.ton !== '' && Number(apGt.value.ton) < 0) { notify('Số lượng không được âm', 'warning'); return }
  bienThe.value = apDung(bienThe.value, apGt.value, apMau.value)
  apMo.value = false
}

// ---- thêm nhanh thuộc tính (nút +) ----
const nhanhMo = ref(false)
const nhanh = ref({ t: null, ten: '' })
function moThemNhanh(t) { nhanh.value = { t, ten: '' }; nhanhMo.value = true }
async function luuNhanh() {
  const { t, ten } = nhanh.value
  if (!ten.trim()) { notify(`Nhập tên ${t.nhan.toLowerCase()}`, 'warning'); return }
  try {
    await catalogApi(t.api).create({ ten: ten.trim(), trangThai: true })
    await loadAttributes()
    form.value[t.truong] = ten.trim()
    nhanhMo.value = false
    notify(`Đã thêm ${t.nhan.toLowerCase()} "${ten.trim()}"`, 'success')
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
}

// ---- ảnh theo màu ----
const mauAnh = computed(() => [...new Set(bienThe.value.map(r => r.mau))])
const anhMau = ref(null)          // màu đang chọn ảnh
const thuVienMo = ref(false)
const anhChon = ref('')
const fileAnh = ref(null)
function chonThuVien(mau) { anhMau.value = mau; anhChon.value = anhCuaMau(form.value.anh, mau); thuVienMo.value = true }
watch(anhChon, url => { if (thuVienMo.value && anhMau.value && url) form.value.anh = ganAnhMau(form.value.anh, anhMau.value, url) })
function taiTuMay(mau) { anhMau.value = mau; fileAnh.value?.click() }
async function taiFile(ev) {
  const f = ev.target.files?.[0]; ev.target.value = ''
  if (!f) return
  const { ok, error } = validateImageFile(f)
  if (!ok) { notify(error, 'warning'); return }
  try { const r = await uploadApi.image(f); form.value.anh = ganAnhMau(form.value.anh, anhMau.value, r.url) }
  catch (e) { notify(crudErrorMessage(e) || 'Tải ảnh thất bại', 'warning') }
}
function boAnh(mau) { form.value.anh = ganAnhMau(form.value.anh, mau, '') }

function spDto() {
  const f = form.value
  return {
    id: f.id, ten: f.ten.trim(), loaiSP: f.loaiSP, thuongHieu: f.thuongHieu, chatLieu: f.chatLieu, kieuDang: f.kieuDang,
    coGiay: f.coGiay, dayGiay: f.dayGiay, xuatXu: f.xuatXu, moTa: f.moTa,
    thoiHanBaoHanh: f.thoiHanBaoHanh === '' || f.thoiHanBaoHanh == null ? null : Number(f.thoiHanBaoHanh),
    anh: (f.anh || []).filter(a => a.url).map(a => ({ url: a.url, mau: a.mau || null })),
  }
}

async function hoanTat() {
  const loi = loiSanPham(form.value, bienThe.value)
  if (loi) { notify(loi, 'warning'); return }
  dangLuu.value = true
  try {
    if (!laSua.value) {
      const kq = await sanPhamApi.createKemBienThe({ sanPham: spDto(), bienThe: bienThe.value.map(dtoBienTheMoi) })
      notify(`Đã thêm sản phẩm ${kq.ma} với ${bienThe.value.length} biến thể`, 'success')
      router.push('/san-pham')
      return
    }
    await sanPhamApi.update(spDto())
    // Gửi ĐỦ trường của biến thể (API sửa coi null là xóa giá nhập / ngày dự kiến), chỉ đổi giá; không gửi tồn.
    const vGoc = new Map((goc.value?.bienThe || []).map(v => [v.id, v]))
    for (const r of bienThe.value.filter(x => x.id && Number(vGoc.get(x.id)?.gia) !== Number(x.gia))) {
      const v = vGoc.get(r.id)
      await bienTheApi.update(r.id, {
        mau: v.mau, size: v.size, gia: Number(r.gia), giaNhap: v.giaNhap ?? null, tonToiThieu: v.tonToiThieu ?? 5,
        trangThai: v.trangThai, imageUrl: v.imageUrl, ngayDuKienRaMat: v.ngayDuKienRaMat || null, ngayDuKienCoHang: v.ngayDuKienCoHang || null,
      })
    }
    const moi = bienThe.value.filter(r => r.moi)
    if (moi.length) await bienTheApi.createMany(id.value, moi.map(dtoBienTheMoi))
    for (const idAn of anChon.value) await bienTheApi.remove(idAn)
    notify('Đã lưu sản phẩm', 'success')
    await tai()
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
    if (laSua.value) await tai()   // phần đã lưu được thì hiện lại đúng dữ liệu server
  } finally { dangLuu.value = false }
}
function huy() { router.push('/san-pham') }
async function anSanPham() {
  if (!confirm(`Ẩn (xóa mềm) sản phẩm ${form.value.ma}? Khôi phục được ở Danh sách sản phẩm → Danh sách bị ẩn.`)) return
  try { await sanPhamApi.remove(form.value.ma); notify('Đã ẩn sản phẩm', 'success'); router.push('/san-pham') }
  catch (e) { notify(crudErrorMessage(e), 'warning') }
}
function nhapKho(r) { router.push({ path: '/san-pham', query: { tab: 'nhapkho', spct: r.id } }) }
function xemDanhGia() { router.push({ path: '/san-pham', query: { tab: 'danhgia', dg: form.value.ten } }) }
function xemBienThe() { router.push({ path: '/san-pham', query: { tab: 'chitiet', sp: id.value } }) }
</script>

<template>
  <AppShell>
    <div class="spf">
      <div class="spf-card spf-head">
        <h5 class="m-0 fw-bold" data-testid="spf-tieu-de">{{ laSua ? `Chi tiết sản phẩm ${form.ma}` : 'Thêm sản phẩm mới' }}</h5>
        <div class="d-flex gap-2 flex-wrap">
          <template v-if="laSua">
            <button class="btn btn-sm btn-outline-secondary" @click="xemBienThe"><i class="bi bi-grid"></i> Xem trong danh sách biến thể</button>
            <button class="btn btn-sm btn-outline-secondary" @click="xemDanhGia" data-testid="spf-danh-gia"><i class="bi bi-star-half"></i> Xem đánh giá</button>
            <button class="btn btn-sm btn-outline-danger" @click="anSanPham" data-testid="spf-an"><i class="bi bi-eye-slash"></i> Ẩn sản phẩm</button>
          </template>
          <button class="btn btn-sm btn-light fw-semibold" @click="huy" data-testid="spf-quay-lai"><i class="bi bi-arrow-left"></i> Quay lại danh sách</button>
        </div>
      </div>

      <div v-if="dangTai" class="text-center text-muted py-5">Đang tải…</div>
      <template v-else>
        <!-- Thông tin cơ bản -->
        <section class="spf-card">
          <h6 class="spf-muc">Thông tin cơ bản</h6>
          <div class="spf-luoi">
            <div>
              <label class="form-label" for="spf-ten">Tên sản phẩm <span class="text-danger">*</span></label>
              <input id="spf-ten" class="form-control" v-model="form.ten" maxlength="200" placeholder="Nhập tên sản phẩm" data-testid="spf-ten">
            </div>
            <div v-for="t in THUOC_TINH_SP" :key="t.truong">
              <label class="form-label" :for="'spf-' + t.truong">{{ t.nhan }} <span class="text-danger">*</span></label>
              <div class="d-flex gap-2">
                <select :id="'spf-' + t.truong" class="form-select" v-model="form[t.truong]" :data-testid="'spf-' + t.truong">
                  <option value="">-- Chọn {{ t.nhan.toLowerCase() }} --</option>
                  <option v-for="v in new Set(lists[t.ds])" :key="v" :value="v">{{ v }}</option>
                </select>
                <button type="button" class="btn btn-outline-secondary spf-cong" :title="`Thêm ${t.nhan.toLowerCase()} mới`" :data-testid="'spf-them-' + t.truong" @click="moThemNhanh(t)"><i class="bi bi-plus-lg"></i></button>
              </div>
            </div>
            <div>
              <label class="form-label" for="spf-bh">Bảo hành (tháng)</label>
              <input id="spf-bh" type="number" min="0" class="form-control" v-model.number="form.thoiHanBaoHanh">
            </div>
          </div>
          <label class="form-label mt-3" for="spf-mo-ta">Mô tả sản phẩm</label>
          <textarea id="spf-mo-ta" class="form-control" rows="4" v-model="form.moTa" placeholder="Nhập mô tả chi tiết..."></textarea>
        </section>

        <!-- Biến thể -->
        <section class="spf-card">
          <h6 class="spf-muc">Biến thể sản phẩm</h6>
          <div class="row g-3">
            <div class="col-md-6">
              <label class="form-label">Màu sắc <span class="text-danger">*</span></label>
              <ChonNhieu v-model="mauChon" :lua-chon="mauSacList" :khoa="mauKhoa" placeholder="Tìm và chọn màu sắc" data-testid="spf-mau" />
            </div>
            <div class="col-md-6">
              <label class="form-label">Kích cỡ <span class="text-danger">*</span></label>
              <ChonNhieu v-model="sizeChon" :lua-chon="kichThuocList" :khoa="sizeKhoa" placeholder="Tìm và chọn kích cỡ" data-testid="spf-size" />
            </div>
          </div>
          <button class="btn btn-primary w-100 mt-3 fw-semibold" @click="taoTuDong" data-testid="spf-tao"><i class="bi bi-lightning-charge-fill"></i> Tạo biến thể tự động</button>

          <div v-if="bienThe.length" class="spf-ds mt-3">
            <div class="spf-ds-head">
              <span>Danh sách biến thể <small class="fw-normal opacity-75">({{ bienThe.length }})</small></span>
              <div class="d-flex gap-2">
                <button class="btn btn-sm btn-light" @click="moApDung(null)" data-testid="spf-ap-tat-ca"><i class="bi bi-lightning-charge-fill text-warning"></i> Áp dụng cho tất cả</button>
                <button class="btn btn-sm btn-light" @click="xoaTatCa" data-testid="spf-xoa-tat-ca"><i class="bi bi-trash"></i> Xóa tất cả</button>
              </div>
            </div>
            <div v-for="g in nhom" :key="g.mau" class="spf-nhom" :data-testid="'spf-nhom-' + g.mau">
              <div class="spf-nhom-head">
                <span><i class="bi bi-circle-fill spf-cham"></i> <b>{{ g.mau }}</b> <small class="text-muted">({{ g.dong.length }} kích cỡ)</small></span>
                <button class="btn btn-sm btn-primary" @click="moApDung(g.mau)"><i class="bi bi-lightning-charge-fill"></i> Áp dụng nhóm</button>
              </div>
              <table class="table table-sm align-middle mb-0 spf-bang">
                <thead><tr><th style="width:22%">Kích cỡ</th><th>Số lượng tồn</th><th>Đơn giá</th><th style="width:150px"></th></tr></thead>
                <tbody>
                  <tr v-for="{ r, i } in g.dong" :key="r.id || `${r.mau}|${r.size}`" :data-testid="'spf-dong-' + r.size">
                    <td><div class="spf-size">{{ r.size }}<small v-if="r.id" class="d-block text-muted fw-normal">{{ r.ma }} · {{ nhanTrangThai(r.trangThai) }}</small><small v-else class="d-block text-success fw-normal">Mới</small></div></td>
                    <td>
                      <input v-if="r.moi" type="number" min="0" class="form-control" v-model.number="r.ton" data-testid="spf-ton">
                      <div v-else class="input-group">
                        <input class="form-control" :value="r.ton" readonly title="Tồn chỉ thay đổi qua phiếu nhập kho / bán hàng" data-testid="spf-ton-cu">
                        <button type="button" class="btn btn-outline-primary" title="Tạo phiếu nhập cho biến thể này" @click="nhapKho(r)" data-testid="spf-nhap-kho"><i class="bi bi-box-arrow-in-down"></i> Nhập kho</button>
                      </div>
                    </td>
                    <td><ONhapTien class="form-control text-end" :class="{ 'is-invalid': !(Number(r.gia) > 0) }" v-model="r.gia" placeholder="0" data-testid="spf-gia" /></td>
                    <td class="text-end"><button type="button" class="btn btn-sm spf-x" :title="r.id ? 'Ẩn biến thể' : 'Bỏ dòng'" @click="xoaDong(i)" data-testid="spf-x"><i class="bi bi-x-lg"></i></button></td>
                  </tr>
                </tbody>
              </table>
            </div>

            <h6 class="spf-muc mt-4"><i class="bi bi-camera"></i> Ảnh theo màu sắc</h6>
            <div class="spf-anh-luoi">
              <div v-for="m in mauAnh" :key="m" class="spf-anh" :data-testid="'spf-anh-' + m">
                <div class="spf-anh-ten"><i class="bi bi-circle-fill spf-cham"></i> {{ m }}</div>
                <div class="spf-anh-o">
                  <img v-if="anhCuaMau(form.anh, m)" :src="anhCuaMau(form.anh, m)" :alt="`Ảnh màu ${m}`">
                  <span v-else class="text-muted small"><i class="bi bi-image fs-3 d-block"></i>Chưa có ảnh</span>
                </div>
                <div class="d-flex gap-1 p-2">
                  <button type="button" class="btn btn-sm btn-outline-secondary flex-fill" @click="chonThuVien(m)" title="Chọn từ thư viện ảnh"><i class="bi bi-images"></i></button>
                  <button type="button" class="btn btn-sm btn-outline-secondary flex-fill" @click="taiTuMay(m)" title="Tải ảnh từ máy"><i class="bi bi-upload"></i></button>
                  <button v-if="anhCuaMau(form.anh, m)" type="button" class="btn btn-sm btn-outline-danger" @click="boAnh(m)" title="Bỏ ảnh"><i class="bi bi-x"></i></button>
                </div>
              </div>
            </div>
            <input ref="fileAnh" type="file" accept="image/png,image/jpeg" class="d-none" @change="taiFile">
          </div>
        </section>

        <div class="spf-card spf-chan">
          <button class="btn btn-light" @click="huy" data-testid="spf-huy">Hủy</button>
          <button class="btn btn-primary fw-semibold px-4" :disabled="dangLuu" @click="hoanTat" data-testid="spf-hoan-tat">{{ dangLuu ? 'Đang lưu…' : 'Hoàn tất' }}</button>
        </div>
      </template>
    </div>

    <AppModal v-model:open="nhanhMo" :title="nhanh.t ? `Thêm ${nhanh.t.nhan.toLowerCase()} mới` : ''">
      <label class="form-label" for="spf-nhanh">Tên</label>
      <input id="spf-nhanh" class="form-control" v-model="nhanh.ten" maxlength="100" @keyup.enter="luuNhanh" data-testid="spf-nhanh-ten">
      <template #footer>
        <button class="btn btn-outline-secondary" @click="nhanhMo = false">Hủy</button>
        <button class="btn btn-primary" @click="luuNhanh" data-testid="spf-nhanh-luu">Thêm</button>
      </template>
    </AppModal>

    <AppModal v-model:open="apMo" :title="apMau ? `Áp dụng cho nhóm ${apMau}` : 'Áp dụng cho tất cả biến thể'">
      <div class="mb-3">
        <label class="form-label" for="spf-ap-ton">Số lượng tồn</label>
        <input id="spf-ap-ton" type="number" min="0" class="form-control" v-model="apGt.ton" placeholder="Bỏ trống = giữ nguyên" data-testid="spf-ap-ton">
        <small class="text-muted">Chỉ áp cho biến thể mới; biến thể đã lưu nhập thêm qua phiếu nhập.</small>
      </div>
      <label class="form-label">Đơn giá</label>
      <ONhapTien class="form-control" v-model="apGt.gia" placeholder="Bỏ trống = giữ nguyên" data-testid="spf-ap-gia" />
      <template #footer>
        <button class="btn btn-outline-secondary" @click="apMo = false">Hủy</button>
        <button class="btn btn-primary" @click="xacNhanAp" data-testid="spf-ap-ok">Áp dụng</button>
      </template>
    </AppModal>

    <ImagePicker v-model:open="thuVienMo" v-model="anhChon" />
  </AppShell>
</template>

<style scoped>
.spf { display: flex; flex-direction: column; gap: 16px; }
.spf-card { background: #fff; border: 1px solid var(--c-border); border-radius: var(--radius); padding: 18px 20px; }
.spf-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; }
.spf-muc { font-weight: 700; margin-bottom: 14px; }
.spf-luoi { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px 20px; }
.spf-luoi .form-label, .spf-card .form-label { font-size: 13.5px; margin-bottom: 4px; }
.spf-cong { width: 40px; flex-shrink: 0; }
.spf-ds { border: 1px solid var(--c-border); border-radius: 8px; overflow: hidden; }
.spf-ds-head { display: flex; justify-content: space-between; align-items: center; background: var(--c-primary); color: #fff; padding: 10px 14px; font-weight: 700; }
.spf-nhom { border-top: 1px solid var(--c-border); }
.spf-nhom-head { display: flex; justify-content: space-between; align-items: center; padding: 10px 14px; background: #F8FAFC; }
.spf-cham { font-size: 9px; vertical-align: middle; color: var(--c-primary); }
.spf-bang th { font-size: 13px; text-align: center; font-weight: 600; background: #fff; }
.spf-bang td { padding: 6px 10px; }
.spf-size { background: #F1F5F9; border-radius: 6px; text-align: center; font-weight: 700; padding: 6px; }
.spf-x { color: #DC2626; background: #FEF2F2; border: 0; width: 32px; height: 32px; }
.spf-anh-luoi { display: flex; flex-wrap: wrap; gap: 12px; padding: 0 14px 14px; }
.spf-anh { width: 180px; border: 1px solid var(--c-border); border-radius: 8px; overflow: hidden; }
.spf-anh-ten { padding: 8px 10px; font-weight: 600; font-size: 13.5px; border-bottom: 1px solid var(--c-border); }
.spf-anh-o { height: 130px; display: flex; align-items: center; justify-content: center; text-align: center; background: #FAFAFA; }
.spf-anh-o img { max-width: 100%; max-height: 100%; object-fit: contain; }
.spf-chan { display: flex; justify-content: flex-end; gap: 10px; }
@media (max-width: 992px) { .spf-luoi { grid-template-columns: 1fr; } }
</style>
