package tienda.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tienda.model.Pedido;
import tienda.service.PagoService;

@RestController
@RequestMapping("/api/pagos")
@Tag(name = "Pagos", description = "Integración con Placetopay WebCheckout")
public class PagoApiController {
	/** Cuerpo de la petición. */
	public record Comprador(@Schema(example = "Carlos") String name, @Schema(example = "Arturo") String surname,
			@Schema(example = "prueba@correo.com") String email, @Schema(example = "CC") String documentType,
			@Schema(example = "123456") String document, @Schema(example = "3001234567") String mobile) {
	}

	public record Cantidades(@Schema(example = "2") Integer huila, @Schema(example = "1") Integer narino,
			@Schema(example = "0") Integer sierra) {
	}

	public record NuevoPago(Comprador comprador, Cantidades cantidades) {
	}

	private final PagoService pagos;

	public PagoApiController(PagoService pagos) {
		this.pagos = pagos;
	}

	@PostMapping
	@Operation(summary = "Crea la sesión de pago y devuelve requestId y processUrl")
	public Pedido crear(@RequestBody NuevoPago pago, HttpServletRequest req) throws IOException, InterruptedException {
		if (pago.comprador() == null || pago.cantidades() == null) {
			throw new IllegalArgumentException("Envía comprador y cantidades.");
		}

		Comprador c = pago.comprador();
		Map<String, String> datos = new HashMap<>();
		datos.put("name", c.name());
		datos.put("surname", c.surname());
		datos.put("email", c.email());
		datos.put("documentType", c.documentType());
		datos.put("document", c.document());
		datos.put("mobile", c.mobile());

		Cantidades q = pago.cantidades();
		Map<String, Integer> cafes = new HashMap<>();
		cafes.put("huila", q.huila() == null ? 0 : q.huila());
		cafes.put("narino", q.narino() == null ? 0 : q.narino());
		cafes.put("sierra", q.sierra() == null ? 0 : q.sierra());

		return pagos.crear(datos, cafes, req.getRemoteAddr(), String.valueOf(req.getHeader("User-Agent")));
	}

	@GetMapping("/{referencia}")
	@Operation(summary = "Consulta el estado del pago en Placetopay")
	public Pedido consultar(@PathVariable("referencia") String referencia) throws IOException, InterruptedException {
		return pagos.consultar(referencia);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, String>> error(Exception e) {
		return ResponseEntity.badRequest().body(Map.of("error", String.valueOf(e.getMessage())));
	}
}
