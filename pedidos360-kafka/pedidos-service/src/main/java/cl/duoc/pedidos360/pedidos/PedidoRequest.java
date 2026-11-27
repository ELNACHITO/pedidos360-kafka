package cl.duoc.pedidos360.pedidos;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record PedidoRequest(
        @Email @NotBlank String clienteEmail,
        @NotBlank String producto,
        @NotNull @Min(1) Integer cantidad,
        @NotNull @DecimalMin("1") BigDecimal precioUnitario) {}
