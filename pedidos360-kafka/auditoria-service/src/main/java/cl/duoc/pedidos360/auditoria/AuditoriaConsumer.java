package cl.duoc.pedidos360.auditoria;

import cl.duoc.pedidos360.common.PedidoKafkaEvent;
import cl.duoc.pedidos360.common.Topics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class AuditoriaConsumer {
    private static final Logger log = LoggerFactory.getLogger(AuditoriaConsumer.class);
    private final List<Map<String, Object>> registros = new CopyOnWriteArrayList<>();

    @KafkaListener(topics = Topics.AUDITORIA, groupId = "pedidos-auditoria")
    public void consumir(ConsumerRecord<String, PedidoKafkaEvent> rec) {
        PedidoKafkaEvent ev = rec.value();
        if (ev == null || ev.eventId() == null || ev.pedidoId() == null) {
            throw new IllegalArgumentException("Evento de auditoría sin eventId o pedidoId");
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("eventId", ev.eventId());
        r.put("eventType", ev.eventType());
        r.put("pedidoId", ev.pedidoId());
        r.put("clienteEmail", ev.clienteEmail());
        r.put("estado", ev.estado());
        r.put("total", ev.total());
        r.put("occurredAt", ev.occurredAt());
        r.put("schemaVersion", ev.schemaVersion());
        r.put("topic", rec.topic());
        r.put("partition", rec.partition());
        r.put("offset", rec.offset());
        r.put("auditadoEn", Instant.now());
        registros.add(r);
        log.info("[AUDITORIA] eventId={} pedido={} partition={} offset={}",
                ev.eventId(), ev.pedidoId(), rec.partition(), rec.offset());
    }

    public List<Map<String, Object>> registros() { return registros; }
}
