package cl.duoc.pedidos360.auditoria;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {
    private final AuditoriaConsumer consumer;
    public AuditoriaController(AuditoriaConsumer consumer) { this.consumer = consumer; }

    @GetMapping("/eventos")
    public List<Map<String, Object>> eventos(@RequestParam(required = false) Long pedidoId) {
        if (pedidoId == null) return consumer.registros();
        return consumer.registros().stream().filter(r -> pedidoId.equals(r.get("pedidoId"))).toList();
    }
}
