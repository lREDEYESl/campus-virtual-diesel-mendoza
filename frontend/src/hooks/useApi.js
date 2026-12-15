import { useCallback, useEffect, useRef, useState } from 'react'
import { api } from '../api'

/**
 * Carga un recurso GET y expone { data, error, loading, recargar, setData }.
 * Cancela la petición al desmontar o cambiar la ruta. Con ruta nula no hace nada.
 */
export function useApi(ruta, { inicial = null } = {}) {
  const [data, setData] = useState(inicial)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(Boolean(ruta))
  const version = useRef(0)

  const cargar = useCallback(async (silencioso = false) => {
    if (!ruta) {
      setLoading(false)
      return null
    }
    const actual = ++version.current
    if (!silencioso) setLoading(true)
    setError(null)
    try {
      const resultado = await api(ruta)
      if (actual === version.current) setData(resultado)
      return resultado
    } catch (ex) {
      if (actual === version.current && ex?.name !== 'AbortError') setError(ex)
      return null
    } finally {
      if (actual === version.current) setLoading(false)
    }
  }, [ruta])

  useEffect(() => {
    cargar()
    return () => { version.current += 1 }
  }, [cargar])

  return { data, error, loading, recargar: cargar, setData }
}
