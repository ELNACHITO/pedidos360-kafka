package cl.duoc.pedidos360.pedidos;

import cl.duoc.pedidos360.common.PedidoKafkaEvent;
import cl.duoc.pedidos360.common.Topics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Publica el mismo hecho de negocio en los dos tópicos.
 * Key = pedidoId -> todos los eventos de un pedido caen en la misma partición (orden garantizado).
 */
@Component
public class KafkaEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);
    private final KafkaTemplate<String, PedidoKafkaEvent> kafka;

    public KafkaEventPublisher(KafkaTemplate<String, PedidoKafkaEvent> kafka) { this.kafka = kafka; }

    public PedidoKafkaEvent publicar(Pedido p, String eventType) {
        PedidoKafkaEvent ev = new PedidoKafkaEvent(UUID.randomUUID().toString(), eventType, p.getId(),
                p.getClienteEmail(), p.getEstado(), p.getTotal(), Instant.now(), 2);
        String key = String.valueOf(p.getId());
        for (String topic : new String[]{Topics.EVENTOS, Topics.AUDITORIA}) {
            kafka.send(topic, key, ev).whenComplete((res, ex) -> {
                if (ex != null) {
                    log.error("[KAFKA] Error publicando {} en {}: {}", ev.eventId(), topic, ex.getMessage());
                } else {
                    var md = res.getRecordMetadata();
                    log.info("[KAFKA] Publicado {} pedido={} -> topic={} partition={} offset={}",
                            ev.eventType(), ev.pedidoId(), md.topic(), md.partition(), md.offset());
                }
            });
        }
        return ev;
    }
}
