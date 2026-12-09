// Wired to /api/san-pham-ql (+ the attribute endpoints for the form selects) with a
// mock fallback when the backend is offline.
import { reactive } from 'vue'
import { useCrud } from './useCrud'
import { sanPhamApi } from '../api/sanPham'
import { catalogApi } from '../api/catalog'
import {
  sanPham,
  thuongHieuList as mockThuongHieu, chatLieuList as mockChatLieu,
  loaiSanPhamList as mockLoaiSanPham, kieuDangList as mockKieuDang,
  kieuCoGiayList as mockKieuCoGiay, kieuDayGiayList as mockKieuDayGiay,
  xuatXuList as mockXuatXu, mauSacList as mockMauSac, kichThuocList as mockKichCo,
} from '../mock/data'

export function useSanPham() {
  const crud = useCrud(sanPhamApi, sanPham, { searchKeys: ['ma', 'ten'] })

  // The views consume these as arrays (thuongHieuList.map(...)), so keep
  // them as stable reactive array references seeded from mock and filled in place from
  // the attribute endpoints when the backend is reachable. Backend tra thuộc tính
  // theo TÊN, nên form phải dùng đúng tên trong CSDL chứ không phải tên mock.
  const thuongHieuList = reactive([...mockThuongHieu])
  const chatLieuList = reactive([...mockChatLieu])
  const loaiSanPhamList = reactive([...mockLoaiSanPham])
  const kieuDangList = reactive([...mockKieuDang])
  const kieuCoGiayList = reactive([...mockKieuCoGiay])
  const kieuDayGiayList = reactive([...mockKieuDayGiay])
  const xuatXuList = reactive([...mockXuatXu])
  const mauSacList = reactive([...mockMauSac])
  const kichThuocList = reactive([...mockKichCo])

  const nguon = [
    ['thuong-hieu', thuongHieuList],
    ['chat-lieu', chatLieuList],
    ['loai-san-pham', loaiSanPhamList],
    ['kieu-dang', kieuDangList],
    ['kieu-co-giay', kieuCoGiayList],
    ['kieu-day-giay', kieuDayGiayList],
    ['xuat-su', xuatXuList],
    ['mau-sac', mauSacList],
    ['kich-co', kichThuocList],
  ]

  // #265: tên đang hoạt động (chưa tắt, chưa xóa) theo từng loại thuộc tính — ô lọc ở màn quản lý luôn hiện đủ
  const dangHoatDong = reactive(Object.fromEntries(nguon.map(([path]) => [path, []])))

  async function loadAttributes() {
    await Promise.all(nguon.map(async ([path, list]) => {
      try {
        const rows = await catalogApi(path).findAll()
        list.splice(0, list.length, ...rows.filter(x => x.trangThaiXoa !== true).map(x => x.ten))
        dangHoatDong[path] = rows.filter(x => x.trangThaiXoa !== true && x.trangThai !== false).map(x => x.ten)
      } catch (e) { console.warn(`API offline, using mock ${path}`, e) }
    }))
  }
  loadAttributes()

  // san-pham-ql deletes by `ma` (soft delete), not numeric id.
  // Honest: propagate errors so the view can surface them (no silent local fallback).
  async function remove(ma) {
    await sanPhamApi.remove(ma)
    await crud.load()
  }

  return {
    ...crud, remove, loadAttributes, dangHoatDong,
    thuongHieuList, chatLieuList, loaiSanPhamList, kieuDangList,
    kieuCoGiayList, kieuDayGiayList, xuatXuList, mauSacList, kichThuocList,
  }
}
