import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Award, BookOpen, ClipboardList, Clock, Gauge, LibraryBig, PlayCircle, ScrollText, TimerReset } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { tieneRol } from '../../constants/roles'
import { HERO, portadaPorTema } from '../../constants/media'
import { useApi } from '../../hooks/useApi'
import { nivelLegible, saludoDelDia } from '../../lib/format'
import { Alert, Badge, Button, Card, CardHeader, CourseCard, EmptyState, ProgressBar, ProgressBreakdown, QuickActions, Skeleton, SkeletonCards, SmartImage, Stagger, StaggerItem, StatCard } from '../../components/ui'

function Hero({ curso, tablero, esRecepcion }) {
  if (!curso) {
    return (
      <Card className="overflow-hidden">
        <div className="grid md:grid-cols-2">
          <SmartImage src={esRecepcion ? HERO.recepcion : HERO.tecnico} titulo="Diesel Mendoza" className="hidden min-h-[240px] md:block" />
          <EmptyState titulo="Aún no tienes cursos asignados" mensaje="Cuando tu instructor te inscriba en un curso publicado, podrás continuar desde aquí." />
        </div>
      </Card>
    )
  }
  const imagen = curso.imagenPortada || portadaPorTema(curso.codigo, curso.nombre)
  return (
    <motion.section initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.3 }} className="relative overflow-hidden rounded-2xl bg-ink text-white shadow-lift">
      <SmartImage src={imagen} titulo={curso.codigo} className="absolute inset-0 h-full w-full" loading="eager" />
      <div className="absolute inset-0 bg-gradient-to-r from-ink via-ink/90 to-ink/40" />
      <div className="relative grid gap-8 p-6 sm:p-8 lg:grid-cols-[1fr_auto] lg:items-end">
        <div className="max-w-2xl">
          <div className="flex flex-wrap items-center gap-2">
            <Badge tono="primary" className="bg-accent text-white">Continúa tu última lección</Badge>
            <Badge tono="neutral" className="bg-white/15 text-white">{nivelLegible(curso.nivel)}</Badge>
          </div>
          <h1 className="mt-4 text-2xl font-extrabold leading-tight sm:text-3xl">{tablero.saludo || `${saludoDelDia()}, ${curso.instructor}`}</h1>
          <p className="mt-3 text-lg font-bold">{curso.nombre}</p>
          <p className="mt-1 text-sm text-slate-300">Siguiente: <span className="font-semibold text-white">{curso.leccionActual}</span> · Instructor {curso.instructor}</p>
          <div className="mt-5 max-w-md">
            <div className="mb-1.5 flex justify-between text-xs font-semibold text-slate-300"><span>{curso.porcentaje}% completado</span><span className="inline-flex items-center gap-1"><Clock className="h-3.5 w-3.5" /> {curso.minutosRestantes > 0 ? (curso.minutosRestantes >= 60 ? `~${Math.round(curso.minutosRestantes / 6) / 10} h restantes` : `~${curso.minutosRestantes} min restantes`) : 'Sin tiempo estimado'}</span></div>
            <ProgressBar valor={curso.porcentaje} tono="primary" className="bg-white/20" altura="h-2.5" />
            <ProgressBreakdown avance={curso.avance} destino={`/aula/cursos/${curso.id}#evaluaciones`} oscuro className="mt-3" />
          </div>
        </div>
        <Link to={tablero.reanudarUrl || `/aula/cursos/${curso.id}`}>
          <Button size="lg" icon={PlayCircle} className="w-full shadow-lg shadow-primary/30 lg:w-auto">{curso.porcentaje > 0 ? 'Reanudar curso' : 'Empezar curso'}</Button>
        </Link>
      </div>
    </motion.section>
  )
}

