<script setup>
// Trang chính sách (UC-AD-48): đổi trả, bảo hành, vận chuyển, thanh toán, bảo mật, điều khoản,
// liên hệ. Mọi con số (hạn đổi trả, cọc, phí ship, hạn chuyển khoản…) lấy từ
// /api/gio-hang/chinh-sach nên trang không mâu thuẫn với luật trong code.
import BrandLogo from '../components/ui/BrandLogo.vue'
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useChinhSach } from '../composables/useChinhSach'
import { tien, moTaVung, mienPhiThapNhat, TRANG_CHINH_SACH } from '../utils/chinhSach'
import { CUA_HANG } from '../config/cuaHang'
import { apDungMeta, metaTrang } from '../utils/seo'
import StoreFooter from '../components/ui/StoreFooter.vue'

const route = useRoute()
const router = useRouter()
const { chinhSach: cs } = useChinhSach()

const trang = computed(() => TRANG_CHINH_SACH.find(t => t.ma === route.params.trang) || TRANG_CHINH_SACH[0])
watch(() => route.params.trang, ma => {
  if (ma && !TRANG_CHINH_SACH.some(t => t.ma === ma)) router.replace('/chinh-sach/doi-tra')
}, { immediate: true })
// tiêu đề tab + meta mô tả / Open Graph (UC-AD-82)
watch(trang, t => apDungMeta(metaTrang({ tieuDe: t.ten, moTa: `${t.ten} của ${CUA_HANG.ten}: điều kiện, thời hạn và cách thực hiện.`, duongDan: route.fullPath }, window.location.origin)), { immediate: true })

const mienPhi = computed(() => mienPhiThapNhat(cs.value?.phiShip))
</script>

