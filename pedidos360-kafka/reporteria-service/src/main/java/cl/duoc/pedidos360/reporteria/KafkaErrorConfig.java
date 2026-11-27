package cl.duoc.pedidos360.reporteria;

import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Manejo de errores: 3 reintentos (1 s) y luego el mensaje va al tópico DLT (<topic>.DLT)
 * conservando la partición original. Cada envío a DLT queda registrado en el log.
 */
@Configuration
public class KafkaErrorConfig {
    private static final Logger log = LoggerFactory.getLogger(KafkaErrorConfig.class);

    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template, (rec, ex) -> {
            log.error("[DLT] Mensaje enviado a {}.DLT (partition={}, offset={}): {}",
                    rec.topic(), rec.partition(), rec.offset(), ex.getMessage());
            return new TopicPartition(rec.topic() + ".DLT", rec.partition());
        });
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3));
    }
}
