package pe.edu.utp.omnimelody.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.catalog.ProductType;
import pe.edu.utp.omnimelody.notification.EmailTemplates;
import pe.edu.utp.omnimelody.order.ShipmentStates;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** Lógica pura de administración y notificaciones: sin base de datos ni Spring. */
class AdminRulesTest {

    private static ProductDraft.Request course(String videoId, String chapters) {
        return new ProductDraft.Request("Curso de cajón", "", "24", "audiovisual", "13", "9", null, null, null,
                "assets/files/curso.pdf", videoId, null, "30", null, chapters);
    }

    @Test
    void cursoValidoSeNormalizaConSusCapitulos() {
        ProductDraft draft = ProductValidator.validate(course("85pUJTV1dLA", "Postura\n\n  Ritmo  \n"), Set.of(13), Set.of(9));

        assertThat(draft.tipoProducto()).isEqualTo(ProductType.AUDIOVISUAL);
        assertThat(draft.capitulos()).containsExactly("Postura", "Ritmo");
        assertThat(draft.stock()).isNull();
        assertThat(draft.etiqueta()).isEqualTo("AUDIOVISUAL");
    }

    @Test
    void cursoSinVideoNiCapitulosFalla() {
        assertThatThrownBy(() -> ProductValidator.validate(course("corto", ""), Set.of(13), Set.of(9)))
                .isInstanceOf(ValidationException.class)
                .satisfies(e -> assertThat(((ValidationException) e).details()).containsKeys("videoId", "capitulos"));
    }

    @Test
    void imagenConEsquemaPeligrosoSeRechaza() {
        ProductDraft.Request withScript = new ProductDraft.Request("Guitarra", "", "100", "FISICO", "2", "1", "1", "1",
                "javascript:alert(1)", null, null, null, null, null, null);

        assertThatThrownBy(() -> ProductValidator.validate(withScript, Set.of(2), Set.of(1)))
                .satisfies(e -> assertThat(((ValidationException) e).details()).containsKey("imagen"));
    }

    @Test
    void formularioVacioReportaTodosLosCamposObligatorios() {
        assertThatThrownBy(() -> ProductValidator.validate(null, Set.of(), Set.of()))
                .satisfies(e -> assertThat(((ValidationException) e).details()).containsKeys("nombre", "precio", "tipoProducto", "idCategoria", "idMarca"));
    }

    @Test
    void sinFechasElRangoEsElMesEnCursoEnHoraDeLima() {
        Clock earlyUtc = Clock.fixed(Instant.parse("2026-12-01T03:00:00Z"), ZoneOffset.UTC);

        DateRange range = DateRange.parse(null, "", earlyUtc);

        assertThat(range.desde()).isEqualTo(LocalDate.of(2026, 11, 1));
        assertThat(range.hasta()).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(range.endExclusive()).isEqualTo(Instant.parse("2026-12-01T05:00:00Z"));
    }

    @Test
    void rangoConFechasMalasOInvertidasFalla() {
        Clock clock = Clock.systemUTC();

        assertThatThrownBy(() -> DateRange.parse("ayer", "2026-11-01", clock)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> DateRange.parse("2026-11-10", "2026-11-01", clock)).isInstanceOf(ValidationException.class);
    }

    @Test
    void elEnvioAvanzaEnOrdenYNoPasaDeEntregado() {
        assertThat(ShipmentStates.next("PROCESANDO")).isEqualTo("ENVIADO");
        assertThat(ShipmentStates.next("ENVIADO")).isEqualTo("ENTREGADO");
        assertThatThrownBy(() -> ShipmentStates.next("ENTREGADO")).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> ShipmentStates.next("PERDIDO")).isInstanceOf(ValidationException.class);
    }

    @Test
    void lasPlantillasDeCorreoEscapanElHtmlDelUsuario() {
        String html = EmailTemplates.passwordReset("<script>alert(1)</script>", "http://localhost/#/restablecer/abc", 30);

        assertThat(html).doesNotContain("<script>").contains("&lt;script&gt;").contains("30 minutos");
    }
}
