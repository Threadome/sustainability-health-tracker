import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useParams } from 'react-router-dom'
import HistoryPage from './HistoryPage'

// Shape of GET /api/scans (THREAD-20), already newest first
const SCANS = [
  {
    id: 7,
    materials: [
      { material: 'Cotton', percentage: 90 },
      { material: 'Elastane', percentage: 10 },
    ],
    sustainabilityScore: 65,
    healthScore: 66,
    createdAt: '2026-11-24T10:15:00Z',
  },
  {
    id: 3,
    materials: [{ material: 'Polyester', percentage: 100 }],
    sustainabilityScore: 30,
    healthScore: 35,
    createdAt: '2026-11-02T08:00:00Z',
  },
]

afterEach(() => {
  vi.unstubAllGlobals()
})

function stubFetch(impl) {
  vi.stubGlobal('fetch', vi.fn(impl))
}

function OpenedScan() {
  const { id } = useParams()
  return <h2>Results for scan {id}</h2>
}

function renderHistory() {
  return render(
    <MemoryRouter initialEntries={['/history']}>
      <Routes>
        <Route path="/" element={<h2>Entry form</h2>} />
        <Route path="/history" element={<HistoryPage />} />
        <Route path="/results/:id" element={<OpenedScan />} />
      </Routes>
    </MemoryRouter>,
  )
}