<template>
  <div class="store">
    <header class="shop-head py-3"><div class="container d-flex align-items-center gap-3">
      <router-link to="/home" class="brand text-nowrap"><BrandLogo :size="36" /></router-link>
      <div class="flex-grow-1"></div>
      <router-link to="/home" class="btn btn-sm btn-outline-primary"><i class="bi bi-arrow-left"></i> Về cửa hàng</router-link>
    </div></header>

    <div class="container py-4" style="max-width:1040px">
      <div class="row g-3">
        <nav class="col-md-3" aria-label="Các trang chính sách">
          <div class="sec p-2 cs-nav">
            <router-link v-for="t in TRANG_CHINH_SACH" :key="t.ma" :to="`/chinh-sach/${t.ma}`"
                         :class="{ on: t.ma === trang.ma }" :aria-current="t.ma === trang.ma ? 'page' : null">{{ t.ten }}</router-link>
          </div>
        </nav>

        <article class="col-md-9">
          <div class="sec p-3 p-md-4 cs">
            <h1 class="h4 fw-bold mb-3">{{ trang.ten }}</h1>
            <p v-if="!cs && trang.ma !== 'bao-mat' && trang.ma !== 'dieu-khoan' && trang.ma !== 'lien-he'" class="text-muted small">Đang tải số liệu chính sách…</p>

            <!-- ĐỔI TRẢ -->
            <template v-if="trang.ma === 'doi-tra' && cs">
              <p>Khách được đổi / trả sản phẩm trong <b>{{ cs.hanTraHangNgay }} ngày</b> kể từ ngày mua (ngày đơn hàng hoàn thành).</p>
              <h2 class="h6 fw-bold">Điều kiện</h2>
              <ul>
                <li>Đơn hàng ở trạng thái <b>Hoàn thành</b>. Đơn giao hàng tự chuyển Hoàn thành sau {{ cs.soNgayTuHoanThanh }} ngày đang giao nếu khách không khiếu nại.</li>
                <li>Sản phẩm còn tem, hộp, phụ kiện kèm theo; chưa qua sử dụng (trừ trường hợp lỗi của nhà sản xuất).</li>
                <li>Có mã hóa đơn và số điện thoại đặt hàng để đối chiếu.</li>
              </ul>
              <h2 class="h6 fw-bold">Cách gửi yêu cầu</h2>
              <ol>
                <li>Vào trang <router-link to="/doi-tra">Gửi yêu cầu đổi trả / bảo hành</router-link>, nhập mã hóa đơn và số điện thoại.</li>
                <li>Chọn sản phẩm, lý do; cửa hàng kiểm tra điều kiện rồi duyệt.</li>
                <li>Hình thức xử lý: <b>trả lại khách</b> (không đạt điều kiện), <b>đổi mới</b> hoặc <b>hoàn tiền</b>.</li>
              </ol>
              <p class="mb-0">Theo dõi tiến độ yêu cầu ngay trên trang đổi trả hoặc trong mục Tài khoản.</p>
            </template>

            <!-- BẢO HÀNH -->
            <template v-else-if="trang.ma === 'bao-hanh' && cs">
              <p>Thời hạn bảo hành <b>ghi trên trang chi tiết của từng sản phẩm</b> (thường {{ cs.baoHanhMacDinhThang }} tháng), tính từ ngày mua.</p>
              <h2 class="h6 fw-bold">Được bảo hành</h2>
              <ul>
                <li>Bong keo, sứt chỉ, gãy đế, hỏng khóa / dây do lỗi sản xuất.</li>
              </ul>
              <h2 class="h6 fw-bold">Không bảo hành</h2>
              <ul>
                <li>Hao mòn tự nhiên khi sử dụng, bẩn, phai màu do giặt sai cách.</li>
                <li>Hư hỏng do va đập, cháy, ngâm nước lâu, sửa chữa ở nơi khác.</li>
                <li>Sản phẩm đã quá thời hạn bảo hành.</li>
              </ul>
              <p class="mb-0">Gửi yêu cầu bảo hành tại <router-link to="/doi-tra">trang đổi trả / bảo hành</router-link> (chọn loại "Bảo hành"), hoặc mang sản phẩm tới cửa hàng.</p>
            </template>

            <!-- VẬN CHUYỂN -->
            <template v-else-if="trang.ma === 'van-chuyen' && cs">
              <p>Phí vận chuyển tính theo khu vực nhận hàng, hiển thị ngay ở giỏ hàng khi nhập địa chỉ và chốt lại khi đặt hàng.
                <template v-if="mienPhi"> <b>Miễn phí vận chuyển cho đơn từ {{ tien(mienPhi) }}.</b></template></p>
              <div class="table-responsive">
                <table class="table table-sm align-middle">
                  <thead><tr><th>Khu vực</th><th class="text-end">Phí</th><th class="text-center">Giao dự kiến</th><th class="text-end">Miễn phí từ</th></tr></thead>
                  <tbody>
                    <tr v-for="v in cs.phiShip" :key="v.tenVung" :title="moTaVung(v)">
                      <td>{{ v.tenVung }}</td>
                      <td class="text-end">{{ tien(v.phiShip) }}</td>
                      <td class="text-center">{{ v.soNgayGiao }} ngày</td>
                      <td class="text-end">{{ Number(v.mienPhiTu) > 0 ? tien(v.mienPhiTu) : '—' }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <ul class="mb-0">
                <li>Thời gian giao là dự kiến, không tính ngày lễ và trường hợp bất khả kháng.</li>
                <li>Hàng đặt trước giao khi hàng về, theo ngày dự kiến ghi trên sản phẩm.</li>
                <li>Khách kiểm tra hàng khi nhận; xác nhận "Đã nhận hàng" trong mục Đơn hàng của tôi.</li>
              </ul>
              <!-- #165 UC-AD-99: chính sách giao hàng không thành công (thông số lấy từ cấu hình server) -->
              <h2 class="h6 fw-bold mt-3" data-testid="cs-giao-that-bai">Giao hàng không thành công</h2>
              <ul class="mb-0">
                <li>Đơn vị vận chuyển giao lại <b>tối đa 3 lần</b>. Sau mỗi lần không thành công, bạn có thể cập nhật số điện thoại, địa chỉ nhận (trong cùng tỉnh / thành) hoặc hẹn ngày giao lại trong mục Đơn hàng của tôi.</li>
                <li>Lần thứ 3 không giao được, hoặc khách từ chối nhận hàng, đơn được hoàn về cửa hàng.</li>
                <li>Đơn thanh toán khi nhận hàng (COD): không phát sinh tiền phải hoàn.</li>
                <li>Đơn đã thanh toán trước (chuyển khoản / VNPay): cửa hàng hoàn
                  <template v-if="cs.truPhiShipLoiKhach">số tiền đã trả <b>sau khi trừ phí vận chuyển</b> nếu lỗi do khách (không liên lạc được, không nghe máy, từ chối nhận); các trường hợp khác hoàn đủ.</template>
                  <template v-else><b>đủ số tiền đã thanh toán</b>.</template></li>
                <li>Mua tại cửa hàng và nhờ giao: hàng được giữ tại cửa hàng <b>{{ cs.giuHangNgay }} ngày</b> để bạn đến nhận; quá hạn, đơn bị hủy và cửa hàng hoàn lại số tiền đã trả.</li>
              </ul>
            </template>

            <!-- THANH TOÁN -->
            <template v-else-if="trang.ma === 'thanh-toan' && cs">
              <h2 class="h6 fw-bold">Mua online</h2>
              <ul><li v-for="t in cs.thanhToanOnline" :key="t">{{ t }}</li></ul>
              <p>Đơn chuyển khoản / VNPay chưa thanh toán sau <b>{{ cs.hanChuyenKhoanPhut }} phút</b> sẽ tự hủy để trả hàng về kho. Mã QR chuyển khoản và đồng hồ đếm ngược luôn có trong chi tiết đơn hàng.</p>
              <p v-if="cs.cocCodNguong && cs.cocCodTyLe" data-testid="cs-coc-cod">Đơn thanh toán khi nhận hàng (COD) có giá trị <b>trên {{ tien(cs.cocCodNguong) }}</b> cần <b>cọc trước {{ cs.cocCodTyLe }}%</b> bằng chuyển khoản hoặc VNPay, phần còn lại trả khi nhận hàng. Chưa cọc trong {{ cs.hanChuyenKhoanPhut }} phút đơn tự hủy; hủy trước khi giao được hoàn đủ cọc; giao không thành công (khách không nhận hàng) thì hoàn tiền cọc sau khi trừ phí vận chuyển 2 chiều.</p>
              <p v-if="cs.hanXacNhanCodGio">Đơn thanh toán khi nhận hàng (COD) được cửa hàng xác nhận trong vòng <b>{{ cs.hanXacNhanCodGio }} giờ</b> kể từ lúc đặt; quá thời hạn mà chưa được xác nhận, đơn tự hủy và bạn nhận được thông báo.</p>
              <h2 class="h6 fw-bold">Mua tại cửa hàng</h2>
              <ul><li v-for="t in cs.thanhToanTaiQuay" :key="t">{{ t }}</li></ul>
              <h2 class="h6 fw-bold">Hàng đặt trước</h2>
              <p class="mb-0">Đặt cọc tối thiểu <b>{{ cs.tyLeCocPhanTram }}%</b> giá trị sản phẩm để giữ hàng; phần còn lại thanh toán khi nhận hàng.</p>
            </template>

            <!-- BẢO MẬT -->
            <template v-else-if="trang.ma === 'bao-mat'">
              <p>{{ CUA_HANG.ten }} chỉ thu thập thông tin cần để xử lý đơn hàng: họ tên, số điện thoại, email, địa chỉ nhận hàng và lịch sử mua.</p>
              <ul>
                <li><b>Mục đích:</b> giao hàng, xác nhận thanh toán, bảo hành / đổi trả, chăm sóc khách hàng.</li>
                <li><b>Bảo vệ:</b> mật khẩu được mã hóa một chiều (BCrypt); nhân viên chỉ xem dữ liệu theo quyền của mình.</li>
                <li><b>Chia sẻ:</b> chỉ cung cấp cho đơn vị vận chuyển / cổng thanh toán ở mức cần để hoàn tất đơn; không bán thông tin cho bên thứ ba.</li>
                <li><b>Quyền của khách:</b> xem, sửa thông tin trong mục Tài khoản; yêu cầu xóa tài khoản qua kênh liên hệ.</li>
              </ul>
              <p class="mb-0">Trình duyệt lưu giỏ hàng, lịch sử tìm kiếm và sản phẩm đã xem trên máy của bạn để tiện mua sắm; bạn có thể xóa bất cứ lúc nào.</p>
            </template>

            <!-- ĐIỀU KHOẢN -->
            <template v-else-if="trang.ma === 'dieu-khoan'">
              <ol class="mb-0">
                <li>Khi đặt hàng, khách đồng ý với các chính sách đổi trả, bảo hành, vận chuyển và thanh toán của {{ CUA_HANG.ten }}.</li>
                <li>Giá, khuyến mãi và tồn kho có thể thay đổi; giá áp dụng là giá tại thời điểm đặt hàng thành công.</li>
                <li>Mã giảm giá có điều kiện riêng (đơn tối thiểu, hạn dùng, số lượt) và không quy đổi thành tiền mặt.</li>
                <li>Cửa hàng có quyền từ chối / hủy đơn có dấu hiệu gian lận, thông tin liên hệ không chính xác.</li>
                <li>Khách chịu trách nhiệm bảo mật tài khoản và mật khẩu của mình.</li>
              </ol>
            </template>

            <!-- LIÊN HỆ -->
            <template v-else-if="trang.ma === 'lien-he'">
              <dl class="row mb-0">
                <dt class="col-sm-3">Cửa hàng</dt><dd class="col-sm-9">{{ CUA_HANG.ten }} — {{ CUA_HANG.moTa }}</dd>
                <dt class="col-sm-3">Địa chỉ</dt><dd class="col-sm-9">{{ CUA_HANG.diaChi }}</dd>
                <dt class="col-sm-3">Hotline</dt><dd class="col-sm-9"><a :href="`tel:${CUA_HANG.hotlineTel}`">{{ CUA_HANG.hotline }}</a></dd>
                <dt class="col-sm-3">Email</dt><dd class="col-sm-9"><a :href="`mailto:${CUA_HANG.email}`">{{ CUA_HANG.email }}</a></dd>
                <dt class="col-sm-3">Giờ làm việc</dt><dd class="col-sm-9">{{ CUA_HANG.gioLamViec }}</dd>
              </dl>
            </template>
          </div>
        </article>
      </div>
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
.cs-nav a { display:block; padding:8px 12px; border-radius:8px; color:#374151; font-size:14px; }
.cs-nav a:hover { background:#F3F7FE; }
.cs-nav a.on { background:#E8F0FC; color:#0B3E8F; font-weight:700; }
.cs { line-height:1.65; font-size:15px; }
.cs a { color:#0F52BA; }
</style>
