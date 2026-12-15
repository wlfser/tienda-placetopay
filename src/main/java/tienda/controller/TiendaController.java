package tienda.controller;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import tienda.model.Pedido;
import tienda.model.Producto;
import tienda.service.PagoService;
import tienda.view.Vista;

@Hidden
@Controller
public class TiendaController {
	private static final String HTML = "text/html;charset=UTF-8";
	private static final int MAXIMO = 20;
	private final PagoService pagos;

	public TiendaController(PagoService pagos) {
		this.pagos = pagos;
	}

	/** El carrito vive en la sesión del usuario: producto -> cantidad. */
	@SuppressWarnings("unchecked")
	private Map<String, Integer> carrito(HttpSession sesion) {
		Map<String, Integer> c = (Map<String, Integer>) sesion.getAttribute("carrito");
		if (c == null) {
			c = new LinkedHashMap<>();
			sesion.setAttribute("carrito", c);
		}
		return c;
	}

	private boolean existe(String id) {
		return Producto.CATALOGO.stream().anyMatch(p -> p.id().equals(id));
	}

	@GetMapping(value = "/", produces = HTML)
	@ResponseBody
	public String tienda(HttpSession sesion) {
		return Vista.tienda(carrito(sesion));
	}

	@PostMapping("/carrito/agregar")
	public String agregar(@RequestParam("id") String id, HttpSession sesion) {
		if (existe(id))
			carrito(sesion).merge(id, 1, (a, b) -> Math.min(MAXIMO, a + b));
		return "redirect:/";
	}

	@PostMapping("/carrito/cambiar")
	public String cambiar(@RequestParam("id") String id, @RequestParam("delta") int delta, HttpSession sesion) {
		Map<String, Integer> c = carrito(sesion);
		if (existe(id) && c.containsKey(id)) {
			int nueva = Math.min(MAXIMO, c.get(id) + delta);
			if (nueva <= 0)
				c.remove(id);
			else
				c.put(id, nueva);
		}
		return "redirect:/carrito";
	}

	@PostMapping("/carrito/quitar")
	public String quitar(@RequestParam("id") String id, HttpSession sesion) {
		carrito(sesion).remove(id);
		return "redirect:/carrito";
	}

	@GetMapping(value = "/carrito", produces = HTML)
	@ResponseBody
	public String verCarrito(HttpSession sesion) {
		return Vista.carrito(carrito(sesion));
	}

	@GetMapping(value = "/checkout", produces = HTML)
	public ResponseEntity<String> checkout(HttpSession sesion) {
		Map<String, Integer> c = carrito(sesion);
		if (c.isEmpty())
			return ResponseEntity.status(303).header("Location", "/carrito").build();
		return ResponseEntity.ok().header("Content-Type", HTML).body(Vista.checkout(c));
	}

	@PostMapping("/pagar")
	public String pagar(@RequestParam Map<String, String> f, HttpSession sesion, HttpServletRequest req)
			throws IOException, InterruptedException {
		Map<String, Integer> c = carrito(sesion);
		String agente = String.valueOf(req.getHeader("User-Agent"));
		Pedido pedido = pagos.crear(f, new HashMap<>(c), req.getRemoteAddr(), agente);
		c.clear(); // el pedido ya se creó: el carrito queda vacío
		return "redirect:" + pedido.processUrl;
	}

	@GetMapping(value = "/resultado", produces = HTML)
	@ResponseBody
	public String resultado(@RequestParam("ref") String ref) throws IOException, InterruptedException {
		return Vista.resultado(pagos.consultar(ref));
	}

	@GetMapping(value = "/pedidos", produces = HTML)
	@ResponseBody
	public String pedidos() throws IOException, InterruptedException {
		for (var p : pagos.todos()) {
			if (p.estado.equals("PENDING"))
				pagos.consultar(p.referencia);
		}
		return Vista.pedidos(pagos.todos());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<String> error(Exception e) {
		return ResponseEntity.badRequest().header("Content-Type", HTML)
				.body(Vista.error(String.valueOf(e.getMessage())));
	}
}
