import { cn } from '../../lib/cn'

export function TableWrap({ children, className }) {
  return <div className={cn('scroll-thin w-full overflow-x-auto', className)}>{children}</div>
}

export function Table({ children, minWidth = 640 }) {
  return <table className="w-full text-left text-sm" style={{ minWidth }}>{children}</table>
}

export function Th({ children, className }) {
  return <th scope="col" className={cn('whitespace-nowrap bg-slate-50 px-4 py-3 text-[11px] font-bold uppercase tracking-wide text-ink-muted first:rounded-tl-xl last:rounded-tr-xl', className)}>{children}</th>
}

export function Td({ children, className, ...resto }) {
  return <td className={cn('border-t border-line px-4 py-3.5 align-middle', className)} {...resto}>{children}</td>
}
