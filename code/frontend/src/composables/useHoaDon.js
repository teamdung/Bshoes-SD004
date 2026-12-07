// POS — faithful to the NetBeans Pnl_6_qlHoaDon layout (see frontend/refui):
//   left  : product table + cart (with steppers/actions) + invoice-queue table
//   right : a tabbed panel — "Hóa đơn" (sell at counter) / "Đặt hàng" (delivery)
// Several invoices sit on the queue at once; selecting a row in the queue table
// loads that invoice into the editor. Cart math stays client-side; products load
// from /api/hoa-don/pos-products with a mock fallback when the backend is offline.
import { ref, computed, watch, onMounted } from 'vue'
import { hoaDonApi } from '../api/hoaDon'
import { khachHangApi } from '../api/khachHang'
import { useAuth } from './useAuth'
import { posSanPham, posHinhThuc } from '../mock/data'
import { dongThanhToanTaoHoaDon } from '../utils/banTaiQuay'
import { tinhGiamGia } from '../utils/voucher'
import { phaiTraCoShip } from '../utils/phiShip'
import { hangSauBaoGia, ghepDiaChi } from '../utils/vanChuyen'
import { debounce } from '../utils/timKiem'
import { toiDaDung, kepDiem, tienGiamDiem } from '../utils/diemThuong'

const deep = v => JSON.parse(JSON.stringify(v))

