/**
 * Cliente HTTP único del campus.
 * - Siempre envía la cookie de sesión (credentials: "include").
 * - Serializa objetos a JSON y deja pasar FormData tal cual.
 * - Convierte cualquier fallo en ApiError con un mensaje legible en español.
 */
class ApiError extends Error {
  constructor(mensaje, { status = 0, datos = null } = {}) {
    super(mensaje)
    this.name = 'ApiError'
    this.status = status
    this.datos = datos
    this.errores = datos?.errores || null
  }
}

export const EVENTO_SESION_EXPIRADA = 'campus:sesion-expirada'

const RUTAS_SIN_REDIRECCION = ['/api/auth/login', '/api/auth/me', '/api/auth/logout']

function mensajePorEstado(status) {
  switch (status) {
    case 400: return 'Revisa los datos ingresados.'
    case 401: return 'Tu sesión expiró. Vuelve a iniciar sesión.'
    case 403: return 'Tu rol no tiene permiso para esta operación.'
    case 404: return 'No encontramos lo que buscas.'
    case 409: return 'Ya existe un registro con esos datos.'
    case 413: return 'El archivo es demasiado grande.'
    default: return status >= 500
      ? 'Algo salió mal de nuestro lado. Intenta de nuevo en unos segundos.'
      : 'No se pudo completar la operación.'
  }
}

async function leerCuerpo(respuesta) {
  if (respuesta.status === 204) return null
  const tipo = respuesta.headers.get('content-type') || ''
  if (tipo.includes('application/json')) {
    try { return await respuesta.json() } catch { return null }
  }
  const texto = await respuesta.text()
  return texto || null
}

const METODOS_SEGUROS = ['GET', 'HEAD', 'OPTIONS']

function leerCookie(nombre) {
  const par = document.cookie.split('; ').find((c) => c.startsWith(`${nombre}=`))
  return par ? decodeURIComponent(par.slice(nombre.length + 1)) : null
}

/** Token CSRF de la cookie XSRF-TOKEN; si aún no existe lo solicita con una lectura inocua. */
async function tokenCsrf() {
  let token = leerCookie('XSRF-TOKEN')
  if (!token) {
    try { await fetch('/api/auth/me', { credentials: 'include', headers: { Accept: 'application/json' } }) } catch { /* sin red */ }
    token = leerCookie('XSRF-TOKEN')
  }
  return token
}

export async function api(ruta, { method = 'GET', body, signal, headers } = {}) {
  const esFormulario = typeof FormData !== 'undefined' && body instanceof FormData
  const opciones = {
    method,
    credentials: 'include',
    signal,
    headers: { Accept: 'application/json', ...(headers || {}) },
  }
  if (!METODOS_SEGUROS.includes(method.toUpperCase())) {
    const token = await tokenCsrf()
    if (token) opciones.headers['X-XSRF-TOKEN'] = token
  }
  if (body !== undefined && body !== null) {
    if (esFormulario || typeof body === 'string') {
      opciones.body = body
      if (typeof body === 'string') opciones.headers['Content-Type'] = 'application/json'
    } else {
      opciones.body = JSON.stringify(body)
      opciones.headers['Content-Type'] = 'application/json'
    }
  }

  let respuesta
  try {
    respuesta = await fetch(ruta, opciones)
  } catch (ex) {
    if (ex?.name === 'AbortError') throw ex
    throw new ApiError('No hay conexión con el servidor. Revisa tu red e intenta de nuevo.')
  }

  const datos = await leerCuerpo(respuesta)
  if (respuesta.ok) return datos

  if (respuesta.status === 401 && !RUTAS_SIN_REDIRECCION.some((r) => ruta.startsWith(r))) {
    window.dispatchEvent(new CustomEvent(EVENTO_SESION_EXPIRADA))
  }
  const mensaje = (datos && typeof datos === 'object' && datos.mensaje) || mensajePorEstado(respuesta.status)
  throw new ApiError(mensaje, { status: respuesta.status, datos: typeof datos === 'object' ? datos : null })
}
