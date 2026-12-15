package tienda.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Hidden;
import tienda.model.Producto;
import tienda.service.PagoService;
import tienda.view.Vista;

@Hidden
@Controller
public class TiendaController {
	private static final String HTML = "text/html;charset=UTF-8";
	private final PagoService pagos;

	public TiendaController(PagoService pagos) {
		this.pagos = pagos;
	}

	@GetMapping(value = "/", produces = HTML)
	@ResponseBody
	public String tienda() {
		return Vista.tienda();
	}

	@PostMapping("/pagar")
	public String pagar(@RequestParam Map<String, String> f, HttpServletRequest req)
			throws IOException, InterruptedException {
		Map<String, Integer> cantidades = new HashMap<>();
		for (Producto p : Producto.CATALOGO) {
			String v = f.getOrDefault(p.id(), "");
			cantidades.put(p.id(), v.isBlank() ? 0 : Integer.parseInt(v));
		}
		String agente = String.valueOf(req.getHeader("User-Agent"));
		return "redirect:" + pagos.crear(f, cantidades, req.getRemoteAddr(), agente).processUrl;
	}

	@GetMapping(value = "/resultado", produces = HTML)
	@ResponseBody
	public String resultado(@RequestParam("ref") String ref) throws IOException, InterruptedException {
		return Vista.resultado(pagos.consultar(ref));
	}

	@GetMapping(value = "/pedidos", produces = HTML)
	@ResponseBody
	public String pedidos() {
		return Vista.pedidos(pagos.todos());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<String> error(Exception e) {
		return ResponseEntity.badRequest().header("Content-Type", HTML)
				.body(Vista.error(String.valueOf(e.getMessage())));
	}
}
