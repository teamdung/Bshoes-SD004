import { describe, it, expect } from 'vitest'
import { ref, nextTick } from 'vue'
import { usePhanTrang, MOI_TRANG_QUAN_LY } from './usePhanTrang'

const day = (n) => Array.from({ length: n }, (_, i) => i + 1)

describe('usePhanTrang (#151)', () => {
  it('mặc định 15 dòng / trang', () => {
    expect(MOI_TRANG_QUAN_LY).toBe(15)
    const { dong, batDau, trang } = usePhanTrang(ref(day(40)))
    expect(trang.value).toBe(1)
    expect(dong.value).toEqual(day(15))
    expect(batDau.value).toBe(0)
  })

  it('≤ 15 dòng: một trang, đủ cả', () => {
    const { dong } = usePhanTrang(ref(day(15)))
    expect(dong.value).toHaveLength(15)
  })

  it('sang trang: đúng dòng, STT tiếp nối; trang cuối thiếu dòng', () => {
    const p = usePhanTrang(ref(day(40)))
    p.trang.value = 2
    expect(p.dong.value[0]).toBe(16)
    expect(p.batDau.value).toBe(15)
    p.trang.value = 3
    expect(p.dong.value).toEqual([31, 32, 33, 34, 35, 36, 37, 38, 39, 40])
  })

  it('trang ngoài khoảng bị kẹp về trang hợp lệ', () => {
    const p = usePhanTrang(ref(day(20)))
    p.trang.value = 99
    expect(p.trang.value).toBe(2)
    p.trang.value = 0
    expect(p.trang.value).toBe(1)
  })

  it('đổi bộ lọc (số dòng đổi) → về trang 1; sửa tại chỗ (số dòng giữ) → giữ trang', async () => {
    const ds = ref(day(40))
    const p = usePhanTrang(ds)
    p.trang.value = 3
    ds.value = day(40).map(x => x * 10)
    await nextTick()
    expect(p.trang.value).toBe(3)
    ds.value = day(18)
    await nextTick()
    expect(p.trang.value).toBe(1)
  })
})
