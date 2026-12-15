import { useEffect, useMemo, useState } from 'react'
import { motion } from 'framer-motion'
import { AlertOctagon, AlertTriangle, Download, Filter, RotateCcw, ShieldCheck, Users } from 'lucide-react'
import { toast } from 'sonner'
import { useApi } from '../../hooks/useApi'
import { exportarCsv } from '../../lib/csv'
import { fechaHora } from '../../lib/format'
import {
  Alert, Badge, Button, Card, CardBody, CardHeader, EmptyState, PageHeader, SearchInput, Select, SkeletonStats, SkeletonTable,
  StatCard, Table, TableWrap, Td, Th, Input,
} from '../../components/ui'
import { AreaActividad, Barras, COLORES } from '../../components/charts/Charts'
import { IconoSeveridad, SeveridadBadge, legibleTipo } from '../../components/Severidad'

const POR_PAGINA = 20
const VACIOS = { tipoEvento: '', entidadAfectada: '', severidad: '', q: '', desde: '', hasta: '' }

function useRetraso(valor, ms = 350) {
  const [retrasado, setRetrasado] = useState(valor)
  useEffect(() => {
    const id = setTimeout(() => setRetrasado(valor), ms)
    return () => clearTimeout(id)
  }, [valor, ms])
  return retrasado
}

