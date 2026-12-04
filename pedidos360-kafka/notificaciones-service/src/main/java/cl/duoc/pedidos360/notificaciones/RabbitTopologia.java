package cl.duoc.pedidos360.notificaciones;

import cl.duoc.pedidos360.common.Rabbit;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 3 colas, cada una con su DLQ, enlazadas a exchanges direct y topic. */
@Configuration
public class RabbitTopologia {
    @Bean
    MessageConverter jsonConverter(ObjectMapper mapper) { return new Jackson2JsonMessageConverter(mapper); }

    @Bean
    Declarables topologia() {
        var direct = new DirectExchange(Rabbit.DIRECT);
        var topic = new TopicExchange(Rabbit.TOPIC);
        var dlx = new DirectExchange(Rabbit.DLX);
        var facturacion = cola(Rabbit.Q_FACTURACION);
        var despacho = cola(Rabbit.Q_DESPACHO);
        var notificaciones = cola(Rabbit.Q_NOTIFICACIONES);
        var d = new Declarables(direct, topic, dlx, facturacion, despacho, notificaciones,
                BindingBuilder.bind(facturacion).to(direct).with(Rabbit.RK_FACTURACION),
                BindingBuilder.bind(despacho).to(direct).with(Rabbit.RK_DESPACHO),
                BindingBuilder.bind(notificaciones).to(topic).with("pedido.#"));
        for (Queue q : new Queue[]{facturacion, despacho, notificaciones}) {
            var dlq = QueueBuilder.durable(q.getName() + Rabbit.DLQ).build();
            d.getDeclarables().add(dlq);
            d.getDeclarables().add(BindingBuilder.bind(dlq).to(dlx).with(q.getName()));
        }
        return d;
    }

    private static Queue cola(String nombre) {
        return QueueBuilder.durable(nombre).deadLetterExchange(Rabbit.DLX).deadLetterRoutingKey(nombre).build();
    }
}
