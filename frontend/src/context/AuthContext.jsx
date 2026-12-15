import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { api, EVENTO_SESION_EXPIRADA } from '../api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [usuario, setUsuario] = useState(null)
  const [listo, setListo] = useState(false)

  useEffect(() => {
    let activo = true
    api('/api/auth/me')
      .then((sesion) => { if (activo) setUsuario(sesion) })
      .catch(() => { if (activo) setUsuario(null) })
      .finally(() => { if (activo) setListo(true) })
    return () => { activo = false }
  }, [])

  useEffect(() => {
    const expirar = () => setUsuario(null)
    window.addEventListener(EVENTO_SESION_EXPIRADA, expirar)
    return () => window.removeEventListener(EVENTO_SESION_EXPIRADA, expirar)
  }, [])

  const login = useCallback(async (correo, contrasena) => {
    const sesion = await api('/api/auth/login', { method: 'POST', body: { correo, contrasena } })
    setUsuario(sesion)
    setListo(true)
    return sesion
  }, [])

  const logout = useCallback(async () => {
    try { await api('/api/auth/logout', { method: 'POST' }) } catch { /* la sesión local se limpia igual */ }
    setUsuario(null)
  }, [])

  const valor = useMemo(() => ({ usuario, listo, login, logout, setUsuario }), [usuario, listo, login, logout])
  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const contexto = useContext(AuthContext)
  if (!contexto) throw new Error('useAuth debe usarse dentro de AuthProvider')
  return contexto
}
