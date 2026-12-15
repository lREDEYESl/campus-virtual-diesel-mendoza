import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Eye, EyeOff, KeyRound, Lock, Mail, QrCode, ShieldCheck } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { useAuth } from '../../context/AuthContext'
import { destinoDe } from '../../constants/roles'
import { HERO } from '../../constants/media'
import { useMotion } from '../../hooks/useReducedMotion'
import { Alert, Button, Input, Logo, Modal, SmartImage } from '../../components/ui'
import { IconoCompacto } from '../../components/ui/Logo'

const CORREO_VALIDO = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/

function PanelInmersivo() {
  return (
    <aside className="relative hidden overflow-hidden lg:block">
      <SmartImage src={HERO.login} titulo="Diesel Mendoza" alt="Taller diésel en Huancayo" className="absolute inset-0 h-full w-full" loading="eager" />
      <div className="absolute inset-0 bg-gradient-to-t from-ink via-ink/70 to-ink/30" />
      <div className="absolute inset-0 bg-gradient-to-br from-primary/25 via-transparent to-transparent" />
      <div className="relative flex h-full flex-col justify-between p-12 text-white">
        <div className="flex items-center gap-4">
          <IconoCompacto className="h-11 w-11" />
          <span className="inline-flex w-fit items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3 py-1.5 text-xs font-semibold backdrop-blur">
          <span className="h-2 w-2 rounded-full bg-success" /> Campus activo · Huancayo, Sierra Central
          </span>
        </div>
        <div>
          <p className="text-sm font-bold uppercase tracking-[0.2em] text-primary-ring">Laboratorio Diesel Mendoza</p>
          <h2 className="mt-3 max-w-md text-4xl font-extrabold leading-tight">Capacitación técnica que se nota en el banco de pruebas.</h2>
          <ul className="mt-8 space-y-3 text-sm text-slate-200">
            {['Cursos de inyección Common Rail, bombas y diagnóstico electrónico', 'Evaluaciones con certificación verificable por QR', 'Trazabilidad completa de cada acción en el campus'].map((texto) => (
              <li key={texto} className="flex items-start gap-3"><ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-primary-ring" />{texto}</li>
            ))}
          </ul>
        </div>
      </div>
    </aside>
  )
}

function Recuperacion({ abierto, alCerrar, tokenInicial }) {
  const [paso, setPaso] = useState(tokenInicial ? 'confirmar' : 'solicitar')
  const [correo, setCorreo] = useState('')
  const [token, setToken] = useState(tokenInicial || '')
  const [nueva, setNueva] = useState('')
  const [confirmacion, setConfirmacion] = useState('')
  const [cargando, setCargando] = useState(false)
  const [aviso, setAviso] = useState('')
  const [error, setError] = useState('')

  async function solicitar(evento) {
    evento.preventDefault()
    setError(''); setAviso(''); setCargando(true)
    try {
      const datos = await api('/api/auth/recuperar-password', { method: 'POST', body: { correo } })
      setAviso(datos.mensaje)
    } catch (ex) { setError(ex.message) } finally { setCargando(false) }
  }

  async function confirmar(evento) {
    evento.preventDefault()
    setError(''); setCargando(true)
    try {
      await api('/api/auth/confirmar-password', { method: 'POST', body: { token: token.trim(), contrasena: nueva, confirmacion } })
      toast.success('Contraseña actualizada. Ya puedes ingresar.')
      alCerrar()
    } catch (ex) { setError(ex.message) } finally { setCargando(false) }
  }

  const solicitando = paso === 'solicitar'
  return (
    <Modal
      abierto={abierto} alCerrar={alCerrar} tamano="sm"
      titulo={solicitando ? 'Recupera tu acceso' : 'Define una nueva contraseña'}
      descripcion={solicitando ? 'Te enviaremos un enlace seguro de un solo uso.' : 'Pega el código del correo y elige tu nueva clave.'}
    >
      <form onSubmit={solicitando ? solicitar : confirmar} className="space-y-4">
        {solicitando ? (
          <>
            <Input label="Correo corporativo" requerido type="email" icono={Mail} value={correo} onChange={(e) => setCorreo(e.target.value)} placeholder="nombre@dieselmendoza.pe" autoFocus required />
            <Alert tono="info">Por seguridad, la respuesta es la misma exista o no la cuenta. El enlace vence en 60 minutos.</Alert>
          </>
        ) : (
          <>
            <Input label="Código del enlace" requerido value={token} onChange={(e) => setToken(e.target.value)} required />
            <Input label="Nueva contraseña" requerido type="password" value={nueva} onChange={(e) => setNueva(e.target.value)} pista="Mínimo 8 caracteres, con al menos una letra y un número." required />
            <Input label="Confirma la contraseña" requerido type="password" value={confirmacion} onChange={(e) => setConfirmacion(e.target.value)} error={confirmacion && nueva !== confirmacion ? 'Las contraseñas no coinciden.' : undefined} required />
          </>
        )}
        {error && <Alert tono="danger">{error}</Alert>}
        {aviso && <Alert tono="success">{aviso}</Alert>}
        <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
          <button type="button" className="text-xs font-semibold text-info hover:underline" onClick={() => { setPaso(solicitando ? 'confirmar' : 'solicitar'); setError(''); setAviso('') }}>
            {solicitando ? '¿Ya tienes un código?' : 'Pedir un nuevo enlace'}
          </button>
          <div className="flex gap-2">
            <Button variant="secondary" onClick={alCerrar}>Cancelar</Button>
            <Button type="submit" loading={cargando} icon={KeyRound}>{solicitando ? 'Enviar enlace' : 'Guardar clave'}</Button>
          </div>
        </div>
      </form>
    </Modal>
  )
}

