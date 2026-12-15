function celda(valor) {
  const texto = valor == null ? '' : String(valor)
  return /[",\n;]/.test(texto) ? `"${texto.replace(/"/g, '""')}"` : texto
}

/** Descarga un CSV (UTF-8 con BOM para que Excel respete los acentos). */
export function exportarCsv(nombreArchivo, columnas, filas) {
  const cabecera = columnas.map((columna) => celda(columna.titulo)).join(',')
  const cuerpo = filas.map((fila) => columnas.map((columna) => celda(columna.valor(fila))).join(','))
  const blob = new Blob([`\uFEFF${[cabecera, ...cuerpo].join('\r\n')}`], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const enlace = document.createElement('a')
  enlace.href = url
  enlace.download = nombreArchivo
  document.body.appendChild(enlace)
  enlace.click()
  enlace.remove()
  URL.revokeObjectURL(url)
}
