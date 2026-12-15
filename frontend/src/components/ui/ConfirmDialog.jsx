import { AlertTriangle } from 'lucide-react'
import { Modal } from './Modal'
import Button from './Button'

/** Confirmación explícita para acciones destructivas o irreversibles (Nielsen: prevención de errores). */
export default function ConfirmDialog({ abierto, alCerrar, alConfirmar, titulo, mensaje, textoConfirmar = 'Confirmar', peligro = false, cargando = false }) {
  return (
    <Modal
      abierto={abierto}
      alCerrar={alCerrar}
      titulo={titulo}
      tamano="sm"
      pie={(
        <>
          <Button variant="secondary" onClick={alCerrar} disabled={cargando}>Cancelar</Button>
          <Button variant={peligro ? 'danger' : 'primary'} onClick={alConfirmar} loading={cargando}>{textoConfirmar}</Button>
        </>
      )}
    >
      <div className="flex gap-3">
        <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-full ${peligro ? 'bg-danger-soft text-danger' : 'bg-warning-soft text-warning'}`}>
          <AlertTriangle className="h-5 w-5" />
        </span>
        <p className="text-sm leading-relaxed text-ink-soft">{mensaje}</p>
      </div>
    </Modal>
  )
}
