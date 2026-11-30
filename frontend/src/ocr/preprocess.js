// THREAD-24: clean up the photo before Tesseract.js reads it (the epic's plan, tested in THREAD-22):
// make the longest side about 1500 px, turn it grey, and stretch the contrast.
// On the hard sample this was the difference between gibberish and a readable tag.

export const TARGET_LONGEST_SIDE = 1500

// New width and height so the longest side is `target` px (smaller photos are scaled up too).
export function scaledSize(width, height, target = TARGET_LONGEST_SIDE) {
  const scale = target / Math.max(width, height)
  return { width: Math.round(width * scale), height: Math.round(height * scale) }
}

// Greyscale + contrast stretch, in place, on RGBA pixel data (what canvas getImageData gives you).
// The darkest 1% of pixels become black and the lightest 1% white, so faint print gets darker.
export function greyscaleAndBoostContrast(data) {
  const pixelCount = data.length / 4
  const histogram = new Array(256).fill(0)
  for (let i = 0; i < data.length; i += 4) {
    const grey = Math.round(0.299 * data[i] + 0.587 * data[i + 1] + 0.114 * data[i + 2])
    data[i] = grey
    histogram[grey] += 1
  }

  const cutoff = pixelCount * 0.01
  let low = 0
  for (let seen = 0; low < 255 && seen + histogram[low] <= cutoff; low++) seen += histogram[low]
  let high = 255
  for (let seen = 0; high > 0 && seen + histogram[high] <= cutoff; high--) seen += histogram[high]
  const range = Math.max(1, high - low)

  for (let i = 0; i < data.length; i += 4) {
    const stretched = Math.min(255, Math.max(0, Math.round(((data[i] - low) * 255) / range)))
    data[i] = stretched
    data[i + 1] = stretched
    data[i + 2] = stretched
  }
  return data
}

// Photo file -> cleaned-up PNG blob for Tesseract.js. Needs a real browser (canvas).
export async function preprocessImage(file) {
  const bitmap = await createImageBitmap(file)
  const { width, height } = scaledSize(bitmap.width, bitmap.height)
  const canvas = document.createElement('canvas')
  canvas.width = width
  canvas.height = height
  const ctx = canvas.getContext('2d')
  ctx.drawImage(bitmap, 0, 0, width, height)
  bitmap.close?.()
  const image = ctx.getImageData(0, 0, width, height)
  greyscaleAndBoostContrast(image.data)
  ctx.putImageData(image, 0, 0)
  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('Could not prepare the photo'))), 'image/png')
  })
}