export default function StudentDashboardPage() {
  const { usuario } = useAuth()
  const esRecepcion = tieneRol(usuario, 'RECEPCIONISTA')
  const { data: t, error, loading, recargar } = useApi('/api/dashboard')

  if (loading && !t) {
    return <div className="space-y-6"><Skeleton className="h-64" /><div className="grid gap-4 sm:grid-cols-4">{[0, 1, 2, 3].map((i) => <Skeleton key={i} className="h-28" />)}</div><SkeletonCards cantidad={3} /></div>
  }
  if (error) return <Alert tono="danger" titulo="No pudimos cargar tu panel" accion={<Button size="sm" variant="secondary" onClick={() => recargar()}>Reintentar</Button>}>{error.message}</Alert>
  if (!t) return null

  const otros = t.otrosCursos || []
  const avisos = t.avisos || []
  return (
    <div className="space-y-6">
      <Hero curso={t.cursoPrincipal} tablero={t} esRecepcion={esRecepcion} />

      <Stagger className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StaggerItem><StatCard titulo="Cursos en curso" valor={t.cursosEnCurso} icono={BookOpen} tono="primary" detalle={`${t.cursosEsteMes} nuevos este mes`} /></StaggerItem>
        <StaggerItem><StatCard titulo="Certificados vigentes" valor={t.constanciasVigentes} icono={Award} tono="success" /></StaggerItem>
        <StaggerItem><StatCard titulo="Evaluaciones pendientes" valor={t.evaluacionesPendientes} icono={ClipboardList} tono={t.evaluacionesPendientes ? 'warning' : 'success'} detalle={t.evaluacionesPendientes ? t.detallePendiente : 'Estás al día'} /></StaggerItem>
        <StaggerItem><StatCard titulo="Avance promedio" valor={t.avancePromedio} sufijo="%" icono={Gauge} tono="info" detalle="De tus cursos activos" /></StaggerItem>
      </Stagger>

      <div className="grid gap-6 xl:grid-cols-3">
        <section className="xl:col-span-2">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-lg font-extrabold">{otros.length ? 'Más cursos para ti' : 'Tus cursos'}</h2>
            <Link to="/cursos" className="text-sm font-bold text-primary hover:text-primary-hover">Ver todos</Link>
          </div>
          <div className="grid gap-5 sm:grid-cols-2">
            {otros.map((curso) => <CourseCard key={curso.id} curso={curso} to={`/aula/cursos/${curso.id}`} avance={curso.porcentaje} progreso={curso.avance} />)}
            {otros.length === 0 && t.cursoPrincipal && <Card className="sm:col-span-2"><EmptyState titulo="Ese es tu único curso por ahora" mensaje="Cuando te inscriban en más programas, aparecerán aquí." className="py-8" /></Card>}
          </div>
        </section>

        <div className="space-y-6">
          <QuickActions acciones={[
            { to: '/cursos', label: 'Mis cursos', detalle: 'Continúa donde quedaste', icono: BookOpen },
            { to: '/biblioteca', label: 'Biblioteca técnica', detalle: 'Fichas y manuales', icono: LibraryBig },
            { to: '/certificados', label: 'Mis certificados', detalle: 'PDF con QR', icono: ScrollText },
          ]}
          />
          <Card>
            <CardHeader titulo="Avisos" descripcion="Novedades de tu campus" />
            <ul className="divide-y divide-line">
              {avisos.map((aviso, i) => (
                <li key={`${aviso.titulo}-${i}`} className="flex gap-3 px-5 py-3.5">
                  <span className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${aviso.accionRequerida ? 'bg-warning-soft text-warning-ink' : 'bg-info-soft text-info-ink'}`}>{aviso.accionRequerida ? <TimerReset className="h-4 w-4" /> : <BookOpen className="h-4 w-4" />}</span>
                  <div className="min-w-0"><p className="text-sm font-bold">{aviso.titulo}</p><p className="text-xs text-ink-muted">{aviso.mensaje}</p>{aviso.tiempo && <p className="mt-1 text-[11px] text-ink-faint">{aviso.tiempo}</p>}</div>
                </li>
              ))}
              {avisos.length === 0 && <li><EmptyState titulo="Sin avisos" mensaje="Estás al día con todo." className="py-8" /></li>}
            </ul>
          </Card>
        </div>
      </div>
    </div>
  )
}
