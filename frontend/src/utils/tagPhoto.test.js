import { formatFileSize, MAX_TAG_PHOTO_BYTES, TAG_PHOTO_ERROR, validateTagPhoto } from './tagPhoto'

// Makes a File of the given size without allocating that much memory
function fakeFile(name, type, size) {
  const file = new File(['x'], name, { type })
  Object.defineProperty(file, 'size', { value: size })
  return file
}

describe('validateTagPhoto', () => {
  it('accepts JPG and PNG photos', () => {
    expect(validateTagPhoto(fakeFile('tag.jpg', 'image/jpeg', 2_000_000))).toBeNull()
    expect(validateTagPhoto(fakeFile('tag.png', 'image/png', 500_000))).toBeNull()
  })

  it('accepts a photo of exactly 10 MB', () => {
    expect(validateTagPhoto(fakeFile('tag.jpg', 'image/jpeg', MAX_TAG_PHOTO_BYTES))).toBeNull()
  })

  it('rejects photos over 10 MB', () => {
    expect(validateTagPhoto(fakeFile('tag.jpg', 'image/jpeg', MAX_TAG_PHOTO_BYTES + 1))).toBe(TAG_PHOTO_ERROR)
  })

  it('rejects other file types, including other image types', () => {
    expect(validateTagPhoto(fakeFile('tag.pdf', 'application/pdf', 1000))).toBe(TAG_PHOTO_ERROR)
    expect(validateTagPhoto(fakeFile('tag.heic', 'image/heic', 1000))).toBe(TAG_PHOTO_ERROR)
    expect(validateTagPhoto(fakeFile('tag.gif', 'image/gif', 1000))).toBe(TAG_PHOTO_ERROR)
  })

  it('rejects empty files and no file', () => {
    expect(validateTagPhoto(fakeFile('tag.jpg', 'image/jpeg', 0))).toBe(TAG_PHOTO_ERROR)
    expect(validateTagPhoto(null)).toBe(TAG_PHOTO_ERROR)
  })
})

describe('formatFileSize', () => {
  it('shows KB under 1 MB and MB above', () => {
    expect(formatFileSize(52_000)).toBe('51 KB')
    expect(formatFileSize(2_400_000)).toBe('2.3 MB')
    expect(formatFileSize(10)).toBe('1 KB')
  })
})