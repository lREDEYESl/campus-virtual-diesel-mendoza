import { AlertOctagon, AlertTriangle, Info } from 'lucide-react'
import Badge from './ui/Badge'

const CONFIG = {
  INFO: { tono: 'info', etiqueta: 'Informativo', icono: Info },
  ADVERTENCIA: { tono: 'warning', etiqueta: 'Advertencia', icono: AlertTriangle },
  CRITICO: { tono: 'danger', etiqueta: 'Crítico', icono: AlertOctagon },
}

export function SeveridadBadge({ severidad }) {
  const config = CONFIG[severidad] || CONFIG.INFO
  return <Badge tono={config.tono} punto>{config.etiqueta}</Badge>
}

export function IconoSeveridad({ severidad, className = 'h-4 w-4' }) {
  const config = CONFIG[severidad] || CONFIG.INFO
  const Icono = config.icono
  const colores = { info: 'bg-info-soft text-info-ink', warning: 'bg-warning-soft text-warning-ink', danger: 'bg-danger-soft text-danger-ink' }
  return <span className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${colores[config.tono]}`}><Icono className={className} /></span>
}

export function legibleTipo(tipo = '') {
  const texto = tipo.replace(/_/g, ' ').toLowerCase()
  return texto.charAt(0).toUpperCase() + texto.slice(1)
}
