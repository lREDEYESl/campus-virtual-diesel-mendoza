-- Portada visual del curso y catálogo ampliado de eventos de auditoría.
-- El catálogo de eventos lo gobierna ahora TipoEventoAuditoria (Java): se retira el CHECK cerrado.

ALTER TABLE cursos ADD COLUMN IF NOT EXISTS imagen_portada VARCHAR(500) NULL;

ALTER TABLE bitacora_auditoria DROP CONSTRAINT IF EXISTS chk_bitacora_tipo;

CREATE INDEX IF NOT EXISTS idx_bitacora_ocurrido ON bitacora_auditoria (ocurrido_en);
CREATE INDEX IF NOT EXISTS idx_bitacora_tipo ON bitacora_auditoria (tipo_evento);
