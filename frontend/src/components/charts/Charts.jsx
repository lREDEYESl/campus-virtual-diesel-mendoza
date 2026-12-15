import {
  Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts'

export const COLORES = { primary: '#1E56A0', accent: '#E31E24', ink: '#0F172A', success: '#10B981', warning: '#F59E0B', danger: '#EF4444', info: '#0284C7', gris: '#CBD5E1' }
const EJE = { fontSize: 11, fill: '#64748B' }

function Globo({ active, payload, label, formato }) {
  if (!active || !payload?.length) return null
  return (
    <div className="rounded-xl border border-line bg-white px-3 py-2 text-xs shadow-lift">
      {label != null && <p className="mb-1 font-bold text-ink">{label}</p>}
      {payload.map((item) => (
        <p key={item.dataKey || item.name} className="flex items-center gap-2 text-ink-soft">
          <span className="h-2 w-2 rounded-full" style={{ background: item.color || item.payload?.fill }} />
          {item.name}: <strong className="tabular-nums text-ink">{formato ? formato(item.value) : item.value}</strong>
        </p>
      ))}
    </div>
  )
}

function GraficoVacio({ mensaje = 'Aún no hay datos para graficar.' }) {
  return <div className="flex h-full min-h-[200px] items-center justify-center text-sm text-ink-muted">{mensaje}</div>
}

export function AreaActividad({ datos, series, alto = 260 }) {
  if (!datos?.length) return <GraficoVacio />
  return (
    <div style={{ height: alto }}>
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart data={datos} margin={{ top: 8, right: 8, left: -18, bottom: 0 }}>
          <defs>
            {series.map((s) => (
              <linearGradient key={s.clave} id={`g-${s.clave}`} x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor={s.color} stopOpacity={0.35} />
                <stop offset="95%" stopColor={s.color} stopOpacity={0} />
              </linearGradient>
            ))}
          </defs>
          <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={false} />
          <XAxis dataKey="etiqueta" tick={EJE} tickLine={false} axisLine={false} />
          <YAxis tick={EJE} tickLine={false} axisLine={false} allowDecimals={false} />
          <Tooltip content={<Globo />} />
          {series.map((s) => (
            <Area key={s.clave} type="monotone" dataKey={s.clave} name={s.nombre} stroke={s.color} strokeWidth={2.5} fill={`url(#g-${s.clave})`} animationDuration={700} />
          ))}
        </AreaChart>
      </ResponsiveContainer>
    </div>
  )
}

export function Barras({ datos, series, eje = 'etiqueta', alto = 260, horizontal = false, formato, apilado = false }) {
  if (!datos?.length) return <GraficoVacio />
  return (
    <div style={{ height: alto }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={datos} layout={horizontal ? 'vertical' : 'horizontal'} margin={{ top: 8, right: 12, left: horizontal ? 8 : -18, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={horizontal} horizontal={!horizontal} />
          {horizontal ? (
            <>
              <XAxis type="number" tick={EJE} tickLine={false} axisLine={false} allowDecimals={false} />
              <YAxis type="category" dataKey={eje} tick={EJE} tickLine={false} axisLine={false} width={96} />
            </>
          ) : (
            <>
              <XAxis dataKey={eje} tick={EJE} tickLine={false} axisLine={false} />
              <YAxis tick={EJE} tickLine={false} axisLine={false} allowDecimals={false} />
            </>
          )}
          <Tooltip content={<Globo formato={formato} />} cursor={{ fill: 'rgba(15,23,42,0.04)' }} />
          {series.length > 1 && <Legend iconType="circle" wrapperStyle={{ fontSize: 12 }} />}
          {series.map((s) => (
            <Bar key={s.clave} dataKey={s.clave} name={s.nombre} fill={s.color} radius={horizontal ? [0, 6, 6, 0] : [6, 6, 0, 0]} maxBarSize={36} stackId={apilado ? 'a' : undefined} animationDuration={700} />
          ))}
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}

export function Dona({ datos, alto = 240 }) {
  const total = (datos || []).reduce((suma, d) => suma + d.valor, 0)
  if (!total) return <GraficoVacio />
  return (
    <div style={{ height: alto }}>
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie data={datos} dataKey="valor" nameKey="nombre" innerRadius="58%" outerRadius="85%" paddingAngle={3} strokeWidth={0} animationDuration={700}>
            {datos.map((d) => <Cell key={d.nombre} fill={d.color} />)}
          </Pie>
          <Tooltip content={<Globo />} />
          <Legend iconType="circle" wrapperStyle={{ fontSize: 12 }} />
        </PieChart>
      </ResponsiveContainer>
    </div>
  )
}
