package tienda.view;

import java.util.Collection;
import java.util.Map;
import tienda.model.Pedido;
import tienda.model.Producto;

/** Arma el HTML; no contiene lógica de negocio. */
public final class Vista {
    private Vista() {}

    private static String pagina(String contenido) {
        return pagina(contenido, 0);
    }

    private static String pagina(String contenido, int enCarrito) {
        String insignia = enCarrito > 0 ? " <span class=\"insignia\">" + enCarrito + "</span>" : "";
        return """
            <!doctype html><html lang="es"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width,initial-scale=1">
            <title>Monte Café</title>
            <link href="https://fonts.googleapis.com/css2?family=Bricolage+Grotesque:wght@400;600;800&display=swap" rel="stylesheet">
            <link rel="stylesheet" href="/estilos.css"></head><body>
            <header><a href="/">Monte Café</a><nav><a href="/carrito">Carrito%s</a><a href="/pedidos">Mis pedidos</a><a href="/swagger-ui.html">API</a></nav></header>
            <main>%s</main></body></html>
            """.formatted(insignia, contenido);
    }

    private static int unidades(Map<String, Integer> carrito) {
        return carrito.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static int total(Map<String, Integer> carrito) {
        int t = 0;
        for (Producto p : Producto.CATALOGO) t += p.precio() * carrito.getOrDefault(p.id(), 0);
        return t;
    }

    public static String tienda(Map<String, Integer> carrito) {
        StringBuilder bolsas = new StringBuilder();
        for (Producto p : Producto.CATALOGO) {
            int cantidad = carrito.getOrDefault(p.id(), 0);
            bolsas.append("""
                <article style="--c:%s"><div class="bolsa"><b>%s</b><span>250 g</span></div>
                <p>%s</p><strong>%s</strong>
                <form method="post" action="/carrito/agregar"><input type="hidden" name="id" value="%s">
                <button>Agregar al carrito</button></form>
                <small>%s</small></article>
                """.formatted(p.color(), p.nombre(), p.nota(), pesos(p.precio()), p.id(),
                    cantidad > 0 ? "En tu carrito: " + cantidad : ""));
        }
        return pagina("""
            <section class="hero"><h1>Café de montaña, directo a tu taza</h1>
            <p>Tres orígenes colombianos, tostados en pequeños lotes.</p></section>
            <section class="catalogo">%s</section>
            <p class="centro"><a class="boton" href="/carrito">Ver mi carrito</a></p>
            """.formatted(bolsas), unidades(carrito));
    }

    public static String carrito(Map<String, Integer> carrito) {
        if (carrito.isEmpty()) {
            return pagina("<h1 class='titulo'>Tu carrito</h1><section class='resultado'><p>Tu carrito está vacío.</p>"
                    + "<a class='boton' href='/'>Ver los cafés</a></section>");
        }
        StringBuilder filas = new StringBuilder();
        for (Producto p : Producto.CATALOGO) {
            int cantidad = carrito.getOrDefault(p.id(), 0);
            if (cantidad == 0) continue;
            filas.append("<li class='linea' style='--c:" + p.color() + "'><div><b>" + p.nombre() + "</b><small>"
                    + pesos(p.precio()) + " c/u</small></div><div class='contador'>"
                    + cambiar(p.id(), -1, "&minus;") + "<output>" + cantidad + "</output>" + cambiar(p.id(), 1, "+")
                    + "</div><strong>" + pesos(p.precio() * cantidad) + "</strong>"
                    + "<form method='post' action='/carrito/quitar'><input type='hidden' name='id' value='" + p.id()
                    + "'><button class='quitar'>Quitar</button></form></li>");
        }
        return pagina("<h1 class='titulo'>Tu carrito</h1><ul class='carrito'>" + filas + "</ul>"
                + "<div class='total'><span>Total</span><output>" + pesos(total(carrito)) + "</output>"
                + "<a class='boton claro' href='/'>Seguir comprando</a><a class='boton' href='/checkout'>Comprar</a></div>",
                unidades(carrito));
    }

    private static String cambiar(String id, int delta, String simbolo) {
        return "<form method='post' action='/carrito/cambiar'><input type='hidden' name='id' value='" + id
                + "'><input type='hidden' name='delta' value='" + delta + "'><button>" + simbolo + "</button></form>";
    }

    public static String checkout(Map<String, Integer> carrito) {
        StringBuilder resumen = new StringBuilder();
        for (Producto p : Producto.CATALOGO) {
            int cantidad = carrito.getOrDefault(p.id(), 0);
            if (cantidad > 0) {
                resumen.append("<li>" + cantidad + " × " + p.nombre() + "<b>" + pesos(p.precio() * cantidad) + "</b></li>");
            }
        }
        String valor = pesos(total(carrito));
        return pagina("""
            <h1 class="titulo">Finalizar compra</h1>
            <section class="resumen"><ul>%s</ul></section>
            <form method="post" action="/pagar">
              <fieldset><legend>Tus datos</legend>
                <input name="name" placeholder="Nombre" required>
                <input name="surname" placeholder="Apellido" required>
                <input name="email" type="email" placeholder="Correo" required>
                <select name="documentType"><option>CC</option><option>CE</option><option>NIT</option></select>
                <input name="document" placeholder="Documento" required pattern="[0-9]{5,12}">
                <input name="mobile" placeholder="Celular" required pattern="[0-9]{10}">
              </fieldset>
              <div class="total"><span>Pagas con Placetopay</span><output>%s</output><button>Pagar</button></div>
            </form>
            """.formatted(resumen, valor), unidades(carrito));
    }

    public static String resultado(Pedido p) {
        String titulo = switch (p.estado) {
            case "APPROVED" -> "Pago aprobado";
            case "REJECTED" -> "Pago rechazado";
            case "PENDING" -> "Pago pendiente";
            default -> "Estado: " + p.estado;
        };
        return pagina("""
            <section class="resultado %s"><h1>%s</h1><p>%s</p>
            <p>Referencia: %s<br>RequestId: %d<br>Total: %s</p>
            <a class="boton" href="/resultado?ref=%s">Consultar de nuevo</a></section>
            """.formatted(escapar(p.estado), escapar(titulo), escapar(p.mensaje),
                p.referencia, p.requestId, pesos(p.total), p.referencia));
    }

    public static String pedidos(Collection<Pedido> pedidos) {
        int aprobados = 0, pendientes = 0, rechazados = 0;
        StringBuilder filas = new StringBuilder();
        for (Pedido p : pedidos) {
            switch (p.estado) {
                case "APPROVED" -> aprobados++;
                case "PENDING" -> pendientes++;
                case "REJECTED" -> rechazados++;
                default -> {}
            }
            String nombre = switch (p.estado) {
                case "APPROVED" -> "Aprobado";
                case "PENDING" -> "Pendiente";
                case "REJECTED" -> "Rechazado";
                default -> p.estado;
            };
            filas.append("<li class='pedido " + escapar(p.estado) + "' data-estado='" + escapar(p.estado)
                    + "' data-total='" + p.total + "'><a href='/resultado?ref=" + p.referencia + "'>"
                    + p.referencia + "</a><span>" + pesos(p.total) + "</span><b>" + escapar(nombre) + "</b></li>");
        }
        return pagina("<h1>Mis pedidos</h1><div class='filtros'>"
                + boton("", "Todos", pedidos.size())
                + boton("APPROVED", "Aprobados", aprobados)
                + boton("PENDING", "Pendientes", pendientes)
                + boton("REJECTED", "Rechazados", rechazados)
                + """
                </div>
                <input id="buscar" placeholder="Buscar por referencia">
                <select id="orden"><option value="">Orden de compra</option>
                  <option value="-1">Mayor valor</option><option value="1">Menor valor</option></select>
                <ul id="lista">""" + filas + """
                </ul>
                <script>
                const lista = document.getElementById('lista');
                const filas = [...lista.children];
                const buscar = document.getElementById('buscar');
                const orden = document.getElementById('orden');
                let estado = '';
                function mostrar() {
                  const texto = buscar.value.toUpperCase();
                  const ordenadas = [...filas];
                  if (orden.value) ordenadas.sort((a, b) => orden.value * (a.dataset.total - b.dataset.total));
                  ordenadas.forEach(f => {
                    f.hidden = (estado && f.dataset.estado !== estado) || !f.textContent.toUpperCase().includes(texto);
                    lista.appendChild(f);
                  });
                }
                document.querySelectorAll('.filtros button').forEach(b => b.onclick = () => {
                  estado = b.dataset.f;
                  mostrar();
                });
                buscar.oninput = mostrar;
                orden.onchange = mostrar;
                </script>
                """);
    }

    private static String boton(String filtro, String texto, int cantidad) {
        return "<button type='button' class='" + filtro + "' data-f='" + filtro + "'>"
                + texto + " <strong>" + cantidad + "</strong></button>";
    }

    public static String error(String mensaje) {
        return pagina("<section class='resultado REJECTED'><h1>No se pudo continuar</h1><p>"
                + escapar(mensaje) + "</p><a class='boton' href='/'>Volver a la tienda</a></section>");
    }

    private static String pesos(int valor) {
        return "$ " + String.format("%,d", valor).replace(',', '.');
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
