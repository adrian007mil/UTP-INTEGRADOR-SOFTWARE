package pe.edu.utp.omnimelody.admin;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** Periodo de reporte en días calendario de Lima; desde y hasta son inclusivos. */
public record DateRange(LocalDate desde, LocalDate hasta) {

    public static final ZoneId LIMA = ZoneId.of("America/Lima");

    /** Sin fechas, el mes en curso hasta hoy (como defaultRange() del frontend). */
    public static DateRange parse(String desde, String hasta, Clock clock) {
        if (isBlank(desde) && isBlank(hasta)) {
            LocalDate today = LocalDate.now(clock.withZone(LIMA));
            return new DateRange(today.withDayOfMonth(1), today);
        }
        Map<String, String> errors = new LinkedHashMap<>();
        LocalDate from = date(desde, "desde", errors);
        LocalDate to = date(hasta, "hasta", errors);
        if (from != null && to != null && from.isAfter(to)) {
            errors.put("hasta", "La fecha final debe ser posterior a la inicial");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Revisa el rango de fechas", errors);
        }
        return new DateRange(from, to);
    }

    public Instant start() {
        return desde.atStartOfDay(LIMA).toInstant();
    }

    /** Primer instante fuera del rango: el inicio del día siguiente a "hasta". */
    public Instant endExclusive() {
        return hasta.plusDays(1).atStartOfDay(LIMA).toInstant();
    }

    private static LocalDate date(String value, String field, Map<String, String> errors) {
        try {
            return LocalDate.parse(value == null ? "" : value.trim());
        } catch (DateTimeParseException e) {
            errors.put(field, "Usa una fecha válida");
            return null;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
