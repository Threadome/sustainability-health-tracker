import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import NewScanPage from './NewScanPage'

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
})