<script setup>
// Bảng "Thanh toán" bên phải màn bán tại quầy (UC-AD-32): khách hàng, giao hàng tận nơi, mã giảm giá,
// điểm thưởng (UC-AD-60), phí ship, hình thức, tiền khách đưa. Các thao tác chốt đơn do màn cha xử lý.
import ONhapTien from '../ui/ONhapTien.vue'
import { ref } from 'vue'
import AppSelect from '../ui/AppSelect.vue'
import { vnd } from '../../utils/format'
import { moTaNgayGiao } from '../../utils/phiShip'
import { tenDon, nhanNutThanhToan } from '../../utils/banTaiQuay'
import MaGiamGiaQuay from './MaGiamGiaQuay.vue'
import ChonHangVanChuyen from './ChonHangVanChuyen.vue'
import ChonDiaChi from '../ui/ChonDiaChi.vue'
import CanhBaoBoom from '../ui/CanhBaoBoom.vue'

const props = defineProps({
  // trạng thái của useHoaDon() gói reactive: pos.active, pos.tamTinh, pos.phaiTra, …
  pos: { type: Object, required: true },
  vuaTao: { type: Object, default: null },     // kết quả lần tạo gần nhất { text, link, linkText }
  paying: { type: Boolean, default: false },
})
const emit = defineEmits(['xuat-json', 'nhap-json', 'tim-hoi-vien', 'them-khach', 'tao-hoa-don', 'in-tam-tinh', 'huy'])

// Bật "Giao hàng tận nơi": người nhận / SĐT mặc định lấy của khách đã chọn (nếu có).
function batGiaoHang(on) {
  const a = props.pos.active
  a.giaoHang = on
  if (on) {
    if (!a.nguoiNhan && a.idKhachHang) a.nguoiNhan = a.khachHang
    if (!a.sdtNhan && a.sdt) a.sdtNhan = a.sdt
  }
}

// Xuất / nhập JSON là việc kỹ thuật — gom vào menu "⋯".
const showMenu = ref(false)
</script>