export function useHoaDon() {
  const { user } = useAuth()
  const nvId = () => user.value?.id ?? null
  const sanPham = ref(deep(posSanPham))
  // Real customers from /api/khach-hang — the dropdown used to be the hard-coded
  // mock list ['Khách lẻ','Nguyễn Văn A','Trần Thị B'], so picking a name bound a
  // string that matched no khach_hang row and the invoice was saved with
  // idKhachHang = null. Options carry the row id so checkout() can send it.
  const khachHangOptions = ref([])
  async function loadKhachHang() {
    try {
      const rows = await khachHangApi.findAll()
      khachHangOptions.value = (rows || [])
        .filter(k => k.trangThai !== false)
        .map(k => ({ value: k.id, label: k.ten + (k.sdt ? ` — ${k.sdt}` : ''), ten: k.ten, sdt: k.sdt || '' }))
    } catch (e) {
      // No fake customers offline — a name that resolves to no row would be saved
      // as an anonymous sale anyway.
      console.warn('Không tải được danh sách khách hàng', e)
      khachHangOptions.value = []
    }
  }
  // Binds a real customer row onto the active invoice (name + phone + id together,
  // so the three never drift apart).
  function chonKhachHang(id) {
    const kh = khachHangOptions.value.find(o => o.value === Number(id))
    if (!kh) return
    active.value.idKhachHang = kh.value
    active.value.khachHang = kh.ten
    active.value.sdt = kh.sdt
  }
  // "Khách vãng lai": an anonymous walk-in — no customer row, no member fields.
  function chonKhachVangLai() {
    active.value.khachType = 'vanglai'
    active.value.idKhachHang = null
    active.value.khachHang = 'Khách lẻ'
    active.value.sdt = ''
    active.value.memberCode = ''
    active.value.diemSuDung = 0
  }
  function chonHoiVien() { active.value.khachType = 'hoivien' }
  // Real phiếu giảm giá (id + rule) from the server. The mock `posVouchers` values
  // were discount ENCODINGS (0.1 / 50000), not row ids — sending those as
  // idPhieuGiamGia made the backend find no voucher and record giảm = 0 while the
  // screen showed a discount (customer charged a different total than displayed).
  const voucherOptions = ref([{ value: 0, label: 'Không' }])
  async function loadVouchers() {
    try {
      const rows = await hoaDonApi.vouchersActive()
      voucherOptions.value = [
        { value: 0, label: 'Không' },
        ...(rows || []).map(v => ({
          value: v.id, label: v.ten || v.ma,
          loai: v.loai, giaTri: Number(v.giaTri) || 0,
          donToiThieu: Number(v.donToiThieu) || 0, giamToiDa: Number(v.giamToiDa) || 0,
        })),
      ]
    } catch (e) {
      // No fake vouchers offline — offering one would promise a discount the
      // backend will not honour.
      console.warn('Không tải được phiếu giảm giá', e)
      voucherOptions.value = [{ value: 0, label: 'Không' }]
    }
  }
  const hinhThucOptions = [...posHinhThuc]

  const keyword = ref('')
  const leftTab = ref('chitiet')     // 'chitiet' | 'thuoctinh' (left panel tabs)

  // ---- invoice queue (the "Danh sách hóa đơn" table) ----
  // The queue is seeded from the SERVER (loadQueue on mount), never from mock data.
  // It used to start as a deep copy of `posHoaDonQueue` — three fake invoices
  // (HD001/HD002/HD003, one holding a 2.000.000đ line). Those rows have no
  // serverId, so loadQueue()'s `!h.serverId` guard kept them forever: every reload
  // re-seeded them and it looked as if a completed payment had never been written
  // to SQL. Real payments were persisted all along; these placeholders were what
  // came back. Now the only local-only row is a single blank invoice to type into.
  // Local rows get NEGATIVE ids: server-backed rows key off the real hoa_don id, so
  // a positive local counter could collide with one and make two queue tabs share a key.
  let seqHD = 0
  let seqLine = 0
  function blankInvoice() {
    seqHD++
    return {
      // chưa có mã: mã HD thật do server cấp khi thêm sản phẩm đầu tiên (UC-AD-88)
      id: -seqHD, serverId: null, ma: '',
      nhanVien: user.value?.ten || 'admin', khachHang: 'Khách lẻ',
      khachType: 'vanglai',              // 'hoivien' | 'vanglai' (chip in the inspector)
      idKhachHang: null,
      sdt: '', diaChi: '', trangThai: 'Đang tạo', trangThaiHang: '-',
      ngayTao: new Date().toLocaleDateString('vi-VN'),
      voucher: 0, hinhThuc: 'Tiền mặt', khachDua: '', memberCode: '', ghiChu: '',
      // UC-AD-90: mã giảm giá đang dùng (đối tượng phiếu) + thu ngân đã tự chọn / bỏ mã chưa (thì thôi tự áp mã tốt nhất)
      phieu: null, tuChonMa: false,
      diemSuDung: 0,                      // UC-AD-60: điểm khách dùng cho hóa đơn này
      // UC-AD-32: một bảng "Thanh toán"; tích "Giao hàng tận nơi" thì đơn thành đơn giao
      // (Đã xác nhận, sang màn Đơn giao hàng) và cần người nhận / SĐT / địa chỉ riêng.
      giaoHang: false, nguoiNhan: '', sdtNhan: '',
      // UC-AD-91: địa chỉ giao theo tỉnh / phường + số nhà, hãng vận chuyển đã chọn
      maTinh: null, maPhuong: null, tenTinh: '', tenPhuong: '', duongGiao: '', hangVC: null,
      gio: [],
    }
  }
  // A row the cashier has not touched and the server has never seen — safe to drop
  // once the real pending invoices arrive, so the queue shows no phantom extra tab.
  const isPristineLocal = h => !h.serverId && h.gio.length === 0 && h.khachType === 'vanglai'

  const hoaDons = ref([blankInvoice()])

  const activeId = ref(hoaDons.value[0].id)
  const active = computed(
    () => hoaDons.value.find(h => h.id === activeId.value) || hoaDons.value[0]
  )
  const selectedLineId = ref(null)

  function pad(n) { return String(n).padStart(3, '0') }
  // Creates a new invoice tab — LOCAL only (UC-AD-87). The server hoa_don is created the
  // first time a product is added (ensureServerInvoice), so opening the screen, "Đơn mới"
  // or closing the last tab no longer leaves empty "Chờ xác nhận" invoices behind.
  function createHoaDon() {
    const hd = blankInvoice()
    hoaDons.value.push(hd)
    activeId.value = hd.id
    selectedLineId.value = null
    return hd
  }
  function switchHoaDon(id) {
    activeId.value = id
    selectedLineId.value = null
  }
  function removeHoaDon(id) {
    const idx = hoaDons.value.findIndex(h => h.id === id)
    if (idx === -1) return
    const inv = hoaDons.value[idx]
    // a still-pending server invoice must be cancelled so its held stock is restored
    if (inv.serverId && inv.trangThai !== 'Hoàn thành') {
      hoaDonApi.huyHoaDon(inv.serverId).catch(e => console.warn('huy offline', e))
    }
    // tab trống duy nhất: X không làm gì — đóng rồi mở tab trống khác là vô nghĩa (UC-AD-88)
    if (hoaDons.value.length === 1 && isPristineLocal(inv)) return
    hoaDons.value.splice(idx, 1)
    if (hoaDons.value.length === 0) { createHoaDon(); return }
    if (activeId.value === id) {
      activeId.value = hoaDons.value[Math.min(idx, hoaDons.value.length - 1)].id
    }
  }

  // Maps one server invoice line (HoaDonChiTietDto) into the local cart-row shape,
  // enriching with product metadata (ma/mau/size/ton) looked up from the loaded catalogue.
  // The catalogue only lists variants still in stock, so once the cart holds the last
  // unit the variant drops out of it: fall back to the line's sku snapshot and to the
  // previous local row (`prev`) so the line never loses its mã / màu / size.
  function chiTietLine(c, prev = []) {
    const prod = sanPham.value.find(p => p.id === c.idSanPhamChiTiet)
    const old = prev.find(l => l.spId === c.idSanPhamChiTiet) || {}
    return {
      id: c.id, spId: c.idSanPhamChiTiet, ma: prod?.ma || c.sku || old.ma, ten: c.ten,
      idSanPham: prod?.idSanPham ?? old.idSanPham,   // groups the line with its sibling variants
      mau: prod?.mau ?? old.mau, size: prod?.size ?? old.size, gia: c.donGia,
      ton: prod ? prod.ton : 0,             // not in the catalogue = no stock left to add
      soLuong: c.soLuong, trangThai: '-',
    }
  }

  // Maps a server HoaDonDto (a pending invoice, trang_thai = 0) into the local queue
  // row shape. `existing` (if given) is a local row already tracked by serverId — its
  // user-editable fields (khách hàng/voucher/hình thức/ghi chú/...) are left untouched;
  // only server-derived fields (mã/nhân viên/ngày tạo/trạng thái/giỏ) are refreshed.
  function serverDtoToRow(dto, existing) {
    const gioMapped = (dto.chiTiet || []).map(c => chiTietLine(c, existing?.gio))
    if (existing) {
      existing.serverId = dto.id
      existing.ma = dto.ma || existing.ma
      existing.nhanVien = dto.nhanVien || existing.nhanVien
      existing.ngayTao = dto.ngayTao || existing.ngayTao
      existing.trangThai = dto.trangThai || existing.trangThai
      existing.gio = gioMapped
      return existing
    }
    return {
      ...blankInvoice(),
      id: dto.id, serverId: dto.id, ma: dto.ma || ('HD' + pad(dto.id)),
      nhanVien: dto.nhanVien || '', khachHang: dto.khach || 'Khách lẻ',
      sdt: dto.soDienThoai || '', diaChi: dto.diaChi || '',
      trangThai: dto.trangThai || 'Chờ', trangThaiHang: '-',
      ngayTao: dto.ngayTao || '',
      hinhThuc: dto.phuongThucThanhToan || 'Tiền mặt',
      ghiChu: dto.ghiChu || '',
      gio: gioMapped,
    }
  }

  // Sync the queue with the server's pending invoices — the source of truth for
  // "which invoices are still open". Existing local rows are updated in place (by
  // serverId) so in-progress edits survive; rows whose server invoice is no longer
  // pending (paid/cancelled elsewhere) are dropped — this is how a just-paid invoice
  // disappears from the queue (see checkout()). Purely local rows not yet persisted
  // (serverId still null) are left alone. On failure (offline), the local queue is
  // kept as-is for DISPLAY only — this never masks a failed sale, since checkout()'s
  // own success/failure is decided independently of this refresh.
  async function loadQueue() {
    try {
      const list = await hoaDonApi.cart()
      const serverIds = new Set(list.map(d => d.id))
      for (const dto of list) {
        const existing = hoaDons.value.find(h => h.serverId === dto.id)
        if (existing) serverDtoToRow(dto, existing)
        else hoaDons.value.push(serverDtoToRow(dto, null))
      }
      hoaDons.value = hoaDons.value.filter(h => !h.serverId || serverIds.has(h.serverId))
      // Drop untouched local placeholders once real pending invoices are in — but
      // only if at least one row survives, so the screen is never left with none.
      if (hoaDons.value.some(h => !isPristineLocal(h))) {
        hoaDons.value = hoaDons.value.filter(h => !isPristineLocal(h))
      }
      if (hoaDons.value.length === 0) { createHoaDon(); return }
      if (!hoaDons.value.some(h => h.id === activeId.value)) {
        activeId.value = hoaDons.value[0].id
      }
    } catch (e) {
      console.warn('loadQueue offline — keeping local invoice queue as-is', e)
      if (hoaDons.value.length === 0) createHoaDon()
    }
  }

  // ---- products ----
  // True while `sanPham` holds the mock catalogue because /pos-products failed,
  // so the POS screen can say so instead of letting a cashier ring up
  // non-existent stock (see DemoDataBanner).
  const isDemo = ref(false)
  async function load() {
    try {
      const rows = await hoaDonApi.posProducts()
      // Use the variant's REAL ma_san_pham_chi_tiet. This used to synthesise
      // 'SP1', 'SP2'… by row index, so "Nhập mã" / QR then looked up
      // /san-pham-chi-tiet/by-ma/sp1 and always got 404.
      sanPham.value = rows.map(p => ({ ...p, ma: p.ma || '' }))
      isDemo.value = false
    } catch (e) {
      console.warn('API offline, using mock', e)
      sanPham.value = deep(posSanPham)
      isDemo.value = true
    }
  }
  onMounted(() => { load(); loadQueue(); loadVouchers(); loadKhachHang() })

  // Variants of one sản phẩm are grouped by the parent product id; `ten` is the
  // fallback for offline rows that carry no idSanPham.
  const sanPhamKey = p => (p?.idSanPham ?? p?.ten ?? '')

  // DANH SÁCH SẢN PHẨM is always sorted by product name, then màu / kích thước, so
  // every variant of the same shoe sits together in a stable order (the server
  // returns them in id order, which interleaves different products).
  const viCollator = new Intl.Collator('vi', { numeric: true, sensitivity: 'base' })
  const sortSanPham = rows => [...rows].sort(
    (a, b) => viCollator.compare(a.ten || '', b.ten || '')
           || viCollator.compare(String(a.mau ?? ''), String(b.mau ?? ''))
           || viCollator.compare(String(a.size ?? ''), String(b.size ?? ''))
  )

  const ketQua = computed(() => {
    const k = keyword.value.trim().toLowerCase()
    const rows = !k ? sanPham.value : sanPham.value.filter(
      p => p.ten.toLowerCase().includes(k) ||
           String(p.mau).toLowerCase().includes(k) ||
           String(p.ma).toLowerCase().includes(k)
    )
    return sortSanPham(rows)
  })

  // Filter the catalogue down to one product name, so every biến thể of it is on
  // screen ready to add. Used right after adding a line.
  function locTheoTen(ten) { keyword.value = ten || '' }
  function xoaLoc() { keyword.value = '' }

  // ---- cart (SERVER-BACKED: stock is decremented on the server the moment an item
  //      is added — matching the legacy NetBeans behaviour. Each mutation calls the
  //      backend, then rebuilds the local cart from the returned invoice. Falls back
  //      to a purely local cart when the API is offline. ----
  const gio = computed(() => active.value.gio)
  const selectedLine = computed(() => active.value.gio.find(l => l.id === selectedLineId.value) || null)

  // Ensure the active invoice is persisted (trang_thai=0) so items can attach to it —
  // called when the first product is added (UC-AD-87). Offline (no HTTP response) → null,
  // the cart stays local; the server REFUSING (e.g. too many pending invoices) is thrown
  // so the cashier sees why instead of silently ringing up unreserved stock.
  async function ensureServerInvoice(inv) {
    if (inv.serverId) return inv.serverId
    try {
      const s = await hoaDonApi.createEmpty(nvId())
      inv.serverId = s.id
      if (s.ma) inv.ma = s.ma
      return s.id
    } catch (e) {
      if (e?.response) throw e
      return null
    }
  }

  // Rebuild the local cart from a server HoaDonDto, enriching each line with product
  // metadata (mau/size/ton) looked up from the loaded product list.
  function syncCartFromServer(inv, dto) {
    inv.gio = (dto.chiTiet || []).map(c => chiTietLine(c, inv.gio))
  }

  // Re-fetch `inv` from the server and rebuild its local cart from that truth.
  // Used whenever a mutation fails partway (partial checkout, rejected qty change)
  // so the cart shown to the cashier never lies about what the server actually holds.
  async function resyncCartFromServer(inv) {
    if (!inv.serverId) return
    try {
      const dto = await hoaDonApi.findById(inv.serverId)
      syncCartFromServer(inv, dto)
      await load()
    } catch (e) {
      console.warn('resyncCartFromServer failed — cart may be stale', e)
    }
  }

  async function addLine(p) {
    if (!p || p.ton <= 0) return   // sold out — let the caller report "hết hàng"; never call the API
    const inv = active.value
    const sid = await ensureServerInvoice(inv)
    if (!sid) {                       // offline — local-only cart
      const found = inv.gio.find(l => l.spId === p.id)
      if (found) { if (found.soLuong < p.ton) found.soLuong++ }
      else if (p.ton > 0) inv.gio.push({ id: ++seqLine, spId: p.id, ma: p.ma, ten: p.ten, idSanPham: p.idSanPham, mau: p.mau, size: p.size, gia: p.gia, ton: p.ton, soLuong: 1, trangThai: '-' })
      return
    }
    try {
      const dto = await hoaDonApi.addItem(sid, { idSanPhamChiTiet: p.id, soLuong: 1 })
      syncCartFromServer(inv, dto)
      await load()                    // refresh product list → decremented stock shows
    } catch (e) {
      console.warn('addItem failed (đủ tồn?) — bỏ qua', e)
      throw e
    }
  }
  // Returns a distinguished result so the caller can toast the right thing instead
  // of collapsing "code not found" and "found but out of stock" into one message:
  //   not found         -> { ok:false, reason:'not_found' }
  //   found, ton <= 0    -> { ok:false, reason:'out_of_stock', ten }
  //   addItem/API failed -> { ok:false, reason:'error', message, ten }
  //   success            -> { ok:true, ten }
  async function scanAdd(ma) {
    let p
    try {
      p = await hoaDonApi.scanByMa(ma)
    } catch (e) {
      if (e?.response?.status === 404) return { ok: false, reason: 'not_found' }
      return { ok: false, reason: 'error', message: e?.response?.data?.message || e?.message }
    }
    if (!p) return { ok: false, reason: 'not_found' }
    if (p.ton <= 0) return { ok: false, reason: 'out_of_stock', ten: p.ten }
    try {
      await addLine(p)
      return { ok: true, ten: p.ten }
    } catch (e) {
      return { ok: false, reason: 'error', message: e?.response?.data?.message || e?.message, ten: p.ten }
    }
  }
  function selectLine(l) { selectedLineId.value = l.id }

  // ---- quick variant swap on a cart line ----
  // The sibling biến thể a cart line can be switched to. /pos-products only returns
  // `trangThai = true and so_luong_ton > 0`, so this list is inherently "available
  // only" — except the line's OWN variant, whose remaining stock may now be 0
  // precisely because it is in this cart; it is always kept so the select has
  // something to show as selected.
  function bienTheOptions(l) {
    if (!l) return []
    const key = sanPhamKey(l)
    const rows = sanPham.value.filter(p => sanPhamKey(p) === key && p.ton > 0 && p.id !== l.spId)
    const current = sanPham.value.find(p => p.id === l.spId)
      || { id: l.spId, mau: l.mau, size: l.size, ton: l.ton, gia: l.gia }
    return sortSanPham([current, ...rows]).map(p => ({
      value: p.id,
      label: `${p.mau || '—'} / ${p.size || '—'}` + (p.id === l.spId ? '' : ` (còn ${p.ton})`),
    }))
  }

  // Swap a cart line to a different variant of the same product, keeping the quantity.
  // Order matters: ADD the new variant first — if it has too little stock the backend
  // rejects it and nothing has changed yet. Removing first would return the old units
  // to stock and could leave the cashier with no line at all when the add then fails.
  async function doiBienThe(l, newSpId) {
    const inv = active.value
    const spId = Number(newSpId)
    if (!l || !spId || spId === l.spId) return { ok: true }
    const p = sanPham.value.find(x => x.id === spId)
    if (!p) return { ok: false, message: 'Không tìm thấy biến thể' }
    const qty = Number(l.soLuong) || 1
    if (p.ton < qty) return { ok: false, message: `${p.mau} / ${p.size} chỉ còn ${p.ton} — không đủ ${qty}` }

    if (!inv.serverId || typeof l.id !== 'number') {   // offline / local-only line
      Object.assign(l, { spId: p.id, ma: p.ma, mau: p.mau, size: p.size, gia: p.gia, ton: p.ton })
      return { ok: true }
    }
    const oldLineId = l.id
    try {
      await hoaDonApi.addItem(inv.serverId, { idSanPhamChiTiet: spId, soLuong: qty })
    } catch (e) {
      await resyncCartFromServer(inv)
      return { ok: false, error: e, message: e?.response?.data?.message || e?.message || 'Không đổi được biến thể' }
    }
    try {
      const dto = await hoaDonApi.removeItem(oldLineId)
      syncCartFromServer(inv, dto)
    } catch (e) {
      // The new variant IS on the invoice; only dropping the old line failed. Re-sync
      // so the cart shows both lines honestly rather than pretending a swap happened.
      await resyncCartFromServer(inv)
      await load()
      return { ok: false, error: e, message: 'Đã thêm biến thể mới nhưng chưa bỏ được dòng cũ — kiểm tra lại giỏ hàng' }
    }
    await load()
    if (selectedLineId.value === oldLineId) selectedLineId.value = null
    return { ok: true }
  }

  // Returns { ok:true } or { ok:false, message } — never swallows a backend
  // rejection: on failure the local cart is re-synced from server truth (so a
  // rejected quantity is never left displayed) and the caller can toast `message`.
  async function setQty(l, qty) {
    const inv = active.value
    if (!inv.serverId || typeof l.id !== 'number') {   // offline / local line
      if (qty <= 0) { removeLineLocal(l) } else { l.soLuong = Math.min(qty, l.ton || qty) }
      return { ok: true }
    }
    try {
      const dto = await hoaDonApi.updateItem(l.id, qty)
      syncCartFromServer(inv, dto)
      await load()
      return { ok: true }
    } catch (e) {
      await resyncCartFromServer(inv)
      return { ok: false, error: e, message: e?.response?.data?.message || e?.message || 'Không thể cập nhật số lượng' }
    }
  }
  function inc(l) { return setQty(l, (l.soLuong || 0) + 1) }
  function dec(l) { return l.soLuong > 1 ? setQty(l, l.soLuong - 1) : Promise.resolve({ ok: true }) }
  function clampLine(l) {
    let q = Number(l.soLuong) || 1
    if (q < 1) q = 1
    if (typeof l.ton === 'number' && q > l.ton) q = l.ton
    return setQty(l, q)
  }
  function removeLineLocal(l) {
    active.value.gio = active.value.gio.filter(x => x.id !== l.id)
    if (selectedLineId.value === l.id) selectedLineId.value = null
  }
  async function removeLine(l) {
    const inv = active.value
    if (inv.serverId && typeof l.id === 'number') {
      try {
        const dto = await hoaDonApi.removeItem(l.id)
        syncCartFromServer(inv, dto)
        await load()
        if (selectedLineId.value === l.id) selectedLineId.value = null
        return
      } catch (e) { console.warn('removeItem failed', e) }
    }
    removeLineLocal(l)
  }
  // F-POS-07: khách trả lại 1 dòng khi hoá đơn tại quầy CHƯA thanh toán. Tồn kho đã
  // bị trừ lúc thêm dòng, nên hoàn trả = xoá dòng trên server (DELETE /items/{id} cộng
  // lại tồn kho). Server từ chối thì báo lỗi, KHÔNG xoá giả trên màn. Trả hàng sau khi
  // đã thanh toán đi qua POST /hoa-don/{id}/tra-hang (màn Đơn giao hàng / Lịch sử).
  async function hoanTra(l) {
    const inv = active.value
    if (!inv.serverId || typeof l.id !== 'number') {   // dòng chưa lên server: chưa trừ kho
      removeLineLocal(l)
      return { ok: true, ten: l.ten, soLuong: l.soLuong }
    }
    try {
      const dto = await hoaDonApi.removeItem(l.id)
      syncCartFromServer(inv, dto)
      await load()
      if (selectedLineId.value === l.id) selectedLineId.value = null
      return { ok: true, ten: l.ten, soLuong: l.soLuong }
    } catch (e) {
      await resyncCartFromServer(inv)
      return { ok: false, message: e?.response?.data?.message || e?.message || 'Không hoàn trả được dòng hàng' }
    }
  }

  // ---- money (active invoice) ----
  // Number(...) || 0: a single line with a missing price must not turn the whole
  // bill into NaN at the counter.
  const soLuong = computed(() => active.value.gio.reduce((s, l) => s + (Number(l.soLuong) || 0), 0))
  const tamTinh = computed(() =>
    active.value.gio.reduce((s, l) => s + (Number(l.gia) || 0) * (Number(l.soLuong) || 0), 0))
  // Delegates to utils/voucher.js, which mirrors the backend function
  // tinh_tien_giam_gia (used by HoaDonServiceImpl.thanhToan) so the total shown
  // at the counter equals the total the server records.
  const giamGia = computed(() => {
    const id = Number(active.value.voucher) || 0
    if (id === 0) return 0
    return tinhGiamGia(tamTinh.value, active.value.phieu || voucherOptions.value.find(o => o.value === id))
  })
  // UC-AD-91: đơn giao chọn hãng vận chuyển — báo giá các hãng (server mô phỏng GHTK / GHN / Grab /
  // Ahamove) theo tỉnh / phường, số đôi, giá trị đơn. Server tính lại phí theo hãng khi chốt đơn.
  const dsHangVC = ref([])
  const dangBaoGiaVC = ref(false)
  const loiBaoGiaVC = ref('')
  let lanBaoGia = 0
  const goiBaoGiaVC = debounce(async (a, giaTri, soDoi) => {
    const lan = ++lanBaoGia
    dangBaoGiaVC.value = true
    loiBaoGiaVC.value = ''
    try {
      const ds = await hoaDonApi.baoGiaVanChuyen({ maTinh: a.maTinh, maPhuong: a.maPhuong, giaTri, soDoi: Math.max(1, soDoi) })
      if (lan !== lanBaoGia || a !== active.value) return      // phản hồi cũ / đã đổi sang đơn khác
      dsHangVC.value = ds || []
      a.hangVC = hangSauBaoGia(dsHangVC.value, a.hangVC)
    } catch (e) {
      if (lan !== lanBaoGia) return
      dsHangVC.value = []
      loiBaoGiaVC.value = e?.response?.data?.message || 'Không lấy được báo giá vận chuyển.'
    } finally {
      if (lan === lanBaoGia) dangBaoGiaVC.value = false
    }
  }, 300)
  watch(() => [active.value?.giaoHang, active.value?.maTinh, active.value?.maPhuong, tamTinh.value, soLuong.value, activeId.value], () => {
    const a = active.value
    if (!a?.giaoHang || !a.maTinh || !a.maPhuong) { goiBaoGiaVC.cancel(); lanBaoGia++; dsHangVC.value = []; loiBaoGiaVC.value = ''; return }
    goiBaoGiaVC(a, tamTinh.value, soLuong.value)
  }, { immediate: true })
  const hangVCChon = computed(() => dsHangVC.value.find(h => h.ma === active.value?.hangVC && h.phucVu) || null)
  // dạng cũ { phiShip, tenVung, ngayGiaoDuKien } cho dòng "Phí vận chuyển"
  const baoGiaShip = computed(() => (hangVCChon.value
    ? { phiShip: hangVCChon.value.phi, tenVung: hangVCChon.value.ten, ngayGiaoDuKien: hangVCChon.value.ngayGiaoDuKien }
    : null))
  const phiShip = computed(() => (active.value?.giaoHang ? Number(hangVCChon.value?.phi) || 0 : 0))
  // địa chỉ giao = số nhà, đường + phường + tỉnh (chọn theo danh mục hành chính)
  watch(() => [active.value?.duongGiao, active.value?.tenPhuong, active.value?.tenTinh], () => {
    const a = active.value
    if (a?.giaoHang) a.diaChi = ghepDiaChi(a.duongGiao, a.tenPhuong, a.tenTinh)
  })
  // UC-AD-60: điểm của khách đang chọn; dùng tối đa min(điểm có, 50% tiền hàng sau voucher).
  const diemKhach = ref(null)
  watch(() => active.value?.idKhachHang, async (id) => {
    diemKhach.value = null
    if (!id) return
    try { diemKhach.value = await hoaDonApi.diemKhach(id) } catch { diemKhach.value = null }
  }, { immediate: true })
  const toiDaDiem = computed(() => toiDaDung(Math.max(0, tamTinh.value - giamGia.value), diemKhach.value))
  const diemDung = computed(() => (active.value?.idKhachHang ? kepDiem(active.value.diemSuDung, toiDaDiem.value) : 0))
  const tienDiem = computed(() => tienGiamDiem(diemDung.value, diemKhach.value))
  const phaiTra = computed(() => phaiTraCoShip(tamTinh.value, giamGia.value + tienDiem.value, phiShip.value))
  const tienThua = computed(() => Math.max(0, (Number(active.value.khachDua) || 0) - phaiTra.value))

  // ---- queue footer: totals for today ----
  const tongHoaDonHomNay = computed(() => hoaDons.value.length)
  const tongTienHomNay = computed(() =>
    hoaDons.value.reduce((s, h) =>
      s + h.gio.reduce((a, l) => a + (Number(l.gia) || 0) * (Number(l.soLuong) || 0), 0), 0)
  )

  function thanhToan() {
    active.value.trangThai = 'Hoàn thành'
    active.value.trangThaiHang = 'Đã thanh toán'
  }

  // Finalize payment. Items were already added (and stock decremented) at add-to-cart,
  // so with a serverId we just call thanh-toan. Offline-created invoices are created +
  // filled here. Delivery orders ("Đặt hàng" tab) go to "Đã xác nhận" for the delivery screen.
  async function checkout(payment = {}) {
    const lines = active.value.gio
    if (!lines.length) return { ok: false, reason: 'empty' }
    const giaoHang = !!active.value.giaoHang
    const voucher = Number(active.value.voucher) || 0
    const inv = active.value
    try {
      let invId = inv.serverId
      if (!invId) {                                   // offline-created invoice: create + fill now
        const created = await hoaDonApi.createEmpty(payment.idNhanVien ?? nvId())
        invId = created.id
        inv.serverId = created.id
        if (created.ma) inv.ma = created.ma
        for (const l of lines) {
          try {
            await hoaDonApi.addItem(invId, { idSanPhamChiTiet: l.spId, soLuong: l.soLuong })
          } catch (e) {
            // A line failed partway through this loop (e.g. out of stock). Earlier
            // lines in the SAME loop are already persisted server-side (their stock
            // already decremented) — `inv.serverId` is now set, so a naive retry would
            // skip this create+fill branch entirely and go straight to thanh-toan,
            // silently finalizing a sale missing this line. Instead: stop (never call
            // thanh-toan here), and re-sync the local cart from the server so it shows
            // EXACTLY what was actually persisted. A subsequent retry then sees
            // `invId` already set, skips this loop, and pays for precisely the
            // (now honestly displayed, possibly truncated) server cart — never a
            // silently-truncated one.
            await resyncCartFromServer(inv)
            await loadQueue()
            return {
              ok: false, error: e, reason: 'partial',
              failedLine: l.ma || l.ten,
              message: e?.response?.data?.message || e?.message,
            }
          }
        }
      }
      const paid = await hoaDonApi.thanhToan(invId, {
        phuongThucThanhToan: active.value.hinhThuc,
        // Giao hàng: thông tin người nhận nhập ở bảng; tại quầy: khách (hoặc Khách lẻ), không địa chỉ.
        tenNguoiNhan: giaoHang ? active.value.nguoiNhan.trim() : active.value.khachHang,
        soDienThoai: giaoHang ? active.value.sdtNhan.trim() : active.value.sdt,
        diaChi: giaoHang ? active.value.diaChi.trim() : null,
        ghiChu: active.value.ghiChu || null,
        idKhachHang: active.value.idKhachHang || null,
        idNhanVien: nvId(),
        idPhieuGiamGia: voucher > 0 ? voucher : null,
        diemSuDung: diemDung.value > 0 ? diemDung.value : null,
        // UC-AD-09: mỗi phương thức một dòng thanh_toan_hoa_don (kết hợp = 2 dòng).
        // Đơn giao tiền mặt chỉ ghi phần trả trước; còn lại thu khi giao (UC-AD-32).
        thanhToans: dongThanhToanTaoHoaDon({ giaoHang, hinhThuc: active.value.hinhThuc, phaiTra: phaiTra.value, khachDua: active.value.khachDua }),
        giaoHang,
        // UC-AD-91: server báo giá lại theo tỉnh / phường + hãng, không nhận số tiền ship từ đây
        ...(giaoHang ? { maTinh: active.value.maTinh, maPhuong: active.value.maPhuong, hangVanChuyen: active.value.hangVC } : {}),
        ...payment,
      })
      if (paid?.ma) active.value.ma = paid.ma
      thanhToan()
      await load()               // refresh product list so reduced stock shows
      await loadQueue()          // paid invoice is no longer pending — it drops out of the queue
      return { ok: true, online: true, invoice: paid }
    } catch (e) {
      // Honest failure: never apply a local-only payment or claim success here.
      // The caller (UI) must see ok:false and the real error and let the cashier retry.
      console.error('Checkout failed — sale NOT completed', e)
      return { ok: false, error: e }
    }
  }

  return {
    // catalogue + option lists
    sanPham, khachHangOptions, voucherOptions, hinhThucOptions, isDemo, load,
    loadKhachHang, chonKhachHang, chonKhachVangLai, chonHoiVien,
    // ui state
    keyword, ketQua, leftTab,
    // queue
    hoaDons, activeId, active, createHoaDon, switchHoaDon, removeHoaDon, loadQueue,
    tongHoaDonHomNay, tongTienHomNay,
    // cart
    gio, selectedLineId, selectedLine, selectLine,
    addLine, removeLine, inc, dec, clampLine, hoanTra, scanAdd,
    bienTheOptions, doiBienThe, locTheoTen, xoaLoc,
    // money
    soLuong, tamTinh, giamGia, phiShip, baoGiaShip, phaiTra, tienThua,
    dsHangVC, dangBaoGiaVC, loiBaoGiaVC, hangVCChon,
    diemKhach, toiDaDiem, diemDung, tienDiem,
    // actions
    thanhToan, checkout,
  }
}
