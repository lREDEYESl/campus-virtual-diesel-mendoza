import { cn } from '../../lib/cn'

const LOGO_SRC = '/logo-diesel-mendoza.png'
const RESPLANDOR = 'drop-shadow-[0_0_10px_rgba(255,255,255,0.65)]'

/**
 * Logo oficial del Laboratorio Diesel Mendoza (PNG transparente apaisado 6:1), sin caja ni fondo.
 * `alto` fija la altura; con `oscuro` añade un resplandor sutil para leerse sobre fondos oscuros.
 */
export default function Logo({ alto = 'h-10', oscuro = false, className }) {
  return (
    <img src={LOGO_SRC} alt="Laboratorio Diesel Mendoza" className={cn('w-auto max-w-full shrink-0 object-contain', alto, oscuro && RESPLANDOR, className)} />
  )
}

/** Icono compacto 1:1 para favicon, sidebar y cabeceras reducidas. Sin caja ni resplandor. */
export function IconoCompacto({ className = 'h-9 w-9' }) {
  return <img src="/logo-diesel-colapsado.png" alt="Laboratorio Diesel Mendoza" className={cn('shrink-0 object-contain', className)} />
}
