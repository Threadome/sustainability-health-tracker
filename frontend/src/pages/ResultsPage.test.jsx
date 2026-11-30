import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import ResultsPage from './ResultsPage'

// Shape of POST /api/scores from THREAD-17 (90% Cotton, 10% Elastane).
const SCORES = {
  sustainabilityScore: 65,
  healthScore: 66,
  breakdown: [
    {
      material: 'Cotton',
      percentage: 90.0,
      known: true,
      sustainabilityScore: 70,
      sustainabilityContribution: 63.0,
      healthScore: 70,
      healthContribution: 63.0,
    },
    {
      material: 'Elastane',
      percentage: 10.0,
      known: true,
      sustainabilityScore: 20,
      sustainabilityContribution: 2.0,
      sustainabilityReason: 'Made from oil, hard to recycle.',
      healthScore: 25,
      healthContribution: 2.5,
      healthReason: 'Traps heat and sweat.',
    },
  ],
}

const MATERIALS = [
  { material: 'Cotton', percentage: 90 },
  { material: 'Elastane', percentage: 10 },
]

afterEach(() => {
  vi.unstubAllGlobals()
})

function stubFetch(impl) {
  vi.stubGlobal('fetch', vi.fn(impl))
}

const okJson = (body) => async () => new Response(JSON.stringify(body), { status: 200 })

function renderResults(state = { materials: MATERIALS }) {
  return render(
    <MemoryRouter initialEntries={[{ pathname: '/results', state }]}>
      <Routes>
        <Route path="/" element={<h2>Entry form</h2>} />
        <Route path="/results/:id?" element={<ResultsPage />} />
        <Route path="/history" element={<h2>History</h2>} />
      </Routes>
    </MemoryRouter>,
  )
}

describe('ResultsPage (THREAD-18)', () => {
  it('shows a loading state while waiting on the API', async () => {
    let answer
    stubFetch(() => new Promise((resolve) => (answer = resolve)))

    renderResults()

    expect(screen.getByRole('status')).toHaveTextContent('Calculating your scores...')
    expect(screen.queryByRole('article')).not.toBeInTheDocument()

    answer(new Response(JSON.stringify(SCORES), { status: 200 }))
    expect(await screen.findByRole('article', { name: 'Sustainability score' })).toBeInTheDocument()
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })

  it('posts the materials to /api/scores', async () => {
    stubFetch(okJson(SCORES))

    renderResults()
    await screen.findByRole('article', { name: 'Sustainability score' })

    expect(fetch).toHaveBeenCalledWith(
      'http://localhost:8080/api/scores',
      expect.objectContaining({ method: 'POST', body: JSON.stringify({ materials: MATERIALS }) }),
    )
  })

  it('shows the sustainability and health scores with their rubric labels', async () => {
    stubFetch(okJson(SCORES))

    renderResults()

    const sustainability = await screen.findByRole('article', { name: 'Sustainability score' })
    expect(within(sustainability).getByText('65')).toBeInTheDocument()
    expect(within(sustainability).getByText('Good')).toBeInTheDocument()

    const health = screen.getByRole('article', { name: 'Health score' })
    expect(within(health).getByText('66')).toBeInTheDocument()
    expect(within(health).getByText('Good')).toBeInTheDocument()
  })

  it('shows the written breakdown, with reasons only where the backend sent them', async () => {
    stubFetch(okJson(SCORES))

    renderResults()

    const items = within(await screen.findByRole('list')).getAllByRole('listitem')
    expect(items).toHaveLength(2)

    const [cotton, elastane] = items
    expect(within(cotton).getByRole('heading')).toHaveTextContent('Cotton 90%')
    expect(cotton).toHaveTextContent('Sustainability: 70/100 (Good), adds 63 points')
    expect(cotton).toHaveTextContent('Health: 70/100 (Good), adds 63 points')
    expect(cotton.querySelector('.breakdown-reason')).toBeNull()

    expect(within(elastane).getByRole('heading')).toHaveTextContent('Elastane 10%')
    expect(elastane).toHaveTextContent('Sustainability: 20/100 (Poor), adds 2 points')
    expect(elastane).toHaveTextContent('Health: 25/100 (Poor), adds 2.5 points')
    expect(within(elastane).getByText('Made from oil, hard to recycle.')).toBeInTheDocument()
    expect(within(elastane).getByText('Traps heat and sweat.')).toBeInTheDocument()
  })

  it('says when a material is not in the database', async () => {
    stubFetch(
      okJson({
        sustainabilityScore: 50,
        healthScore: 50,
        breakdown: [
          {
            material: 'Mystery fibre',
            percentage: 100,
            known: false,
            sustainabilityScore: 50,
            sustainabilityContribution: 50,
            healthScore: 50,
            healthContribution: 50,
          },
        ],
      }),
    )

    renderResults({ materials: [{ material: 'Mystery fibre', percentage: 100 }] })

    expect(await screen.findByText(/don't have data on this material yet/)).toBeInTheDocument()
  })

  it('"Check another item" goes back to the entry form', async () => {
    stubFetch(okJson(SCORES))

    renderResults()
    fireEvent.click(await screen.findByRole('button', { name: 'Check another item' }))

    expect(screen.getByRole('heading', { name: 'Entry form' })).toBeInTheDocument()
  })

  it('shows the error and a way back when the API fails', async () => {
    stubFetch(
      async () =>
        new Response(JSON.stringify({ error: 'Validation failed', details: ['materials: must not be empty'] }), {
          status: 400,
        }),
    )

    renderResults()

    const alert = await screen.findByRole('alert')
    expect(alert).toHaveTextContent("We couldn't score this item. Validation failed")
    expect(alert).toHaveTextContent('materials: must not be empty')
    fireEvent.click(screen.getByRole('button', { name: 'Check another item' }))
    expect(screen.getByRole('heading', { name: 'Entry form' })).toBeInTheDocument()
  })

  it('asks for an item when opened without one, without calling the API', () => {
    stubFetch(okJson(SCORES))

    renderResults(null)

    expect(screen.getByText(/No item has been scored yet/)).toBeInTheDocument()
    expect(fetch).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: 'Check another item' }))
    expect(screen.getByRole('heading', { name: 'Entry form' })).toBeInTheDocument()
  })
})

