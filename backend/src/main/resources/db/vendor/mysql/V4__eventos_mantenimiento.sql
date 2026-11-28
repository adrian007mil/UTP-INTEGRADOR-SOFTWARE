-- Eventos de MySQL (solo MySQL: H2 no los soporta y por eso viven en db/vendor/mysql).
-- Son limpiezas de retención sin lógica de negocio. Cada una es un procedimiento que el evento invoca, así que
-- también se puede ejecutar a mano (CALL sp_...) para probarla o en una emergencia. Requieren event_scheduler=ON.
-- Los horarios están en la hora del servidor (UTC): 08:00 UTC = 03:00 en Lima, la hora de menos tráfico.

DELIMITER $$

CREATE PROCEDURE sp_registrar_mantenimiento(IN p_tarea VARCHAR(60), IN p_filas INT, IN p_inicio DATETIME(3))
BEGIN
    INSERT INTO registro_mantenimiento (tarea, origen, resultado, filas_afectadas, duracion_ms)
    VALUES (p_tarea, 'MYSQL', 'OK', p_filas, TIMESTAMPDIFF(MICROSECOND, p_inicio, NOW(3)) DIV 1000);
END$$

CREATE PROCEDURE sp_purgar_buzon_leido(IN p_dias INT)
BEGIN
    DECLARE v_inicio DATETIME(3) DEFAULT NOW(3);
    DELETE FROM buzon_mensaje WHERE leido = TRUE AND fecha < NOW() - INTERVAL p_dias DAY;
    CALL sp_registrar_mantenimiento('purgar-buzon-leido', ROW_COUNT(), v_inicio);
END$$

CREATE PROCEDURE sp_purgar_alertas_atendidas(IN p_dias INT)
BEGIN
    DECLARE v_inicio DATETIME(3) DEFAULT NOW(3);
    DELETE FROM alerta_stock WHERE estado = 'ATENDIDA' AND fecha_alerta < NOW() - INTERVAL p_dias DAY;
    CALL sp_registrar_mantenimiento('purgar-alertas-atendidas', ROW_COUNT(), v_inicio);
END$$

CREATE PROCEDURE sp_purgar_registro_mantenimiento(IN p_dias INT)
BEGIN
    DECLARE v_inicio DATETIME(3) DEFAULT NOW(3);
    DELETE FROM registro_mantenimiento WHERE fecha < NOW() - INTERVAL p_dias DAY;
    CALL sp_registrar_mantenimiento('purgar-registro-mantenimiento', ROW_COUNT(), v_inicio);
END$$

DELIMITER ;

CREATE EVENT IF NOT EXISTS ev_purgar_buzon_leido
    ON SCHEDULE EVERY 1 DAY STARTS (TIMESTAMP(CURRENT_DATE) + INTERVAL 1 DAY + INTERVAL 8 HOUR)
    COMMENT 'Borra los mensajes del buzón ya leídos con más de 180 días'
    DO CALL sp_purgar_buzon_leido(180);

CREATE EVENT IF NOT EXISTS ev_purgar_alertas_atendidas
    ON SCHEDULE EVERY 1 DAY STARTS (TIMESTAMP(CURRENT_DATE) + INTERVAL 1 DAY + INTERVAL 8 HOUR + INTERVAL 10 MINUTE)
    COMMENT 'Borra las alertas de stock ya atendidas con más de 90 días'
    DO CALL sp_purgar_alertas_atendidas(90);

CREATE EVENT IF NOT EXISTS ev_purgar_registro_mantenimiento
    ON SCHEDULE EVERY 1 WEEK STARTS (TIMESTAMP(CURRENT_DATE) + INTERVAL 1 DAY + INTERVAL 8 HOUR + INTERVAL 20 MINUTE)
    COMMENT 'Conserva solo los últimos 90 días de la bitácora de mantenimiento'
    DO CALL sp_purgar_registro_mantenimiento(90);