<template>
  <!-- ================= RIGHT COLUMN: một bảng Thanh toán (UC-AD-32) ================= -->
  <div class="pos-right">
    <div class="pos-panel-green">
      <div class="d-flex align-items-center">
        <h5 class="green-title mb-0">Thanh toán <span class="small fw-normal">· {{ tenDon(pos.active) }}</span></h5>
        <div class="ms-auto position-relative">
          <button class="btn btn-sm btn-white px-2" title="Khác" aria-label="Chức năng khác" @click="showMenu = !showMenu">⋯</button>
          <div v-if="showMenu" class="pos-menu" @click="showMenu = false">
            <button class="dropdown-item" @click="emit('xuat-json')">Xuất JSON sản phẩm</button>
            <button class="dropdown-item" @click="emit('nhap-json')">Nhập sản phẩm từ JSON</button>
          </div>
        </div>
      </div>

      <!-- Khách: SĐT → tra cứu / thêm mới; để trống = khách lẻ -->
      <h6 class="green-sub">Khách hàng</h6>
      <!-- #166 UC-MH-04: khách / SĐT nhận đã boom hàng -->
      <CanhBaoBoom :id-khach-hang="pos.active.idKhachHang || null" :so-dien-thoai="pos.active.giaoHang ? pos.active.sdtNhan : pos.active.sdt" />
      <div class="green-box">
        <div v-if="pos.active.idKhachHang" class="d-flex align-items-center gap-2">
          <i class="bi bi-person-check"></i>
          <span class="fw-semibold">{{ pos.active.khachHang }}</span>
          <span class="small">{{ pos.active.sdt }}</span>
          <button class="btn btn-sm btn-white ms-auto py-0" title="Bỏ khách, bán cho khách lẻ" @click="pos.chonKhachVangLai()">Bỏ</button>
        </div>
        <template v-else>
          <div class="input-group input-group-sm mb-1">
            <input class="form-control" v-model="pos.active.memberCode" placeholder="SĐT khách (để trống = khách lẻ)" data-enter-rieng @keyup.enter="emit('tim-hoi-vien')" />
            <button class="btn btn-white" @click="emit('tim-hoi-vien')">Tra cứu</button>
            <button class="btn btn-white" @click="emit('them-khach')" title="Thêm khách hàng mới"><i class="bi bi-person-plus"></i></button>
          </div>
          <div class="green-note mb-0">Khách lẻ</div>
        </template>
      </div>

      <label class="form-check green-check">
        <input class="form-check-input" type="checkbox" :checked="pos.active.giaoHang" @change="batGiaoHang($event.target.checked)">
        <span class="form-check-label">Giao hàng tận nơi</span>
      </label>

      <dl class="green-fields">
        <template v-if="pos.active.giaoHang">
          <div class="gf"><dt>Người nhận</dt><dd><input class="form-control form-control-sm" v-model="pos.active.nguoiNhan" placeholder="Tên người nhận"></dd></div>
          <div class="gf"><dt>SĐT nhận</dt><dd><input class="form-control form-control-sm" v-model="pos.active.sdtNhan" placeholder="09xxxxxxxx"></dd></div>
          <!-- UC-AD-91: giao toàn quốc — địa chỉ theo tỉnh / phường, phí từ hãng vận chuyển -->
          <div class="gf gf-mgg dia-chi-giao"><dt>Địa chỉ giao</dt><dd>
            <ChonDiaChi id-prefix="pos-gh" size="sm" v-model:ma-tinh="pos.active.maTinh" v-model:ma-phuong="pos.active.maPhuong"
                        @doi="d => { pos.active.tenTinh = d.tinh; pos.active.tenPhuong = d.phuong }" />
            <input class="form-control form-control-sm mt-2" v-model="pos.active.duongGiao" placeholder="Số nhà, tên đường" aria-label="Số nhà, tên đường">
          </dd></div>
          <div class="gf gf-mgg"><dt>Hãng vận chuyển</dt><dd>
            <ChonHangVanChuyen v-model="pos.active.hangVC" :ds="pos.dsHangVC" :dang-tai="pos.dangBaoGiaVC" :loi="pos.loiBaoGiaVC" />
          </dd></div>
          <div class="gf gf-note"><dt>Ghi chú</dt><dd><textarea class="form-control form-control-sm" rows="2" v-model="pos.active.ghiChu"></textarea></dd></div>
        </template>
        <div class="gf"><dt>Tổng tiền hàng</dt><dd class="val">{{ vnd(pos.tamTinh) }}</dd></div>
        <!-- UC-AD-90: mã giảm giá như giỏ hàng online (gõ mã, danh sách, mã tốt nhất, gợi ý mua thêm) -->
        <div class="gf gf-mgg"><dt>Mã giảm giá</dt><dd><MaGiamGiaQuay :pos="pos" /></dd></div>
        <div v-if="pos.giamGia > 0" class="gf"><dt>Giảm giá</dt><dd class="val text-danger">−{{ vnd(pos.giamGia) }}</dd></div>
        <!-- UC-AD-60: khách đã chọn có điểm thì cho dùng (tối đa 50% tiền hàng sau voucher) -->
        <div v-if="pos.active.idKhachHang && pos.diemKhach" class="gf diem-pos"><dt>Dùng điểm</dt><dd>
          <div class="input-group input-group-sm">
            <input id="pos-diem" type="number" min="0" :max="pos.toiDaDiem" class="form-control text-end" v-model.number="pos.active.diemSuDung"
                   :disabled="!pos.toiDaDiem" placeholder="0" aria-label="Số điểm dùng">
            <button type="button" class="btn btn-outline-primary" :disabled="!pos.toiDaDiem" @click="pos.active.diemSuDung = pos.toiDaDiem">Tối đa</button>
          </div>
          <div class="small text-muted fw-normal">Có {{ pos.diemKhach.diem }} điểm · hạng {{ pos.diemKhach.tenHang }} · dùng tối đa {{ pos.toiDaDiem }}
            <span v-if="pos.tienDiem" class="text-danger">· −{{ vnd(pos.tienDiem) }}</span></div>
        </dd></div>
        <div v-if="pos.active.giaoHang" class="gf phi-ship"><dt>Phí vận chuyển</dt><dd class="val">{{ pos.baoGiaShip ? vnd(pos.phiShip) : 'Chọn địa chỉ & hãng' }}
          <div v-if="pos.baoGiaShip" class="small text-muted fw-normal">{{ pos.baoGiaShip.tenVung }} · giao {{ moTaNgayGiao(pos.baoGiaShip.ngayGiaoDuKien) }}</div></dd></div>
        <div class="gf"><dt>Thành tiền</dt><dd class="val strong">{{ vnd(pos.phaiTra) }}</dd></div>
        <div class="gf"><dt>Hình thức</dt><dd><AppSelect v-model="pos.active.hinhThuc" :options="pos.hinhThucOptions" /></dd></div>
        <div class="gf"><dt>{{ pos.active.giaoHang ? 'Khách trả trước' : 'Khách đưa' }}</dt><dd>
          <ONhapTien class="form-control form-control-sm text-end" v-model="pos.active.khachDua"
                 :placeholder="!pos.active.giaoHang && pos.active.hinhThuc === 'Tiền mặt' ? 'Trống = khách đưa đủ' : '0'" />
        </dd></div>
        <div v-if="pos.active.giaoHang" class="gf"><dt>Thu khi giao (COD)</dt><dd class="val">{{ vnd(Math.max(0, pos.phaiTra - (Number(pos.active.khachDua) || 0))) }}</dd></div>
        <div v-else class="gf"><dt>Tiền thừa</dt><dd class="val">{{ vnd(pos.tienThua) }}</dd></div>
      </dl>

      <div v-if="vuaTao" class="green-done" role="status">
        <i class="bi bi-check-circle-fill"></i> {{ vuaTao.text }}
        <router-link :to="vuaTao.link" class="ms-1">{{ vuaTao.linkText }} →</router-link>
      </div>

      <div class="green-actions">
        <button class="btn btn-primary w-100 btn-lg" :disabled="pos.gio.length === 0 || paying" @click="emit('tao-hoa-don')">
          <i class="bi bi-cash-coin"></i> {{ paying ? 'Đang thanh toán...' : nhanNutThanhToan(pos.active.hinhThuc) }}
        </button>
        <div class="d-flex gap-2">
          <button class="btn btn-white flex-fill" :disabled="pos.gio.length === 0" @click="emit('in-tam-tinh')">Phiếu tạm tính</button>
          <button class="btn btn-outline-danger flex-fill" @click="emit('huy')">Hủy đơn</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.pos-right { position: sticky; top: 16px; }
