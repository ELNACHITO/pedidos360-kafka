package cl.duoc.pedidos360.reporteria;

import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {
    private final MetricasConsumer consumer;
    public ReporteController(MetricasConsumer consumer) { this.consumer = consumer; }

    @GetMapping("/metricas")
    public Map<String, Object> metricas() { return consumer.metricas(); }
}
