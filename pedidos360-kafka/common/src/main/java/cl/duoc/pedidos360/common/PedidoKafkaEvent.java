package cl.duoc.pedidos360.common;

import java.math.BigDecimal;
import java.time.Instant;

/** Contrato del evento de negocio publicado en Kafka (schemaVersion 2). */
public record PedidoKafkaEvent(
        String eventId,
        String eventType,      // PEDIDO_CREADO | PEDIDO_ESTADO_ACTUALIZADO
        Long pedidoId,
        String clienteEmail,
        String estado,         // CREADO | PAGADO | DESPACHADO | ENTREGADO | CANCELADO
        BigDecimal total,
        Instant occurredAt,
        int schemaVersion) {}
