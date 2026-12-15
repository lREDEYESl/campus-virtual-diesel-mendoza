import { useMemo, useState } from 'react'
import { BookOpen } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { tieneRol } from '../../constants/roles'
import { useApi } from '../../hooks/useApi'
import { Alert, Button, Card, CourseCard, EmptyState, PageHeader, SearchInput, SkeletonCards, Stagger, StaggerItem, Tabs } from '../../components/ui'

export default function MyCoursesPage() {
  const { usuario } = useAuth()
  const recepcion = tieneRol(usuario, 'RECEPCIONISTA')
  const { data, error, loading, recargar } = useApi('/api/aula/mis-cursos')
  const [q, setQ] = useState('')
  const [filtro, setFiltro] = useState('todos')

  const cursos = data || []
  const visibles = useMemo(() => cursos.filter((c) => {
    if (q && !`${c.codigo} ${c.nombre}`.toLowerCase().includes(q.trim().toLowerCase())) return false
    if (filtro === 'curso') return (c.avance || 0) < 100
    if (filtro === 'listo') return (c.avance || 0) >= 100
    return true
  }), [cursos, q, filtro])

  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Mi campus', to: '/dashboard' }, { label: 'Mis cursos' }]}
        titulo={recepcion ? 'Mis cursos de atención' : 'Mis cursos técnicos'}
        descripcion="Solo ves los cursos publicados en los que estás inscrito."
      />
      {error && <Alert tono="danger" className="mb-6" accion={<Button size="sm" variant="secondary" onClick={() => recargar()}>Reintentar</Button>}>{error.message}</Alert>}
      <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <Tabs idLayout="tabs-cursos" activo={filtro} alCambiar={setFiltro} items={[
          { id: 'todos', label: 'Todos', contador: cursos.length },
          { id: 'curso', label: 'En curso', contador: cursos.filter((c) => (c.avance || 0) < 100).length },
          { id: 'listo', label: 'Completados', contador: cursos.filter((c) => (c.avance || 0) >= 100).length },
        ]} />
        <SearchInput className="sm:w-72" valor={q} alCambiar={setQ} placeholder="Buscar curso…" />
      </div>
      {loading && !data ? <SkeletonCards cantidad={3} /> : (
        <Stagger key={`${filtro}-${q}`} className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
          {visibles.map((curso) => (
            <StaggerItem key={curso.id} className="h-full">
              <CourseCard curso={curso} to={`/aula/cursos/${curso.id}`} avance={curso.avance || 0} progreso={curso.progreso} etiqueta={curso.lecciones ? `${curso.lecciones} lecciones` : undefined} />
            </StaggerItem>
          ))}
        </Stagger>
      )}
      {!loading && visibles.length === 0 && (
        <Card><EmptyState icono={BookOpen} titulo={cursos.length ? 'No hay cursos con ese filtro' : 'Todavía no tienes cursos'} mensaje={cursos.length ? 'Prueba con otra búsqueda o cambia de pestaña.' : 'Cuando tu instructor te inscriba en un curso publicado, aparecerá aquí.'} /></Card>
      )}
    </div>
  )
}
