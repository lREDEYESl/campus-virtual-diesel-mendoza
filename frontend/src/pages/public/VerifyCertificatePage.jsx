import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { AnimatePresence, motion } from 'framer-motion'
import { Award, BadgeCheck, CalendarClock, Download, Fingerprint, Loader2, QrCode, Search, ShieldAlert, ShieldCheck } from 'lucide-react'
import { api } from '../../api'
import { HERO } from '../../constants/media'
import { fecha } from '../../lib/format'
import { useMotion } from '../../hooks/useReducedMotion'
import { Badge, Button, HelpTip, Input, Logo, SmartImage } from '../../components/ui'
import { cn } from '../../lib/cn'

function enmascarar(documento = '') {
  const limpio = String(documento)
  return limpio.length <= 4 ? limpio : `${limpio.slice(0, 2)}${'•'.repeat(limpio.length - 4)}${limpio.slice(-2)}`
}

function Dato({ etiqueta, children, mono }) {
  return (
    <div>
      <dt className="text-[11px] font-bold uppercase tracking-wide text-ink-faint">{etiqueta}</dt>
      <dd className={cn('mt-0.5 text-sm font-semibold text-ink', mono && 'font-mono tracking-wide')}>{children}</dd>
    </div>
  )
}

function Escaneo() {
  return (
    <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} className="mt-8 flex flex-col items-center rounded-2xl border border-line bg-white p-10 text-center shadow-card">
      <div className="relative flex h-20 w-20 items-center justify-center rounded-2xl bg-primary-soft text-primary">
        <QrCode className="h-10 w-10" />
        <motion.span className="absolute left-2 right-2 h-0.5 rounded bg-primary" animate={{ top: ['14%', '82%', '14%'] }} transition={{ duration: 1.4, repeat: Infinity, ease: 'easeInOut' }} />
      </div>
      <p className="mt-4 text-sm font-bold">Consultando el registro oficial del taller…</p>
      <p className="text-xs text-ink-muted">Validando código, vigencia y firma de emisión.</p>
    </motion.div>
  )
}

