package cl.duoc.pedidos360.rabbitadmin;

import org.springframework.amqp.core.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** Crea y elimina colas, exchanges y bindings. */
@RestController
@RequestMapping("/api/rabbit")
public class RabbitAdminController {
    private final AmqpAdmin admin;

    public RabbitAdminController(AmqpAdmin admin) { this.admin = admin; }

    public record ColaRequest(String nombre) {}
    public record ExchangeRequest(String nombre, String tipo) {}
    public record BindingRequest(String cola, String exchange, String routingKey) {}

    @PostMapping("/colas")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> crearCola(@RequestBody ColaRequest r) {
        admin.declareQueue(QueueBuilder.durable(exigir(r.nombre())).build());
        return Map.of("cola", r.nombre());
    }

    @GetMapping("/colas/{nombre}")
    public Object verCola(@PathVariable String nombre) {
        var info = admin.getQueueInfo(nombre);
        if (info == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La cola no existe");
        return Map.of("nombre", info.getName(), "mensajes", info.getMessageCount(), "consumidores", info.getConsumerCount());
    }

    @DeleteMapping("/colas/{nombre}")
    public Map<String, Boolean> borrarCola(@PathVariable String nombre) {
        return Map.of("eliminada", admin.deleteQueue(nombre));
    }

    @PostMapping("/exchanges")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> crearExchange(@RequestBody ExchangeRequest r) {
        String nombre = exigir(r.nombre());
        Exchange e = switch (exigir(r.tipo())) {
            case "direct" -> new DirectExchange(nombre);
            case "topic" -> new TopicExchange(nombre);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tipo: direct o topic");
        };
        admin.declareExchange(e);
        return Map.of("exchange", nombre, "tipo", r.tipo());
    }

    @DeleteMapping("/exchanges/{nombre}")
    public Map<String, Boolean> borrarExchange(@PathVariable String nombre) {
        return Map.of("eliminado", admin.deleteExchange(nombre));
    }

    @PostMapping("/bindings")
    @ResponseStatus(HttpStatus.CREATED)
    public BindingRequest crearBinding(@RequestBody BindingRequest r) {
        admin.declareBinding(binding(r));
        return r;
    }

    @DeleteMapping("/bindings")
    public BindingRequest borrarBinding(@RequestBody BindingRequest r) {
        admin.removeBinding(binding(r));
        return r;
    }

    private static Binding binding(BindingRequest r) {
        return new Binding(exigir(r.cola()), Binding.DestinationType.QUEUE, exigir(r.exchange()),
                exigir(r.routingKey()), null);
    }

    private static String exigir(String v) {
        if (v == null || v.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta un campo");
        return v;
    }
}
