import { Link } from 'react-router-dom'
import { ChevronRight, Home } from 'lucide-react'

export default function Breadcrumbs({ items = [] }) {
  if (items.length === 0) return null
  return (
    <nav aria-label="Ruta de navegación" className="mb-2 flex flex-wrap items-center gap-1 text-xs font-medium text-ink-muted">
      <Home className="h-3.5 w-3.5" aria-hidden />
      {items.map((item, indice) => {
        const ultimo = indice === items.length - 1
        return (
          <span key={`${item.label}-${indice}`} className="inline-flex items-center gap-1">
            <ChevronRight className="h-3.5 w-3.5 text-ink-faint" aria-hidden />
            {item.to && !ultimo
              ? <Link to={item.to} className="hover:text-primary">{item.label}</Link>
              : <span className={ultimo ? 'font-semibold text-ink-soft' : ''} aria-current={ultimo ? 'page' : undefined}>{item.label}</span>}
          </span>
        )
      })}
    </nav>
  )
}
