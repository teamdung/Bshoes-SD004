import { describe, it, expect } from 'vitest'
import { chayHangLoat, moTaKetQua, tienThuHo, phieuGiaoHtml } from './donGiao'

describe('donGiao — xử lý nhiều đơn (UC-AD-64)', () => {
  it('một đơn lỗi không làm hỏng các đơn còn lại, báo rõ đơn nào lỗi', async () => {
    const goi = []
    const kq = await chayHangLoat([{ ma: 'HD1' }, { ma: 'HD2' }, { ma: 'HD3' }], async d => {
      goi.push(d.ma)
      if (d.ma === 'HD2') throw { response: { data: { message: "Chỉ đơn 'Đã xác nhận' mới chuyển sang 'Đang giao'." } } }
    })
    expect(goi).toEqual(['HD1', 'HD2', 'HD3'])
    expect(kq.ok).toEqual(['HD1', 'HD3'])
    expect(kq.loi).toEqual([{ ma: 'HD2', lyDo: "Chỉ đơn 'Đã xác nhận' mới chuyển sang 'Đang giao'." }])
    expect(moTaKetQua('Bắt đầu giao', kq)).toBe("Bắt đầu giao: 2 đơn xong, 1 đơn lỗi — HD2: Chỉ đơn 'Đã xác nhận' mới chuyển sang 'Đang giao'.")
  })
})

describe('donGiao — phiếu giao hàng', () => {
  const don = { ma: 'HD7', tenNguoiNhan: 'Phạm Ngọc Lan', soDienThoai: '0911000004', diaChi: '12 Hàng Bài <Hà Nội>',
    tienConThieu: 1590000, chiTiet: [{ ten: 'Converse Chuck Taylor', soLuong: 2 }] }

  it('tiền thu hộ = số còn thiếu của đơn; đã trả đủ thì 0', () => {
    expect(tienThuHo(don)).toBe(1590000)
    expect(tienThuHo({ tienConThieu: 0 })).toBe(0)
    expect(tienThuHo({})).toBe(0)
  })

  it('mỗi đơn một trang: mã + QR, người nhận, SĐT, địa chỉ (đã escape), COD, sản phẩm', () => {
    const html = phieuGiaoHtml([don, { ...don, ma: 'HD8', tienConThieu: 0 }], ma => `<svg data-ma="${ma}"></svg>`)
    expect(html.match(/class="phieu"/g)).toHaveLength(2)
    expect(html).toContain('<svg data-ma="HD7"></svg>')
    expect(html).toContain('Phạm Ngọc Lan')
    expect(html).toContain('0911000004')
    expect(html).toContain('12 Hàng Bài &lt;Hà Nội&gt;')
    expect(html).toContain('Thu hộ (COD): <b>1.590.000 ₫</b>')
    expect(html).toContain('<b>0 ₫</b> — đã thanh toán')
    expect(html).toContain('Converse Chuck Taylor</td><td class="c">2')
  })
})
