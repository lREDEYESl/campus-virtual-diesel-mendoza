/**
 * Catálogo visual del campus: fotografías industriales reales (Unsplash) y respaldos SVG.
 * Todas las URLs usan los parámetros de optimización recomendados.
 */
const PARAMS = '?auto=format&fit=crop&w=1200&q=80'
const foto = (id) => `https://images.unsplash.com/photo-${id}${PARAMS}`

const IMAGENES = {
  commonRail: { url: foto('1486262715619-67b85e0b08d3'), etiqueta: 'Inyección Common Rail', categoria: 'Inyección' },
  bombas: { url: foto('1581092335397-9583eb92d232'), etiqueta: 'Bombas mecánicas', categoria: 'Bombas' },
  diagnostico: { url: foto('1518770660439-4636190af475'), etiqueta: 'Diagnóstico electrónico', categoria: 'Diagnóstico' },
  atencion: { url: foto('1521737604893-d14cc237f11d'), etiqueta: 'Protocolos de atención', categoria: 'Atención' },
  gestion: { url: foto('1581092160562-40aa08e78837'), etiqueta: 'Gestión de servicios', categoria: 'Gestión' },
  transporte: { url: foto('1601584115197-04ecc0da31d7'), etiqueta: 'Flota y transporte pesado', categoria: 'Transporte' },
  taller: { url: foto('1625047509248-ec889cbff17f'), etiqueta: 'Taller diésel', categoria: 'Taller' },
}

/** Opciones que el instructor puede elegir como portada del curso. */
export const PORTADAS = Object.entries(IMAGENES).map(([clave, dato]) => ({ clave, ...dato }))

export const HERO = {
  login: foto('1625047509248-ec889cbff17f'),
  verificador: foto('1581092335397-9583eb92d232'),
  admin: foto('1581092160562-40aa08e78837'),
  instructor: foto('1486262715619-67b85e0b08d3'),
  tecnico: foto('1518770660439-4636190af475'),
  recepcion: foto('1521737604893-d14cc237f11d'),
}

const SIN_ACENTOS = (texto) => texto.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()

/** Imagen por defecto según el tema del curso (misma regla que el backend). */
export function portadaPorTema(codigo = '', nombre = '') {
  const texto = SIN_ACENTOS(`${codigo} ${nombre}`)
  if (/aten|recep|cliente|protocolo/.test(texto)) return IMAGENES.atencion.url
  if (/sist|gest|aplicacion|repuesto/.test(texto)) return IMAGENES.gestion.url
  if (/bomba|vp44|vp37|rotativa|mecanic/.test(texto)) return IMAGENES.bombas.url
  if (/diagnost|denso|scv|electron|scanner/.test(texto)) return IMAGENES.diagnostico.url
  if (/transporte|flota|mineria|camion/.test(texto)) return IMAGENES.transporte.url
  if (/bosch|common|crdi|crin|inyector|rail/.test(texto)) return IMAGENES.commonRail.url
  return IMAGENES.taller.url
}

/** SVG industrial (engranaje sobre degradado) usado cuando una foto no carga. */
export function respaldoSvg(titulo = 'Diesel Mendoza') {
  const seguro = String(titulo).replace(/[<>&"']/g, '').slice(0, 40)
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 800 450" preserveAspectRatio="xMidYMid slice">
<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#0F172A"/><stop offset="1" stop-color="#334155"/></linearGradient></defs>
<rect width="800" height="450" fill="url(#g)"/>
<g opacity=".18" stroke="#1E56A0" stroke-width="3" fill="none">
<circle cx="400" cy="225" r="110"/><circle cx="400" cy="225" r="60"/>
<path d="M400 95v-30M400 355v30M270 225h-30M530 225h30M308 133l-21-21M492 317l21 21M308 317l-21 21M492 133l21-21"/></g>
<text x="400" y="420" text-anchor="middle" font-family="sans-serif" font-size="20" font-weight="700" fill="#94A3B8">${seguro}</text></svg>`
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`
}
