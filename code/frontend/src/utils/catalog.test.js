import { describe, it, expect } from 'vitest'
import { phanTramGiam } from './catalog'

describe('giá sau giảm (UC-SP-05)', () => {
  it('% giảm làm tròn, không giảm thì 0', () => {
    expect(phanTramGiam(2890000, 2601000)).toBe(10)
    expect(phanTramGiam(1000, 1000)).toBe(0)
    expect(phanTramGiam(1000, 1200)).toBe(0)
    expect(phanTramGiam(0, 0)).toBe(0)
  })
})
