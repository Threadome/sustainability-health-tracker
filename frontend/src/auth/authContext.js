// THREAD-26: who is logged in, shared with every page.
// AuthProvider (AuthProvider.jsx) fills this in; pages read it with useAuth().
import { createContext, useContext } from 'react'

export const AuthContext = createContext(null)

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) {
    throw new Error('useAuth() must be used inside <AuthProvider>')
  }
  return auth
}