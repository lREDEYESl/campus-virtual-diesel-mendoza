import { useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Check, ShieldAlert } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { useAuth } from '../../context/AuthContext'
import { destinoDe } from '../../constants/roles'
import { Alert, Button, Input } from '../../components/ui'
import { cn } from '../../lib/cn'

export default function ChangePasswordPage() {
  const { usuario, setUsuario } = useAuth()
  const navegar = useNavigate()
  const [actual, setActual] = useState('')
  const [nueva, setNueva] = useState('')
  const [confirmacion, setConfirmacion] = useState('')
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)
  const obligatorio = Boolean(usuario?.cambioObligatorio)

  const reglas = useMemo(() => ([
    { ok: nueva.length >= 8, texto: 'Al menos 8 caracteres' },
    { ok: /[A-Za-zÁÉÍÓÚáéíóúÑñ]/.test(nueva), texto: 'Contiene una letra' },
    { ok: /\d/.test(nueva), texto: 'Contiene un número' },
    { ok: nueva !== '' && nueva === confirmacion, texto: 'La confirmación coincide' },
  ]), [nueva, confirmacion])
  const valido = actual && reglas.every((regla) => regla.ok)

  async function enviar(evento) {
    evento.preventDefault()
    if (!valido) return
    setError(''); setCargando(true)
    try {
      await api('/api/auth/cambiar-password', { method: 'POST', body: { actual, nueva, confirmacion } })
      const sesion = { ...usuario, cambioObligatorio: false }
      setUsuario(sesion)
      toast.success('Contraseña actualizada')
      navegar(destinoDe(sesion), { replace: true })
    } catch (ex) { setError(ex.message) } finally { setCargando(false) }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-canvas px-4 py-10">
      <motion.form
        onSubmit={enviar} initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.28 }}
        className="w-full max-w-md rounded-2xl border border-line bg-white p-8 shadow-lift"
      >
        <span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-primary-soft text-primary"><ShieldAlert className="h-6 w-6" /></span>
        <h1 className="mt-4 text-2xl font-extrabold">{obligatorio ? 'Crea tu contraseña personal' : 'Cambiar contraseña'}</h1>
        <p className="mt-1 text-sm text-ink-muted">
          {obligatorio ? 'Por seguridad, debes reemplazar la clave temporal antes de continuar.' : 'Elige una clave nueva que solo tú conozcas.'}
        </p>

        <div className="mt-6 space-y-4">
          <Input label="Contraseña actual" requerido type="password" autoComplete="current-password" value={actual} onChange={(e) => setActual(e.target.value)} />
          <Input label="Nueva contraseña" requerido type="password" autoComplete="new-password" value={nueva} onChange={(e) => setNueva(e.target.value)} />
          <Input label="Confirma la nueva contraseña" requerido type="password" autoComplete="new-password" value={confirmacion} onChange={(e) => setConfirmacion(e.target.value)} />
        </div>

        <ul className="mt-4 grid grid-cols-2 gap-2 text-xs">
          {reglas.map((regla) => (
            <li key={regla.texto} className={cn('flex items-center gap-1.5 font-medium transition-colors', regla.ok ? 'text-success-ink' : 'text-ink-faint')}>
              <span className={cn('flex h-4 w-4 items-center justify-center rounded-full', regla.ok ? 'bg-success text-white' : 'bg-slate-200')}><Check className="h-3 w-3" /></span>
              {regla.texto}
            </li>
          ))}
        </ul>

        {error && <Alert tono="danger" className="mt-4">{error}</Alert>}
        <div className="mt-6 flex gap-2">
          {!obligatorio && <Button variant="secondary" onClick={() => navegar(-1)}>Cancelar</Button>}
          <Button type="submit" size="lg" loading={cargando} disabled={!valido} className="flex-1">Guardar y continuar</Button>
        </div>
      </motion.form>
    </div>
  )
}
