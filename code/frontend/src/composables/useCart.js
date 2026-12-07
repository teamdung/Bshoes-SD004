// Giỏ hàng của khách. Khách vãng lai: giỏ sống ở trình duyệt. Khách đã đăng nhập: giỏ lưu
// thêm trên server (bảng gio_hang_khach, UC-AD-57) để đổi máy / xóa trình duyệt không mất —
// trình duyệt giữ bản sao, mỗi thay đổi đẩy lên server.
// Kho chỉ bị trừ khi khách bấm đặt hàng (POST /gio-hang/checkout), không phải
// lúc thêm vào giỏ — khác với POS ở quầy (giữ hàng ngay khi thêm).
import { ref, computed, watch } from 'vue'
import { TT_NGUNG_BAN, TT_DAT_TRUOC, trangThaiSo } from '../utils/bienThe'
import { useCustomerAuth } from './useCustomerAuth'
import { gioHangApi } from '../api/gioHang'
import { tuServer, lenServer, cachDongBo } from '../utils/gioServer'
import { docChon, ghiChon, gonChon } from '../utils/gioChon'

const KEY = 'bshoes_cart'

// Reads the persisted cart defensively. This runs at MODULE LOAD time, so an
// unguarded JSON.parse on a corrupted/half-written localStorage value would
// throw during import and take the whole SPA down with a blank page — a broken
// cart must degrade to an empty cart, never to a dead app.
export function readCart() {
  try {
    const parsed = JSON.parse(localStorage.getItem(KEY) || '[]')
    if (!Array.isArray(parsed)) return []
    // Drop rows that lost their id or quantity; a NaN soLuong would poison every
    // total on the screen.
    return parsed.filter(i => i && i.id != null && Number.isFinite(Number(i.soLuong)) && Number(i.soLuong) > 0)
  } catch {
    return []
  }
}

// module-level: mọi component dùng chung một giỏ
const items = ref(readCart())
// #176: id các dòng khách đã tích để thanh toán — chỉ lưu ở trình duyệt, mặc định không tích
const chon = ref(gonChon(docChon(), items.value))
watch([chon, () => items.value.map(i => i.id).join(',')], () => {
  const gon = gonChon(chon.value, items.value)
  if (gon.length !== chon.value.length) chon.value = gon
  ghiChon(chon.value)
}, { deep: true })

function luuMay() {
  try {
    localStorage.setItem(KEY, JSON.stringify(items.value))
  } catch {
    // quota / private mode — keep the in-memory cart working
  }
}

// ---- đồng bộ với giỏ trên server khi khách đã đăng nhập (UC-AD-57) ----
const CHU_KEY = 'bshoes_cart_owner'     // id khách mà giỏ trên máy đang là bản sao
const { customer, hetPhien } = useCustomerAuth()
const dangDongBo = ref(false)
let henGio = null
function docChu() { try { return localStorage.getItem(CHU_KEY) } catch { return null } }
function ghiChu(id) { try { id == null ? localStorage.removeItem(CHU_KEY) : localStorage.setItem(CHU_KEY, String(id)) } catch { /* bỏ qua */ } }
function nhanTuServer(ds) {
  items.value = (ds || []).map(tuServer)
  luuMay()
}
function loiPhien(e) { if (e?.response?.status === 401) hetPhien() }

/** Đẩy giỏ lên server (gộp nhiều thao tác liên tiếp thành một lần gửi). */
function dayLenServer() {
  const token = customer.value?.token
  if (!token) return
  clearTimeout(henGio)
  henGio = setTimeout(async () => {
    try { await gioHangApi.luuGio(lenServer(items.value), token) } catch (e) { loiPhien(e) }
  }, 400)
}

function persist() {
  luuMay()
  dayLenServer()
}

// Đăng nhập: gộp giỏ trên máy vào server (một lần). Tải lại trang khi đã đăng nhập: đọc giỏ
// server. Đăng xuất: xóa giỏ trên máy (giỏ vẫn còn trên server cho lần đăng nhập sau).
watch(() => customer.value?.token, async (token, cu) => {
  if (!token) {
    if (cu) { items.value = []; luuMay(); ghiChu(null) }
    return
  }
  const idKhach = customer.value?.id
  dangDongBo.value = true
  try {
    if (cachDongBo(docChu(), idKhach) === 'doc') {
      nhanTuServer(await gioHangApi.gioCuaToi(token))
    } else {
      nhanTuServer(await gioHangApi.gopGio(lenServer(items.value), token))
      ghiChu(idKhach)
    }
  } catch (e) {
    loiPhien(e)            // lỗi mạng: giữ giỏ trên máy như cũ
  } finally {
    dangDongBo.value = false
  }
}, { immediate: true })

