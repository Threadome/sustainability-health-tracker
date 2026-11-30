import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import Layout from './Layout'
import { AuthContext } from '../auth/authContext'

// THREAD-26: Layout reads the logged-in user, so give it a fake auth value
function renderLayout(auth) {
  const value = { user: null, checking: false, login: vi.fn(), register: vi.fn(), logout: vi.fn(), ...auth }
  render(
    <AuthContext.Provider value={value}>
      <MemoryRouter>
        <Routes>
          <Route element={<Layout />}>
            <Route path="/" element={<p>Home page</p>} />
            <Route path="/login" element={<p>Login page</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
  return value
}

describe('Layout', () => {
  it('shows the app name and nav links', () => {
    renderLayout()

    expect(screen.getByRole('heading', { name: 'Threadome' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'New Scan' })).toHaveAttribute('href', '/')
    expect(screen.getByRole('link', { name: 'History' })).toHaveAttribute('href', '/history')
  })

  it('shows Log in and Register links when nobody is logged in', () => {
    renderLayout()

    expect(screen.getByRole('link', { name: 'Log in' })).toHaveAttribute('href', '/login')
    expect(screen.getByRole('link', { name: 'Register' })).toHaveAttribute('href', '/register')
    expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument()
  })

  it('shows the email and a Log out button when logged in', async () => {
    const auth = renderLayout({ user: { id: 1, email: 'ana@example.com' }, logout: vi.fn().mockResolvedValue() })

    expect(screen.getByText('ana@example.com')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Log in' })).not.toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: 'Log out' }))

    expect(await screen.findByText('Login page')).toBeInTheDocument()
    expect(auth.logout).toHaveBeenCalledTimes(1)
  })

  it('shows neither while it is still checking who is logged in', () => {
    renderLayout({ checking: true })

    expect(screen.queryByRole('link', { name: 'Log in' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument()
  })
})