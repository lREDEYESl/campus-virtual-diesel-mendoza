import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Copy, KeyRound, Pencil, ShieldCheck, Sparkles, UserCheck, UserMinus, UserPlus, UsersRound } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { LISTA_ROLES, ROLES } from '../../constants/roles'
import { useApi } from '../../hooks/useApi'
import { cn } from '../../lib/cn'
import {
  Alert, Avatar, Badge, Button, Card, ConfirmDialog, EmptyState, Input, Modal, PageHeader, SearchInput, Select, SkeletonTable,
  StatCard, Table, TableWrap, Td, Th,
} from '../../components/ui'

const FORM_VACIO = { nombre: '', documento: '', correo: '', puesto: '', clave: '', roles: [], cambioObligatorio: true }

function claveAleatoria() {
  const numero = crypto.getRandomValues(new Uint32Array(1))[0] % 900000 + 100000
  return `Taller${numero}`
}

function validar(form) {
  const errores = {}
  if (form.nombre.trim().length < 3) errores.nombre = 'Escribe nombres y apellidos completos.'
  if (!/^[A-Za-z0-9]{8}$/.test(form.documento)) errores.documento = 'El DNI o CE debe tener exactamente 8 caracteres.'
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(form.correo)) errores.correo = 'Usa un correo válido, por ejemplo nombre@dieselmendoza.pe.'
  if (!form.puesto) errores.puesto = 'Elige el puesto o área operativa.'
  if (form.clave.length < 8 || !/[A-Za-z]/.test(form.clave) || !/\d/.test(form.clave)) errores.clave = 'Mínimo 8 caracteres con una letra y un número.'
  if (form.roles.length === 0) errores.roles = 'Asigna al menos un rol.'
  return errores
}

function SelectorRoles({ valor, alCambiar, error }) {
  const alternar = (codigo) => alCambiar(valor.includes(codigo) ? valor.filter((r) => r !== codigo) : [...valor, codigo])
  return (
    <div>
      <p className="mb-1.5 text-sm font-semibold">Roles <span className="text-danger">*</span></p>
      <div className="grid gap-2 sm:grid-cols-2">
        {LISTA_ROLES.map((rol) => {
          const activo = valor.includes(rol.codigo)
          return (
            <label key={rol.codigo} className={cn('cursor-pointer rounded-xl border p-3 transition', activo ? 'border-primary bg-primary-soft/60 ring-2 ring-primary/20' : 'border-line hover:border-slate-300')}>
              <span className="flex items-center gap-2">
                <input type="checkbox" checked={activo} onChange={() => alternar(rol.codigo)} className="h-4 w-4 accent-primary" />
                <span className="text-sm font-bold">{rol.corto}</span>
              </span>
              <span className="mt-1 block text-[10px] font-bold uppercase tracking-wide text-ink-faint">{rol.nivel}</span>
              <span className="mt-0.5 block text-xs text-ink-muted">{rol.descripcion}</span>
            </label>
          )
        })}
      </div>
      {error && <p className="mt-1.5 text-xs font-medium text-danger-ink" role="alert">{error}</p>}
    </div>
  )
}

function ClaveTemporal({ clave, alCerrar }) {
  return (
    <Modal abierto={Boolean(clave)} alCerrar={alCerrar} titulo="Clave temporal generada" tamano="sm" pie={<Button onClick={alCerrar}>Entendido</Button>}>
      <Alert tono="warning" titulo="Entrégala por un canal seguro">Se muestra una sola vez. El colaborador deberá cambiarla al iniciar sesión.</Alert>
      <div className="mt-4 flex items-center gap-2 rounded-xl border border-line bg-slate-50 p-3">
        <code className="flex-1 select-all text-center font-mono text-lg font-bold tracking-wider">{clave}</code>
        <Button size="icon" variant="secondary" aria-label="Copiar clave" onClick={() => { navigator.clipboard?.writeText(clave); toast.success('Clave copiada') }}><Copy className="h-4 w-4" /></Button>
      </div>
    </Modal>
  )
}

