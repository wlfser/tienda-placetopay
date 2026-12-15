package tienda.model;

import java.util.List;

public record Producto(String id, String nombre, String nota, int precio, String color) {
    public static final List<Producto> CATALOGO = List.of(
        new Producto("huila", "Huila", "Panela y frutos rojos", 32000, "#b8432f"),
        new Producto("narino", "Nariño", "Cítrico y brillante", 36000, "#e0a526"),
        new Producto("sierra", "Sierra Nevada", "Cacao y nuez", 34000, "#1f4d3a"));
}
