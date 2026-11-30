import { useCallback, useEffect, useMemo, useState } from 'react'
import { apiGet, apiPost } from '../api/client'
import { AuthContext } from './authContext'

// THREAD-26: keeps track of the logged-in user.
// The backend keeps the real login session; the browser only holds its id in an
// HttpOnly cookie. On page load we ask GET /api/me who that cookie belongs to.
export default function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [checking, setChecking] = useState(true)

  useEffect(() => {
    let cancelled = false
    apiGet('/api/me')
      .then((me) => {
        if (!cancelled) setUser(me)
      })
      .catch(() => {
        // 401 (not logged in) or backend offline: either way, nobody is logged in
      })
      .finally(() => {
        if (!cancelled) setChecking(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  const login = useCallback(async (email, password) => {
    const me = await apiPost('/api/login', { email, password })
    setUser(me)
    return me
  }, [])

  const register = useCallback(async (email, password) => {
    const me = await apiPost('/api/register', { email, password })
    setUser(me)
    return me
  }, [])

  const logout = useCallback(async () => {
    try {
      await apiPost('/api/logout')
    } finally {
      setUser(null)
    }
  }, [])

  const value = useMemo(
    () => ({ user, checking, login, register, logout }),
    [user, checking, login, register, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}