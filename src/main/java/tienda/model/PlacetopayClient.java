package tienda.model;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import tienda.config.Config;

/** Consume la API de WebCheckout: crear y consultar sesiones. */
public class PlacetopayClient {
    private final Config config;
    private final HttpClient http = HttpClient.newHttpClient();
    private final Gson gson = new Gson();

    public PlacetopayClient(Config config) {
        this.config = config;
    }

    /** tranKey = Base64(SHA-256(nonce + seed + secretKey)); el nonce viaja en Base64. */
    private Map<String, String> auth() {
        byte[] azar = new byte[16];
        new SecureRandom().nextBytes(azar);
        String nonce = HexFormat.of().formatHex(azar);
        String seed = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest((nonce + seed + config.secretKey()).getBytes(StandardCharsets.UTF_8));
            Base64.Encoder b64 = Base64.getEncoder();
            return Map.of("login", config.login(), "seed", seed,
                    "nonce", b64.encodeToString(nonce.getBytes(StandardCharsets.UTF_8)),
                    "tranKey", b64.encodeToString(hash));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public JsonObject crearSesion(Map<String, Object> datos) throws IOException, InterruptedException {
        return enviar("api/session", datos);
    }

    public JsonObject consultarSesion(long requestId) throws IOException, InterruptedException {
        return enviar("api/session/" + requestId, new java.util.HashMap<>());
    }

    private JsonObject enviar(String ruta, Map<String, Object> datos) throws IOException, InterruptedException {
        datos.put("auth", auth());
        String cuerpo = gson.toJson(datos);
        HttpRequest peticion = HttpRequest.newBuilder(URI.create(config.url() + ruta))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
        registrar("POST " + peticion.uri() + "\nRequest: " + cuerpo
                + "\nResponse " + respuesta.statusCode() + ": " + respuesta.body() + "\n\n");
        return JsonParser.parseString(respuesta.body()).getAsJsonObject();
    }

    /** Evidencia de las peticiones: consola y peticiones.log. */
    private void registrar(String texto) throws IOException {
        System.out.print(texto);
        Files.writeString(Path.of("peticiones.log"), texto, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