describe('HistoryPage (THREAD-20)', () => {
  it('loads saved scans from GET /api/scans, showing a loading state first', async () => {
    let answer
    stubFetch(() => new Promise((resolve) => (answer = resolve)))

    renderHistory()

    expect(screen.getByRole('status')).toHaveTextContent('Loading your saved scans...')
    expect(fetch).toHaveBeenCalledWith(
      'http://localhost:8080/api/scans',
      expect.objectContaining({ method: 'GET' }),
    )

    answer(new Response(JSON.stringify(SCANS), { status: 200 }))
    expect(await screen.findByRole('list', { name: 'Saved scans' })).toBeInTheDocument()
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })

  it('shows each scan with its materials, date and scores, in the order the API sent', async () => {
    stubFetch(async () => new Response(JSON.stringify(SCANS), { status: 200 }))

    renderHistory()

    const items = within(await screen.findByRole('list', { name: 'Saved scans' })).getAllByRole(
      'listitem',
    )
    expect(items).toHaveLength(2)

    const [newest, oldest] = items
    expect(newest).toHaveTextContent('90% Cotton, 10% Elastane')
    expect(newest.querySelector('time')).toHaveAttribute('datetime', '2026-11-24T10:15:00Z')
    expect(newest).toHaveTextContent('Sustainability 65 Good')
    expect(newest).toHaveTextContent('Health 66 Good')

    expect(oldest).toHaveTextContent('100% Polyester')
    expect(oldest.querySelector('time')).toHaveAttribute('datetime', '2026-11-02T08:00:00Z')
    expect(oldest).toHaveTextContent('Sustainability 30 Poor')
    expect(oldest).toHaveTextContent('Health 35 Poor')
  })

  it('opens a scan on the results page when clicked', async () => {
    stubFetch(async () => new Response(JSON.stringify(SCANS), { status: 200 }))

    renderHistory()
    fireEvent.click(await screen.findByRole('link', { name: /100% Polyester/ }))

    expect(screen.getByRole('heading', { name: 'Results for scan 3' })).toBeInTheDocument()
  })

  it('says when there are no saved scans yet', async () => {
    stubFetch(async () => new Response('[]', { status: 200 }))

    renderHistory()

    expect(await screen.findByText(/haven't saved any scans yet/)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('link', { name: 'Score an item' }))
    expect(screen.getByRole('heading', { name: 'Entry form' })).toBeInTheDocument()
  })

  it('shows an error when the API fails', async () => {
    stubFetch(
      async () => new Response(JSON.stringify({ error: 'Something went wrong' }), { status: 500 }),
    )

    renderHistory()

    expect(await screen.findByRole('alert')).toHaveTextContent(
      "We couldn't load your saved scans. Something went wrong",
    )
  })
  // THREAD-27
  it('asks the user to log in when the API says they are not logged in (401)', async () => {
    stubFetch(
      async () => new Response(JSON.stringify({ error: 'You are not logged in.' }), { status: 401 }),
    )

    renderHistory()

    expect(await screen.findByText(/saved scans are private to your account/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Log in' })).toHaveAttribute('href', '/login')
    expect(screen.getByRole('link', { name: 'create an account' })).toHaveAttribute('href', '/register')
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})

describe('HistoryPage deleting a scan (THREAD-21)', () => {
  // GET /api/scans answers with SCANS; DELETE /api/scans/:id answers with deleteResponse()
  function stubListAndDelete(deleteResponse) {
    stubFetch(async (url, options) =>
      options?.method === 'DELETE' ? deleteResponse() : new Response(JSON.stringify(SCANS), { status: 200 }),
    )
  }

  const deleteCalls = () => fetch.mock.calls.filter(([, options]) => options?.method === 'DELETE')

  async function savedScans() {
    return within(await screen.findByRole('list', { name: 'Saved scans' })).getAllByRole('listitem')
  }

  it('has a Delete button on each saved scan', async () => {
    stubListAndDelete(async () => new Response(null, { status: 204 }))

    renderHistory()
    await savedScans()

    expect(screen.getByRole('button', { name: 'Delete scan: 90% Cotton, 10% Elastane' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Delete scan: 100% Polyester' })).toBeInTheDocument()
  })

  it('asks for confirmation before deleting anything', async () => {
    stubListAndDelete(async () => new Response(null, { status: 204 }))

    renderHistory()
    await savedScans()
    fireEvent.click(screen.getByRole('button', { name: 'Delete scan: 100% Polyester' }))

    const confirm = screen.getByRole('group', { name: 'Confirm delete' })
    expect(confirm).toHaveTextContent('Delete this scan?')
    expect(deleteCalls()).toHaveLength(0)
  })

  it('deletes the scan after confirming and removes it from the list', async () => {
    stubListAndDelete(async () => new Response(null, { status: 204 }))

    renderHistory()
    await savedScans()
    fireEvent.click(screen.getByRole('button', { name: 'Delete scan: 100% Polyester' }))
    fireEvent.click(screen.getByRole('button', { name: 'Yes, delete' }))

    await waitFor(() => expect(screen.queryByText('100% Polyester')).not.toBeInTheDocument())
    expect(deleteCalls()).toEqual([['http://localhost:8080/api/scans/3', expect.objectContaining({ method: 'DELETE' })]])
    expect(await savedScans()).toHaveLength(1)
    expect(screen.getByText('90% Cotton, 10% Elastane')).toBeInTheDocument()
  })

  it('keeps the scan when the user cancels', async () => {
    stubListAndDelete(async () => new Response(null, { status: 204 }))

    renderHistory()
    await savedScans()
    fireEvent.click(screen.getByRole('button', { name: 'Delete scan: 100% Polyester' }))
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(screen.queryByRole('group', { name: 'Confirm delete' })).not.toBeInTheDocument()
    expect(await savedScans()).toHaveLength(2)
    expect(deleteCalls()).toHaveLength(0)
  })

  it('shows the error and keeps the scan when deleting fails', async () => {
    stubListAndDelete(async () => new Response(JSON.stringify({ error: 'Something went wrong' }), { status: 500 }))

    renderHistory()
    await savedScans()
    fireEvent.click(screen.getByRole('button', { name: 'Delete scan: 100% Polyester' }))
    fireEvent.click(screen.getByRole('button', { name: 'Yes, delete' }))

    expect(await screen.findByText("We couldn't delete this scan. Something went wrong")).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Try again' })).toBeEnabled()
    expect(await savedScans()).toHaveLength(2)
  })

  it('drops a scan that was already deleted (404) from the list', async () => {
    stubListAndDelete(async () => new Response(JSON.stringify({ error: 'Scan 3 not found' }), { status: 404 }))

    renderHistory()
    await savedScans()
    fireEvent.click(screen.getByRole('button', { name: 'Delete scan: 100% Polyester' }))
    fireEvent.click(screen.getByRole('button', { name: 'Yes, delete' }))

    await waitFor(() => expect(screen.queryByText('100% Polyester')).not.toBeInTheDocument())
    expect(await savedScans()).toHaveLength(1)
  })
})