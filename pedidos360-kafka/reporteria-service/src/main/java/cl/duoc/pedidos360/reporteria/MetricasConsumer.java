package cl.duoc.pedidos360.reporteria;

import cl.duoc.pedidos360.common.PedidoKafkaEvent;
import cl.duoc.pedidos360.common.Topics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class MetricasConsumer {
    private static final Logger log = LoggerFactory.getLogger(MetricasConsumer.class);
    private final AtomicLong eventosProcesados = new AtomicLong();
    private final Set<String> eventIds = ConcurrentHashMap.newKeySet();      // idempotencia
    private final Map<Long, String> estadoPorPedido = new ConcurrentHashMap<>();
    private final Map<Long, BigDecimal> totalPorPedido = new ConcurrentHashMap<>();
    private final Map<Integer, AtomicLong> porParticion = new ConcurrentHashMap<>();

    @KafkaListener(topics = Topics.EVENTOS, groupId = "pedidos-reporteria")
    public void consumir(ConsumerRecord<String, PedidoKafkaEvent> rec) {
        PedidoKafkaEvent ev = rec.value();
        if (ev == null || ev.total() == null || ev.total().signum() < 0) {
            throw new IllegalArgumentException("Evento inválido: total nulo o negativo");
        }
        if (!eventIds.add(ev.eventId())) {
            log.warn("[REPORTERIA] Evento duplicado ignorado {}", ev.eventId());
            return;
        }
        eventosProcesados.incrementAndGet();
        estadoPorPedido.put(ev.pedidoId(), ev.estado());
        totalPorPedido.put(ev.pedidoId(), ev.total());
        porParticion.computeIfAbsent(rec.partition(), k -> new AtomicLong()).incrementAndGet();
        log.info("[REPORTERIA] {} pedido={} estado={} partition={} offset={}",
                ev.eventType(), ev.pedidoId(), ev.estado(), rec.partition(), rec.offset());
    }

    public Map<String, Object> metricas() {
        Map<String, Long> porEstado = new TreeMap<>();
        estadoPorPedido.values().forEach(e -> porEstado.merge(e, 1L, Long::sum));
        BigDecimal ventas = estadoPorPedido.entrySet().stream()
                .filter(e -> !"CANCELADO".equals(e.getValue()))
                .map(e -> totalPorPedido.getOrDefault(e.getKey(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Long> particiones = new TreeMap<>();
        porParticion.forEach((k, v) -> particiones.put("particion-" + k, v.get()));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("eventosProcesados", eventosProcesados.get());
        out.put("pedidosDistintos", estadoPorPedido.size());
        out.put("ventasAcumuladas", ventas);
        out.put("pedidosPorEstado", porEstado);
        out.put("eventosPorParticion", particiones);
        return out;
    }
}
