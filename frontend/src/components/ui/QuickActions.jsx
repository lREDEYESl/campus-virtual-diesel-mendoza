import { Link } from 'react-router-dom'
import { ArrowUpRight } from 'lucide-react'
import { motion } from 'framer-motion'
import { Card, CardHeader } from './Card'

export default function QuickActions({ acciones, titulo = 'Acciones rápidas' }) {
  return (
    <Card>
      <CardHeader titulo={titulo} descripcion="Atajos a lo que más usas." />
      <div className="grid gap-2 p-3 sm:grid-cols-2 lg:grid-cols-1 xl:grid-cols-2">
        {acciones.map((accion) => (
          <motion.div key={accion.label} whileHover={{ y: -2 }} whileTap={{ scale: 0.98 }} transition={{ duration: 0.15 }}>
            <Link to={accion.to} className="group flex items-center gap-3 rounded-xl border border-line bg-white p-3 transition hover:border-primary/40 hover:bg-primary-soft/40">
              <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary-soft text-primary"><accion.icono className="h-5 w-5" /></span>
              <span className="min-w-0 flex-1">
                <span className="block truncate text-sm font-bold">{accion.label}</span>
                {accion.detalle && <span className="block truncate text-xs text-ink-muted">{accion.detalle}</span>}
              </span>
              <ArrowUpRight className="h-4 w-4 text-ink-faint transition group-hover:text-primary" />
            </Link>
          </motion.div>
        ))}
      </div>
    </Card>
  )
}
