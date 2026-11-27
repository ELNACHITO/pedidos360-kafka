package cl.duoc.pedidos360.pedidos;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {
    private static final Set<String> ESTADOS = Set.of("CREADO", "PAGADO", "DESPACHADO", "ENTREGADO", "CANCELADO");
    private final PedidoRepository repo;
    private final KafkaEventPublisher publisher;

    public PedidoController(PedidoRepository repo, KafkaEventPublisher publisher) {
        this.repo = repo; this.publisher = publisher;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody PedidoRequest req) {
        Pedido p = new Pedido();
        p.setClienteEmail(req.clienteEmail());
        p.setProducto(req.producto());
        p.setCantidad(req.cantidad());
        p.setPrecioUnitario(req.precioUnitario());
        p.setTotal(req.precioUnitario().multiply(BigDecimal.valueOf(req.cantidad())));
        p.setEstado("CREADO");
        p.setCreadoEn(Instant.now());
        repo.save(p);
        var ev = publisher.publicar(p, "PEDIDO_CREADO");
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("pedido", p, "eventId", ev.eventId()));
    }

    @PatchMapping("/{id}/estado")
    @Transactional
    public ResponseEntity<?> cambiarEstado(@PathVariable Long id, @RequestParam String estado) {
        if (!ESTADOS.contains(estado)) return ResponseEntity.badRequest().body(Map.of("error", "Estado inválido", "validos", ESTADOS));
        return repo.findById(id).<ResponseEntity<?>>map(p -> {
            p.setEstado(estado);
            repo.save(p);
            var ev = publisher.publicar(p, "PEDIDO_ESTADO_ACTUALIZADO");
            return ResponseEntity.ok(Map.of("pedido", p, "eventId", ev.eventId()));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Pedido> listar() { return repo.findAll(); }
}
