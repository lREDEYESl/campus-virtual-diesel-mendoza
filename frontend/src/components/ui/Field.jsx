import { forwardRef, useId } from 'react'
import { AlertCircle, HelpCircle } from 'lucide-react'
import { cn } from '../../lib/cn'

export function HelpTip({ texto, className }) {
  return (
    <span className={cn('group relative inline-flex', className)}>
      <HelpCircle className="h-3.5 w-3.5 cursor-help text-ink-faint transition group-hover:text-primary" aria-hidden />
      <span role="tooltip" className="pointer-events-none absolute bottom-full left-1/2 z-30 mb-2 w-60 -translate-x-1/2 rounded-lg bg-ink px-3 py-2 text-xs font-medium leading-snug text-white opacity-0 shadow-lift transition group-hover:opacity-100 group-focus-within:opacity-100">
        {texto}
      </span>
    </span>
  )
}

/** Envoltorio con etiqueta, indicador de obligatorio, ayuda contextual, pista y error en tiempo real. */
function Field({ label, requerido = false, ayuda, pista, error, className, children, htmlFor }) {
  return (
    <div className={cn('block', className)}>
      {label && (
        <label htmlFor={htmlFor} className="mb-1.5 flex items-center gap-1.5 text-sm font-semibold text-ink">
          {label}
          {requerido && <span className="text-danger" aria-hidden title="Obligatorio">*</span>}
          {ayuda && <HelpTip texto={ayuda} />}
        </label>
      )}
      {children}
      {error
        ? <p className="mt-1.5 flex items-center gap-1 text-xs font-medium text-danger-ink" role="alert"><AlertCircle className="h-3.5 w-3.5" aria-hidden />{error}</p>
        : pista && <p className="mt-1.5 text-xs text-ink-muted">{pista}</p>}
    </div>
  )
}

export const Input = forwardRef(function Input({ label, requerido, ayuda, pista, error, className, icono: Icono, derecha, ...resto }, ref) {
  const id = useId()
  const control = (
    <div className="relative">
      {Icono && <Icono className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-faint" aria-hidden />}
      <input ref={ref} id={id} aria-invalid={Boolean(error)} className={cn('field', Icono && 'pl-10', derecha && 'pr-11', error && 'field-error', className)} {...resto} />
      {derecha && <div className="absolute right-2.5 top-1/2 -translate-y-1/2">{derecha}</div>}
    </div>
  )
  if (!label && !error && !pista) return control
  return <Field label={label} requerido={requerido} ayuda={ayuda} pista={pista} error={error} htmlFor={id}>{control}</Field>
})

export const Select = forwardRef(function Select({ label, requerido, ayuda, pista, error, className, children, ...resto }, ref) {
  const id = useId()
  const control = (
    <select ref={ref} id={id} aria-invalid={Boolean(error)} className={cn('field appearance-none bg-[length:1rem] bg-[right_0.75rem_center] bg-no-repeat pr-9', error && 'field-error', className)}
      style={{ backgroundImage: "url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 20 20' fill='%2364748B'%3E%3Cpath d='M5.5 7.5l4.5 4.5 4.5-4.5'  stroke='%2364748B' stroke-width='2' fill='none' stroke-linecap='round'/%3E%3C/svg%3E\")" }}
      {...resto}>
      {children}
    </select>
  )
  if (!label && !error && !pista) return control
  return <Field label={label} requerido={requerido} ayuda={ayuda} pista={pista} error={error} htmlFor={id}>{control}</Field>
})

export const Textarea = forwardRef(function Textarea({ label, requerido, ayuda, pista, error, className, contador, ...resto }, ref) {
  const id = useId()
  const control = (
    <div className="relative">
      <textarea ref={ref} id={id} aria-invalid={Boolean(error)} className={cn('field min-h-[96px] resize-y leading-relaxed', error && 'field-error', className)} {...resto} />
      {contador != null && <span className="pointer-events-none absolute bottom-2 right-3 text-[11px] text-ink-faint">{contador}</span>}
    </div>
  )
  if (!label && !error && !pista) return control
  return <Field label={label} requerido={requerido} ayuda={ayuda} pista={pista} error={error} htmlFor={id}>{control}</Field>
})
