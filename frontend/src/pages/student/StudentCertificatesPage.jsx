import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Award, Lock, ShieldCheck } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { useApi } from '../../hooks/useApi'
import { nivelLegible } from '../../lib/format'
import { Alert, Badge, Button, Card, CardHeader, EmptyState, PageHeader, SkeletonTable } from '../../components/ui'
import ConstanciasTabla from '../../components/ConstanciasTabla'

export default function StudentCertificatesPage() {
  const { data, error, loading, recargar } = useApi('/api/constancias/mis-constancias')
  const [emitiendo, setEmitiendo] = useState(null)

  async function emitir(cursoId) {
    setEmitiendo(cursoId)
    try {
      const creada = await api('/api/constancias/emitir', { method: 'POST', body: { cursoId } })
      toast.success(`Constancia lista: ${creada.codigoVerificacion}`)
      await recargar(true)
    } catch (ex) { toast.error(ex.message) } finally { setEmitiendo(null) }
  }

  const cursos = data?.cursos || []
  return (
    <div className="space-y-6">
      <PageHeader breadcrumbs={[{ label: 'Mi campus', to: '/dashboard' }, { label: 'Certificados' }]} titulo="Mis certificados" descripcion="Descarga tus constancias en PDF. Cada una incluye un QR para que cualquiera pueda verificarla."
        acciones={<Link to="/verificar"><Button variant="secondary" icon={ShieldCheck}>Verificador público</Button></Link>} />
      {error && <Alert tono="danger" accion={<Button size="sm" variant="secondary" onClick={() => recargar()}>Reintentar</Button>}>{error.message}</Alert>}

      {cursos.length > 0 && (
        <section>
          <h2 className="mb-3 text-lg font-extrabold">Mis cursos y su constancia</h2>
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {cursos.map((curso) => {
              const disponible = curso.emitida || curso.puedeEmitir
              return (
                <Card key={curso.id} className="flex flex-col gap-3 p-4">
                  <div className="flex items-center gap-4">
                    <span className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-xl ${disponible ? 'bg-primary-soft text-primary' : 'bg-slate-100 text-ink-faint'}`}>{disponible ? <Award className="h-6 w-6" /> : <Lock className="h-6 w-6" />}</span>
                    <div className="min-w-0 flex-1">
                      <p className="font-mono text-[11px] font-bold text-ink-muted">{curso.codigo} · {nivelLegible(curso.nivel)}</p>
                      <p className="truncate font-bold">{curso.nombre}</p>
                    </div>
                    {disponible
                      ? <Button size="sm" variant={curso.emitida ? 'secondary' : 'primary'} loading={emitiendo === curso.id} onClick={() => emitir(curso.id)}>{curso.emitida ? 'Ver' : 'Generar'}</Button>
                      : <Badge tono="warning">Bloqueada</Badge>}
                  </div>
                  {!disponible && (
                    <div className="rounded-xl border border-amber-200 bg-warning-soft px-3 py-2 text-xs text-warning-ink">
                      <p className="font-bold">Requisito pendiente</p>
                      <p className="mt-0.5">{curso.requisitoPendiente || 'Completa todas las lecciones y aprueba todas las evaluaciones publicadas.'}</p>
                      <Link to={`/aula/cursos/${curso.id}${curso.evaluacionesPendientes > 0 && !curso.leccionesPendientes ? '#evaluaciones' : ''}`} className="mt-1.5 inline-block font-bold underline">Ir al curso</Link>
                    </div>
                  )}
                </Card>
              )
            })}
          </div>
          <p className="mt-2 text-xs text-ink-muted">La constancia solo se emite al completar el 100 % de las lecciones y aprobar todas las evaluaciones publicadas del curso.</p>
        </section>
      )}

      <Card>
        <CardHeader titulo="Constancias emitidas" accion={<Badge tono="success">{(data?.constancias || []).length} registros</Badge>} />
        {loading && !data ? <SkeletonTable columnas={5} /> : <ConstanciasTabla constancias={data?.constancias || []} />}
      </Card>
      {!loading && cursos.length === 0 && (data?.constancias || []).length === 0 && <Card><EmptyState titulo="Aún no tienes certificados" mensaje="Completa las lecciones y aprueba todas las evaluaciones de un curso para obtener tu primera constancia." /></Card>}
    </div>
  )
}
