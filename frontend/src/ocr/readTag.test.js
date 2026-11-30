import { createWorker } from 'tesseract.js'
import { LOAD_FAILED_MESSAGE, parseTagText, readTag, readTagText, READ_FAILED_MESSAGE } from './readTag'

// Tesseract.js and the canvas step need a real browser, so fake them here
vi.mock('tesseract.js', () => ({ createWorker: vi.fn() }))
vi.mock('./preprocess', () => ({ preprocessImage: vi.fn(async (file) => file) }))

const photo = new File(['fake jpg bytes'], 'tag.jpg', { type: 'image/jpeg' })

function fakeWorker({ text = '45% COTTON\n55% WOOL', recognize } = {}) {
  const worker = {
    recognize: recognize || vi.fn(async () => ({ data: { text } })),
    terminate: vi.fn(),
  }
  createWorker.mockImplementation(async (lang, oem, options) => {
    // Pretend Tesseract reports some progress
    options.logger({ status: 'loading language traineddata', progress: 0.5 })
    options.logger({ status: 'recognizing text', progress: 0.4 })
    return worker
  })
  return worker
}

const parsed = {
  items: [
    { material: 'Cotton', percentage: 45, matchedText: 'COTTON', confidence: 'EXACT' },
    { material: 'Wool', percentage: 55, matchedText: 'WOOL', confidence: 'EXACT' },
  ],
  total: 100,
  section: null,
  warnings: [],
}

afterEach(() => {
  vi.unstubAllGlobals()
  vi.clearAllMocks()
})

describe('readTagText', () => {
  it('reads the photo with Tesseract.js in English and returns the raw text', async () => {
    const worker = fakeWorker()
    const onProgress = vi.fn()

    const text = await readTagText(photo, { onProgress })

    expect(text).toBe('45% COTTON\n55% WOOL')
    expect(createWorker).toHaveBeenCalledWith('eng', 1, expect.any(Object))
    expect(worker.recognize).toHaveBeenCalledWith(photo)
    expect(onProgress).toHaveBeenCalledWith('preparing', 0.5)
    expect(onProgress).toHaveBeenCalledWith('reading', 0.4)
    expect(worker.terminate).toHaveBeenCalled()
  })

  it('gives a friendly message when Tesseract fails', async () => {
    const worker = fakeWorker({ recognize: vi.fn(async () => Promise.reject(new Error('worker crashed'))) })

    await expect(readTagText(photo)).rejects.toThrow(READ_FAILED_MESSAGE)
    expect(worker.terminate).toHaveBeenCalled()
  })

  it('explains when the reader itself cannot be downloaded', async () => {
    createWorker.mockRejectedValue(new Error('importScripts failed'))

    await expect(readTagText(photo)).rejects.toThrow(LOAD_FAILED_MESSAGE)
  })

  it('can be cancelled while reading', async () => {
    const worker = fakeWorker({ recognize: vi.fn(() => new Promise(() => {})) }) // never finishes
    const controller = new AbortController()

    const promise = readTagText(photo, { signal: controller.signal })
    await vi.waitFor(() => expect(worker.recognize).toHaveBeenCalled())
    controller.abort()

    await expect(promise).rejects.toMatchObject({ name: 'AbortError' })
    expect(worker.terminate).toHaveBeenCalled()
  })

  it('does nothing if already cancelled', async () => {
    const controller = new AbortController()
    controller.abort()

    await expect(readTagText(photo, { signal: controller.signal })).rejects.toMatchObject({ name: 'AbortError' })
    expect(createWorker).not.toHaveBeenCalled()
  })
})

describe('parseTagText', () => {
  it('sends the text to POST /api/ocr/parse', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response(JSON.stringify(parsed), { status: 200 })))

    const result = await parseTagText('45% COTTON\n55% WOOL')

    expect(result).toEqual(parsed)
    const [url, options] = fetch.mock.calls[0]
    expect(url).toBe('http://localhost:8080/api/ocr/parse')
    expect(options.method).toBe('POST')
    expect(JSON.parse(options.body)).toEqual({ text: '45% COTTON\n55% WOOL' })
  })

  it('explains when the backend cannot be reached', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => Promise.reject(new TypeError('Failed to fetch'))))

    await expect(parseTagText('45% COTTON')).rejects.toThrow("Couldn't reach the server")
  })
})

describe('readTag', () => {
  it('reads the photo, then parses the text', async () => {
    fakeWorker()
    vi.stubGlobal('fetch', vi.fn(async () => new Response(JSON.stringify(parsed), { status: 200 })))

    const result = await readTag(photo)

    expect(result).toEqual({ text: '45% COTTON\n55% WOOL', ...parsed })
  })
})