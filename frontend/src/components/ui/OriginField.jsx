import { Link2, Upload } from 'lucide-react'
import { cn } from '../../lib/cn'
import { bytes } from '../../lib/format'
import { Input } from './Field'

export const ORIGEN_VACIO = { origen: '', enlace: '', archivo: null }
const LIMITE_BYTES = 150 * 1024 * 1024
const OPCIONES = [
  { id: 'ENLACE', etiqueta: 'Enlace externo', icono: Link2 },
  { id: 'ARCHIVO', etiqueta: 'Subir archivo', icono: Upload },
]

/** Valida el origen elegido; devuelve el mensaje de error o una cadena vacía. */
export function errorDeOrigen({ origen, enlace, archivo }) {
  if (origen === 'ENLACE') {
    const url = (enlace || '').trim()
    if (!url) return 'Pega el enlace externo del contenido.'
    if (url.length > 600) return 'El enlace admite hasta 600 caracteres.'
    try {
      const destino = new URL(url)
      if (!['http:', 'https:'].includes(destino.protocol) || !destino.hostname) throw new Error('protocolo')
    } catch { return 'El enlace debe ser una URL válida que empiece con http:// o https://.' }
    return ''
  }
  if (origen === 'ARCHIVO') {
    if (!archivo) return 'Selecciona el archivo que vas a subir.'
    if (archivo.size === 0) return 'El archivo seleccionado está vacío.'
    if (archivo.size > LIMITE_BYTES) return 'El archivo supera el máximo de 150 MB.'
    return ''
  }
  return 'Elige el origen del contenido: enlace externo o subir archivo.'
}

/** Agrega al formulario solo el campo del origen elegido, nunca ambos. */
export function anexarOrigen(datos, { origen, enlace, archivo }) {
  datos.set('origen', origen)
  if (origen === 'ENLACE') datos.set('enlaceExterno', enlace.trim())
  if (origen === 'ARCHIVO') datos.set('archivo', archivo)
}

/**
 * Selector de origen previo y obligatorio: muestra únicamente el campo de la opción elegida
 * y vacía el otro al cambiar de pestaña.
 */
export default function OriginField({ valor, alCambiar, soloEnlace = false, nombre = 'origen' }) {
  const elegir = (origen) => { if (origen !== valor.origen) alCambiar({ origen, enlace: '', archivo: null }) }
  return (
    <fieldset className="space-y-3">
      <legend className="mb-1.5 flex items-center gap-1.5 text-sm font-semibold text-ink">
        Origen del contenido <span className="text-danger" aria-hidden title="Obligatorio">*</span>
      </legend>
      <div role="radiogroup" aria-label="Origen del contenido" className="grid grid-cols-2 gap-1 rounded-xl border border-line bg-slate-100 p-1">
        {OPCIONES.map(({ id, etiqueta, icono: Icono }) => {
          const activo = valor.origen === id
          const bloqueado = soloEnlace && id === 'ARCHIVO'
          return (
            <label key={id} title={bloqueado ? 'Este tipo de contenido solo admite un enlace externo.' : undefined}
              className={cn(
                'flex cursor-pointer items-center justify-center gap-2 rounded-lg px-3 py-2 text-sm font-semibold transition',
                activo ? 'bg-white text-primary shadow-sm ring-1 ring-primary/30' : 'text-ink-muted hover:text-ink',
                bloqueado && 'cursor-not-allowed opacity-50 hover:text-ink-muted',
              )}>
              <input type="radio" name={nombre} value={id} checked={activo} disabled={bloqueado} onChange={() => elegir(id)} className="sr-only" />
              <Icono className="h-4 w-4" aria-hidden /> {etiqueta}
            </label>
          )
        })}
      </div>
      {valor.origen === 'ENLACE' && (
        <Input label="Enlace externo" requerido icono={Link2} type="text" inputMode="url" autoComplete="off" maxLength={600} placeholder="https://…"
          value={valor.enlace} onChange={(e) => alCambiar({ origen: 'ENLACE', enlace: e.target.value, archivo: null })}
          pista="Pega la dirección completa, por ejemplo un video de YouTube o un documento en línea." />
      )}
      {valor.origen === 'ARCHIVO' && (
        <div>
          <p className="mb-1.5 text-sm font-semibold">Archivo <span className="text-danger" aria-hidden>*</span></p>
          <input type="file" accept=".pdf,.png,.jpg,.jpeg,.webp,.mp4,.docx,.pptx" aria-label="Archivo"
            onChange={(e) => alCambiar({ origen: 'ARCHIVO', enlace: '', archivo: e.target.files?.[0] || null })}
            className="block w-full cursor-pointer rounded-xl border border-dashed border-line bg-slate-50 p-3 text-sm file:mr-3 file:rounded-lg file:border-0 file:bg-ink file:px-3 file:py-1.5 file:text-xs file:font-bold file:text-white" />
          <p className="mt-1.5 text-xs text-ink-muted">{valor.archivo ? `${valor.archivo.name} · ${bytes(valor.archivo.size)}` : 'Máximo 150 MB.'}</p>
        </div>
      )}
      {!valor.origen && <p className="text-xs text-ink-muted">Elige primero de dónde viene el contenido.</p>}
    </fieldset>
  )
}