function Certificado({ datos }) {
  const { duracion } = useMotion()
  const vigente = datos.vigente ?? (!datos.fechaVencimiento || new Date(datos.fechaVencimiento) > new Date())
  return (
    <motion.article
      initial={{ opacity: 0, y: 18, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} transition={{ duration: duracion + 0.1, ease: 'easeOut' }}
      className="mt-8 overflow-hidden rounded-2xl border border-line bg-white shadow-lift"
    >
      <div className={cn('flex items-center gap-4 px-6 py-4 text-white', vigente ? 'bg-gradient-to-r from-emerald-600 to-emerald-500' : 'bg-gradient-to-r from-amber-600 to-amber-500')}>
        <motion.span
          initial={{ scale: 0, rotate: -45 }} animate={{ scale: 1, rotate: 0 }} transition={{ delay: 0.15, type: 'spring', stiffness: 260, damping: 16 }}
          className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-white/20"
        >
          {vigente ? <BadgeCheck className="h-7 w-7" /> : <ShieldAlert className="h-7 w-7" />}
        </motion.span>
        <div>
          <p className="text-xs font-bold uppercase tracking-widest opacity-90">Resultado de la validación</p>
          <p className="text-lg font-extrabold leading-tight">{vigente ? 'Certificado auténtico y vigente' : 'Certificado auténtico · vencido'}</p>
        </div>
      </div>

      <div className="relative p-6 sm:p-8">
        <div className="pointer-events-none absolute inset-3 rounded-xl border-2 border-double border-primary/20" aria-hidden />
        <div className="relative text-center">
          <Award className="mx-auto h-9 w-9 text-primary" />
          <p className="mt-2 text-[11px] font-bold uppercase tracking-[0.25em] text-ink-muted">Laboratorio Diesel Mendoza certifica que</p>
          <h2 className="mt-3 text-2xl font-extrabold sm:text-3xl">{datos.nombreCompleto}</h2>
          <p className="mt-1 text-sm text-ink-muted">DNI/CE {enmascarar(datos.dniCe)} · {datos.puestoArea}</p>
          <p className="mx-auto mt-5 max-w-lg text-sm text-ink-soft">aprobó satisfactoriamente el programa de capacitación técnica</p>
          <p className="mx-auto mt-2 max-w-xl text-lg font-bold text-primary-hover">{datos.cursoTitulo}</p>
        </div>

        <dl className="relative mt-8 grid gap-5 border-t border-line pt-6 sm:grid-cols-3">
          <Dato etiqueta="Curso y nivel">{datos.cursoCodigo} · {datos.cursoNivel}</Dato>
          <Dato etiqueta="Nota obtenida">{datos.notaObtenida} / 20</Dato>
          <Dato etiqueta="Código de verificación" mono>{datos.codigoVerificacion}</Dato>
          <Dato etiqueta="Fecha de emisión">{fecha(datos.fechaEmision)}</Dato>
          <Dato etiqueta="Vigencia hasta">{datos.fechaVencimiento ? fecha(datos.fechaVencimiento) : 'Sin vencimiento'}</Dato>
          <Dato etiqueta="Estado"><Badge tono={vigente ? 'success' : 'warning'} punto>{vigente ? 'Vigente' : 'Vencido'}</Badge></Dato>
        </dl>

        <div className="relative mt-8 flex flex-wrap items-center justify-between gap-3">
          <p className="flex items-center gap-2 text-xs text-ink-muted"><Fingerprint className="h-4 w-4" /> Registro inmutable en la bitácora de certificación.</p>
          <a href={datos.urlDescargaPdf} className="inline-flex h-10 items-center gap-2 rounded-xl bg-ink px-4 text-sm font-semibold text-white transition hover:bg-slate-800">
            <Download className="h-4 w-4" /> Descargar PDF original
          </a>
        </div>
      </div>
    </motion.article>
  )
}

export default function VerifyCertificatePage() {
  const { codigo: codigoRuta } = useParams()
  const navegar = useNavigate()
  const [codigo, setCodigo] = useState(codigoRuta || '')
  const [resultado, setResultado] = useState(null)
  const [error, setError] = useState('')
  const [buscando, setBuscando] = useState(false)

  async function consultar(valor) {
    const limpio = (valor || '').trim().toUpperCase()
    if (!limpio) return
    setBuscando(true); setError(''); setResultado(null)
    try {
      const [datos] = await Promise.all([
        api(`/api/public/verificar/${encodeURIComponent(limpio)}`),
        new Promise((resolver) => setTimeout(resolver, 650)),
      ])
      setResultado(datos)
    } catch (ex) {
      await new Promise((resolver) => setTimeout(resolver, 350))
      setError(ex.status === 404 ? 'No existe una constancia con ese código. Revisa que esté completo, con guiones y sin espacios.' : ex.message)
    } finally { setBuscando(false) }
  }

  useEffect(() => {
    if (codigoRuta) { setCodigo(codigoRuta); consultar(codigoRuta) }
  }, [codigoRuta])

  function enviar(evento) {
    evento.preventDefault()
    const limpio = codigo.trim().toUpperCase()
    if (!limpio) return
    if (limpio === (codigoRuta || '').toUpperCase()) consultar(limpio)
    else navegar(`/verificar/${encodeURIComponent(limpio)}`)
  }

  return (
    <div className="min-h-screen bg-canvas">
      <header className="relative overflow-hidden bg-ink text-white">
        <SmartImage src={HERO.verificador} titulo="Verificación de certificados" className="absolute inset-0 h-full w-full opacity-30" loading="eager" />
        <div className="absolute inset-0 bg-gradient-to-b from-ink/60 to-ink" />
        <div className="relative mx-auto max-w-4xl px-6 pb-20 pt-8">
          <div className="flex items-center justify-between">
            <Link to="/" className="flex items-center gap-3">
              <Logo alto="h-9" oscuro />
              <span className="hidden text-[11px] text-slate-300 sm:block">Campus Virtual · Huancayo</span>
            </Link>
            <Link to="/login" className="text-sm font-semibold text-slate-200 hover:text-white">Ingresar al campus</Link>
          </div>
          <div className="mt-12 max-w-2xl">
            <span className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3 py-1 text-xs font-semibold backdrop-blur"><ShieldCheck className="h-3.5 w-3.5 text-success" /> Verificación oficial</span>
            <h1 className="mt-4 text-3xl font-extrabold leading-tight sm:text-4xl">Valida la autenticidad de un certificado</h1>
            <p className="mt-3 text-slate-300">Escanea el QR del documento o escribe el código de verificación. La consulta es pública, gratuita y no requiere cuenta.</p>
          </div>
        </div>
      </header>

      <main className="relative mx-auto -mt-10 max-w-4xl px-6 pb-16">
        <form onSubmit={enviar} className="rounded-2xl border border-line bg-white p-5 shadow-lift">
          <label htmlFor="codigo" className="mb-2 flex items-center gap-2 text-sm font-bold">
            Código de verificación
            <HelpTip texto="Lo encuentras impreso junto al código QR en la parte inferior del certificado PDF. Formato: LDF-2026-XXXXXXXX." />
          </label>
          <div className="flex flex-col gap-3 sm:flex-row">
            <Input id="codigo" icono={Search} value={codigo} onChange={(e) => setCodigo(e.target.value.toUpperCase())} placeholder="LDF-2026-XXXXXXXX" className="font-mono uppercase tracking-wide" autoComplete="off" spellCheck={false} />
            <Button type="submit" size="lg" loading={buscando} icon={ShieldCheck} className="sm:w-48">Verificar</Button>
          </div>
        </form>

        <AnimatePresence mode="wait">
          {buscando && <Escaneo key="escaneo" />}
          {!buscando && error && (
            <motion.div key="error" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} className="mt-8 flex gap-4 rounded-2xl border border-red-200 bg-danger-soft p-6">
              <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-danger text-white"><ShieldAlert className="h-6 w-6" /></span>
              <div>
                <p className="text-sm font-extrabold uppercase tracking-wide text-danger-ink">Certificado no encontrado</p>
                <p className="mt-1 text-sm text-danger-ink/90">{error}</p>
                <p className="mt-3 text-xs text-ink-muted">¿Crees que es un error? Escribe a <a className="font-bold underline" href="mailto:campus@dieselmendoza.pe">campus@dieselmendoza.pe</a>.</p>
              </div>
            </motion.div>
          )}
          {!buscando && resultado && <Certificado key={resultado.codigoVerificacion} datos={resultado} />}
        </AnimatePresence>

        {!buscando && !error && !resultado && (
          <div className="mt-8 grid gap-4 sm:grid-cols-3">
            {[[QrCode, 'Escanea el QR', 'Abre la cámara de tu teléfono y apunta al código impreso.'], [CalendarClock, 'Revisa la vigencia', 'Cada certificado muestra su fecha de emisión y vencimiento.'], [Loader2, 'Resultado inmediato', 'Consultamos el registro oficial en tiempo real.']].map(([Icono, titulo, texto]) => (
              <div key={titulo} className="rounded-2xl border border-line bg-white p-5">
                <Icono className="h-5 w-5 text-primary" />
                <p className="mt-3 text-sm font-bold">{titulo}</p>
                <p className="mt-1 text-xs text-ink-muted">{texto}</p>
              </div>
            ))}
          </div>
        )}
      </main>
    </div>
  )
}
