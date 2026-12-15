import { Link } from 'react-router-dom'
import { Award, BarChart3, BookCheck, FolderKanban, LibraryBig, ScrollText, ShieldCheck, UserPlus, Users2, UsersRound } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { HERO } from '../../constants/media'
import { useApi } from '../../hooks/useApi'
import { primerNombre, hace } from '../../lib/format'
import { Alert, Badge, Button, Card, CardBody, CardHeader, CourseCard, EmptyState, QuickActions, SkeletonCards, SkeletonStats, Stagger, StaggerItem, StatCard, WelcomeBanner } from '../../components/ui'
import { AreaActividad, Barras, COLORES } from '../../components/charts/Charts'
import { IconoSeveridad, legibleTipo } from '../../components/Severidad'

function etiquetaDia(iso) {
  const [, mes, dia] = String(iso).split('-')
  return dia && mes ? `${dia}/${mes}` : iso
}

export default function AdminDashboardPage() {
  const { usuario } = useAuth()
  const panel = useApi('/api/admin/panel')
  const auditoria = useApi('/api/admin/auditoria?limite=6&dias=14')

  const actividad = (auditoria.data?.resumen?.actividad || []).map((punto) => ({ ...punto, etiqueta: etiquetaDia(punto.fecha) }))
  const kpis = panel.data?.kpis

  return (
    <div className="space-y-6">
      <WelcomeBanner
        imagen={HERO.admin} nombre={primerNombre(usuario?.nombreCompleto)} etiqueta="Panel de administración"
        mensaje="Controla accesos, cursos y la trazabilidad del campus desde un solo lugar."
      >
        <Link to="/admin/usuarios?nuevo=1"><Button icon={UserPlus}>Registrar colaborador</Button></Link>
        <Link to="/admin/auditoria"><Button variant="secondary" icon={ShieldCheck}>Ver auditoría</Button></Link>
      </WelcomeBanner>

      {panel.error && <Alert tono="danger" titulo="No pudimos cargar los indicadores" accion={<Button size="sm" variant="secondary" onClick={() => panel.recargar()}>Reintentar</Button>}>{panel.error.message}</Alert>}

      {panel.loading ? <SkeletonStats /> : kpis && (
        <Stagger className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StaggerItem><StatCard titulo="Colaboradores activos" valor={kpis.usuariosActivos} icono={UsersRound} tono="info" /></StaggerItem>
          <StaggerItem><StatCard titulo="Cursos publicados" valor={kpis.cursosPublicados} icono={BookCheck} tono="primary" /></StaggerItem>
          <StaggerItem><StatCard titulo="Inscripciones activas" valor={kpis.inscripcionesActivas} icono={Users2} tono="success" /></StaggerItem>
          <StaggerItem><StatCard titulo="Constancias emitidas" valor={kpis.constanciasEmitidas} icono={Award} tono="warning" /></StaggerItem>
        </Stagger>
      )}

      <div className="grid gap-6 xl:grid-cols-3">
        <Card className="xl:col-span-2">
          <CardHeader titulo="Actividad de auditoría" descripcion="Eventos registrados en los últimos 14 días" accion={<Link to="/admin/auditoria" className="text-sm font-bold text-primary hover:text-primary-hover">Ver detalle</Link>} />
          <CardBody>
            <AreaActividad
              datos={actividad}
              series={[
                { clave: 'total', nombre: 'Eventos', color: COLORES.primary },
                { clave: 'advertencias', nombre: 'Advertencias', color: COLORES.warning },
                { clave: 'criticos', nombre: 'Críticos', color: COLORES.danger },
              ]}
            />
          </CardBody>
        </Card>
        <QuickActions acciones={[
          { to: '/admin/usuarios?nuevo=1', label: 'Nuevo colaborador', detalle: 'Alta y credenciales', icono: UserPlus },
          { to: '/admin/cursos', label: 'Ver cursos', detalle: 'Consulta de solo lectura', icono: FolderKanban },
          { to: '/biblioteca', label: 'Biblioteca técnica', detalle: 'Consultar recursos', icono: LibraryBig },
          { to: '/admin/constancias', label: 'Emitir constancia', detalle: 'PDF con QR', icono: ScrollText },
          { to: '/admin/reportes', label: 'Competencias', detalle: 'Vigentes y vencidas', icono: BarChart3 },
        ]}
        />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader titulo="Avance promedio por área" descripcion="Porcentaje medio de las inscripciones activas" />
          <CardBody>
            <Barras datos={panel.data?.progresoPorArea || []} eje="area" series={[{ clave: 'promedio', nombre: 'Avance (%)', color: COLORES.success }]} formato={(v) => `${v}%`} />
          </CardBody>
        </Card>
        <Card>
          <CardHeader titulo="Certificados emitidos" descripcion="Últimos seis meses" />
          <CardBody>
            <Barras datos={panel.data?.constanciasPorMes || []} eje="mes" series={[{ clave: 'total', nombre: 'Constancias', color: COLORES.info }]} />
          </CardBody>
        </Card>
      </div>

      <div className="grid gap-6 xl:grid-cols-3">
        <section className="xl:col-span-2">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-lg font-extrabold">Cursos recientes</h2>
            <Link to="/admin/cursos" className="text-sm font-bold text-primary hover:text-primary-hover">Ver todos</Link>
          </div>
          {panel.loading ? <SkeletonCards cantidad={2} className="xl:grid-cols-2" /> : (
            <div className="grid gap-5 sm:grid-cols-2">
              {(panel.data?.cursosRecientes || []).map((curso) => (
                <CourseCard key={curso.id} curso={curso} mostrarEstado to="/admin/cursos" />
              ))}
              {(panel.data?.cursosRecientes || []).length === 0 && (
                <Card className="sm:col-span-2"><EmptyState titulo="Todavía no hay cursos" mensaje="Cuando un instructor cree el primer curso, aparecerá aquí." /></Card>
              )}
            </div>
          )}
        </section>
        <Card>
          <CardHeader titulo="Últimos eventos" descripcion="Trazabilidad en tiempo real" />
          <ul className="divide-y divide-line">
            {(auditoria.data?.eventos || []).map((evento) => (
              <li key={evento.id} className="flex items-start gap-3 px-5 py-3.5">
                <IconoSeveridad severidad={evento.severidad} />
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-bold">{legibleTipo(evento.tipoEvento)}</p>
                  <p className="line-clamp-2 text-xs text-ink-muted">{evento.descripcion}</p>
                  <p className="mt-1 text-[11px] text-ink-faint">{evento.actorNombre || evento.correoAfectado || 'Sistema'} · {hace(evento.fechaEvento)}</p>
                </div>
              </li>
            ))}
            {!auditoria.loading && (auditoria.data?.eventos || []).length === 0 && <li><EmptyState titulo="Sin eventos todavía" mensaje="Cuando alguien inicie sesión o edite un curso, lo verás aquí." className="py-8" /></li>}
          </ul>
          <div className="border-t border-line p-3"><Badge tono="neutral">Los registros son de solo agregado: no se editan ni se borran.</Badge></div>
        </Card>
      </div>
    </div>
  )
}
