package cl.duoc.pedidos360.pedidos;

import cl.duoc.pedidos360.common.PedidoKafkaEvent;
import cl.duoc.pedidos360.common.Rabbit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Productor RabbitMQ: topic para notificaciones, direct para facturación y despacho. */
@Component
public class RabbitEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(RabbitEventPublisher.class);
    private final RabbitTemplate rabbit;

    public RabbitEventPublisher(RabbitTemplate rabbit) { this.rabbit = rabbit; }

    @Bean
    static MessageConverter jsonConverter(ObjectMapper mapper) { return new Jackson2JsonMessageConverter(mapper); }

    public void publicar(PedidoKafkaEvent ev) {
        enviar(Rabbit.TOPIC, "pedido." + ev.estado().toLowerCase(), ev);
        if ("PEDIDO_CREADO".equals(ev.eventType())) enviar(Rabbit.DIRECT, Rabbit.RK_FACTURACION, ev);
        if ("PAGADO".equals(ev.estado())) enviar(Rabbit.DIRECT, Rabbit.RK_DESPACHO, ev);
    }

    private void enviar(String exchange, String key, PedidoKafkaEvent ev) {
        try {
            rabbit.convertAndSend(exchange, key, ev);
            log.info("[RABBIT] Publicado pedido={} -> exchange={} routingKey={}", ev.pedidoId(), exchange, key);
        } catch (AmqpException e) {
            log.error("[RABBIT] Error publicando pedido={} en {}: {}", ev.pedidoId(), exchange, e.getMessage());
        }
    }
}
