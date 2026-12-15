package tienda.service;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import tienda.model.Pedido;
import tienda.model.PlacetopayClient;
import tienda.model.Producto;

/** Reglas del pago; lo usan la web y la API. */
@Service
public class PagoService {
    private final PlacetopayClient placetopay;
    private final Map<String, Pedido> pedidos = new LinkedHashMap<>(); // en memoria

    public PagoService(PlacetopayClient placetopay) {
        this.placetopay = placetopay;
    }

    public Pedido crear(Map<String, String> comprador, Map<String, Integer> cantidades, String ip, String agente)
            throws IOException, InterruptedException {
        int total = 0;
        for (Producto p : Producto.CATALOGO) {
            int cantidad = cantidades.getOrDefault(p.id(), 0);
            total += p.precio() * Math.max(0, Math.min(cantidad, 20));
        }
        if (total == 0) throw new IllegalArgumentException("Agrega al menos un café antes de pagar.");

        Map<String, String> buyer = new LinkedHashMap<>();
        for (String campo : new String[] {"name", "surname", "email", "documentType", "document", "mobile"}) {
            String valor = comprador.get(campo);
            if (valor == null || valor.isBlank()) throw new IllegalArgumentException("Falta el dato: " + campo);
            buyer.put(campo, valor.trim());
        }

        Pedido pedido = new Pedido("MC-" + System.currentTimeMillis(), total);
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("locale", "es_CO");
        datos.put("buyer", buyer);
        datos.put("payment", Map.of("reference", pedido.referencia, "description", "Compra en Monte Café",
                "amount", Map.of("currency", "COP", "total", total)));
        datos.put("expiration", OffsetDateTime.now().plusMinutes(30).truncatedTo(ChronoUnit.SECONDS).toString());
        datos.put("returnUrl", "http://localhost:8080/resultado?ref=" + pedido.referencia);
        datos.put("ipAddress", ip);
        datos.put("userAgent", agente.length() > 255 ? agente.substring(0, 255) : agente);

        JsonObject r = placetopay.crearSesion(datos);
        JsonObject estado = r.getAsJsonObject("status");
        if (!estado.get("status").getAsString().equals("OK")) {
            throw new IllegalStateException(estado.get("message").getAsString());
        }
        pedido.requestId = r.get("requestId").getAsLong();
        pedido.processUrl = r.get("processUrl").getAsString();
        synchronized (pedidos) {
            pedidos.put(pedido.referencia, pedido);
        }
        return pedido;
    }

    public Pedido consultar(String referencia) throws IOException, InterruptedException {
        Pedido pedido;
        synchronized (pedidos) {
            pedido = pedidos.get(referencia);
        }
        if (pedido == null) throw new IllegalArgumentException("No encontramos ese pedido.");
        JsonObject estado = placetopay.consultarSesion(pedido.requestId).getAsJsonObject("status");
        pedido.estado = estado.get("status").getAsString();
        pedido.mensaje = estado.get("message").getAsString();
        return pedido;
    }

    public Collection<Pedido> todos() {
        synchronized (pedidos) {
            return new ArrayList<>(pedidos.values());
        }
    }
}