export default function UsersPage() {
  const [params, setParams] = useSearchParams()
  const { data, error, loading, recargar } = useApi('/api/admin/usuarios')
  const [q, setQ] = useState('')
  const [rolFiltro, setRolFiltro] = useState('')
  const [estadoFiltro, setEstadoFiltro] = useState('')
  const [alta, setAlta] = useState(params.get('nuevo') === '1')
  const [form, setForm] = useState({ ...FORM_VACIO, clave: claveAleatoria() })
  const [tocado, setTocado] = useState(false)
  const [edicion, setEdicion] = useState(null)
  const [rolesEdit, setRolesEdit] = useState(null)
  const [confirmar, setConfirmar] = useState(null)
  const [clave, setClave] = useState('')
  const [trabajando, setTrabajando] = useState(false)
  const [errorForm, setErrorForm] = useState('')

  useEffect(() => { if (params.get('nuevo') === '1') { setAlta(true); setParams({}, { replace: true }) } }, [params, setParams])
  useEffect(() => { if (data?.puestos?.length && !form.puesto) setForm((f) => ({ ...f, puesto: data.puestos[0] })) }, [data])

  const filas = data?.panel?.filas || []
  const visibles = useMemo(() => {
    const limpio = q.trim().toLowerCase()
    return filas.filter((fila) => {
      if (limpio && !`${fila.nombre} ${fila.correo} ${fila.dni} ${fila.puesto}`.toLowerCase().includes(limpio)) return false
      if (rolFiltro && !(fila.roles || []).includes(rolFiltro)) return false
      if (estadoFiltro === 'activo' && !fila.activo) return false
      if (estadoFiltro === 'inactivo' && fila.activo) return false
      return true
    })
  }, [filas, q, rolFiltro, estadoFiltro])

  const errores = tocado ? validar(form) : {}
  const poner = (campo) => (e) => setForm((f) => ({ ...f, [campo]: e.target.value }))

  async function ejecutar(accion, mensajeOk) {
    setTrabajando(true); setErrorForm('')
    try {
      const respuesta = await accion()
      if (mensajeOk) toast.success(mensajeOk(respuesta))
      await recargar(true)
      return respuesta
    } catch (ex) {
      setErrorForm(ex.message)
      toast.error(ex.message)
      return null
    } finally { setTrabajando(false) }
  }

  async function crear(evento) {
    evento.preventDefault()
    setTocado(true)
    if (Object.keys(validar(form)).length) return
    const respuesta = await ejecutar(() => api('/api/admin/usuarios', { method: 'POST', body: { ...form, nombre: form.nombre.trim(), correo: form.correo.trim() } }), () => 'Colaborador registrado')
    if (respuesta) {
      setAlta(false)
      setClave(respuesta.claveTemporal)
      setForm({ ...FORM_VACIO, puesto: data?.puestos?.[0] || '', clave: claveAleatoria() })
      setTocado(false)
    }
  }

  async function guardarEdicion(evento) {
    evento.preventDefault()
    if (edicion.nombre.trim().length < 3) { setErrorForm('Escribe el nombre completo.'); return }
    const ok = await ejecutar(() => api(`/api/admin/usuarios/${edicion.id}`, { method: 'PUT', body: { nombre: edicion.nombre.trim(), puesto: edicion.puesto } }), () => 'Datos actualizados')
    if (ok) setEdicion(null)
  }

  async function guardarRoles() {
    if (rolesEdit.roles.length === 0) { setErrorForm('Deja al menos un rol asignado.'); return }
    const ok = await ejecutar(() => api(`/api/admin/usuarios/${rolesEdit.id}/roles`, { method: 'PUT', body: { roles: rolesEdit.roles } }), () => 'Roles actualizados')
    if (ok) setRolesEdit(null)
  }

  async function confirmarAccion() {
    const { tipo, fila } = confirmar
    if (tipo === 'reset') {
      const r = await ejecutar(() => api(`/api/admin/usuarios/${fila.id}/reset-password`, { method: 'POST' }))
      if (r) setClave(r.claveTemporal)
    } else {
      await ejecutar(() => api(`/api/admin/usuarios/${fila.id}/estado`, { method: 'PATCH' }), (r) => r.mensaje)
    }
    setConfirmar(null)
  }

  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Administración', to: '/admin' }, { label: 'Usuarios y roles' }]}
        titulo="Usuarios y matriz de roles"
        descripcion="Alta de colaboradores, asignación de roles y control de acceso. Nada se borra: desactivar conserva todo el historial."
        acciones={<Button icon={UserPlus} onClick={() => setAlta(true)}>Registrar colaborador</Button>}
      />

      {error && <Alert tono="danger" className="mb-6" accion={<Button size="sm" variant="secondary" onClick={() => recargar()}>Reintentar</Button>}>{error.message}</Alert>}

      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard titulo="Colaboradores activos" valor={data?.panel?.activos ?? 0} icono={UsersRound} tono="success" />
        <StatCard titulo="Total registrados" valor={filas.length} icono={ShieldCheck} tono="info" />
        <StatCard titulo="Desactivados" valor={filas.filter((f) => !f.activo).length} icono={UserMinus} tono="danger" detalle="Acceso bloqueado, historial intacto" />
      </div>

      <Card className="mt-6">
        <div className="grid gap-3 border-b border-line p-5 md:grid-cols-4">
          <SearchInput className="md:col-span-2" valor={q} alCambiar={setQ} placeholder="Buscar por nombre, correo o DNI…" />
          <Select value={rolFiltro} onChange={(e) => setRolFiltro(e.target.value)} aria-label="Filtrar por rol">
            <option value="">Todos los roles</option>
            {LISTA_ROLES.map((r) => <option key={r.codigo} value={r.codigo}>{r.corto}</option>)}
          </Select>
          <Select value={estadoFiltro} onChange={(e) => setEstadoFiltro(e.target.value)} aria-label="Filtrar por estado">
            <option value="">Cualquier estado</option>
            <option value="activo">Activos</option>
            <option value="inactivo">Desactivados</option>
          </Select>
        </div>
        {loading && !data ? <SkeletonTable filas={6} columnas={5} /> : (
          <TableWrap>
            <Table minWidth={880}>
              <thead><tr><Th>Colaborador</Th><Th>Puesto</Th><Th>Roles</Th><Th>Estado</Th><Th className="text-right">Acciones</Th></tr></thead>
              <tbody>
                {visibles.map((fila) => (
                  <tr key={fila.id} className="transition-colors hover:bg-slate-50/70">
                    <Td>
                      <div className="flex items-center gap-3">
                        <Avatar nombre={fila.nombre} />
                        <div className="min-w-0"><p className="truncate font-bold">{fila.nombre}</p><p className="truncate text-xs text-ink-muted">{fila.correo} · <span className="font-mono">{fila.dni}</span></p></div>
                      </div>
                    </Td>
                    <Td className="text-ink-soft">{fila.puesto}</Td>
                    <Td><div className="flex flex-wrap gap-1">{(fila.roles || []).map((r) => <Badge key={r} tono="primary">{ROLES[r]?.corto || r}</Badge>)}</div></Td>
                    <Td><Badge tono={fila.activo ? 'success' : 'danger'} punto>{fila.activo ? 'Activo' : 'Desactivado'}</Badge></Td>
                    <Td>
                      <div className="flex justify-end gap-1">
                        <Button size="icon" variant="ghost" aria-label={`Editar a ${fila.nombre}`} title="Editar datos" onClick={() => { setErrorForm(''); setEdicion({ id: fila.id, nombre: fila.nombre, puesto: fila.puesto }) }}><Pencil className="h-4 w-4" /></Button>
                        <Button size="icon" variant="ghost" aria-label="Cambiar roles" title="Cambiar roles" onClick={() => { setErrorForm(''); setRolesEdit({ id: fila.id, nombre: fila.nombre, roles: fila.roles || [] }) }}><ShieldCheck className="h-4 w-4" /></Button>
                        <Button size="icon" variant="ghost" aria-label="Restablecer contraseña" title="Restablecer contraseña" onClick={() => setConfirmar({ tipo: 'reset', fila })}><KeyRound className="h-4 w-4" /></Button>
                        <Button size="icon" variant="ghost" aria-label={fila.activo ? 'Desactivar' : 'Reactivar'} title={fila.activo ? 'Desactivar' : 'Reactivar'} className={fila.activo ? 'text-danger hover:bg-danger-soft' : 'text-success-ink hover:bg-success-soft'} onClick={() => setConfirmar({ tipo: 'estado', fila })}>
                          {fila.activo ? <UserMinus className="h-4 w-4" /> : <UserCheck className="h-4 w-4" />}
                        </Button>
                      </div>
                    </Td>
                  </tr>
                ))}
              </tbody>
            </Table>
            {visibles.length === 0 && <EmptyState titulo="No encontramos colaboradores" mensaje="Ajusta la búsqueda o los filtros, o registra a una persona nueva." accion={<Button icon={UserPlus} onClick={() => setAlta(true)}>Registrar colaborador</Button>} />}
          </TableWrap>
        )}
      </Card>

      {/* Alta */}
      <Modal abierto={alta} alCerrar={() => setAlta(false)} tamano="lg" titulo="Registrar colaborador" descripcion="Se emitirá una credencial temporal de un solo uso."
        pie={<><Button variant="secondary" onClick={() => setAlta(false)}>Cancelar</Button><Button type="submit" form="form-alta" loading={trabajando} icon={UserPlus}>Emitir credencial</Button></>}>
        <form id="form-alta" onSubmit={crear} className="space-y-4" noValidate>
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Nombres y apellidos" requerido value={form.nombre} onChange={poner('nombre')} error={errores.nombre} />
            <Input label="DNI / CE" requerido inputMode="numeric" maxLength={8} value={form.documento} onChange={poner('documento')} error={errores.documento} ayuda="Documento de identidad de 8 caracteres." />
            <Input label="Correo de taller" requerido type="email" value={form.correo} onChange={poner('correo')} error={errores.correo} placeholder="nombre@dieselmendoza.pe" />
            <Select label="Puesto / área operativa" requerido value={form.puesto} onChange={poner('puesto')} error={errores.puesto}>
              {(data?.puestos || []).map((p) => <option key={p}>{p}</option>)}
            </Select>
          </div>
          <div>
            <Input label="Contraseña temporal" requerido value={form.clave} onChange={poner('clave')} error={errores.clave} ayuda="El colaborador deberá cambiarla en su primer ingreso."
              derecha={<Button size="sm" variant="soft" icon={Sparkles} onClick={() => setForm((f) => ({ ...f, clave: claveAleatoria() }))}>Generar</Button>} />
          </div>
          <SelectorRoles valor={form.roles} alCambiar={(roles) => setForm((f) => ({ ...f, roles }))} error={errores.roles} />
          <label className="flex items-center gap-2 text-sm"><input type="checkbox" className="h-4 w-4 accent-primary" checked={form.cambioObligatorio} onChange={(e) => setForm((f) => ({ ...f, cambioObligatorio: e.target.checked }))} /> Forzar cambio de contraseña en el primer inicio de sesión</label>
          {errorForm && <Alert tono="danger">{errorForm}</Alert>}
        </form>
      </Modal>

      {/* Edición de datos */}
      <Modal abierto={Boolean(edicion)} alCerrar={() => setEdicion(null)} tamano="sm" titulo="Editar datos" descripcion="El correo y el documento no se modifican."
        pie={<><Button variant="secondary" onClick={() => setEdicion(null)}>Cancelar</Button><Button type="submit" form="form-edicion" loading={trabajando}>Guardar</Button></>}>
        {edicion && (
          <form id="form-edicion" onSubmit={guardarEdicion} className="space-y-4">
            <Input label="Nombres y apellidos" requerido value={edicion.nombre} onChange={(e) => setEdicion({ ...edicion, nombre: e.target.value })} />
            <Select label="Puesto / área operativa" requerido value={edicion.puesto} onChange={(e) => setEdicion({ ...edicion, puesto: e.target.value })}>
              {[...new Set([edicion.puesto, ...(data?.puestos || [])])].map((p) => <option key={p}>{p}</option>)}
            </Select>
            {errorForm && <Alert tono="danger">{errorForm}</Alert>}
          </form>
        )}
      </Modal>

      {/* Roles */}
      <Modal abierto={Boolean(rolesEdit)} alCerrar={() => setRolesEdit(null)} tamano="md" titulo="Cambiar roles" descripcion={rolesEdit?.nombre}
        pie={<><Button variant="secondary" onClick={() => setRolesEdit(null)}>Cancelar</Button><Button onClick={guardarRoles} loading={trabajando}>Guardar roles</Button></>}>
        {rolesEdit && (
          <div className="space-y-4">
            <SelectorRoles valor={rolesEdit.roles} alCambiar={(roles) => setRolesEdit({ ...rolesEdit, roles })} />
            {errorForm && <Alert tono="danger">{errorForm}</Alert>}
          </div>
        )}
      </Modal>

      <ConfirmDialog
        abierto={Boolean(confirmar)} alCerrar={() => setConfirmar(null)} alConfirmar={confirmarAccion} cargando={trabajando}
        peligro={confirmar?.tipo === 'estado' && confirmar.fila.activo}
        titulo={confirmar?.tipo === 'reset' ? 'Restablecer contraseña' : confirmar?.fila.activo ? 'Desactivar colaborador' : 'Reactivar colaborador'}
        textoConfirmar={confirmar?.tipo === 'reset' ? 'Generar clave temporal' : confirmar?.fila.activo ? 'Desactivar' : 'Reactivar'}
        mensaje={confirmar?.tipo === 'reset'
          ? `Se generará una clave temporal para ${confirmar?.fila.nombre} y se le pedirá cambiarla al ingresar.`
          : confirmar?.fila.activo
            ? `${confirmar?.fila.nombre} perderá el acceso al campus. Su historial, constancias y registros se conservan.`
            : `${confirmar?.fila.nombre} volverá a tener acceso al campus.`}
      />
      <ClaveTemporal clave={clave} alCerrar={() => setClave('')} />
    </div>
  )
}
