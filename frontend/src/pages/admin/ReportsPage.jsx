import { useMemo, useState } from 'react'
import { Award, BookCheck, Download, ShieldAlert, UsersRound } from 'lucide-react'
import { toast } from 'sonner'
import { useApi } from '../../hooks/useApi'
import { exportarCsv } from '../../lib/csv'
import {
  Alert, Badge, Button, Card, CardBody, CardHeader, EmptyState, PageHeader, SearchInput, Select, SkeletonStats, SkeletonTable,
  StatCard, Table, TableWrap, Td, Th,
} from '../../components/ui'
import { COLORES, Dona } from '../../components/charts/Charts'

export default function ReportsPage() {
  const { data, error, loading, recargar } = useApi('/api/admin/reportes')
  const [q, setQ] = useState('')
  const [estado, setEstado] = useState('')

  const filas = useMemo(() => (data?.competencias || []).filter((fila) => {
    const texto = `${fila.tecnico} ${fila.competencia} ${fila.curso}`.toLowerCase()
    return texto.includes(q.trim().toLowerCase()) && (!estado || fila.estado === estado)
  }), [data, q, estado])

  function exportar() {
    if (!filas.length) { toast.info('No hay filas para exportar.'); return }
    exportarCsv('competencias.csv', [
      { titulo: 'Técnico', valor: (f) => f.tecnico }, { titulo: 'Competencia', valor: (f) => f.competencia },
      { titulo: 'Curso', valor: (f) => f.curso }, { titulo: 'Estado', valor: (f) => f.estado },
    ], filas)
    toast.success('Reporte exportado')
  }

  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Administración', to: '/admin' }, { label: 'Competencias y reportes' }]}
        titulo="Competencias y reportes"
        descripcion="Qué competencias tiene certificadas cada técnico y cuáles están por vencer."
        acciones={<Button variant="secondary" icon={Download} onClick={exportar}>Exportar CSV</Button>}
      />
      {error && <Alert tono="danger" className="mb-6" accion={<Button size="sm" variant="secondary" onClick={() => recargar()}>Reintentar</Button>}>{error.message}</Alert>}
      {loading && !data ? <SkeletonStats cantidad={5} /> : data && (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
          <StatCard titulo="Usuarios activos" valor={data.usuariosActivos} icono={UsersRound} tono="info" />
          <StatCard titulo="Cursos publicados" valor={data.cursosPublicados} icono={BookCheck} tono="primary" />
          <StatCard titulo="Inscripciones" valor={data.inscripcionesActivas} icono={UsersRound} tono="success" />
          <StatCard titulo="Constancias vigentes" valor={data.constanciasVigentes} icono={Award} tono="success" />
          <StatCard titulo="Constancias vencidas" valor={data.constanciasVencidas} icono={ShieldAlert} tono="danger" />
        </div>
      )}
      <div className="mt-6 grid gap-6 xl:grid-cols-3">
        <Card>
          <CardHeader titulo="Estado de constancias" />
          <CardBody>
            <Dona datos={[{ nombre: 'Vigentes', valor: data?.constanciasVigentes || 0, color: COLORES.success }, { nombre: 'Vencidas', valor: data?.constanciasVencidas || 0, color: COLORES.danger }]} />
          </CardBody>
        </Card>
        <Card className="xl:col-span-2">
          <div className="grid gap-3 border-b border-line p-5 sm:grid-cols-3">
            <SearchInput className="sm:col-span-2" valor={q} alCambiar={setQ} placeholder="Buscar técnico, competencia o curso…" />
            <Select value={estado} onChange={(e) => setEstado(e.target.value)} aria-label="Estado"><option value="">Todas</option><option value="VIGENTE">Vigentes</option><option value="VENCIDA">Vencidas</option></Select>
          </div>
          {loading && !data ? <SkeletonTable columnas={4} /> : (
            <TableWrap>
              <Table minWidth={560}>
                <thead><tr><Th>Técnico</Th><Th>Competencia</Th><Th>Curso</Th><Th>Estado</Th></tr></thead>
                <tbody>
                  {filas.map((f, i) => (
                    <tr key={`${f.tecnico}-${f.competencia}-${i}`} className="hover:bg-slate-50/70">
                      <Td className="font-bold">{f.tecnico}</Td><Td>{f.competencia}</Td><Td className="font-mono text-xs">{f.curso}</Td>
                      <Td><Badge tono={f.estado === 'VIGENTE' ? 'success' : 'danger'} punto>{f.estado === 'VIGENTE' ? 'Vigente' : 'Vencida'}</Badge></Td>
                    </tr>
                  ))}
                </tbody>
              </Table>
              {filas.length === 0 && <EmptyState titulo="Sin competencias para mostrar" mensaje="Cuando un técnico apruebe un curso con competencias asociadas, aparecerá aquí." />}
            </TableWrap>
          )}
        </Card>
      </div>
    </div>
  )
}