.pos-panel-green {
  background: var(--c-primary);
  border-radius: var(--radius);
  padding: 14px;
  color: #fff;
}
.green-title { font-weight: 700; margin: 2px 0 10px; }
.green-sub { font-weight: 600; margin: 12px 0 8px; opacity: .95; }
.green-box { background: rgba(255,255,255,.12); border-radius: var(--radius-sm); padding: 10px; }

/* Actions inside the green panel: white on green. `btn-primary` here was the same
   green as the panel behind it, so "Thêm khách hàng mới" / "Khách vãng lai" /
   "Nhập sdt" read as flat text with no visible button edge. */
.btn-white {
  background: #fff;
  color: var(--c-primary);
  border-color: #fff;
  font-weight: 600;
}
.btn-white:hover:not(:disabled) { background: #f0f0f0; color: var(--c-primary); }
.btn-white:focus-visible { outline: 2px solid #fff; outline-offset: 2px; }
/* inside an input-group both the field and the button are white — keep a visible seam */
.green-box .input-group .btn-white { border-left: 1px solid var(--c-border); }

.green-note { font-size: 12.5px; opacity: .9; padding: 8px 10px; background: rgba(255,255,255,.12); border-radius: var(--radius-sm); }

/* ---- UC-AD-32: ô tích giao hàng, dòng kết quả, menu ⋯ ---- */
.green-check { display: flex; align-items: center; gap: 8px; margin: 12px 0 8px; font-weight: 600; cursor: pointer; }
.green-check .form-check-input { margin: 0; width: 18px; height: 18px; border: 2px solid #fff; cursor: pointer; }
.green-done { margin-top: 12px; padding: 8px 10px; border-radius: var(--radius-sm); background: #fff; color: var(--c-primary); font-weight: 600; font-size: 13px; }
.green-done a { color: var(--c-primary); }
.pos-menu {
  position: absolute; right: 0; top: 110%; z-index: 20; min-width: 210px;
  background: #fff; border-radius: var(--radius-sm); box-shadow: 0 6px 20px rgba(0,0,0,.15); padding: 4px 0;
}
.pos-menu .dropdown-item { font-size: 13px; padding: 6px 12px; }

.green-fields { display: flex; flex-direction: column; gap: 6px; margin: 0; }
.gf { display: grid; grid-template-columns: 130px 1fr; align-items: center; gap: 8px; }
.gf dt { font-weight: 500; font-size: 13px; opacity: .95; }
.gf dd { margin: 0; }
.gf .val { background: #fff; color: var(--c-text); border-radius: var(--radius-sm); padding: 4px 8px; text-align: right; font-weight: 600; }
.gf .val.strong { color: var(--c-primary); }
.gf-note { grid-template-columns: 130px 1fr; align-items: start; }
.gf-mgg { grid-template-columns: 1fr; gap: 4px; }
.dia-chi-giao :deep(.form-label) { color: #fff; opacity: .9; }

.green-actions { display: flex; flex-direction: column; gap: 8px; margin-top: 14px; }
.green-actions .btn-primary { background: #fff; color: var(--c-primary); border-color: #fff; font-weight: 600; }
.green-actions .btn-primary:hover:not(:disabled) { background: #f0f0f0; }
.green-actions .btn-outline-danger { background: transparent; color: #ffdede; border-color: #ffb3b3; }

@media (max-width: 992px) {
  .pos-right { position: static; }
}
</style>
