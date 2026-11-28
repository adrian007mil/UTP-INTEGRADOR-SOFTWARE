package pe.edu.utp.omnimelody.order;

import java.util.List;
import java.util.Map;

/** Etapas del envío físico (RF-23) y su texto para el cliente; mismas que src/core/shipment-state.js. */
public final class ShipmentStates {

    public static final String COURIER = "Olva Courier (simulado)";
    public static final String PROCESANDO = "PROCESANDO";
    public static final String ENVIADO = "ENVIADO";
    public static final String ENTREGADO = "ENTREGADO";
    public static final List<String> ORDER = List.of(PROCESANDO, ENVIADO, ENTREGADO);
    public static final Map<String, String> DESCRIPTIONS = Map.of(
            PROCESANDO, "Pedido recibido y en preparación",
            ENVIADO, "Pedido entregado al courier y en camino",
            ENTREGADO, "Pedido entregado al cliente");

    private ShipmentStates() {
    }
}
