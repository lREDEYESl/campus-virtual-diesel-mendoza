import { useReducedMotion } from 'framer-motion'

/** Duraciones de animación (200–350 ms) que se anulan con prefers-reduced-motion. */
export function useMotion() {
  const reducir = useReducedMotion()
  return {
    reducir: Boolean(reducir),
    duracion: reducir ? 0 : 0.28,
    rapida: reducir ? 0 : 0.2,
    lenta: reducir ? 0 : 0.35,
  }
}
