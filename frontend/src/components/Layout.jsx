import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/authContext'

export default function Layout() {
  const { user, checking, logout } = useAuth()
  const navigate = useNavigate()

  // THREAD-26
  async function handleLogout() {
    try {
      await logout()
    } finally {
      navigate('/login')
    }
  }

  return (
    <div className="app">
      <header className="app-header">
        <h1>Threadome</h1>
        <nav>
          <NavLink to="/" end>New Scan</NavLink>
          <NavLink to="/history">History</NavLink>
        </nav>
        {!checking && (
          <div className="auth-nav">
            {user ? (
              <>
                <span className="auth-user">{user.email}</span>
                <button type="button" className="logout-button" onClick={handleLogout}>
                  Log out
                </button>
              </>
            ) : (
              <>
                <Link to="/login">Log in</Link>
                <Link to="/register">Register</Link>
              </>
            )}
          </div>
        )}
      </header>
      <main>
        <Outlet />
      </main>
    </div>
  )
}