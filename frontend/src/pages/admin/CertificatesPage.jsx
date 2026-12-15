import { useEffect, useState } from 'react'
import { Award, ScrollText } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { useApi } from '../../hooks/useApi'
import { Alert, Button, Card, CardHeader, Modal, PageHeader, Select, SkeletonTable } from '../../components/ui'
import ConstanciasTabla from '../../components/ConstanciasTabla'

export default function CertificatesPage() {
  const { data, error, loading, recargar } = useApi('/api/constancias/todas')
  const [abierto, setAbierto] = useState(false)
  const [destino, setDestino] = useState({ usuarioId: '', cursoId: '' })
  const [enviando, setEnviando] = useState(false)
  const [fallo, setFallo] = useState('')
  const [requisito, setRequisito] = useState(null)

  useEffect(() => {
    if (!abierto || !destino.usuarioId || !destino.cursoId) { setRequisito(null); return undefined }
    let vivo = true
    api(`/api/constancias/requisitos?usuarioId=${destino.usuarioId}&cursoId=${destino.cursoId}`)
      .then((respuesta) => { if (vivo) setRequisito(respuesta) })
      .catch((ex) => { if (vivo) setRequisito({ cumple: false, detalle: ex.message }) })
    return () => { vivo = false }
  }, [abierto, destino.usuarioId, destino.cursoId])

  async function emitir(evento) {
    evento.preventDefault()
    if (!destino.usuarioId || !destino.cursoId) { setFallo('Selecciona al colaborador y el curso.'); return }
    if (!requisito?.cumple) { setFallo(requisito?.detalle || 'Aún no cumple las lecciones y las evaluaciones publicadas.'); return }
    setEnviando(true); setFallo('')
    try {
      const creada = await api('/api/constancias/emitir', { method: 'POST', body: { usuarioId: Number(destino.usuarioId), cursoId: Number(destino.cursoId) } })
      toast.success(`Constancia emitida: ${creada.codigoVerificacion}`)
      setAbierto(false); setDestino({ usuarioId: '', cursoId: '' })
      await recargar(true)
    } catch (ex) { setFallo(ex.message) } finally { setEnviando(false) }
  }

  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Administración', to: '/admin' }, { label: 'Constancias' }]}
        titulo="Constancias y certificados"
        descripcion="Emite constancias con código QR y descarga el PDF original. Cada código es verificable públicamente."
        acciones={<Button icon={Award} onClick={() => { setFallo(''); setAbierto(true) }}>Emitir constancia</Button>}
      />
      {error && <Alert tono="danger" className="mb-6" accion={<Button size="sm" variant="secondary" onClick={() => recargar()}>Reintentar</Button>}>{error.message}</Alert>}
      <Card>
        <CardHeader titulo="Constancias emitidas" descripcion={data ? `${(data.constancias || []).length} registros` : undefined} />
        {loading && !data ? <SkeletonTable columnas={6} /> : <ConstanciasTabla constancias={data?.constancias || []} mostrarPersona />}
      </Card>

      <Modal abierto={abierto} alCerrar={() => setAbierto(false)} tamano="sm" titulo="Emitir constancia" descripcion="Solo se emite si el colaborador completó todas las lecciones y aprobó todas las evaluaciones publicadas. Queda registrada en auditoría."
        pie={<><Button variant="secondary" onClick={() => setAbierto(false)}>Cancelar</Button><Button type="submit" form="form-emitir" loading={enviando} disabled={!requisito?.cumple} icon={ScrollText}>Emitir</Button></>}>
        <form id="form-emitir" onSubmit={emitir} className="space-y-4">
          <Select label="Colaborador" requerido value={destino.usuarioId} onChange={(e) => setDestino({ ...destino, usuarioId: e.target.value })}>
            <option value="">Selecciona…</option>
            {(data?.personas || []).map((p) => <option key={p.id} value={p.id}>{p.nombre}</option>)}
          </Select>
          <Select label="Curso publicado" requerido value={destino.cursoId} onChange={(e) => setDestino({ ...destino, cursoId: e.target.value })}>
            <option value="">Selecciona…</option>
            {(data?.cursos || []).map((c) => <option key={c.id} value={c.id}>{c.codigo} · {c.nombre}</option>)}
          </Select>
          {requisito && !requisito.cumple && <Alert tono="warning">{requisito.detalle || 'Faltan lecciones o evaluaciones aprobadas.'}</Alert>}
          {fallo && <Alert tono="danger">{fallo}</Alert>}
        </form>
      </Modal>
    </div>
  )
}
