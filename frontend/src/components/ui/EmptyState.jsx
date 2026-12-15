import { cn } from '../../lib/cn'

/** Ilustración industrial minimalista (engranaje + chispa) reutilizable en estados vacíos. */
function IlustracionVacia({ className }) {
  return (
    <svg viewBox="0 0 160 120" className={cn('h-28 w-40', className)} fill="none" aria-hidden>
      <ellipse cx="80" cy="104" rx="52" ry="7" fill="#E2E8F0" />
      <rect x="34" y="30" width="92" height="64" rx="12" fill="#fff" stroke="#CBD5E1" strokeWidth="2" />
      <rect x="44" y="42" width="40" height="6" rx="3" fill="#E2E8F0" />
      <rect x="44" y="54" width="62" height="6" rx="3" fill="#F1F5F9" />
      <rect x="44" y="66" width="30" height="6" rx="3" fill="#F1F5F9" />
      <circle cx="112" cy="40" r="20" fill="#EAF1FA" stroke="#1E56A0" strokeWidth="2" />
      <circle cx="112" cy="40" r="6" fill="#1E56A0" />
      <path d="M112 15v6M112 59v6M87 40h6M131 40h6M94 22l4 4M126 54l4 4M94 58l4-4M126 26l4-4" stroke="#1E56A0" strokeWidth="2" strokeLinecap="round" />
    </svg>
  )
}

export default function EmptyState({ titulo, mensaje, accion, icono: Icono, className }) {
  return (
    <div className={cn('flex flex-col items-center justify-center px-6 py-12 text-center', className)}>
      {Icono
        ? <span className="flex h-14 w-14 items-center justify-center rounded-2xl bg-primary-soft text-primary"><Icono className="h-7 w-7" /></span>
        : <IlustracionVacia />}
      <h3 className="mt-4 text-base font-bold text-ink">{titulo}</h3>
      {mensaje && <p className="mt-1 max-w-sm text-sm text-ink-muted">{mensaje}</p>}
      {accion && <div className="mt-5">{accion}</div>}
    </div>
  )
}
