package pe.edu.utp.omnimelody.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

class SimulatedPaymentGatewayTest {

    private static final BigDecimal AMOUNT = new BigDecimal("100.00");
    private final SimulatedPaymentGateway gateway =
            new SimulatedPaymentGateway(Clock.fixed(Instant.parse("2026-11-28T12:00:00Z"), ZoneOffset.UTC), () -> "TX-PRUEBA");

    private static Map<String, String> card(String number, String expiry) {
        return Map.of("numero", number, "titular", "Lucia Fernandez", "vencimiento", expiry, "cvv", "123");
    }

    @Test
    void tarjetaDePruebaAprobada() {
        PaymentResult result = gateway.authorize(PaymentMethod.TARJETA, card("4111 1111 1111 1111", "12/28"), AMOUNT);

        assertThat(result.estado()).isEqualTo(PaymentStatus.APROBADO);
        assertThat(result.idTransaccion()).isEqualTo("TX-PRUEBA");
    }

    @Test
    void tarjetasDeRechazoDevuelvenSuMotivo() {
        assertThat(gateway.authorize(PaymentMethod.TARJETA, card("4000000000000002", "12/28"), AMOUNT).respuesta()).isEqualTo("Fondos insuficientes");
        assertThat(gateway.authorize(PaymentMethod.TARJETA, card("4000000000000069", "12/28"), AMOUNT).respuesta()).isEqualTo("Tarjeta vencida");
    }

    @Test
    void tarjetaValidaPeroDesconocidaSeRechaza() {
        PaymentResult result = gateway.authorize(PaymentMethod.TARJETA, card("5555555555554444", "12/28"), AMOUNT);

        assertThat(result.isDeclined()).isTrue();
    }

    @Test
    void numeroQueNoPasaLuhnEsErrorDeValidacion() {
        assertThatThrownBy(() -> gateway.authorize(PaymentMethod.TARJETA, card("4111111111111112", "12/28"), AMOUNT))
                .isInstanceOf(ValidationException.class)
                .satisfies(e -> assertThat(((ValidationException) e).details()).containsKey("numero"));
    }

    @Test
    void elMesActualTodaviaEsValidoYElAnteriorNo() {
        assertThat(gateway.authorize(PaymentMethod.TARJETA, card("4111111111111111", "11/26"), AMOUNT).isApproved()).isTrue();
        assertThatThrownBy(() -> gateway.authorize(PaymentMethod.TARJETA, card("4111111111111111", "10/26"), AMOUNT))
                .isInstanceOf(ValidationException.class).satisfies(e -> assertThat(((ValidationException) e).details()).containsKey("vencimiento"));
    }

    @Test
    void billeteraApruebaSoloConElCodigoDePrueba() {
        Map<String, String> ok = Map.of("proveedor", "yape", "celular", "987654321", "codigoAprobacion", "123456");
        Map<String, String> bad = Map.of("proveedor", "PLIN", "celular", "987654321", "codigoAprobacion", "000000");

        assertThat(gateway.authorize(PaymentMethod.BILLETERA, ok, AMOUNT).isApproved()).isTrue();
        assertThat(gateway.authorize(PaymentMethod.BILLETERA, bad, AMOUNT).isDeclined()).isTrue();
    }

    @Test
    void billeteraConDatosIncompletosFalla() {
        assertThatThrownBy(() -> gateway.authorize(PaymentMethod.BILLETERA, Map.of(), AMOUNT)).isInstanceOf(ValidationException.class);
    }

    @Test
    void transferenciaQuedaPendiente() {
        assertThat(gateway.authorize(PaymentMethod.TRANSFERENCIA, null, AMOUNT).estado()).isEqualTo(PaymentStatus.PENDIENTE);
    }

    @Test
    void montoCeroONegativoFalla() {
        assertThatThrownBy(() -> gateway.authorize(PaymentMethod.TRANSFERENCIA, null, BigDecimal.ZERO)).isInstanceOf(ValidationException.class);
    }

    @Test
    void luhn() {
        assertThat(SimulatedPaymentGateway.isLuhnValid("4111111111111111")).isTrue();
        assertThat(SimulatedPaymentGateway.isLuhnValid("4111111111111112")).isFalse();
    }
}
