import { render, screen } from '@testing-library/react'
import NewScanPage from './NewScanPage'

afterEach(() => {
  vi.unstubAllGlobals()
})

function stubFetch(impl) {
  vi.stubGlobal('fetch', vi.fn(impl))
}

describe('NewScanPage', () => {
  it('shows "Backend connected" when /api/health answers ok', async () => {
    stubFetch(async () => new Response(JSON.stringify({ status: 'ok' }), { status: 200 }))

    render(<NewScanPage />)

    expect(await screen.findByText('Backend connected')).toBeInTheDocument()
    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/health', expect.anything())
  })

  it('shows "Backend offline" when the request fails', async () => {
    stubFetch(async () => {
      throw new TypeError('Failed to fetch')
    })

    render(<NewScanPage />)

    expect(await screen.findByText('Backend offline')).toBeInTheDocument()
  })
})
