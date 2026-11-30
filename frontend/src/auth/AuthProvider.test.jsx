import { fireEvent, render, screen } from '@testing-library/react'
import AuthProvider from './AuthProvider'
import { useAuth } from './authContext'

// THREAD-26: AuthProvider against a fake backend (fetch is stubbed)
afterEach(() => {
  vi.unstubAllGlobals()
})

function json(body, status = 200) {
  return new Response(body === undefined ? null : JSON.stringify(body), { status })
}

function ShowUser() {
  const { user, checking, login, logout } = useAuth()
  if (checking) return <p>Checking…</p>
  return (
    <div>
      <p>{user ? `Logged in as ${user.email}` : 'Logged out'}</p>
      <button onClick={() => login('ana@example.com', 'correct-horse')}>Log in</button>
      <button onClick={() => logout()}>Log out</button>
    </div>
  )
}

function renderWithProvider() {
  render(
    <AuthProvider>
      <ShowUser />
    </AuthProvider>,
  )
}

describe('AuthProvider', () => {
  it('asks /api/me on load and sends the session cookie', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => json({ id: 1, email: 'ana@example.com' })))

    renderWithProvider()

    expect(await screen.findByText('Logged in as ana@example.com')).toBeInTheDocument()
    expect(fetch).toHaveBeenCalledWith(
      'http://localhost:8080/api/me',
      expect.objectContaining({ method: 'GET', credentials: 'include' }),
    )
  })

  it('treats a 401 from /api/me as logged out', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => json({ error: 'You are not logged in.' }, 401)))

    renderWithProvider()

    expect(await screen.findByText('Logged out')).toBeInTheDocument()
  })

  it('logs in with POST /api/login and logs out with POST /api/logout', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async (url) => {
        if (url.endsWith('/api/me')) return json({ error: 'You are not logged in.' }, 401)
        if (url.endsWith('/api/login')) return json({ id: 1, email: 'ana@example.com' })
        if (url.endsWith('/api/logout')) return json(undefined, 204)
        throw new Error(`unexpected call to ${url}`)
      }),
    )
    renderWithProvider()
    expect(await screen.findByText('Logged out')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: 'Log in' }))
    expect(await screen.findByText('Logged in as ana@example.com')).toBeInTheDocument()
    expect(fetch).toHaveBeenCalledWith(
      'http://localhost:8080/api/login',
      expect.objectContaining({
        method: 'POST',
        credentials: 'include',
        body: JSON.stringify({ email: 'ana@example.com', password: 'correct-horse' }),
      }),
    )

    fireEvent.click(screen.getByRole('button', { name: 'Log out' }))
    expect(await screen.findByText('Logged out')).toBeInTheDocument()
    expect(fetch).toHaveBeenCalledWith(
      'http://localhost:8080/api/logout',
      expect.objectContaining({ method: 'POST', credentials: 'include' }),
    )
  })
})