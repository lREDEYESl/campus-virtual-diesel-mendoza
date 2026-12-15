import { Link } from 'react-router-dom'
import { Download, QrCode, ScrollText } from 'lucide-react'
import { fecha } from '../lib/format'
import { Badge, EmptyState, Table, TableWrap, Td, Th } from './ui'

export default function ConstanciasTabla({ constancias, mostrarPersona = false, vacio }) {
  if (!constancias.length) {
    return <EmptyState icono={ScrollText} titulo="Todavía no hay constancias" mensaje={vacio || 'Cuando se completen las lecciones y se aprueben todas las evaluaciones de un curso, la constancia aparecerá aquí con su QR de verificación.'} />
  }
  return (
    <TableWrap>
      <Table minWidth={820}>
        <thead>
          <tr><Th>Código</Th><Th>Curso</Th>{mostrarPersona && <Th>Colaborador</Th>}<Th>Nota</Th><Th>Emisión</Th><Th>Vigencia</Th><Th>Estado</Th><Th className="text-right">Acciones</Th></tr>
        </thead>
        <tbody>
          {constancias.map((item) => (
            <tr key={item.codigoVerificacion} className="hover:bg-slate-50/70">
              <Td className="font-mono text-xs">{item.codigoVerificacion}</Td>
              <Td><p className="font-bold">{item.cursoCodigo}</p><p className="max-w-xs truncate text-xs text-ink-muted">{item.cursoTitulo}</p></Td>
              {mostrarPersona && <Td className="text-ink-soft">{item.nombreCompleto}</Td>}
              <Td className="font-bold tabular-nums">{item.notaObtenida}</Td>
              <Td className="whitespace-nowrap text-xs">{fecha(item.fechaEmision)}</Td>
              <Td className="whitespace-nowrap text-xs">{item.fechaVencimiento ? fecha(item.fechaVencimiento) : 'Sin vencimiento'}</Td>
              <Td><Badge tono={item.vigente ? 'success' : 'warning'} punto>{item.vigente ? 'Vigente' : 'Vencida'}</Badge></Td>
              <Td>
                <div className="flex justify-end gap-3 text-xs font-bold">
                  <a href={item.urlDescargaPdf} className="inline-flex items-center gap-1 text-primary hover:text-primary-hover"><Download className="h-3.5 w-3.5" /> PDF</a>
                  <Link to={item.urlVerificacion} className="inline-flex items-center gap-1 text-info hover:underline"><QrCode className="h-3.5 w-3.5" /> Validar</Link>
                </div>
              </Td>
            </tr>
          ))}
        </tbody>
      </Table>
    </TableWrap>
  )
}
