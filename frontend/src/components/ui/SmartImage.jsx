import { useEffect, useState } from 'react'
import { cn } from '../../lib/cn'
import { respaldoSvg } from '../../constants/media'
import { Skeleton } from './Skeleton'

/**
 * Imagen con esqueleto mientras carga y respaldo SVG industrial si la URL falla.
 */
export default function SmartImage({ src, alt = '', titulo, className, imgClassName, loading = 'lazy' }) {
  const [estado, setEstado] = useState(src ? 'cargando' : 'error')

  useEffect(() => { setEstado(src ? 'cargando' : 'error') }, [src])

  const fuente = estado === 'error' ? respaldoSvg(titulo || alt) : src
  return (
    <div className={cn('relative overflow-hidden bg-slate-200', className)}>
      {estado === 'cargando' && <Skeleton className="absolute inset-0 rounded-none" />}
      <img
        src={fuente}
        alt={alt}
        loading={loading}
        decoding="async"
        onLoad={() => setEstado((previo) => (previo === 'error' ? previo : 'listo'))}
        onError={() => setEstado('error')}
        className={cn('h-full w-full object-cover transition-opacity duration-300', estado === 'cargando' ? 'opacity-0' : 'opacity-100', imgClassName)}
      />
    </div>
  )
}
