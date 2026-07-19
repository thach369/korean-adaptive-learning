import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { getCurrentUserApi, loginApi, registerApi } from '../api/authApi'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('accessToken'))
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(Boolean(token))

  const logout = useCallback(() => {
    localStorage.removeItem('accessToken')
    setToken(null)
    setUser(null)
    setLoading(false)
  }, [])

  const fetchCurrentUser = useCallback(async () => {
    const currentToken = localStorage.getItem('accessToken')
    if (!currentToken) {
      setLoading(false)
      return null
    }
    try {
      const currentUser = await getCurrentUserApi()
      setUser(currentUser)
      return currentUser
    } catch (error) {
      if (error.status === 401) logout()
      throw error
    } finally {
      setLoading(false)
    }
  }, [logout])

  useEffect(() => {
    if (token) fetchCurrentUser().catch(() => {})
    else setLoading(false)
  }, [token, fetchCurrentUser])

  useEffect(() => {
    window.addEventListener('auth:unauthorized', logout)
    return () => window.removeEventListener('auth:unauthorized', logout)
  }, [logout])

  const authenticate = async (request) => {
    const response = await request()
    localStorage.setItem('accessToken', response.accessToken)
    setToken(response.accessToken)
    const currentUser = await getCurrentUserApi()
    setUser(currentUser)
    return currentUser
  }

  const login = (email, password) => authenticate(() => loginApi(email, password))
  const register = (email, password, fullName) => authenticate(() => registerApi(email, password, fullName))

  const value = useMemo(() => ({
    user,
    token,
    loading,
    login,
    register,
    logout,
    fetchCurrentUser,
    isAuthenticated: Boolean(token && user),
  }), [user, token, loading, fetchCurrentUser, logout])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth phải được dùng bên trong AuthProvider')
  return context
}