export default function LoginPage({ confirmar = false }) {
  const { usuario, listo, login } = useAuth()
  const navegar = useNavigate()
  const ubicacion = useLocation()
  const [params] = useSearchParams()
  const { duracion } = useMotion()
  const [correo, setCorreo] = useState('')
  const [contrasena, setContrasena] = useState('')
  const [ver, setVer] = useState(false)
  const [tocado, setTocado] = useState({})
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)
  const [recuperando, setRecuperando] = useState(confirmar || Boolean(params.get('token')))

  if (listo && usuario) return <Navigate to={destinoDe(usuario)} replace />

  const errorCorreo = tocado.correo && !CORREO_VALIDO.test(correo) ? 'Escribe un correo válido, por ejemplo nombre@dieselmendoza.pe.' : undefined
  const errorClave = tocado.contrasena && !contrasena ? 'Ingresa tu contraseña.' : undefined

  async function enviar(evento) {
    evento.preventDefault()
    setTocado({ correo: true, contrasena: true })
    if (!CORREO_VALIDO.test(correo) || !contrasena) return
    setError(''); setCargando(true)
    try {
      const sesion = await login(correo.trim(), contrasena)
      const destino = sesion.cambioObligatorio ? '/cambiar-password-obligatorio' : (sesion.rutaRedireccion || destinoDe(sesion))
      toast.success(`¡Bienvenido, ${sesion.nombreCompleto?.split(' ')[0] || 'colaborador'}!`)
      navegar(destino, { replace: true, state: ubicacion.state })
    } catch (ex) {
      setError(ex.message || 'No pudimos validar tus credenciales.')
    } finally { setCargando(false) }
  }

  return (
    <div className="grid min-h-screen bg-white lg:grid-cols-[minmax(0,1fr)_minmax(0,1.1fr)]">
      <main className="flex items-center justify-center px-6 py-10 sm:px-12">
        <motion.div initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: duracion }} className="w-full max-w-md">
          <div>
            <Logo alto="h-14" />
            <p className="mt-1.5 text-xs font-semibold text-ink-muted">Campus Virtual Especializado</p>
          </div>

          <h1 className="mt-10 text-3xl font-extrabold">Ingresa a tu campus</h1>
          <p className="mt-2 text-sm text-ink-muted">Acceso exclusivo para el personal autorizado del taller y las oficinas.</p>

          <form onSubmit={enviar} className="mt-8 space-y-5" noValidate>
            <Input
              label="Correo corporativo" requerido icono={Mail} type="email" autoComplete="username" autoFocus
              value={correo} onChange={(e) => setCorreo(e.target.value)} onBlur={() => setTocado((t) => ({ ...t, correo: true }))}
              placeholder="nombre@dieselmendoza.pe" error={errorCorreo}
            />
            <div>
              <Input
                label="Contraseña" requerido icono={Lock} type={ver ? 'text' : 'password'} autoComplete="current-password"
                value={contrasena} onChange={(e) => setContrasena(e.target.value)} onBlur={() => setTocado((t) => ({ ...t, contrasena: true }))}
                placeholder="Tu contraseña" error={errorClave}
                derecha={(
                  <button type="button" onClick={() => setVer((v) => !v)} aria-label={ver ? 'Ocultar contraseña' : 'Mostrar contraseña'} className="rounded p-1 text-ink-faint hover:text-ink">
                    {ver ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                )}
              />
              <div className="mt-2 text-right">
                <button type="button" onClick={() => setRecuperando(true)} className="text-xs font-bold text-info hover:underline">¿Olvidaste tu contraseña?</button>
              </div>
            </div>

            {error && <Alert tono="danger" titulo="No pudimos iniciar sesión">{error}</Alert>}

            <Button type="submit" size="lg" loading={cargando} className="w-full">{cargando ? 'Validando…' : 'Iniciar sesión'}</Button>
          </form>

          <div className="mt-8 flex items-center gap-4 rounded-2xl border border-line bg-slate-50 p-4">
            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-white text-primary shadow-card"><QrCode className="h-5 w-5" /></span>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-bold">¿Recibiste un certificado?</p>
              <p className="text-xs text-ink-muted">Valida su autenticidad con el código o el QR.</p>
            </div>
            <Link to="/verificar" className="text-sm font-bold text-primary hover:text-primary-hover">Verificar</Link>
          </div>

          <p className="mt-6 text-xs leading-relaxed text-ink-faint">
            Sin autorregistro: el alta la gestiona la administración del taller. Por seguridad, tu sesión se cierra tras 30 minutos de inactividad y cinco intentos fallidos bloquean la cuenta 15 minutos.
          </p>
        </motion.div>
      </main>
      <PanelInmersivo />
      <Recuperacion key={recuperando ? 'abierto' : 'cerrado'} abierto={recuperando} alCerrar={() => setRecuperando(false)} tokenInicial={params.get('token') || ''} />
    </div>
  )
}
