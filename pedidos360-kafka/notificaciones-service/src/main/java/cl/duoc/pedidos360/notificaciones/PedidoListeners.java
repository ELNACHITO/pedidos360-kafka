package cl.duoc.pedidos360.notificaciones;

import cl.duoc.pedidos360.common.PedidoKafkaEvent;
import cl.duoc.pedidos360.common.Rabbit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** Consumidores de las 3 colas y registro en log de lo que cae en las DLQ. */
@Component
public class PedidoListeners {
    private static final Logger log = LoggerFactory.getLogger(PedidoListeners.class);

    @RabbitListener(queues = Rabbit.Q_FACTURACION)
    public void facturar(PedidoKafkaEvent ev) { procesar("FACTURACION", ev); }

    @RabbitListener(queues = Rabbit.Q_DESPACHO)
    public void despachar(PedidoKafkaEvent ev) { procesar("DESPACHO", ev); }

    @RabbitListener(queues = Rabbit.Q_NOTIFICACIONES)
    public void notificar(PedidoKafkaEvent ev) { procesar("NOTIFICACION", ev); }

    @RabbitListener(queues = {Rabbit.Q_FACTURACION + Rabbit.DLQ, Rabbit.Q_DESPACHO + Rabbit.DLQ,
            Rabbit.Q_NOTIFICACIONES + Rabbit.DLQ})
    public void noEntregado(Message m) {
        log.error("[DLQ] cola={} mensaje={}", m.getMessageProperties().getConsumerQueue(),
                new String(m.getBody(), StandardCharsets.UTF_8));
    }

    private void procesar(String area, PedidoKafkaEvent ev) {
        // Falla provocada para demostrar la DLQ: cliente que empieza con "error"
        if (ev.clienteEmail().startsWith("error")) throw new IllegalStateException("Fallo simulado en " + area);
        log.info("[{}] pedido={} estado={} total={}", area, ev.pedidoId(), ev.estado(), ev.total());
    }
}
