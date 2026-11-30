import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import RegisterPage from './RegisterPage'
import { AuthContext } from '../auth/authContext'

function renderPage(register) {
  render(
    <AuthContext.Provider value={{ user: null, checking: false, login: vi.fn(), register, logout: vi.fn() }}>
      <MemoryRouter initialEntries={['/register']}>
        <Routes>
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/" element={<p>Home page</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

function fillIn(email, password, confirm = password) {
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: email } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: password } })
  fireEvent.change(screen.getByLabelText('Confirm password'), { target: { value: confirm } })
  fireEvent.click(screen.getByRole('button', { name: 'Register' }))
}

describe('RegisterPage', () => {
  it('creates the account and goes to the home page', async () => {
    const register = vi.fn().mockResolvedValue({ id: 1, email: 'ana@example.com' })
    renderPage(register)

    fillIn(' ana@example.com ', 'correct-horse')

    expect(await screen.findByText('Home page')).toBeInTheDocument()
    expect(register).toHaveBeenCalledWith('ana@example.com', 'correct-horse')
  })

  it('shows the server message when the email is already used', async () => {
    const error = Object.assign(new Error('An account with this email already exists.'), { status: 409, details: [] })
    renderPage(vi.fn().mockRejectedValue(error))

    fillIn('ana@example.com', 'correct-horse')

    expect(await screen.findByRole('alert')).toHaveTextContent('An account with this email already exists.')
    expect(screen.getByRole('button', { name: 'Register' })).toBeEnabled()
  })

  it('does not send the form when the passwords do not match', () => {
    const register = vi.fn()
    renderPage(register)

    fillIn('ana@example.com', 'correct-horse', 'correct-horsE')

    expect(screen.getByRole('alert')).toHaveTextContent('The two passwords do not match.')
    expect(register).not.toHaveBeenCalled()
  })

  it('does not send the form with a bad email or a short password', () => {
    const register = vi.fn()
    renderPage(register)

    fillIn('not-an-email', 'short')

    const alert = screen.getByRole('alert')
    expect(alert).toHaveTextContent('Enter a valid email address.')
    expect(alert).toHaveTextContent('Password must be between 8 and 72 characters.')
    expect(register).not.toHaveBeenCalled()
  })
})