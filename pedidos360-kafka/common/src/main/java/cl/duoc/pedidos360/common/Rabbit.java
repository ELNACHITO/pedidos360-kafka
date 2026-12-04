package cl.duoc.pedidos360.common;

/** Nombres compartidos de exchanges, colas y routing keys. */
public final class Rabbit {
    public static final String DIRECT = "pedidos.direct";
    public static final String TOPIC = "pedidos.topic";
    public static final String DLX = "pedidos.dlx";
    public static final String Q_FACTURACION = "pedidos.facturacion.q";
    public static final String Q_DESPACHO = "pedidos.despacho.q";
    public static final String Q_NOTIFICACIONES = "pedidos.notificaciones.q";
    public static final String RK_FACTURACION = "facturacion";
    public static final String RK_DESPACHO = "despacho";
    public static final String DLQ = ".dlq";
    private Rabbit() {}
}
