import { describe, it, expect } from 'vitest'
import { bangBaoCao, baoCaoCsv, baoCaoXlsHtml } from './baoCao'

const bc = {
  tuNgay: '2026-10-01', denNgay: '2026-10-29', nhom: 'ngay',
  theoKy: [{ ky: '2026-10-01', taiQuay: 1000000, online: 300000, thuan: 1300000, doanhThu: 1500000, hoanTra: 200000, soDonTaiQuay: 2, soDonOnline: 1 }],
  tong: { ky: 'Tổng', taiQuay: 1000000, online: 300000, thuan: 1300000, doanhThu: 1500000, hoanTra: 200000, soDonTaiQuay: 2, soDonOnline: 1 },
  huy: [{ kenh: 'Tất cả', soDon: 8, soHuy: 1, tiLe: 12.5 }],
  traTheoSanPham: [{ tenSanPham: 'Giày "Air", bản 2', daBan: 3, daTra: 1, tiLe: 33.3 }],
  traTheoLyDo: [{ lyDo: 'Sai size', soLuong: 2, soPhieu: 2 }],
  banCham: [{ sku: 'C', tenSanPham: 'Puma <RS>', mauSac: 'Đỏ', kichCo: '42', soLuongTon: 2, daBan: 0, ngayBanCuoi: null, soNgayChuaBan: 150, giaTriTon: 1800000 }],
  tonKho: { soLuong: 11, giaTriGiaBan: 10000000, giaTriGiaNhap: 4000000, soThieuGiaNhap: 1 },
}

describe('baoCao — xuất báo cáo kinh doanh (UC-AD-65)', () => {
  it('đủ 6 phần, dòng Tổng nằm cuối bảng doanh thu', () => {
    const b = bangBaoCao(bc)
    expect(b.map(x => x.tieuDe.split(' (')[0])).toEqual(['Doanh thu theo kênh', 'Tỉ lệ hủy đơn', 'Tỉ lệ trả hàng theo sản phẩm', 'Trả hàng theo lý do', 'Sản phẩm bán chậm', 'Giá trị tồn kho'])
    expect(b[0].dong.at(-1)[0]).toBe('Tổng')
    expect(b[4].dong[0][6]).toBe('Chưa bán')
    expect(bangBaoCao(null)).toEqual([])
  })

  it('CSV có BOM, CRLF, ô chứa dấu phẩy / nháy được bọc và nhân đôi nháy', () => {
    const csv = baoCaoCsv(bc)
    expect(csv.startsWith('﻿')).toBe(true)
    expect(csv).toContain('Kỳ,Tại quầy,Online,Doanh thu thuần')
    expect(csv).toContain('2026-10-01,1000000,300000,1300000,1500000,200000,2,1\r\n')
    expect(csv).toContain('"Giày ""Air"", bản 2",3,1,33.3')
    expect(csv).toContain('\r\n\r\nTỉ lệ hủy đơn\r\n')
  })

  it('Excel: escape HTML, mỗi phần một bảng', () => {
    const h = baoCaoXlsHtml(bc)
    expect(h.match(/<table/g)).toHaveLength(6)
    expect(h).toContain('Puma &lt;RS&gt;')
  })
})
