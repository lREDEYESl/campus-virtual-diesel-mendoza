import { useMemo, useState } from 'react'
import { Download, GraduationCap } from 'lucide-react'
import { toast } from 'sonner'
import { useApi } from '../../hooks/useApi'
import { exportarCsv } from '../../lib/csv'
import { Alert, Avatar, Badge, Button, Card, EmptyState, PageHeader, ProgressBar, SearchInput, Select, SkeletonTable, Table, TableWrap, Td, Th, TONO_ESTADO } from '../../components/ui'

export default function ProgressPage() {
  const { data, error, loading } = useApi('/api/instructor/progreso')
  const [q, setQ] = useState('')
  const [curso, setCurso] = useState('')
  const filas = data || []
  const cursos = useMemo(() => [...new Set(filas.map((f) => f.codigo))], [filas])
  const visibles = filas.filter((f) => (!curso || f.codigo === curso) && `${f.alumno} ${f.curso} ${f.codigo} ${f.correo}`.toLowerCase().includes(q.trim().toLowerCase()))

  function exportar() {
    if (!visibles.length) { toast.info('No hay filas para exportar.'); return }
    exportarCsv('progreso-alumnos.csv', [
      { titulo: 'Alumno', valor: (f) => f.alumno }, { titulo: 'Correo', valor: (f) => f.correo }, { titulo: 'Curso', valor: (f) => f.codigo },
      { titulo: 'Avance %', valor: (f) => f.avance }, { titulo: 'Estado', valor: (f) => f.estado },
    ], visibles)
  }

  return (
    <div>
      <PageHeader breadcrumbs={[{ label: 'Instructor', to: '/instructor' }, { label: 'Progreso' }]} titulo="Progreso de alumnos" descripcion="Seguimiento del avance de cada colaborador inscrito en tus cursos."
        acciones={<Button variant="secondary" icon={Download} onClick={exportar}>Exportar CSV</Button>} />
      {error && <Alert tono="danger" className="mb-6">{error.message}</Alert>}
      <Card>
        <div className="grid gap-3 border-b border-line p-5 sm:grid-cols-3">
          <SearchInput className="sm:col-span-2" valor={q} alCambiar={setQ} placeholder="Buscar alumno, correo o curso…" />
          <Select value={curso} onChange={(e) => setCurso(e.target.value)} aria-label="Curso"><option value="">Todos los cursos</option>{cursos.map((c) => <option key={c}>{c}</option>)}</Select>
        </div>
        {loading && !data ? <SkeletonTable columnas={4} /> : (
          <TableWrap>
            <Table minWidth={680}>
              <thead><tr><Th>Alumno</Th><Th>Curso</Th><Th>Avance</Th><Th>Estado</Th></tr></thead>
              <tbody>
                {visibles.map((f) => (
                  <tr key={`${f.correo}-${f.codigo}`} className="hover:bg-slate-50/70">
                    <Td><div className="flex items-center gap-3"><Avatar nombre={f.alumno} tamano="sm" /><div><p className="font-bold">{f.alumno}</p><p className="text-xs text-ink-muted">{f.correo}</p></div></div></Td>
                    <Td><p className="font-mono text-xs font-bold">{f.codigo}</p><p className="max-w-xs truncate text-xs text-ink-muted">{f.curso}</p></Td>
                    <Td className="w-56"><div className="flex items-center gap-3"><ProgressBar valor={f.avance} tono={f.avance >= 100 ? 'success' : 'primary'} /><span className="w-10 text-right text-xs font-bold tabular-nums">{f.avance}%</span></div></Td>
                    <Td><Badge tono={TONO_ESTADO[f.estado] || 'neutral'} punto>{f.estado}</Badge></Td>
                  </tr>
                ))}
              </tbody>
            </Table>
            {visibles.length === 0 && <EmptyState icono={GraduationCap} titulo="Sin inscripciones para mostrar" mensaje="Inscribe colaboradores en tus cursos para seguir su avance aquí." />}
          </TableWrap>
        )}
      </Card>
    </div>
  )
}
