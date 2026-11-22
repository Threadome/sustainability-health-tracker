import { formatNumber, ratingBand } from './ratingBand'

describe('ratingBand', () => {
  it.each([
    [100, 'Excellent'],
    [80, 'Excellent'],
    [79, 'Good'],
    [60, 'Good'],
    [59, 'Fair'],
    [40, 'Fair'],
    [39, 'Poor'],
    [20, 'Poor'],
    [19, 'Very poor'],
    [0, 'Very poor'],
  ])('labels %i as %s (rubric bands)', (score, label) => {
    expect(ratingBand(score).label).toBe(label)
  })
})

describe('formatNumber', () => {
  it('drops the decimal for whole numbers and keeps one place otherwise', () => {
    expect(formatNumber(90)).toBe('90')
    expect(formatNumber(63)).toBe('63')
    expect(formatNumber(2.5)).toBe('2.5')
    expect(formatNumber(33.3333)).toBe('33.3')
  })
})