// THREAD-19: answers POST /api/scores with SCORES and POST /api/scans with scanResponse
function stubScoresAndSave(scanResponse) {
  stubFetch(async (url) =>
    url.endsWith('/api/scans') ? scanResponse() : new Response(JSON.stringify(SCORES), { status: 200 }),
  )
}

describe('ResultsPage saving (THREAD-19)', () => {
  const SAVED = { id: 1, materials: MATERIALS, sustainabilityScore: 65, healthScore: 66, createdAt: '2026-11-24T10:00:00Z' }

  it('posts the materials to /api/scans and shows a confirmation', async () => {
    stubScoresAndSave(async () => new Response(JSON.stringify(SAVED), { status: 201 }))

    renderResults()
    fireEvent.click(await screen.findByRole('button', { name: 'Save' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Scan saved.')
    expect(fetch).toHaveBeenCalledWith(
      'http://localhost:8080/api/scans',
      expect.objectContaining({ method: 'POST', body: JSON.stringify({ materials: MATERIALS }) }),
    )
    expect(screen.getByRole('button', { name: 'Saved' })).toBeDisabled()

    fireEvent.click(screen.getByRole('link', { name: 'history' }))
    expect(screen.getByRole('heading', { name: 'History' })).toBeInTheDocument()
  })

  it('disables the button while saving so the scan is not saved twice', async () => {
    let answer
    stubScoresAndSave(() => new Promise((resolve) => (answer = resolve)))

    renderResults()
    fireEvent.click(await screen.findByRole('button', { name: 'Save' }))

    const button = screen.getByRole('button', { name: 'Saving...' })
    expect(button).toBeDisabled()
    fireEvent.click(button)
    expect(fetch.mock.calls.filter(([url]) => url.endsWith('/api/scans'))).toHaveLength(1)

    answer(new Response(JSON.stringify(SAVED), { status: 201 }))
    expect(await screen.findByRole('status')).toHaveTextContent('Scan saved.')
  })

  it('shows an error and lets the user try again when saving fails', async () => {
    stubScoresAndSave(
      async () => new Response(JSON.stringify({ error: 'Something went wrong' }), { status: 500 }),
    )

    renderResults()
    fireEvent.click(await screen.findByRole('button', { name: 'Save' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      "We couldn't save this scan. Something went wrong",
    )
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Save' })).toBeEnabled()
  })
  // THREAD-27
  it('asks the user to log in when saving while logged out (401)', async () => {
    stubScoresAndSave(
      async () => new Response(JSON.stringify({ error: 'You are not logged in.' }), { status: 401 }),
    )

    renderResults()
    fireEvent.click(await screen.findByRole('button', { name: 'Save' }))

    const alert = await screen.findByRole('alert')
    expect(alert).toHaveTextContent('Saved scans belong to your account.')
    expect(within(alert).getByRole('link', { name: 'Log in' })).toHaveAttribute('href', '/login')
    expect(within(alert).getByRole('link', { name: 'register' })).toHaveAttribute('href', '/register')
    expect(screen.getByRole('button', { name: 'Save' })).toBeEnabled()
  })
})

describe('ResultsPage reopening a saved scan (THREAD-20)', () => {
  const SAVED = { id: 7, materials: MATERIALS, sustainabilityScore: 65, healthScore: 66, createdAt: '2026-11-24T10:15:00Z' }

  function stubSavedScan(scanResponse) {
    stubFetch(async (url) =>
      url.endsWith('/api/scans/7') ? scanResponse() : new Response(JSON.stringify(SCORES), { status: 200 }),
    )
  }

  function renderSaved() {
    return render(
      <MemoryRouter initialEntries={['/results/7']}>
        <Routes>
          <Route path="/" element={<h2>Entry form</h2>} />
          <Route path="/results/:id?" element={<ResultsPage />} />
          <Route path="/history" element={<h2>History</h2>} />
        </Routes>
      </MemoryRouter>,
    )
  }

  it('loads the scan, re-scores its materials and shows the full results', async () => {
    stubSavedScan(async () => new Response(JSON.stringify(SAVED), { status: 200 }))

    renderSaved()

    expect(screen.getByRole('status')).toHaveTextContent('Loading your saved scan...')
    const sustainability = await screen.findByRole('article', { name: 'Sustainability score' })
    expect(within(sustainability).getByText('65')).toBeInTheDocument()
    expect(within(screen.getByRole('article', { name: 'Health score' })).getByText('66')).toBeInTheDocument()
    expect(within(screen.getByRole('list')).getAllByRole('listitem')).toHaveLength(2)
    expect(screen.getByText(/Saved scan from/).querySelector('time')).toHaveAttribute(
      'datetime',
      '2026-11-24T10:15:00Z',
    )

    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/scans/7', expect.objectContaining({ method: 'GET' }))
    expect(fetch).toHaveBeenCalledWith(
      'http://localhost:8080/api/scores',
      expect.objectContaining({ method: 'POST', body: JSON.stringify({ materials: MATERIALS }) }),
    )
  })

  it('does not offer to save a scan that is already saved, and links back to history', async () => {
    stubSavedScan(async () => new Response(JSON.stringify(SAVED), { status: 200 }))

    renderSaved()
    await screen.findByRole('article', { name: 'Sustainability score' })

    expect(screen.queryByRole('button', { name: 'Save' })).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Back to history' }))
    expect(screen.getByRole('heading', { name: 'History' })).toBeInTheDocument()
  })

  it('shows an error when the scan does not exist', async () => {
    stubSavedScan(async () => new Response(JSON.stringify({ error: 'Scan 7 not found' }), { status: 404 }))

    renderSaved()

    expect(await screen.findByRole('alert')).toHaveTextContent("We couldn't open this scan. Scan 7 not found")
    expect(fetch).not.toHaveBeenCalledWith('http://localhost:8080/api/scores', expect.anything())
    fireEvent.click(screen.getByRole('button', { name: 'Back to history' }))
    expect(screen.getByRole('heading', { name: 'History' })).toBeInTheDocument()
  })

  // THREAD-27: someone else's scan looks exactly like a missing one (404), covered above
  it('asks the user to log in when opening a saved scan while logged out (401)', async () => {
    stubSavedScan(async () => new Response(JSON.stringify({ error: 'You are not logged in.' }), { status: 401 }))

    renderSaved()

    const alert = await screen.findByRole('alert')
    expect(alert).toHaveTextContent("We couldn't open this scan. You are not logged in.")
    expect(within(alert).getByRole('link', { name: 'Log in' })).toHaveAttribute('href', '/login')
  })
})