export default function AuditPage() {
  const [filtros, setFiltros] = useState(VACIOS)
  const [pagina, setPagina] = useState(1)
  const busqueda = useRetraso(filtros.q)

  const ruta = useMemo(() => {
    const params = new URLSearchParams({ limite: '300', dias: '14' })
    Object.entries({ ...filtros, q: busqueda }).forEach(([clave, valor]) => { if (valor) params.set(clave, valor) })
    return `/api/admin/auditoria?${params}`
  }, [filtros, busqueda])

  const { data, error, loading, recargar } = useApi(ruta)
  useEffect(() => { setPagina(1) }, [ruta])

  const eventos = data?.eventos || []
  const resumen = data?.resumen
  const actividad = (resumen?.actividad || []).map((punto) => ({ ...punto, etiqueta: punto.fecha.slice(5).split('-').reverse().join('/') }))
  const porTipo = (resumen?.porTipo || []).slice(0, 8).map((punto) => ({ etiqueta: legibleTipo(punto.tipoEvento), total: punto.total }))
  const paginas = Math.max(1, Math.ceil(eventos.length / POR_PAGINA))
  const visibles = eventos.slice((pagina - 1) * POR_PAGINA, pagina * POR_PAGINA)
  const hayFiltros = Object.values(filtros).some(Boolean)

  const poner = (clave) => (evento) => setFiltros((previo) => ({ ...previo, [clave]: evento.target.value }))

  function exportar() {
    if (eventos.length === 0) { toast.info('No hay eventos para exportar con estos filtros.'); return }
    exportarCsv(`auditoria-${new Date().toISOString().slice(0, 10)}.csv`, [
      { titulo: 'Fecha', valor: (e) => e.fechaEvento },
      { titulo: 'Evento', valor: (e) => e.tipoEvento },
      { titulo: 'Entidad', valor: (e) => e.entidadAfectada },
      { titulo: 'Severidad', valor: (e) => e.severidad },
      { titulo: 'Actor', valor: (e) => e.actorNombre || '' },
      { titulo: 'Correo', valor: (e) => e.actorCorreo || e.correoAfectado || '' },
      { titulo: 'IP', valor: (e) => e.direccionIp || '' },
      { titulo: 'Recurso', valor: (e) => e.recurso || '' },
      { titulo: 'Detalle', valor: (e) => e.descripcion },
    ], eventos)
    toast.success(`Se exportaron ${eventos.length} eventos a CSV.`)
  }

  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Administración', to: '/admin' }, { label: 'Auditoría y trazabilidad' }]}
        titulo="Auditoría y trazabilidad"
        descripcion="Quién hizo qué, cuándo y desde dónde. Los registros son de solo agregado: ninguna fila se edita ni se borra."
        acciones={<Button variant="secondary" icon={Download} onClick={exportar}>Exportar CSV</Button>}
      />

      {error && <Alert tono="danger" titulo="No pudimos cargar la bitácora" className="mb-6" accion={<Button size="sm" variant="secondary" onClick={() => recargar()}>Reintentar</Button>}>{error.message}</Alert>}

      {loading && !data ? <SkeletonStats cantidad={4} /> : resumen && (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard titulo="Eventos (14 días)" valor={resumen.totalVentana} icono={ShieldCheck} tono="info" detalle={`${resumen.hoy} hoy · ${resumen.totalHistorico} en total`} />
          <StatCard titulo="Actores activos" valor={resumen.actoresActivos} icono={Users} tono="success" />
          <StatCard titulo="Advertencias" valor={resumen.advertencias} icono={AlertTriangle} tono="warning" />
          <StatCard titulo="Críticos" valor={resumen.criticos} icono={AlertOctagon} tono="danger" />
        </div>
      )}

      <div className="mt-6 grid gap-6 xl:grid-cols-5">
        <Card className="xl:col-span-3">
          <CardHeader titulo="Actividad diaria" descripcion="Eventos por día, con advertencias y críticos" />
          <CardBody>
            <AreaActividad datos={actividad} series={[
              { clave: 'total', nombre: 'Eventos', color: COLORES.primary },
              { clave: 'advertencias', nombre: 'Advertencias', color: COLORES.warning },
              { clave: 'criticos', nombre: 'Críticos', color: COLORES.danger },
            ]}
            />
          </CardBody>
        </Card>
        <Card className="xl:col-span-2">
          <CardHeader titulo="Eventos por tipo" descripcion="Los más frecuentes" />
          <CardBody>
            <Barras horizontal datos={porTipo} series={[{ clave: 'total', nombre: 'Eventos', color: COLORES.ink }]} />
          </CardBody>
        </Card>
      </div>

      <Card className="mt-6">
        <div className="space-y-4 border-b border-line p-5">
          <div className="flex items-center gap-2 text-sm font-bold"><Filter className="h-4 w-4 text-primary" /> Filtros</div>
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-6">
            <SearchInput className="lg:col-span-2" valor={filtros.q} alCambiar={(q) => setFiltros((previo) => ({ ...previo, q }))} placeholder="Buscar por correo, nombre o detalle…" />
            <Select value={filtros.tipoEvento} onChange={poner('tipoEvento')} aria-label="Tipo de evento">
              <option value="">Todos los eventos</option>
              {(data?.tipos || []).map((tipo) => <option key={tipo} value={tipo}>{legibleTipo(tipo)}</option>)}
            </Select>
            <Select value={filtros.entidadAfectada} onChange={poner('entidadAfectada')} aria-label="Entidad afectada">
              <option value="">Todas las entidades</option>
              {(data?.entidades || []).map((entidad) => <option key={entidad} value={entidad}>{legibleTipo(entidad)}</option>)}
            </Select>
            <Select value={filtros.severidad} onChange={poner('severidad')} aria-label="Severidad">
              <option value="">Toda severidad</option>
              {(data?.severidades || []).map((s) => <option key={s} value={s}>{legibleTipo(s)}</option>)}
            </Select>
            <Button variant="ghost" icon={RotateCcw} disabled={!hayFiltros} onClick={() => setFiltros(VACIOS)}>Limpiar</Button>
          </div>
          <div className="grid max-w-md grid-cols-2 gap-3">
            <Input type="date" aria-label="Desde" value={filtros.desde} onChange={poner('desde')} max={filtros.hasta || undefined} />
            <Input type="date" aria-label="Hasta" value={filtros.hasta} onChange={poner('hasta')} min={filtros.desde || undefined} />
          </div>
        </div>

        {loading && !data ? <SkeletonTable filas={8} columnas={5} /> : (
          <TableWrap>
            <Table minWidth={900}>
              <thead>
                <tr><Th>Severidad</Th><Th>Evento</Th><Th>Actor</Th><Th>Detalle</Th><Th>Origen</Th><Th>Fecha</Th></tr>
              </thead>
              <motion.tbody key={pagina} initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ duration: 0.2 }}>
                {visibles.map((evento) => (
                  <tr key={evento.id} className="transition-colors hover:bg-slate-50/70">
                    <Td><div className="flex items-center gap-2.5"><IconoSeveridad severidad={evento.severidad} /><SeveridadBadge severidad={evento.severidad} /></div></Td>
                    <Td><p className="font-bold">{legibleTipo(evento.tipoEvento)}</p><Badge className="mt-1">{legibleTipo(evento.entidadAfectada)}</Badge></Td>
                    <Td><p className="font-semibold">{evento.actorNombre || 'Sistema / anónimo'}</p><p className="text-xs text-ink-muted">{evento.actorCorreo || evento.correoAfectado || '—'}</p></Td>
                    <Td className="max-w-sm text-ink-soft">{evento.descripcion}{evento.recurso && <p className="mt-0.5 truncate font-mono text-[11px] text-ink-faint">{evento.recurso}</p>}</Td>
                    <Td className="font-mono text-xs text-ink-muted">{evento.direccionIp || '—'}</Td>
                    <Td className="whitespace-nowrap text-xs text-ink-muted">{fechaHora(evento.fechaEvento)}</Td>
                  </tr>
                ))}
              </motion.tbody>
            </Table>
            {eventos.length === 0 && !loading && (
              <EmptyState
                titulo={hayFiltros ? 'Ningún evento coincide' : 'Aún no hay eventos'}
                mensaje={hayFiltros ? 'Prueba quitando algún filtro o ampliando el rango de fechas.' : 'Los inicios de sesión, cambios de cursos y emisiones de certificados aparecerán aquí.'}
                accion={hayFiltros ? <Button variant="secondary" icon={RotateCcw} onClick={() => setFiltros(VACIOS)}>Limpiar filtros</Button> : undefined}
              />
            )}
          </TableWrap>
        )}

        {eventos.length > 0 && (
          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-line px-5 py-3 text-sm">
            <p className="text-ink-muted">Mostrando {(pagina - 1) * POR_PAGINA + 1}–{Math.min(pagina * POR_PAGINA, eventos.length)} de {data?.total ?? eventos.length}</p>
            <div className="flex items-center gap-2">
              <Button size="sm" variant="secondary" disabled={pagina <= 1} onClick={() => setPagina((p) => p - 1)}>Anterior</Button>
              <span className="px-2 text-xs font-semibold tabular-nums">{pagina} / {paginas}</span>
              <Button size="sm" variant="secondary" disabled={pagina >= paginas} onClick={() => setPagina((p) => p + 1)}>Siguiente</Button>
            </div>
          </div>
        )}
      </Card>
    </div>
  )
}
