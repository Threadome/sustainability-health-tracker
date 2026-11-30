import { readTag } from './readTag'

afterEach(() => {
  vi.unstubAllGlobals()
})

const photo = new File(['fake jpg bytes'], 'tag.jpg', { type: 'image/jpeg' })

describe('readTag (THREAD-23 placeholder)', () => {
  it('sends the photo to POST /api/ocr/upload as the "file" field', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () =>
        new Response(JSON.stringify({ fileName: 'tag.jpg', contentType: 'image/jpeg', sizeBytes: 52000, message: 'Photo received' }), {
          status: 200,
        }),
      ),
    )

    const message = await readTag(photo)

    expect(message).toContain('Photo received (51 KB)')
    const [url, options] = fetch.mock.calls[0]
    expect(url).toBe('http://localhost:8080/api/ocr/upload')
    expect(options.method).toBe('POST')
    expect(options.body).toBeInstanceOf(FormData)
    expect(options.body.get('file').name).toBe('tag.jpg')
    // The browser must set the multipart Content-Type itself
    expect(options.headers['Content-Type']).toBeUndefined()
  })

  it("passes on the backend's friendly error", async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () =>
        new Response(
          JSON.stringify({ error: 'Please upload a JPG or PNG photo under 10 MB', details: ["That file isn't a JPG or PNG image."] }),
          { status: 400 },
        ),
      ),
    )

    await expect(readTag(photo)).rejects.toThrow('Please upload a JPG or PNG photo under 10 MB')
  })

  it('explains when the backend cannot be reached', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => {
        throw new TypeError('Failed to fetch')
      }),
    )

    await expect(readTag(photo)).rejects.toThrow("Couldn't reach the server")
  })
})