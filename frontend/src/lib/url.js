/**
 * Solo se renderizan enlaces externos http/https. Cualquier otro esquema
 * (javascript:, data:, vbscript:, file:...) se descarta.
 */
export function urlSegura(valor) {
  if (typeof valor !== 'string' || !valor.trim()) return null
  try {
    const url = new URL(valor.trim(), window.location.origin)
    return url.protocol === 'http:' || url.protocol === 'https:' ? url.href : null
  } catch {
    return null
  }
}
