// Sản phẩm yêu thích (UC-AD-56). Khách vãng lai: danh sách id lưu trên máy. Khách đã đăng nhập:
// lưu ở server (bảng yeu_thich) để đổi máy vẫn thấy — trên máy chỉ giữ bản sao.
import { ref, watch } from 'vue'
import { useCustomerAuth } from './useCustomerAuth'
import { yeuThichApi } from '../api/yeuThich'
import { docYeuThich, ghiYeuThich, batTat } from '../utils/yeuThich'
import { cachDongBo } from '../utils/gioServer'

const CHU_KEY = 'bshoes_yeu_thich_owner'     // id khách mà danh sách trên máy đang là bản sao
const ids = ref(docYeuThich())
const danhSach = ref([])                       // thẻ sản phẩm từ server (tab Yêu thích)
const { customer, hetPhien } = useCustomerAuth()

function docChu() { try { return localStorage.getItem(CHU_KEY) } catch { return null } }
function ghiChu(id) { try { id == null ? localStorage.removeItem(CHU_KEY) : localStorage.setItem(CHU_KEY, String(id)) } catch { /* bỏ qua */ } }
function nhanTuServer(ds) {
  danhSach.value = ds || []
  ids.value = danhSach.value.map(p => p.id)
  ghiYeuThich(ids.value)
}
function loiPhien(e) { if (e?.response?.status === 401) hetPhien() }

// Đăng nhập: gộp danh sách trên máy vào tài khoản (một lần). Tải lại trang: đọc lại từ server.
// Đăng xuất: xóa danh sách trên máy (vẫn còn trên server).
watch(() => customer.value?.token, async (token, cu) => {
  if (!token) {
    if (cu) { ids.value = []; danhSach.value = []; ghiYeuThich([]); ghiChu(null) }
    return
  }
  const idKhach = customer.value?.id
  try {
    if (cachDongBo(docChu(), idKhach) === 'doc') {
      nhanTuServer(await yeuThichApi.lay(token))
    } else {
      nhanTuServer(await yeuThichApi.gop(ids.value, token))
      ghiChu(idKhach)
    }
  } catch (e) {
    loiPhien(e)
  }
}, { immediate: true })

export function useYeuThich() {
  const laThich = (idSanPham) => idSanPham != null && ids.value.includes(Number(idSanPham))

  /** Bấm tim; trả về trạng thái mới (true = đã thích). Lỗi server thì trả lại như cũ rồi ném lỗi. */
  async function batTatThich(idSanPham) {
    const id = Number(idSanPham)
    const truoc = ids.value
    ids.value = batTat(truoc, id)
    ghiYeuThich(ids.value)
    const thich = ids.value.includes(id)
    const token = customer.value?.token
    if (token) {
      try {
        nhanTuServer(await (thich ? yeuThichApi.them(id, token) : yeuThichApi.xoa(id, token)))
      } catch (e) {
        ids.value = truoc
        ghiYeuThich(truoc)
        loiPhien(e)
        throw e
      }
    }
    return thich
  }

  async function taiDanhSach() {
    const token = customer.value?.token
    if (!token) return danhSach.value
    try { nhanTuServer(await yeuThichApi.lay(token)) } catch (e) { loiPhien(e); throw e }
    return danhSach.value
  }

  return { ids, danhSach, laThich, batTatThich, taiDanhSach }
}