export function useCart() {
  // Number(...) || 0 throughout: one bad row must not turn the badge and the
  // order total into NaN.
  const soLuong = computed(() => items.value.reduce((s, i) => s + (Number(i.soLuong) || 0), 0))
  const tongTien = computed(() => items.value.reduce((s, i) => s + (Number(i.gia) || 0) * (Number(i.soLuong) || 0), 0))

  /** p: { id, ten, gia, img, mauSize, ton, trangThai? } — id là id_san_pham_chi_tiet. tich = tích sẵn dòng (Mua ngay, #176). */
  function add(p, n = 1, { tich = false } = {}) {
    if (!p || p.id == null) return { ok: false, message: 'Sản phẩm không hợp lệ.' }
    const soLuongThem = Math.floor(Number(n) || 0)
    if (soLuongThem <= 0) return { ok: false, message: 'Số lượng phải lớn hơn 0.' }
    if (p.ton != null && p.ton <= 0) return { ok: false, message: 'Sản phẩm đã hết hàng.' }
    // UC-SP-04: biến thể ngừng bán / chỉ nhận đặt trước không vào giỏ được.
    if (p.trangThai != null) {
      const t = trangThaiSo(p.trangThai)
      if (t === TT_NGUNG_BAN) return { ok: false, message: 'Sản phẩm đã ngừng bán.' }
      if (t === TT_DAT_TRUOC) return { ok: false, message: 'Sản phẩm chỉ nhận đặt trước.' }
    }

    const line = items.value.find(i => i.id === p.id)
    const dangCo = line ? Number(line.soLuong) || 0 : 0
    if (p.ton != null && dangCo + soLuongThem > p.ton) {
      return { ok: false, message: `Chỉ còn ${p.ton} sản phẩm trong kho.` }
    }
    if (line) {
      line.soLuong = dangCo + soLuongThem
      // Refresh the stock snapshot: the line may have been sitting in the cart
      // since before a restock, and setQty() clamps against this copy.
      if (p.ton != null) line.ton = p.ton
    } else {
      items.value.push({
        id: p.id, ten: p.ten, gia: p.gia, img: p.img,
        mauSize: p.mauSize || '', ton: p.ton, soLuong: soLuongThem,
      })
    }
    if (tich && !chon.value.includes(p.id)) chon.value = [...chon.value, p.id]
    persist()
    return { ok: true }
  }

  function setQty(id, n) {
    const line = items.value.find(i => i.id === id)
    if (!line) return { ok: false, message: 'Không tìm thấy dòng hàng.' }
    const soLuongMoi = Math.floor(Number(n) || 0)
    if (soLuongMoi <= 0) return remove(id)
    if (line.ton != null && soLuongMoi > line.ton) {
      return { ok: false, message: `Chỉ còn ${line.ton} sản phẩm trong kho.` }
    }
    line.soLuong = soLuongMoi
    persist()
    return { ok: true }
  }

  function remove(id) {
    items.value = items.value.filter(i => i.id !== id)
    persist()
    return { ok: true }
  }

  function clear() {
    items.value = []
    persist()
  }

  /** Cập nhật tồn / giá / số lượng của các dòng theo kết quả kiểm tra với server (UC-AD-43). */
  function capNhatDong(ds) {
    let doi = false
    for (const p of ds || []) {
      const line = items.value.find(i => i.id === p.id)
      if (!line) continue
      if (p.ton != null) { line.ton = p.ton; doi = true }
      if (p.gia != null) { line.gia = p.gia; doi = true }
      if (p.soLuong != null && p.soLuong > 0) { line.soLuong = p.soLuong; doi = true }
    }
    if (doi) persist()
  }

  /** #176: tích / bỏ tích một hoặc nhiều dòng. */
  function datChon(ids, tich) {
    const ds = Array.isArray(ids) ? ids : [ids]
    chon.value = tich ? [...new Set([...chon.value, ...ds])] : chon.value.filter(id => !ds.includes(id))
  }
  /** #176: bỏ các dòng đã đặt hàng (dòng chưa tích ở lại giỏ). */
  function boDong(ids) {
    items.value = items.value.filter(i => !ids.includes(i.id))
    persist()
  }

  return { items, soLuong, tongTien, add, setQty, remove, clear, capNhatDong, dangDongBo, chon, datChon, boDong }
}
