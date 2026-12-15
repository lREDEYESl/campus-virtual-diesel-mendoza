import { Link } from 'react-router-dom'
import { BookOpenCheck, ClipboardCheck, FilePlus2, FileText, GraduationCap, PencilRuler, Percent, Users2 } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { HERO } from '../../constants/media'
import { useApi } from '../../hooks/useApi'
import { primerNombre } from '../../lib/format'
import { Alert, Button, Card, CardBody, CardHeader, CourseCard, EmptyState, QuickActions, SkeletonCards, SkeletonStats, Stagger, StaggerItem, StatCard, WelcomeBanner } from '../../components/ui'
import { Barras, COLORES } from '../../components/charts/Charts'

export default function InstructorDashboardPage() {
  const { usuario } = useAuth()
  const { data, error, loading, recargar } = useApi('/api/instructor/panel')
  const pendientes = useApi('/api/instructor/calificaciones')
  const kpis = data?.kpis
  const porCalificar = pendientes.data?.length || 0

  return (
    <div className="space-y-6">
      <WelcomeBanner
        imagen={HERO.instructor} nombre={primerNombre(usuario?.nombreCompleto)} etiqueta="Panel del instructor"
        mensaje={porCalificar > 0 ? `Tienes ${porCalificar} caso${porCalificar > 1 ? 's' : ''} de estudio esperando tu calificación.` : 'Todo al día. Aprovecha para crear contenido nuevo o revisar el avance de tus alumnos.'}
      >
        <Link to="/instructor/cursos?nuevo=1"><Button icon={FilePlus2}>Crear curso</Button></Link>
        <Link to="/instructor/calificaciones"><Button variant="secondary" icon={ClipboardCheck}>Calificar{porCalificar ? ` (${porCalificar})` : ''}</Button></Link>
      </WelcomeBanner>

      {error && <Alert tono="danger" titulo="No pudimos cargar tu panel" accion={<Button size="sm" variant="secondary" onClick={() => recargar()}>Reintentar</Button>}>{error.message}</Alert>}

      {loading && !data ? <SkeletonStats cantidad={4} /> : kpis && (
        <Stagger className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StaggerItem><StatCard titulo="Cursos publicados" valor={kpis.publicados} icono={BookOpenCheck} tono="success" detalle={`${kpis.borradores} en borrador`} /></StaggerItem>
          <StaggerItem><StatCard titulo="Alumnos inscritos" valor={kpis.inscritos} icono={Users2} tono="info" /></StaggerItem>
          <StaggerItem><StatCard titulo="Tasa de aprobación" valor={kpis.tasaAprobacion} sufijo="%" icono={Percent} tono="primary" /></StaggerItem>
          <StaggerItem><StatCard titulo="Por calificar" valor={porCalificar} icono={ClipboardCheck} tono={porCalificar ? 'warning' : 'success'} /></StaggerItem>
        </Stagger>
      )}

      <div className="grid gap-6 xl:grid-cols-3">
        <Card className="xl:col-span-2">
          <CardHeader titulo="Inscripciones y aprobados por curso" descripcion="Compara cuántos participan y cuántos aprueban" />
          <CardBody>
            <Barras datos={data?.inscripcionesPorCurso || []} eje="codigo" series={[
              { clave: 'inscritos', nombre: 'Inscritos', color: COLORES.ink },
              { clave: 'aprobados', nombre: 'Aprobados', color: COLORES.success },
            ]}
            />
          </CardBody>
        </Card>
        <QuickActions acciones={[
          { to: '/instructor/cursos?nuevo=1', label: 'Nuevo curso', detalle: 'Con vista previa en vivo', icono: FilePlus2 },
          { to: '/instructor/cursos', label: 'Mis cursos', detalle: 'Editar y publicar', icono: PencilRuler },
          { to: '/instructor/calificaciones', label: 'Bandeja', detalle: 'Casos de estudio', icono: FileText },
          { to: '/instructor/progreso', label: 'Progreso', detalle: 'Avance de alumnos', icono: GraduationCap },
        ]}
        />
      </div>

      <section>
        <div className="mb-3 flex items-center justify-between">
          <h2 className="text-lg font-extrabold">Tus cursos recientes</h2>
          <Link to="/instructor/cursos" className="text-sm font-bold text-primary hover:text-primary-hover">Ver todos</Link>
        </div>
        {loading && !data ? <SkeletonCards cantidad={3} /> : (
          <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
            {(data?.cursosRecientes || []).map((curso) => <CourseCard key={curso.id} curso={curso} mostrarEstado to={`/instructor/cursos?curso=${curso.id}`} />)}
            {(data?.cursosRecientes || []).length === 0 && (
              <Card className="sm:col-span-2 xl:col-span-4"><EmptyState titulo="Aún no tienes cursos" mensaje="Crea tu primer programa técnico: elige portada, agrega módulos y publícalo." accion={<Link to="/instructor/cursos?nuevo=1"><Button icon={FilePlus2}>Crear curso</Button></Link>} /></Card>
            )}
          </div>
        )}
      </section>
    </div>
  )
}
