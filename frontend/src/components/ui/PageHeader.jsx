import Breadcrumbs from './Breadcrumbs'

export default function PageHeader({ titulo, descripcion, breadcrumbs, acciones }) {
  return (
    <header className="mb-6 flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
      <div className="min-w-0">
        <Breadcrumbs items={breadcrumbs} />
        <h1 className="text-2xl font-extrabold text-ink sm:text-3xl">{titulo}</h1>
        {descripcion && <p className="mt-1 max-w-2xl text-sm text-ink-muted">{descripcion}</p>}
      </div>
      {acciones && <div className="flex flex-wrap items-center gap-2">{acciones}</div>}
    </header>
  )
}
