-- Bitácora de mantenimiento: cada ejecución de una tarea automática deja una fila, venga de Spring (APP),
-- de un evento de MySQL (MYSQL) o del cron de respaldos (CRON). El administrador la consulta en /api/admin/mantenimiento.
CREATE TABLE registro_mantenimiento (
    id_registro      INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tarea            VARCHAR(60)   NOT NULL,
    origen           VARCHAR(10)   NOT NULL,
    resultado        VARCHAR(10)   NOT NULL,
    filas_afectadas  INT           NOT NULL DEFAULT 0,
    duracion_ms      BIGINT        NOT NULL DEFAULT 0,
    detalle          VARCHAR(255)  NULL,
    fecha            TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_registro_origen CHECK (origen IN ('APP', 'MYSQL', 'CRON')),
    CONSTRAINT ck_registro_resultado CHECK (resultado IN ('OK', 'ERROR'))
);
CREATE INDEX ix_registro_fecha ON registro_mantenimiento (fecha);

-- Acelera la búsqueda de transferencias vencidas que hace la tarea cancelar-transferencias-vencidas.
CREATE INDEX ix_pedido_estado_fecha ON pedido (estado, fecha_pedido);
