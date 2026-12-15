import { clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'

/** Une clases condicionales y resuelve conflictos de Tailwind. */
export function cn(...entradas) {
  return twMerge(clsx(entradas))
}
