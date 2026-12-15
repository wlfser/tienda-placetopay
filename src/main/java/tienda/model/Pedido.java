package tienda.model;

public class Pedido {
    public final String referencia;
    public final int total;
    public long requestId;
    public String processUrl;
    public String estado = "PENDING";
    public String mensaje = "Pago sin confirmar";

    public Pedido(String referencia, int total) {
        this.referencia = referencia;
        this.total = total;
    }
}
