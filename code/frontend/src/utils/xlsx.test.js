import { describe, it, expect } from 'vitest'
import { oTuChu, tenCot, sheetTuCsv, taoXlsx, crc32, dongTuCsv } from './xlsx'
import { buildCsv } from './csv'

const giaiZip = (u8) => {
  // đọc lại ZIP "store" vừa tạo: tên tệp → nội dung chữ
  const dv = new DataView(u8.buffer, u8.byteOffset, u8.byteLength)
  const out = {}
  let p = 0
  while (dv.getUint32(p, true) === 0x04034b50) {
    const n = dv.getUint32(p + 18, true), lt = dv.getUint16(p + 26, true)
    const ten = new TextDecoder().decode(u8.subarray(p + 30, p + 30 + lt))
    const data = u8.subarray(p + 30 + lt, p + 30 + lt + n)
    expect(dv.getUint32(p + 14, true)).toBe(crc32(data))
    out[ten] = new TextDecoder().decode(data)
    p += 30 + lt + n
  }
  return out
}

describe('#267 xuất Excel .xlsx', () => {
  it('đổi chữ sang ô: tiền, số, SĐT / mã giữ chữ', () => {
    expect(oTuChu('3.000.000 ₫')).toEqual({ v: 3000000, k: 4 })
    expect(oTuChu('-50.000 ₫')).toEqual({ v: -50000, k: 4 })
    expect(oTuChu('23')).toEqual({ v: 23, k: 3 })
    expect(oTuChu('1.250')).toEqual({ v: 1250, k: 3 })
    expect(oTuChu('0912345678').k).toBe(2)
    expect(oTuChu('SPCT1348-BLACK-SIZE36').k).toBe(2)
    expect(oTuChu('41.5').k).toBe(2)
    expect(oTuChu('09/12/2026').k).toBe(2)
    expect(oTuChu('12345678901234567').k).toBe(2)
  })
  it('tên cột A, Z, AA, AZ', () => {
    expect([0, 25, 26, 51].map(tenCot)).toEqual(['A', 'Z', 'AA', 'AZ'])
  })
  it('CSV (có BOM, ô có dấu phẩy / ngoặc kép) → sheet: dòng đầu là tiêu đề', () => {
    const csv = buildCsv([{ a: 'Giày "A", đen', b: '3.000.000 ₫' }], [{ key: 'a', label: 'Tên' }, { key: 'b', label: 'Giá bán' }])
    const sh = sheetTuCsv(csv, 'SP')
    expect(sh.dong).toEqual([{ o: ['Tên', 'Giá bán'], kieu: 'dau' }, { o: ['Giày "A", đen', '3.000.000 ₫'], kieu: undefined }])
  })
  it('CSV nhiều phần (báo cáo) → tên phần là tiêu đề, dòng kế là tiêu đề cột', () => {
    const sh = sheetTuCsv('﻿"Doanh thu"\r\n"Kỳ","Tiền"\r\n"T1","100"\r\n\r\n"Top"\r\n"SP","SL"\r\n"A","2"\r\n')
    expect(sh.dong.map(d => d.kieu)).toEqual(['tieu-de', 'dau', undefined, undefined, 'tieu-de', 'dau', undefined])
  })
  it('file .xlsx: đủ phần, cột / tiền / số / chữ đúng kiểu, cố định dòng tiêu đề, có bộ lọc', () => {
    const csv = buildCsv([{ ma: 'SP153', sl: '23', gia: '3.000.000 ₫', sdt: '0912345678' }],
      [{ key: 'ma', label: 'Mã' }, { key: 'sl', label: 'Tồn' }, { key: 'gia', label: 'Giá bán' }, { key: 'sdt', label: 'SĐT' }])
    const f = giaiZip(taoXlsx([sheetTuCsv(csv, 'Biến thể')]))
    expect(Object.keys(f)).toEqual(['[Content_Types].xml', '_rels/.rels', 'xl/workbook.xml', 'xl/_rels/workbook.xml.rels', 'xl/styles.xml', 'xl/worksheets/sheet1.xml'])
    const s = f['xl/worksheets/sheet1.xml']
    expect(s).toContain('<c r="A1" s="1" t="inlineStr"><is><t xml:space="preserve">Mã</t>')
    expect(s).toContain('<c r="B2" s="3"><v>23</v></c>')
    expect(s).toContain('<c r="C2" s="4"><v>3000000</v></c>')
    expect(s).toContain('<c r="D2" s="2" t="inlineStr"><is><t xml:space="preserve">0912345678</t>')
    expect(s).toContain('state="frozen"')
    expect(s).toContain('<autoFilter ref="A1:D2"/>')
    expect(f['xl/workbook.xml']).toContain('name="Biến thể"')
  })
  it('ký tự đặc biệt XML được thoát', () => {
    const s = giaiZip(taoXlsx([{ ten: 'a/b', dong: [{ o: ['<x> & "y"'] }] }]))
    expect(s['xl/worksheets/sheet1.xml']).toContain('&lt;x&gt; &amp; &quot;y&quot;')
    expect(s['xl/workbook.xml']).toContain('name="a b"')
  })
  it('dòng trống trong CSV giữ làm dòng cách', () => {
    expect(dongTuCsv('"a"\r\n\r\n"b"')).toEqual([['a'], [], ['b']])
  })
})
