import { Component } from 'react'
import { AlertTriangle } from 'lucide-react'

export default class ErrorBoundary extends Component {
  constructor(props) {
    super(props)
    this.state = { error: null }
  }

  static getDerivedStateFromError(error) {
    return { error }
  }

  render() {
    if (!this.state.error) return this.props.children
    return (
      <div className="flex min-h-[60vh] flex-col items-center justify-center px-6 text-center">
        <span className="flex h-14 w-14 items-center justify-center rounded-2xl bg-danger-soft text-danger"><AlertTriangle className="h-7 w-7" /></span>
        <h1 className="mt-4 text-xl font-extrabold">No pudimos mostrar esta pantalla</h1>
        <p className="mt-1 max-w-md text-sm text-ink-muted">Ocurrió un problema inesperado. Recarga la página; si persiste, avisa a la administración del campus.</p>
        <button type="button" onClick={() => window.location.reload()} className="mt-5 rounded-xl bg-primary px-5 py-2.5 text-sm font-bold text-white hover:bg-primary-hover">Recargar</button>
      </div>
    )
  }
}
