const LOCALE = 'es-PE'

function aFecha(valor) {
  if (!valor) return null
  const momento = valor instanceof Date ? valor : new Date(valor)
  return Number.isNaN(momento.getTime()) ? null : momento
}

export function fecha(valor, vacio = '—') {
  const momento = aFecha(valor)
  return momento ? momento.toLocaleDateString(LOCALE, { day: '2-digit', month: 'short', year: 'numeric' }) : vacio
}

export function fechaHora(valor, vacio = '—') {
  const momento = aFecha(valor)
  return momento
    ? momento.toLocaleString(LOCALE, { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })
    : vacio
}

export function hace(valor) {
  const momento = aFecha(valor)
  if (!momento) return '—'
  const segundos = Math.round((Date.now() - momento.getTime()) / 1000)
  if (segundos < 60) return 'hace un momento'
  const minutos = Math.round(segundos / 60)
  if (minutos < 60) return `hace ${minutos} min`
  const horas = Math.round(minutos / 60)
  if (horas < 24) return `hace ${horas} h`
  const dias = Math.round(horas / 24)
  if (dias < 30) return `hace ${dias} d`
  return fecha(momento)
}

export function iniciales(nombre = '') {
  const partes = nombre.trim().split(/\s+/).filter(Boolean)
  if (partes.length === 0) return '?'
  return (partes[0][0] + (partes.length > 1 ? partes[partes.length - 1][0] : '')).toUpperCase()
}

export function primerNombre(nombre = '') {
  return nombre.trim().split(/\s+/)[0] || ''
}

export function bytes(valor) {
  if (!valor) return ''
  if (valor < 1024 * 1024) return `${Math.max(1, Math.round(valor / 1024))} KB`
  return `${(valor / (1024 * 1024)).toFixed(1)} MB`
}

export function saludoDelDia() {
  const hora = new Date().getHours()
  if (hora < 12) return 'Buenos días'
  if (hora < 19) return 'Buenas tardes'
  return 'Buenas noches'
}

/** Quita el prefijo "NIVEL " del nivel guardado en base de datos. */
export function nivelLegible(nivel = '') {
  const limpio = nivel.replace(/^NIVEL\s+/i, '').toLowerCase()
  if (limpio === 'basico') return 'Básico'
  return limpio.charAt(0).toUpperCase() + limpio.slice(1)
}
