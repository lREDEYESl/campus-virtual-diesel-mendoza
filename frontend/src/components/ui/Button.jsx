import { forwardRef } from 'react'
import { motion } from 'framer-motion'
import { Loader2 } from 'lucide-react'
import { cn } from '../../lib/cn'

const VARIANTES = {
  primary: 'bg-primary text-white shadow-sm hover:bg-primary-hover focus-visible:ring-primary/40',
  dark: 'bg-ink text-white hover:bg-slate-800',
  secondary: 'border border-line bg-white text-ink hover:bg-slate-50',
  ghost: 'text-ink-soft hover:bg-slate-100',
  danger: 'bg-danger text-white hover:bg-red-600',
  soft: 'bg-primary-soft text-primary-hover hover:bg-primary/20',
}
const TAMANOS = {
  sm: 'h-8 gap-1.5 px-3 text-xs',
  md: 'h-10 gap-2 px-4 text-sm',
  lg: 'h-12 gap-2 px-6 text-sm',
  icon: 'h-9 w-9 justify-center',
}

const Button = forwardRef(function Button(
  { variant = 'primary', size = 'md', loading = false, disabled = false, icon: Icono, iconRight: IconoDerecha, className, children, type = 'button', ...resto },
  ref,
) {
  const inactivo = disabled || loading
  return (
    <motion.button
      ref={ref}
      type={type}
      disabled={inactivo}
      whileHover={inactivo ? undefined : { y: -1 }}
      whileTap={inactivo ? undefined : { scale: 0.97 }}
      transition={{ duration: 0.15 }}
      className={cn(
        'inline-flex select-none items-center justify-center whitespace-nowrap rounded-xl font-semibold transition-colors',
        'disabled:cursor-not-allowed disabled:opacity-60',
        VARIANTES[variant], TAMANOS[size], className,
      )}
      {...resto}
    >
      {loading ? <Loader2 className="h-4 w-4 animate-spin" aria-hidden /> : Icono && <Icono className="h-4 w-4 shrink-0" aria-hidden />}
      {children}
      {!loading && IconoDerecha && <IconoDerecha className="h-4 w-4 shrink-0" aria-hidden />}
    </motion.button>
  )
})

export default Button
