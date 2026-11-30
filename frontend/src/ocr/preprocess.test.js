import { greyscaleAndBoostContrast, scaledSize } from './preprocess'

describe('scaledSize', () => {
  it('makes the longest side 1500 px and keeps the shape', () => {
    expect(scaledSize(3000, 4000)).toEqual({ width: 1125, height: 1500 })
    expect(scaledSize(900, 700)).toEqual({ width: 1500, height: 1167 })
  })
})

describe('greyscaleAndBoostContrast', () => {
  // RGBA pixels
  function pixels(...rgb) {
    return new Uint8ClampedArray(rgb.flatMap(([r, g, b]) => [r, g, b, 255]))
  }

  it('turns colours grey', () => {
    const data = greyscaleAndBoostContrast(pixels([200, 0, 0], [0, 200, 0], [0, 0, 200], [100, 100, 100]))
    for (let i = 0; i < data.length; i += 4) {
      expect(data[i]).toBe(data[i + 1])
      expect(data[i + 1]).toBe(data[i + 2])
    }
  })

  it('stretches faint grey-on-grey print to black on white', () => {
    // A woven label: text at 90, background at 170
    const data = greyscaleAndBoostContrast(pixels([90, 90, 90], [170, 170, 170], [170, 170, 170], [90, 90, 90]))
    expect([data[0], data[4], data[8], data[12]]).toEqual([0, 255, 255, 0])
  })

  it('leaves the alpha channel alone', () => {
    const data = greyscaleAndBoostContrast(pixels([10, 20, 30], [240, 230, 220]))
    expect(data[3]).toBe(255)
    expect(data[7]).toBe(255)
  })
})