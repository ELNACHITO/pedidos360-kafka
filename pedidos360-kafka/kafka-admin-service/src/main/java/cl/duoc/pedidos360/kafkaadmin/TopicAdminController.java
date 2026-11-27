package cl.duoc.pedidos360.kafkaadmin;

import jakarta.validation.Valid;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.config.ConfigResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.TimeUnit;

/** CRUD de tópicos y configuraciones vía AdminClient. */
@RestController
@RequestMapping("/api/admin/topics")
public class TopicAdminController {
    private static final Logger log = LoggerFactory.getLogger(TopicAdminController.class);
    private final AdminClient admin;
    public TopicAdminController(AdminClient admin) { this.admin = admin; }

    @GetMapping
    public Set<String> listar() throws Exception {
        return new TreeSet<>(admin.listTopics().names().get(10, TimeUnit.SECONDS));
    }

    @GetMapping("/{nombre}")
    public Map<String, Object> describir(@PathVariable String nombre) throws Exception {
        TopicDescription d = admin.describeTopics(List.of(nombre)).allTopicNames().get(10, TimeUnit.SECONDS).get(nombre);
        List<Map<String, Object>> parts = new ArrayList<>();
        d.partitions().forEach(p -> parts.add(Map.of(
                "particion", p.partition(),
                "lider", p.leader() == null ? -1 : p.leader().id(),
                "replicas", p.replicas().stream().map(n -> n.id()).toList(),
                "isr", p.isr().stream().map(n -> n.id()).toList())));
        var res = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
        Config cfg = admin.describeConfigs(List.of(res)).all().get(10, TimeUnit.SECONDS).get(res);
        Map<String, String> configs = new TreeMap<>();
        cfg.entries().stream().filter(e -> e.source() == ConfigEntry.ConfigSource.DYNAMIC_TOPIC_CONFIG)
                .forEach(e -> configs.put(e.name(), e.value()));
        return Map.of("nombre", nombre, "particiones", parts, "configsPersonalizadas", configs);
    }

    @PostMapping
    public ResponseEntity<?> crear(@Valid @RequestBody TopicRequest req) throws Exception {
        NewTopic t = new NewTopic(req.nombre(), req.particiones(), req.replicas());
        if (req.configs() != null) t.configs(req.configs());
        admin.createTopics(List.of(t)).all().get(15, TimeUnit.SECONDS);
        log.info("[ADMIN] Tópico creado {} p={} rf={}", req.nombre(), req.particiones(), req.replicas());
        return ResponseEntity.status(HttpStatus.CREATED).body(describir(req.nombre()));
    }

    /** Modifica configuraciones (ej: retention.ms) del tópico. */
    @PutMapping("/{nombre}/configs")
    public Map<String, Object> modificarConfigs(@PathVariable String nombre, @RequestBody Map<String, String> configs) throws Exception {
        var res = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
        List<AlterConfigOp> ops = configs.entrySet().stream()
                .map(e -> new AlterConfigOp(new ConfigEntry(e.getKey(), e.getValue()), AlterConfigOp.OpType.SET)).toList();
        admin.incrementalAlterConfigs(Map.of(res, ops)).all().get(15, TimeUnit.SECONDS);
        log.info("[ADMIN] Configs modificadas en {}: {}", nombre, configs);
        return describir(nombre);
    }

    /** Aumenta particiones (Kafka no permite disminuirlas). */
    @PutMapping("/{nombre}/particiones")
    public Map<String, Object> aumentarParticiones(@PathVariable String nombre, @RequestParam int total) throws Exception {
        admin.createPartitions(Map.of(nombre, NewPartitions.increaseTo(total))).all().get(15, TimeUnit.SECONDS);
        log.info("[ADMIN] Particiones de {} aumentadas a {}", nombre, total);
        return describir(nombre);
    }

    @DeleteMapping("/{nombre}")
    public ResponseEntity<Void> eliminar(@PathVariable String nombre) throws Exception {
        admin.deleteTopics(List.of(nombre)).all().get(15, TimeUnit.SECONDS);
        log.info("[ADMIN] Tópico eliminado {}", nombre);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> error(Exception e) {
        Throwable c = e.getCause() != null ? e.getCause() : e;
        return ResponseEntity.badRequest().body(Map.of("error", c.getClass().getSimpleName(), "detalle", String.valueOf(c.getMessage())));
    }
}
