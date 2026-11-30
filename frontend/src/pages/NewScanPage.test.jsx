import { act, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import NewScanPage from './NewScanPage'
import { readTag } from '../ocr/readTag'

// THREAD-25: don't run the real tag reader in tests, we decide what it "reads"
vi.mock('../ocr/readTag', () => ({ readTag: vi.fn() }))

afterEach(() => {
  vi.unstubAllGlobals()
})

// The entry form on this page navigates on submit, so it needs a router around it.
function renderPage() {
  return render(
    <MemoryRouter>
      <NewScanPage />
    </MemoryRouter>,
  )
}

function stubFetch(impl) {
  vi.stubGlobal('fetch', vi.fn(impl))
}

describe('NewScanPage', () => {
  it('shows "Backend connected" when /api/health answers ok', async () => {
    stubFetch(async () => new Response(JSON.stringify({ status: 'ok' }), { status: 200 }))

    renderPage()

    expect(await screen.findByText('Backend connected')).toBeInTheDocument()
    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/health', expect.anything())
  })

  it('shows "Backend offline" when the request fails', async () => {
    stubFetch(async () => {
      throw new TypeError('Failed to fetch')
    })

    renderPage()

    expect(await screen.findByText('Backend offline')).toBeInTheDocument()
  })

  // THREAD-23
  it('shows the "Scan a tag photo" section above the entry form', async () => {
    stubFetch(async () => new Response(JSON.stringify({ status: 'ok' }), { status: 200 }))

    renderPage()

    expect(screen.getByRole('heading', { name: 'Scan a tag photo' })).toBeInTheDocument()
    expect(screen.getByLabelText('Choose a tag photo')).toBeInTheDocument()
    await screen.findByText('Backend connected')
  })

  // THREAD-25
  describe('filling in the form from a tag photo', () => {
    beforeEach(() => {
      URL.createObjectURL = vi.fn(() => 'blob:preview')
      URL.revokeObjectURL = vi.fn()
      stubFetch(async (url) => {
        const body = String(url).endsWith('/api/materials')
          ? [
              { id: 1, name: 'Cotton', sustainabilityScore: 70, healthScore: 70 },
              { id: 2, name: 'Polyester', sustainabilityScore: 35, healthScore: 40 },
            ]
          : { status: 'ok' }
        return new Response(JSON.stringify(body), { status: 200 })
      })
    })

    async function readPhoto() {
      renderPage()
      await screen.findByRole('option', { name: 'Cotton' })
      fireEvent.change(screen.getByLabelText('Choose a tag photo'), {
        target: { files: [new File(['x'], 'tag.jpg', { type: 'image/jpeg' })] },
      })
      await act(async () => fireEvent.click(screen.getByRole('button', { name: 'Read tag' })))
    }

    it('puts what was read into the form', async () => {
      readTag.mockResolvedValue({
        text: '65% POLYESTER\n35% COTTON',
        items: [
          { material: 'Polyester', percentage: 65, matchedText: 'POLYESTER', confidence: 'EXACT' },
          { material: 'Cotton', percentage: 35, matchedText: 'COTTON', confidence: 'EXACT' },
        ],
        total: 100,
        section: null,
        warnings: [],
      })

      await readPhoto()

      expect(
        await screen.findByText('We filled this in from your photo. Please check it before calculating.'),
      ).toBeInTheDocument()
      expect(screen.getAllByRole('combobox', { name: 'Material' }).map((s) => s.value)).toEqual(['Polyester', 'Cotton'])
      expect(screen.getAllByPlaceholderText('%').map((i) => i.value)).toEqual(['65', '35'])
      expect(screen.getByRole('button', { name: 'Get scores' })).toBeEnabled()
    })

    it('leaves the form empty when nothing could be read', async () => {
      readTag.mockResolvedValue({ text: 'zz', items: [], total: 0, section: null, warnings: [] })

      await readPhoto()

      expect(
        await screen.findByText("We couldn't read this tag. Try another photo or enter the materials below."),
      ).toBeInTheDocument()
      expect(screen.queryByText(/We filled this in from your photo/)).not.toBeInTheDocument()
      expect(screen.getByRole('combobox', { name: 'Material' }).value).toBe('')
      expect(screen.getByPlaceholderText('%').value).toBe('')
    })
  
    it('clears rows from an earlier photo when the next photo reads nothing', async () => {
      readTag.mockResolvedValueOnce({
        text: '100% COTTON',
        items: [{ material: 'Cotton', percentage: 100, matchedText: 'COTTON', confidence: 'EXACT' }],
        total: 100,
        section: null,
        warnings: [],
      })
      readTag.mockResolvedValueOnce({ text: 'zz', items: [], total: 0, section: null, warnings: [] })

      await readPhoto()
      expect(await screen.findByText(/We filled this in from your photo/)).toBeInTheDocument()
      fireEvent.change(screen.getByLabelText('Choose a tag photo'), {
        target: { files: [new File(['y'], 'other.jpg', { type: 'image/jpeg' })] },
      })
      await act(async () => fireEvent.click(screen.getByRole('button', { name: 'Read tag' })))

      expect(await screen.findByText(/We couldn't read this tag/)).toBeInTheDocument()
      expect(screen.queryByText(/We filled this in from your photo/)).not.toBeInTheDocument()
      expect(screen.getByRole('combobox', { name: 'Material' }).value).toBe('')
    })
  })
})