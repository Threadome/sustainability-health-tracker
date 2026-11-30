import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import LoginPage from './LoginPage'
import { AuthContext } from '../auth/authContext'

// THREAD-26: the page is tested with a fake login(); AuthProvider.test.jsx covers the real API calls
function renderPage(login) {
  render(
    <AuthContext.Provider value={{ user: null, checking: false, login, register: vi.fn(), logout: vi.fn() }}>
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<p>Home page</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

function fillIn(email, password) {
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: email } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: password } })
  fireEvent.click(screen.getByRole('button', { name: 'Log in' }))
}

describe('LoginPage', () => {
  it('logs in and goes to the home page when the password is right', async () => {
    const login = vi.fn().mockResolvedValue({ id: 1, email: 'ana@example.com' })
    renderPage(login)

    fillIn('ana@example.com', 'correct-horse')

    expect(await screen.findByText('Home page')).toBeInTheDocument()
    expect(login).toHaveBeenCalledWith('ana@example.com', 'correct-horse')
  })

  it('shows an error and stays on the page when the password is wrong', async () => {
    const error = Object.assign(new Error('Email or password is incorrect.'), { status: 401, details: [] })
    renderPage(vi.fn().mockRejectedValue(error))

    fillIn('ana@example.com', 'wrong-password')

    expect(await screen.findByRole('alert')).toHaveTextContent('Email or password is incorrect.')
    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Log in' })).toBeEnabled()
  })

  it('keeps the button disabled until both fields are filled in', () => {
    renderPage(vi.fn())

    expect(screen.getByRole('button', { name: 'Log in' })).toBeDisabled()
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'ana@example.com' } })
    expect(screen.getByRole('button', { name: 'Log in' })).toBeDisabled()
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'x' } })
    expect(screen.getByRole('button', { name: 'Log in' })).toBeEnabled()
  })

  it('links to the register page', () => {
    renderPage(vi.fn())

    expect(screen.getByRole('link', { name: 'Register' })).toHaveAttribute('href', '/register')
  })
})