package cl.duoc.pedidos360.pedidos;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "pedidos")
public class Pedido {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String clienteEmail;
    private String producto;
    private Integer cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal total;
    private String estado;
    private Instant creadoEn;

    public Long getId() { return id; }
    public String getClienteEmail() { return clienteEmail; }
    public void setClienteEmail(String v) { clienteEmail = v; }
    public String getProducto() { return producto; }
    public void setProducto(String v) { producto = v; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer v) { cantidad = v; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal v) { precioUnitario = v; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal v) { total = v; }
    public String getEstado() { return estado; }
    public void setEstado(String v) { estado = v; }
    public Instant getCreadoEn() { return creadoEn; }
    public void setCreadoEn(Instant v) { creadoEn = v; }
}
