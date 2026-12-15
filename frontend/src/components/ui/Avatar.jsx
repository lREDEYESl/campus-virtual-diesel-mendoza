import { cn } from '../../lib/cn'
import { iniciales } from '../../lib/format'

const PALETA = ['bg-sky-100 text-sky-700', 'bg-blue-100 text-blue-700', 'bg-emerald-100 text-emerald-700', 'bg-violet-100 text-violet-700', 'bg-amber-100 text-amber-700', 'bg-rose-100 text-rose-700']

export default function Avatar({ nombre = '', tamano = 'md', className }) {
  const semilla = [...nombre].reduce((acc, c) => acc + c.charCodeAt(0), 0)
  const medidas = { sm: 'h-8 w-8 text-xs', md: 'h-10 w-10 text-sm', lg: 'h-14 w-14 text-lg' }
  return (
    <span aria-hidden className={cn('inline-flex shrink-0 items-center justify-center rounded-full font-bold', PALETA[semilla % PALETA.length], medidas[tamano], className)}>
      {iniciales(nombre)}
    </span>
  )
}
