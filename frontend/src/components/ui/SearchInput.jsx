import { Search, X } from 'lucide-react'
import { cn } from '../../lib/cn'

export default function SearchInput({ valor, alCambiar, placeholder = 'Buscar…', className }) {
  return (
    <div className={cn('relative', className)}>
      <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-faint" aria-hidden />
      <input
        type="search" value={valor} onChange={(e) => alCambiar(e.target.value)} placeholder={placeholder} aria-label={placeholder}
        className="field pl-10 pr-9 [&::-webkit-search-cancel-button]:hidden"
      />
      {valor && (
        <button type="button" onClick={() => alCambiar('')} aria-label="Limpiar búsqueda" className="absolute right-2 top-1/2 -translate-y-1/2 rounded p-1 text-ink-faint hover:text-ink">
          <X className="h-4 w-4" />
        </button>
      )}
    </div>
  )
}
